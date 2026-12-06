package com.mcmodworkspace.rotationcraft;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * <b>球破碎时的「从合成表无放回抽原料」掉落</b>（作者 2026-12-06 指定）。
 *
 * <h2>为什么不再逐球写死掉落表</h2>
 * <p>原来每颗球在 {@code BallBehavior} 里各写一句 {@code .withDrops(...)}，
 * 加一颗新球就得手工补一张表 —— 漏了就是「这颗球碎了什么都不掉」。
 * 现在改成<b>反查它自己的工作台配方</b>：配方怎么写，碎了就照着掉，
 * 所有已有球与未来新增的球<b>天然覆盖</b>。</p>
 *
 * <h2>概率（作者确认的 100% 方案）</h2>
 * <pre>
 * 抽 2 件 → 30%
 * 抽 1 件 → 20%
 * 不掉落 → 50%
 * </pre>
 *
 * <h2>无放回（关键）</h2>
 * <p>从「展开后的配方槽位列表」里抽 {@code min(k, slots.size())} 个<b>不同</b>槽位，
 * 每个槽位掉 1 件。这样绝不会超出该合成表单个材料所需的数量 ——
 * 例如潮汐球的配方里只有<b>一个</b>「海洋之心」槽位，抽 2 件时也绝不可能掉出两个海洋之心。</p>
 *
 * <h2>标签 / 多选原料怎么办</h2>
 * <p>某个槽位的 {@link Ingredient} 可能对应一组候选物品（标签，或者配方里写了多个可选项）。
 * 这时从候选里<b>均匀随机取 1 件</b>作为这个槽位的产出。</p>
 *
 * <h2>没有配方怎么办</h2>
 * <p>安全退化为<b>不掉落</b>。绝不猜、也绝不抛异常。</p>
 */
public final class BallShatterDrops {

    /** 抽 2 件的概率 */
    private static final float CHANCE_TWO = 0.30F;

    /**
     * 换算法说明：作者要的是「2 件 30% / 1 件 20% / 不掉 50%」。
     *
     * <p>用两段式判定：先掷 {@code 0.30} 决定 2 件；没中再掷
     * {@code CHANCE_ONE_AFTER} 决定 1 件。要让「1 件」的绝对概率正好是 0.20，
     * 第二段的条件概率必须是 {@code 0.20 / (1 - 0.30) = 0.2857}。</p>
     */
    private static final float CHANCE_ONE_AFTER = 0.20F / (1.0F - CHANCE_TWO);

    /** 产物 Item → 展开后的原料槽位列表（null 表示查过但没有配方） */
    private static final Map<Item, List<Slot>> CACHE = new ConcurrentHashMap<>();

    private BallShatterDrops() {
    }

    /** 一个原料槽位：候选物品列表（标签/多选时会有多个） */
    private record Slot(List<Item> candidates) {
    }

    /** 数据包重载 / 服务器切换时清缓存（由 {@code BallPhysicsCore.clearRuntimeCaches()} 调） */
    public static void clearRuntimeCaches() {
        CACHE.clear();
    }

