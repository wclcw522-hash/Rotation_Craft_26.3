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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * <b>球破碎时的「按合成表动态掉落」</b>（作者 2026-12-06 起，12-07 改五档概率）。
 *
 * <h2>为什么不再逐球写死掉落表</h2>
 * <p>原来每颗球在 {@code BallBehavior} 里各写一句 {@code .withDrops(...)}，
 * 加一颗新球就得手工补一张表 —— 漏了就是「这颗球碎了什么都不掉」。
 * 现在改成<b>反查它自己的工作台配方</b>：配方怎么写，碎了就照着掉，
 * 所有已有球与未来新增的球<b>天然覆盖</b>。</p>
 *
 * <h2>核心公式：期望回收率 25%</h2>
 * <p>一颗球碎了，平均应当能拿回「造它所需原料」的 <b>1/4</b>：</p>
 * <pre>
 * baseExpected = shatterReturnRatio × (原料槽位数 / 产出数)
 * </pre>
 * <p>除以产出数是关键 —— 一次合成出 8 个球的配方，碎 1 个当然只能回 1/8 的料。
 * 这样「5 块木板 → 4 个木球」与「1 块锭 → 1 个铁球」的回收率才是可比的。</p>
 *
 * <h2>五档动态概率（{@code {0,1,2,3,4}}）</h2>
 * <p>不是固定的 30%/20%/50% 了，而是按目标期望 {@code e} 反解一套分布，
 * 保证<b>任意 {@code e ∈ (0, 1.95]} 都精确命中期望</b>，且永远满足
 * {@code P(0) > P(2) > P(1) > P(3) >= P(4) >= 0}（见 {@link #rollCount}）。</p>
 *
 * <h2>无放回（关键）</h2>
 * <p>从「展开后的配方槽位列表」里抽 {@code min(want, pool.size())} 个<b>不同</b>槽位，
 * 每个槽位掉 1 件。这样绝不会超出该合成表单个材料所需的数量 ——
 * 例如潮汐球的配方里只有<b>一个</b>「海洋之心」槽位，抽再多也绝不可能掉出两个海洋之心。</p>
 *
 * <h2>雪球类的核心材料规则</h2>
 * <p>5 种雪球类球（{@code #rotation_craft:balls/snowball}，不含冰球）的配方都是
 * 「4 个雪球 + 1 个核心」，若照普通规则抽，抽到雪球的概率是核心的 4 倍 ——
 * 而雪球本身随处可得，那等于白给。所以对雪球类额外处理，见
 * {@link #roll} 里的分派。</p>
 *
 * <h2>没有配方怎么办</h2>
 * <p>安全退化为<b>不掉落</b>。绝不猜、也绝不抛异常。</p>
 */
public final class BallShatterDrops {

    /** 期望回收率：平均拿回造它所需原料的 1/4 */
    // 期望回收率默认 0.25 —— 运行时读 Config.shatterReturnRatio()（作者 2026-12-07）

    /**
     * 低区间上界：{@code e <= 0.80} 时用「只有 0/1/2 三档」的线性分布，
     * 左端点 {@code e = 0.80} 恰好是 {@code (0.52, 0.16, 0.32, 0, 0)}。
     */
    private static final double LOW_MAX_EXPECTED = 0.80D;

    /**
     * <b>插值右端点的真实期望</b> —— 恒为 1.95（作者 2026-12-07）。
     *
     * <p>右端点分布 {@code (0.215, 0.196, 0.205, 0.192, 0.192)} 的期望就是 1.95，
     * 它是<b>固定锚点</b>，不随 {@code capExpected} 变化。
     * 配置项只是决定「允不允许走到这么高」，不是移动这个锚点。</p>
     */
    private static final double RIGHT_ANCHOR_EXPECTED = 1.95D;

    /**
     * 期望上限：理论上五档最大期望是 4（永远掉 4 件），
     * 但要给 {@code P(0) > P(2) > P(1) > P(3) >= P(4)} 留出严格阶梯，
     * 所以封顶取 {@code 1.95} —— 右端点分布 {@code (0.215, 0.196, 0.205, 0.192, 0.192)}。
     */
    // 期望上限默认 1.95 —— 运行时读 Config.shatterCapExpected()（作者 2026-12-07）

    /** 产物 Item → 该配方的原料槽位 + 产出数（null 表示查过但没有配方） */
/**
     * <b>「查过但没有工作台配方」的哨兵</b>（作者 2026-12-07 修）。
     *
     * <p>{@link ConcurrentHashMap} 的 value <b>不允许为 null</b> ——
     * 原来直接把 {@code null} put 进去，于是原版雪球、末影珍珠这类
     * 「没有工作台配方的球」一碎裂就抛 {@code NullPointerException}。
     * 组合球抽中末影珍珠、末影珍珠流星锤同理。</p>
     *
     * <p>读到它时 {@code recipeFor} 返回 {@code null}，调用方照旧「安全不掉落」。</p>
     */
    private static final RecipeDrops NONE = new RecipeDrops(List.of(), 1);

    private static final Map<Item, RecipeDrops> CACHE = new ConcurrentHashMap<>();

    private BallShatterDrops() {
    }

    /** 一个原料槽位：候选物品列表（标签/多选时会有多个） */
    private record Slot(List<Item> candidates) {
    }

    /**
     * 一份配方的掉落信息。
     *
     * @param slots       展开后的原料槽位（已跳过空格子）
     * @param outputCount 这条配方一次产出几个球（{@code >= 1}）
     */
    private record RecipeDrops(List<Slot> slots, int outputCount) {
    }

    /** 数据包重载 / 服务器切换时清缓存（由 {@code BallPhysicsCore.clearRuntimeCaches()} 调） */
    public static void clearRuntimeCaches() {
        CACHE.clear();
    }

    /**
     * 对一颗「已经确定来源球」的球执行掉落判定。
     *
     * @param level   服务端世界
     * @param source  来源球物品（组合球已经由调用方等权抽好）
     * @param random  随机源
     * @param spawnAt 掉落物的落点（一般是球/锤头的位置）
     * @param spawner 生成掉落物的实体（用它做 {@code spawnAtLocation} 的载体）
     */
    public static void roll(ServerLevel level, Item source, RandomSource random,
                            net.minecraft.world.phys.Vec3 spawnAt,
                            net.minecraft.world.entity.Entity spawner) {
        if (source == null || level == null) {
            return;
        }
        RecipeDrops recipe = recipeFor(level, source);
        if (recipe == null || recipe.slots().isEmpty()) {
            return;   // 没有工作台配方（或配方里没有任何原料）→ 安全不掉落
        }

        // 基准期望 = 25% × (原料槽位数 / 产出数)
        double baseExpected = Config.shatterReturnRatio()
                * ((double) recipe.slots().size() / recipe.outputCount());

        boolean isSnowballClass = source.builtInRegistryHolder().is(ModTags.Items.BALLS_SNOWBALL);

        List<Slot> pool;
        double targetExpected;
        if (!isSnowballClass) {
            // ===== 普通球（含新冰球）：直接按配方原料抽 =====
            pool = recipe.slots();
            targetExpected = baseExpected;
        } else {
            // ===== 雪球类：只掉「核心材料」，不掉随处可得的雪球 =====
            pool = coreSlots(recipe.slots());
            if (pool.isEmpty()) {
                return;   // 配方里全是雪球（理论上不会有）→ 安全不掉落
            }
            Item coreItem = pool.get(0).candidates().isEmpty()
                    ? null : pool.get(0).candidates().get(0);
            Item nugget = toMineralNugget(coreItem);
            if (nugget != null) {
                // 核心是锭 → 换成对应矿物粒，并把每个锭槽展开成 9 个粒槽位。
                //
                // 为什么要展开成 9 个：无放回抽取的上限是「池里有多少个槽位」，
                // 1 个锭槽只能掉 1 粒，而玩家期望的是「一次最多掉几粒」。
                // 展开 9 份之后 1 锭 = 9 粒的换算关系成立，抽 1~4 粒都合法，
                // 又绝不会超过「1 个锭」这个原料上限。
                List<Slot> expanded = new ArrayList<>(pool.size() * 9);
                for (Slot slot : pool) {
                    List<Item> nuggetOnly = List.of(nugget);
                    for (int i = 0; i < 9; i++) {
                        expanded.add(new Slot(nuggetOnly));
                    }
                }
                pool = expanded;
                // 期望翻倍：0.3125 → 0.625（5 出 4 的雪球球）
                targetExpected = baseExpected * Config.shatterSnowballNuggetMultiplier();
            } else {
                // 核心没有对应矿物粒（红石 / 碎石）→ 池就是核心本身，单次最多 1 个。
                // 期望除以 4：0.3125 → 0.078125（触发 rollCount 的单槽特判）
                // 除零保护：SPEC 下限是 1.0，这里再夹一次
                double divisor = Math.max(1.0E-9D, Config.shatterSnowballCoreDivisor());
                targetExpected = baseExpected / divisor;
            }
        }

        int want = rollCount(targetExpected, pool.size(), random);
        if (want <= 0) {
            return;
        }

        // ===== 无放回抽不同槽位 =====
        List<Slot> drawPool = new ArrayList<>(pool);
        for (int n = 0; n < want && !drawPool.isEmpty(); n++) {
            Slot slot = drawPool.remove(random.nextInt(drawPool.size()));
            if (slot.candidates().isEmpty()) {
                continue;
            }
            Item item = slot.candidates().get(random.nextInt(slot.candidates().size()));

            // ===== 圆石球特例：原料掉碎石而不是圆石（作者 2026-12-07）=====
            //
            // 圆石球的配方原料就是圆石，于是碎了掉圆石 —— 等于「一颗球换一块圆石」，
            // 还能无限循环；而碎石（rotation_craft:rubble）本来没有别的来源。
            // 所以只把「圆石球 + 抽到圆石」这一种组合换成碎石，配方与概率都不动。
            if (item == Items.COBBLESTONE && source == ModItems.COBBLESTONE_BALL.get()) {
                item = ModItems.RUBBLE.get();
            }

            // ===== 木球特例：掉落统一成橡木木板（作者 2026-12-07）=====
            //
            // 木球配方用标签 #minecraft:planks，不放回抽取会从候选里随机挑一种木板，
            // 同一颗球碎了这回掉橡木、下回掉云杉，看着像抽奖。作者要求统一成橡木，
            // 所以只要来源是木球就一律换掉（不像圆石那条还要先判 item 类型）。
            if (source == ModItems.WOODEN_BALL.get()) {
                item = Items.OAK_PLANKS;
            }

            spawn(level, spawner, spawnAt, item);
        }
    }

    /** 生成一件掉落物 */
    private static void spawn(ServerLevel level,
                              net.minecraft.world.entity.Entity spawner,
                              net.minecraft.world.phys.Vec3 spawnAt,
                              Item item) {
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

    /**
     * 从配方原料里筛出「核心材料」槽位 —— 即<b>不是纯雪球</b>的那些。
     *
     * <p>雪球类配方都是「4 雪球 + 1 核心」，雪球本身随处可得，
     * 掉它等于白给，所以整个丢掉；只留核心。</p>
     */
    private static List<Slot> coreSlots(List<Slot> slots) {
        List<Slot> out = new ArrayList<>();
        for (Slot slot : slots) {
            if (slot.candidates().isEmpty()) {
                continue;
            }
            // 「纯雪球槽位」= 所有候选都是雪球。只要有一个候选不是雪球就保留。
            boolean snowballOnly = true;
            for (Item candidate : slot.candidates()) {
                if (candidate != Items.SNOWBALL) {
                    snowballOnly = false;
                    break;
                }
            }
            if (!snowballOnly) {
                out.add(slot);
            }
        }
        return out;
    }

    /**
     * 把「锭」映射成对应的「矿物粒」（1 锭 = 9 粒）。
     *
     * @return 对应的粒；不是可映射的锭就返回 {@code null}
     */
    private static Item toMineralNugget(Item item) {
        if (item == Items.IRON_INGOT) {
            return Items.IRON_NUGGET;
        }
        if (item == Items.GOLD_INGOT) {
            return Items.GOLD_NUGGET;
        }
        if (item == Items.COPPER_INGOT) {
            return Items.COPPER_NUGGET;
        }
        return null;
    }

    /**
     * <b>把目标期望换算成五档概率</b>（作者 2026-12-20 从 {@link #rollCount} 抽出，便于单测零随机误差验证）。
     *
     * <p>纯数学、无随机、不读随机源 —— 同一输入永远得到同一组概率。</p>
     *
     * <ul>
     *   <li>期望 {@code <= 0.80}：只用 0/1/2 三档（{@code p1 = 0.2e}、{@code p2 = 0.4e}）</li>
     *   <li>期望 {@code > 0.80}：在 A(0.80) = (0.52, 0.16, 0.32, 0, 0) 与
     *       B(1.95) = (0.215, 0.196, 0.205, 0.192, 0.192) 之间线性插值</li>
     * </ul>
     *
     * <p>⚠️ 插值分母是<b>固定的</b> {@code RIGHT_ANCHOR - LOW_MAX}，不能用 {@code cap - LOW_MAX}
     * —— 见 {@link #rollCount} 里那段踩坑说明。</p>
     *
     * @return {@code {p0, p1, p2, p3, p4}}，和为 1
     */
    static double[] probabilitiesFor(double targetExpected) {
        double cap = Math.max(LOW_MAX_EXPECTED, Math.min(RIGHT_ANCHOR_EXPECTED, Config.shatterCapExpected()));
        double e = Math.min(targetExpected, cap);
        if (e <= LOW_MAX_EXPECTED) {
            return new double[]{1.0D - 0.6D * e, 0.2D * e, 0.4D * e, 0.0D, 0.0D};
        }
        double t = (e - LOW_MAX_EXPECTED) / (RIGHT_ANCHOR_EXPECTED - LOW_MAX_EXPECTED);
        return new double[]{
                (1.0D - t) * 0.52D + t * 0.215D,
                (1.0D - t) * 0.16D + t * 0.196D,
                (1.0D - t) * 0.32D + t * 0.205D,
                t * 0.192D,
                t * 0.192D
        };
    }

    /**
     * <b>五档动态概率抽样</b> —— 返回「这次想掉几件」（{@code 0..4}）。
     *
     * <h2>为什么不能只写死 30%/20%/50%</h2>
     * <p>不同球的配方「原料数 / 产出数」差得很远：木球 5/4、铁球 1/1、
     * 雪球核心 1/4……固定分布会让某些球回收率离谱。这里改成<b>按目标期望反解分布</b>，
     * 让每种球的期望都精确等于它该有的 25%（及其雪球类变体）。</p>
     *
     * <h2>分布构造</h2>
     * <ul>
     *   <li><b>低区间</b> {@code e <= 0.80}：只用到 0/1/2 三档，
     *       {@code p1 = 0.2e, p2 = 0.4e, p0 = 1 - 0.6e}（{@code p3 = p4 = 0}）。
     *       期望 {@code = 1·0.2e + 2·0.4e = e} ✓</li>
     *   <li><b>过渡</b> {@code e > 0.80}：在左端点
     *       {@code A(0.80) = (0.52, 0.16, 0.32, 0, 0)} 与右端点
     *       {@code B(1.95) = (0.215, 0.196, 0.205, 0.192, 0.192)} 之间线性插值，
     *       {@code t = (e - 0.80) / (1.95 - 0.80)}。
     *       两端各自精确命中期望，插值后仍精确命中 ✓</li>
     * </ul>
     * <p>任意 {@code e ∈ (0, 1.95]} 都满足 <b>{@code p0 > p2 > p1 > p3 >= p4 >= 0}</b>。</p>
     *
     * <h2>单槽池特判</h2>
     * <p>当池里只有 1 个槽位时，{@code want >= 2} 会被 {@code min(want, 1)} 截断成 1，
     * 期望被系统性拉低。所以这里直接以 {@code min(1, e)} 的概率掉 1 件 ——
     * 只有这样才能让「1 个红石槽位」那种配方也精确命中期望。</p>
     *
     * @param targetExpected 目标期望（件数）
     * @param maxPoolSize    池里有多少个可抽槽位（无放回上限）
     */
    private static int rollCount(double targetExpected, int maxPoolSize, RandomSource random) {
        if (targetExpected <= 0.0D || maxPoolSize <= 0) {
            return 0;
        }
        // ---- 单槽池特判 ----
        if (maxPoolSize == 1) {
            return random.nextFloat() < Math.min(1.0D, targetExpected) ? 1 : 0;
        }

        // 五档概率由 probabilitiesFor 统一算（纯数学、无随机 —— 便于单测零误差验证）
        double[] p = probabilitiesFor(targetExpected);
        double p0 = p[0];
        double p1 = p[1];
        double p2 = p[2];
        double p3 = p[3];
        double p4 = p[4];

        // ---- 轮盘抽样 ----
        double r = random.nextDouble();
        double acc = p0;
        if (r < acc) {
            return 0;
        }
        acc += p1;
        if (r < acc) {
            return Math.min(1, maxPoolSize);
        }
        acc += p2;
        if (r < acc) {
            return Math.min(2, maxPoolSize);
        }
        acc += p3;
        if (r < acc) {
            return Math.min(3, maxPoolSize);
        }
        // p4 段（含浮点误差兜底）
        return Math.min(4, maxPoolSize);
    }

    /** 取某个球的配方掉落信息（带缓存） */
    private static RecipeDrops recipeFor(ServerLevel level, Item source) {
        if (CACHE.containsKey(source)) {
            RecipeDrops cached = CACHE.get(source);
            return cached == NONE ? null : cached;   // 哨兵 → 视作「没有配方」
        }
        RecipeDrops resolved = scanRecipes(level, source);
        // ⚠️ ConcurrentHashMap **不允许 value 为 null**（作者 2026-12-07 修）——
        //    原来「查过但没配方」直接把 null put 进去，一存就抛 NullPointerException。
        //    原版雪球、末影珍珠这类没有工作台配方的球一碎就必崩；
        //    组合球抽中末影珍珠、末影珍珠流星锤同理。改用哨兵 NONE。
        CACHE.put(source, resolved == null ? NONE : resolved);
        if (resolved == null) {
            RotationCraft.LOGGER.debug("[shatter] {} 没有可用的工作台配方", source);
        } else {
            RotationCraft.LOGGER.debug("[shatter] {} 的配方：{} 个原料槽位，产出 {}",
                    source, resolved.slots().size(), resolved.outputCount());
        }
        return resolved;
    }

    /**
     * 扫服务端配方表，找「产物是该物品」的标准工作台配方。
     *
     * <p>产物怎么认：用 {@link Ingredient} 的第一个候选物品拼出一个合法的
     * {@link CraftingInput}，再 {@code recipe.assemble(...)} —— 这是 26.x 里
     * 唯一稳妥的「按产物反查」途径（{@code Recipe} 接口已经没有 {@code getResultItem}）。</p>
     */
    private static RecipeDrops scanRecipes(ServerLevel level, Item source) {
        // ⚠️ ServerLevel.recipeAccess() 返回的是 RecipeAccess（拿不到配方列表），
        //    真正能列出全部配方的是 MinecraftServer.getRecipeManager()。
        net.minecraft.server.MinecraftServer server = level.getServer();
        if (server == null) {
            return null;
        }
        RecipeDrops best = null;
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
            List<ItemStack> probe;
            try {
                PlacementInfo info = recipe.placementInfo();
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
                // 产出数决定「一个球该回多少料」—— 一次出 8 个的配方，碎 1 个只回 1/8
                best = new RecipeDrops(slots, Math.max(1, result.getCount()));
            }
        }
        return best;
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
