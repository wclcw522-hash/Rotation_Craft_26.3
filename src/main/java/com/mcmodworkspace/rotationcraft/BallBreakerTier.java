package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * <b>【破坏王】的挖掘力阶梯</b>（作者 2026-12-08 重做）。
 *
 * <h2>规则：组件球里「最高镐材质等级 − 1」</h2>
 * <p>原来写死成「等同钻石工具」，但【破坏王】的额度是<b>按球本身给的</b> ——
 * 一颗木球凭什么能砸钻石镐砸得动的东西？现在改成看球本身：</p>
 *
 * <pre>
 *   完整钻石球 / 含钻石的组合球   最高 3（钻石） → 实际 2 = 铁镐级   ← 砸不动黑曜石、远古残骸
 *   铁球 / 空心铁球             最高 2（铁）   → 实际 1 = 石镐级
 *   木球 / 金球                 最高 0         → 实际 -1 = 空手级
 *   紫水晶 / 红石 / 绿宝石…      无镐材质       → -1
 * </pre>
 *
 * <p>「− 1」是刻意的：<b>球是砸，不是挖</b>。</p>
 *
 * <h2>开放式阶梯（不设上限）</h2>
 * <p>等级就是个整数，原版用到 {@code 4}（下界合金）。第三方模组想做「更高级的镐」，
 * 注册 {@code 5} / {@code 6} / {@code 10} 都行 —— 三条 API 在 {@code FMLCommonSetupEvent}
 * 里调一次即可，<b>不需要改本模组一行代码</b>：</p>
 *
 * <ul>
 *   <li>{@link #registerBallPickaxeTier(Item, int)} —— 指定某颗球的镐等级；</li>
 *   <li>{@link #registerBallTierResolver(ToIntFunction)} —— 按标签 / 材质体系动态算；</li>
 *   <li>{@link #registerTierRule} / {@link #registerTierIncorrectTag} /
 *       {@link #registerTierMaterial} —— 指定「这个等级砸得动什么」。</li>
 * </ul>
 *
 * <p>只注册了球等级、没注册同级规则也不会崩：{@link #canBreak} 用
 * {@code floorEntry} 自动向下回退到「不超过它的最高已注册等级」。</p>
 *
 * <h2>⚠️ 静态初始化铁律</h2>
 * <p>内置球等级<b>一律在方法里惰性比对</b>（{@code ModItems.XXX.get()}）——
 * 这个类可能在注册表还没就绪时就被加载，{@code static final} 里碰 {@code DeferredItem}
 * 会直接炸 {@code ExceptionInInitializerError}。</p>
 */
public final class BallBreakerTier {

    private BallBreakerTier() {
    }

    // ===== 基础等级（开放式整数阶梯，第三方可自由向上扩展）=====

    /** 空手 / 无镐材质 */
    public static final int TIER_NONE = -1;
    /** 木 / 金镐 */
    public static final int TIER_WOOD_GOLD = 0;
    /** 石 / 铜镐（26.3 实测两者 INCORRECT_FOR_* 完全一致） */
    public static final int TIER_STONE = 1;
    /** 铁镐 */
    public static final int TIER_IRON = 2;
    /** 钻石镐 */
    public static final int TIER_DIAMOND = 3;
    /** 下界合金镐；更高的模组等级依次用 5, 6, ... */
    public static final int TIER_NETHERITE = 4;

    /** 单颗球 → 镐等级（第三方注册的优先） */
    private static final Map<Item, Integer> BALL_TIER_MAP = new ConcurrentHashMap<>();

    /** 动态解析器（按标签 / 材质体系算等级；返回 {@code < 0} 表示未命中） */
    private static final List<ToIntFunction<Item>> BALL_TIER_RESOLVERS =
            new java.util.concurrent.CopyOnWriteArrayList<>();

    /** 等级 → 可破判据。用跳表保证 {@code floorEntry} 是「不超过给定等级的最高已注册项」 */
    private static final ConcurrentSkipListMap<Integer, Predicate<BlockState>> TIER_RULES =
            new ConcurrentSkipListMap<>();

    // ===== 内置等级规则（原版 0..4）=====

    /**
     * 原版的「工具够不够格」判据。
     *
     * <p>26.2 起没有 {@code NEEDS_NETHERITE_TOOL} 这种「需求标签」，官方自己就是用
     * {@code INCORRECT_FOR_*_TOOL} 取反来判的 —— 这里照抄同一套。</p>
     */
    private static Predicate<BlockState> defaultToolRule(TagKey<Block> incorrectTag) {
        return state -> (state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || state.is(BlockTags.MINEABLE_WITH_AXE)
                || state.is(BlockTags.MINEABLE_WITH_SHOVEL))
                && !state.is(incorrectTag);
    }

    static {
        TIER_RULES.put(TIER_WOOD_GOLD, defaultToolRule(BlockTags.INCORRECT_FOR_WOODEN_TOOL));
        TIER_RULES.put(TIER_STONE, defaultToolRule(BlockTags.INCORRECT_FOR_STONE_TOOL));
        TIER_RULES.put(TIER_IRON, defaultToolRule(BlockTags.INCORRECT_FOR_IRON_TOOL));
        TIER_RULES.put(TIER_DIAMOND, defaultToolRule(BlockTags.INCORRECT_FOR_DIAMOND_TOOL));
        TIER_RULES.put(TIER_NETHERITE, defaultToolRule(BlockTags.INCORRECT_FOR_NETHERITE_TOOL));
    }

    // ===== 对外开放的三条 API =====

    /** <b>注册某颗球对应的镐等级</b>（支持任意正整数，例如 {@code 5}、{@code 6}、{@code 10}） */
    public static void registerBallPickaxeTier(Item ball, int tier) {
        if (ball != null) {
            BALL_TIER_MAP.put(ball, tier);
        }
    }

    /** <b>注册动态材质等级解析器</b>（按标签 / 材质体系算；返回 {@code < 0} 表示这颗球不是镐材质） */
    public static void registerBallTierResolver(ToIntFunction<Item> resolver) {
        if (resolver != null) {
            BALL_TIER_RESOLVERS.add(resolver);
        }
    }

    /** <b>注册某等级的可破判据</b>（全权掌控，适合超高阶模组方块） */
    public static void registerTierRule(int tier, Predicate<BlockState> rule) {
        if (rule != null) {
            TIER_RULES.put(tier, rule);
        }
    }

    /** <b>用「该等级挖不动的方块标签」注册</b>（内部走 原版工具类 && !incorrect） */
    public static void registerTierIncorrectTag(int tier, TagKey<Block> incorrectTag) {
        if (incorrectTag != null) {
            TIER_RULES.put(tier, defaultToolRule(incorrectTag));
        }
    }

    /** <b>用 {@link ToolMaterial} 注册</b>（自动读 {@code incorrectBlocksForDrops()}） */
    public static void registerTierMaterial(int tier, ToolMaterial material) {
        if (material != null) {
            TIER_RULES.put(tier, defaultToolRule(material.incorrectBlocksForDrops()));
        }
    }

    // ===== 等级解析 =====

    /**
     * <b>这颗球对应哪一级镐材质</b>。
     *
     * <p>先问第三方（自定义 map 与动态解析器，多个命中取<b>最大</b>），再匹配本模组内置球。</p>
     *
     * <p>⚠️ 内置那一段**必须在方法里惰性拿 {@code ModItems.XXX.get()}** —— 见类注释。</p>
     */
    public static int pickaxeTierOf(Item item) {
        if (item == null) {
            return TIER_NONE;
        }
        int best = TIER_NONE;
        Integer mapped = BALL_TIER_MAP.get(item);
        if (mapped != null && mapped > best) {
            best = mapped;
        }
        for (ToIntFunction<Item> resolver : BALL_TIER_RESOLVERS) {
            int v;
            try {
                v = resolver.applyAsInt(item);
            } catch (Throwable ignored) {
                continue;   // 第三方解析器炸了不能连累整颗球
            }
            if (v > best) {
                best = v;
            }
        }
        if (best >= 0) {
            return best;
        }

        // ---- 本模组内置球 ----
        // 下界合金兜底：物品注册路径里带 netherite 的（本模组的下界合金球 + 附属的同类）
        String path = item.builtInRegistryHolder().key().identifier().getPath();
        if (path.contains("netherite")) {
            return TIER_NETHERITE;
        }
        if (item == ModItems.DIAMOND_BALL.get()) {
            return TIER_DIAMOND;
        }
        if (item == ModItems.IRON_BALL.get() || item == ModItems.HOLLOW_IRON_BALL.get()) {
            return TIER_IRON;
        }
        if (item == ModItems.COBBLESTONE_BALL.get()
                || item == ModItems.COPPER_BALL.get()
                || item == ModItems.HOLLOW_COPPER_BALL.get()) {
            return TIER_STONE;
        }
        if (item == ModItems.WOODEN_BALL.get() || item == ModItems.GOLD_BALL.get()) {
            return TIER_WOOD_GOLD;
        }
        // 其余（紫水晶 / 红石 / 青金石 / 绿宝石 / 末影珍珠 / 潮汐 / 史莱姆 / 滴水石 /
        // 蜜饯 / 符箓 / 回响 / 冰 / 雪球系……）都不是镐材质
        return TIER_NONE;
    }

    /**
     * <b>这颗球实际能砸到的等级 = 组件里最高镐等级 − 1</b>。
     *
     * <p>组合球取组件最大值，然后再减一 —— 所以「含钻石的组合球」和「完整钻石球」
     * 效果一样（都是铁镐级），不会因为拼得多就变强。</p>
     */
    public static int effectiveBreakerTier(ItemStack ballStack) {
        List<Item> parts = BallFragments.componentBallsOf(ballStack);
        int max = TIER_NONE;
        for (Item part : parts) {
            int t = pickaxeTierOf(part);
            if (t > max) {
                max = t;
            }
        }
        return max < 0 ? TIER_NONE : max - 1;
    }

    /**
     * <b>【破坏王】不可破坏容器</b>：箱子 / 木桶 / 漏斗 / 熔炉 / 潜影盒 / 饰纹陶罐 / 自动合成器
     * 这类带 {@code Container} 的方块，以及末影箱、唱片机和任意提供 NeoForge 物品能力的方块，
     * 一律不许被球砸掉。
     */
    public static boolean isProtectedContainer(ServerLevel level, BlockPos pos, BlockState state) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof net.minecraft.world.Container) {
            return true;
        }
        if (be instanceof net.minecraft.world.level.block.entity.EnderChestBlockEntity
                || state.getBlock() instanceof net.minecraft.world.level.block.EnderChestBlock) {
            return true;
        }
        if (be instanceof net.minecraft.world.level.block.entity.JukeboxBlockEntity) {
            return true;
        }
        if (be != null && level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK,
                pos, state, be, null) != null) {
            return true;
        }
        return false;
    }

    /**
     * <b>这颗球此刻砸不砸得动这个方块</b>。
     *
     * <ol>
     *   <li>空气 / 硬度 &lt; 0（基岩那类）→ 永不；</li>
     *   <li>有效等级 &lt; 0（空手级）→ 只砸「不要求正确工具」的方块；</li>
     *   <li>否则取「不超过有效等级的最高已注册规则」（{@code floorEntry}）来判 ——
     *       只注册球等级没注册同级规则时自动向下回退，不报错。</li>
     * </ol>
     */
    public static boolean canBreak(ServerLevel level, BlockPos pos, BlockState state, ItemStack ballStack) {
        if (isProtectedContainer(level, pos, state)) {
            return false;
        }
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        int effectiveTier = effectiveBreakerTier(ballStack);
        if (effectiveTier < 0) {
            return !state.requiresCorrectToolForDrops();
        }
        var entry = TIER_RULES.floorEntry(effectiveTier);
        return entry != null && entry.getValue().test(state);
    }

    /** 运行时清空第三方注册（仅供数据包重载等场景自检用；正常游戏不需要调） */
    public static void clearCustomRegistrations() {
        BALL_TIER_MAP.clear();
        BALL_TIER_RESOLVERS.clear();
    }
}