    /**
     * 对一颗「已经确定来源球」的球执行掉落判定。
     *
     * @param level      服务端世界
     * @param source     来源球物品（组合球已经由调用方等权抽好）
     * @param random     随机源
     * @param spawnAt    掉落物的落点（一般是球/锤头的位置）
     * @param spawner    生成掉落物的实体（用它做 {@code spawnAtLocation} 的载体）
     */
    public static void roll(ServerLevel level, Item source, RandomSource random,
                            net.minecraft.world.phys.Vec3 spawnAt,
                            net.minecraft.world.entity.Entity spawner) {
        if (source == null || level == null) {
            return;
        }
        List<Slot> slots = slotsFor(level, source);
        if (slots.isEmpty()) {
            return;   // 没有工作台配方（或配方里没有任何原料）→ 安全不掉落
        }

        // ===== 概率分档：2 件 30% / 1 件 20% / 不掉 50% =====
        int want;
        if (random.nextFloat() < CHANCE_TWO) {
            want = 2;
        } else if (random.nextFloat() < CHANCE_ONE_AFTER) {
            want = 1;
        } else {
            return;
        }

        // ===== 无放回抽不同槽位 =====
        List<Slot> pool = new ArrayList<>(slots);
        int pick = Math.min(want, pool.size());
        for (int n = 0; n < pick; n++) {
            Slot slot = pool.remove(random.nextInt(pool.size()));
            if (slot.candidates().isEmpty()) {
                continue;
            }
            Item item = slot.candidates().get(random.nextInt(slot.candidates().size()));

            // ===== 圆石球特例：原料掉碎石而不是圆石（作者 2026-12-07）=====
            //
            // 统一掉落是「按工作台配方反查原料」，圆石球的配方原料就是圆石，
            // 于是碎了掉圆石 —— 但那等于「一颗球换一块圆石」，还能无限循环，
            // 而且碎石（rotation_craft:rubble）本来就没有别的来源。
            // 所以这里只把「圆石球 + 抽到圆石」这一种组合换成碎石，
            // 配方与概率都不动。
            //
            // 三条路径自动覆盖：普通圆石球、组合球抽中圆石球部件、圆石流星锤 ——
            // 它们最终都走这里，且 source 都是 COBBLESTONE_BALL。
            if (item == net.minecraft.world.item.Items.COBBLESTONE
                    && source == ModItems.COBBLESTONE_BALL.get()) {
                item = ModItems.RUBBLE.get();
            }

            // ===== 木球特例：掉落统一成橡木木板（作者 2026-12-07）=====
            //
            // 木球配方用的是标签 #minecraft:planks（任意木板 5 块），
            // 而不放回抽取会从那堆候选里随机挑一种 —— 于是同一颗木球碎了，
            // 这回掉橡木、下回掉云杉，看着像是「抽奖」。
            //
            // 作者要求统一成橡木木板：只要来源是木球，**不管是哪种木板都换掉**
            // （所以这里不像圆石那条要先判 item 类型）。
            //
            // 三条路径同样自动覆盖：普通木球、组合球抽中木球部件、木流星锤。
            if (source == ModItems.WOODEN_BALL.get()) {
                item = net.minecraft.world.item.Items.OAK_PLANKS;
            }
            ItemStack stack = new ItemStack(item);
            if (spawner != null) {
                spawner.spawnAtLocation(level, stack, 0.1F);
            } else {
                net.minecraft.world.entity.item.ItemEntity entity =
                        new net.minecraft.world.entity.item.ItemEntity(level,
                                spawnAt.x, spawnAt.y, spawnAt.z, stack);
                level.addFreshEntity(entity);
            }
        }
    }

    /** 取某个球的配方原料槽位（带缓存） */
    private static List<Slot> slotsFor(ServerLevel level, Item source) {
        if (CACHE.containsKey(source)) {
            List<Slot> cached = CACHE.get(source);
            return cached == null ? List.of() : cached;
        }
        List<Slot> resolved = scanRecipes(level, source);
        CACHE.put(source, resolved.isEmpty() ? null : resolved);
        RotationCraft.LOGGER.debug("[shatter] {} 的配方原料槽位 {} 个", source, resolved.size());
        return resolved;
    }

    /**
     * 扫服务端配方表，找「产物是该物品」的标准工作台配方。
     *
     * <p>产物怎么认：用 {@link Ingredient} 的第一个候选物品拼出一个合法的
     * {@link CraftingInput}，再 {@code recipe.assemble(...)} —— 这是 26.2 里
     * 唯一稳妥的「按产物反查」途径（{@code Recipe} 接口已经没有 {@code getResultItem}）。</p>
     */
    private static List<Slot> scanRecipes(ServerLevel level, Item source) {
        // ⚠️ 26.2 的 ServerLevel.recipeAccess() 返回的是 RecipeAccess（拿不到配方列表），
        //    真正能列出全部配方的是 MinecraftServer.getRecipeManager()。
        net.minecraft.server.MinecraftServer server = level.getServer();
        if (server == null) {
            return List.of();
        }
        List<Slot> best = null;
        int bestSlots = Integer.MAX_VALUE;
        int bestRank = Integer.MAX_VALUE;   // 0 = 有序成型配方（最优先）
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            if (!(holder.value() instanceof CraftingRecipe recipe)) {
                continue;   // 只认工作台配方（熔炉 / 切石机那些不算）
            }
            if (recipe.isSpecial()) {
                continue;   // 特殊配方没有固定摆法，抽不出可靠的原料槽位
            }
            // 排序权重：有序配方（ShapedRecipe）就是标准球成型主配方，最优先；
            // 其余（无序配方等）排后面，避免未来把半成品/快捷配方误当主表。
            int rank = recipe instanceof net.minecraft.world.item.crafting.ShapedRecipe ? 0 : 1;
            PlacementInfo info;
            List<ItemStack> probe;
            try {
                info = recipe.placementInfo();
                List<Ingredient> ingredients = info.ingredients();
                if (ingredients.isEmpty()) {
                    continue;
                }
                // 用每个 Ingredient 的第一个候选物品拼出可组装的输入
                List<ItemStack> stacks = new ArrayList<>(9);
                for (Ingredient ingredient : ingredients) {
                    if (ingredient.isEmpty()) {
                        stacks.add(ItemStack.EMPTY);
                        continue;
                    }
                    Optional<Holder<Item>> any = ingredient.items().findFirst();
                    stacks.add(any.map(h -> new ItemStack(h.value())).orElse(ItemStack.EMPTY));
                }
                while (stacks.size() < 9) {
                    stacks.add(ItemStack.EMPTY);
                }
                probe = stacks;
            } catch (Throwable ignored) {
                continue;   // 这条配方解析不了就跳过
            }

            ItemStack result;
            try {
                result = recipe.assemble(CraftingInput.of(3, 3, probe));
            } catch (Throwable ignored) {
                continue;
            }
            if (result == null || result.isEmpty() || result.getItem() != source) {
                continue;
            }

            // 展开成槽位列表（标签/多选 → 候选列表）
            List<Slot> slots = new ArrayList<>();
            try {
                for (Ingredient ingredient : recipe.placementInfo().ingredients()) {
                    if (ingredient.isEmpty()) {
                        continue;
                    }
                    List<Item> candidates = ingredient.items()
                            .map(Holder::value)
                            .distinct()
                            .toList();
                    if (!candidates.isEmpty()) {
                        slots.add(new Slot(candidates));
                    }
                }
            } catch (Throwable ignored) {
                continue;
            }
            if (slots.isEmpty()) {
                continue;
            }

            // 同一个球有多个配方时：先按 rank（有序成型优先），再按「原料槽位最少」。
            // 这样标准球成型主配方永远赢过「半成品再合成」之类的次要配方。
            if (rank < bestRank || (rank == bestRank && slots.size() < bestSlots)) {
                bestRank = rank;
                bestSlots = slots.size();
                best = slots;
            }
        }
        return best == null ? List.of() : best;
    }

    /**
     * <b>这颗球碎裂时掉落按哪个来源球算</b>（组合球等权抽一个部件）。
     *
     * <p>与 {@code BallPhysicsCore.comboSourceFor} 同一套规则，但这里是 public ——
     * 因为流星锤（{@code FlailHeadEntity}）也要用，而那个方法是 private。</p>
     *
     * @param ballStack 球物品栈（组合球或普通球）
     * @return 来源球物品；组合球没有任何来源时返回 {@code null}
     */
    public static Item sourceFor(ItemStack ballStack, RandomSource random) {
        if (ballStack == null || ballStack.isEmpty()) {
            return null;
        }
        if (ballStack.getItem() != ModItems.COMBO_BALL.get()) {
            return ballStack.getItem();
        }
        List<Integer> indexes = BallFragments.parseIndexes(
                ballStack.getOrDefault(ModComponents.COMBO_SOURCES.get(), ""));
        if (indexes.isEmpty()) {
            return null;
        }
        int pick = indexes.get(random.nextInt(indexes.size()));
        List<Item> sources = BallFragments.sources();
        if (pick < 0 || pick >= sources.size()) {
            return null;
        }
        return sources.get(pick);
    }
}
