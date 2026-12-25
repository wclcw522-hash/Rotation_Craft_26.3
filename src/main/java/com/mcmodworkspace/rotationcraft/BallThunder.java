package com.mcmodworkspace.rotationcraft;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;

/**
 * 【引雷120】—— 空心铜球的热量攒够阈值后释放一次雷电。
 *
 * <h2>规格（作者 2026-10-07 指定）</h2>
 * <ul>
 *   <li>一次随机释放 <b>4–9 道</b>闪电</li>
 *   <li>闪电<b>起点是该空心铜球</b>，自动寻找目标</li>
 *   <li>优先级：<b>避雷针 = 【导电】生效中的球</b> ＞ <b>身着金属装备的生物</b>
 *       （每件 +1，若它正处于满热量导致的着火则额外 +3）＞
 *       <b>铜块 / 其它铜制方块</b> ＞ <b>其它金属球 / 金属块</b> ＞
 *       <b>无装备生物</b> ＞ <b>所有普通方块（除金属）</b></li>
 *   <li>一次雷击的<b>总伤害 60</b>，分散到不同的闪电分支上</li>
 *   <li><b>同一个生物在一次雷击内只能被击中一次</b></li>
 * </ul>
 *
 * <h2>实现要点</h2>
 * <p>闪电实体本身用 {@code setVisualOnly(true)} 生成 —— 也就是说原版那套伤害我们不采用，
 * 而是自己按「总伤 60 ÷ 命中分支数」结算。这样才做得到「总伤固定」这条，
 * 否则 9 道原版闪电各自 5 点、还会互相叠加，总伤完全不可控。</p>
 *
 * <p>原版 {@code LightningBolt} 是「落在一个点上」的，没有「从 A 连到 B」的形态，
 * 所以这里的「分支」表现为：每道闪电落在不同目标身上，视觉上就是一片砸下来的雷。</p>
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallThunder {

    /** 一次雷击的闪电数量 */
    public static final int MIN_BOLTS = 4;
    public static final int MAX_BOLTS = 9;

    /** 一次雷击的**总**伤害（分散到各个分支） */
    public static final float TOTAL_DAMAGE = 60.0F;

    /**
     * <b>每道闪电的最低伤害（作者指定 5）。</b>
     *
     * <p>原来这里是 {@code 60 / 命中数}，<b>没有下限</b> —— 目标一多每道就摊到很小的数，
     * 而 Minecraft 对 <b>小于 1 的伤害直接忽略</b>，于是看起来「引雷根本没打出伤害」
     * （作者 2026-10-09 反馈）。</p>
     *
     * <p>⚠️ 2026-10-12 审计订正：<b>这个下限在实际运行中永远不会生效</b>。
     * 分摊是 {@code Math.max(MIN_PER_BRANCH, TOTAL_DAMAGE / victims.size())}，
     * 而 {@code victims} 至多就是一次雷击的闪电数上限 {@link #MAX_BOLTS} = 9，
     * 于是 {@code 60 / 9 ≈ 6.67} <b>恒大于 5</b> —— {@code Math.max} 永远取右边那一支。</p>
     *
     * <p>之所以还留着它：一是作者明确指定了这个数值，二是它是一道**防御性兜底**
     * （万一 {@code MAX_BOLTS} 或 {@code TOTAL_DAMAGE} 以后被调小，
     * 每道伤害也不会再掉到原版忽略的区间里去）。<b>它的存在不改变任何当前行为。</b></p>
     */
    public static final float MIN_PER_BRANCH = 5.0F;

    /**
     * <b>每道闪电的伤害上限（作者 2026-10-14 指定：20）。</b>
     *
     * <p>分摊的分母是「这次放出去的闪电总数」（4–9），正常算下来
     * {@code 60 / 4 = 15} 已经低于它 —— 它是一条<b>上限约束</b>：
     * 万一以后 {@link #MIN_BOLTS} 被调小、或总伤被调大，每道也不会失控。</p>
     */
    public static final float MAX_PER_BRANCH = 20.0F;

    /**
     * <b>对玩家攻击力的折算系数（作者 2026-10-14 指定：减伤 80%）。</b>
     *
     * <p>只有玩家吃这个折扣 —— 怪物与其它生物照原样挨满。</p>
     */
    public static final float PLAYER_DAMAGE_FACTOR = 0.2F;

    /** 从球出发找目标的半径（格） */
    public static final double RADIUS = 16.0;

    // ===== 优先级分值：数字越大越优先被劈 =====

    /** 避雷针 / 【导电】生效中的球（并列最高） */
    private static final int SCORE_CONDUCTOR = 1000;

    /** 身着金属装备的生物：基础 10，每件金属装备 +1 */
    private static final int SCORE_METAL_BASE = 10;

    /** 满热量导致着火的生物：额外 +3（作者指定） */
    private static final int SCORE_ON_FIRE_BONUS = 3;

    /** 铜块与其它铜制方块 */
    private static final int SCORE_COPPER_BLOCK = 5;

    /** 其它金属球 / 非铜金属块（低于铜制方块、高于无装备生物） */
    private static final int SCORE_OTHER_METAL = 3;

    /** 没装备的生物与其它非金属实体 */
    private static final int SCORE_BARE_ENTITY = 1;

    /** 所有普通方块（除金属） */
    private static final int SCORE_PLAIN_BLOCK = 0;

    /** 原版明确的非铜金属制品方块路径（避免子串误判 golden_dandelion 等非金属方块） */
    private static final Set<String> OTHER_METAL_BLOCK_PATHS = Set.of(
            "iron_bars", "iron_door", "iron_trapdoor", "iron_chain",
            "anvil", "chipped_anvil", "damaged_anvil", "hopper",
            "cauldron", "water_cauldron", "lava_cauldron", "powder_snow_cauldron",
            "heavy_weighted_pressure_plate", "light_weighted_pressure_plate"
    );

    /** 单道闪电范围伤害的默认半径（格）—— 与 {@code Config} 的默认值保持一致 */
    public static final double DAMAGE_RADIUS = 1.0D;

    /**
     * 一笔「本刻待结算」的雷击伤害。
     *
     * @param victim       挨打的一方
     * @param dealt        最终伤害值（玩家减伤已经算进去了）
     * @param truePhysical 是否走「真实物理伤害」（源球带【穿甲】时为真）
     * @param owner        伤害归属（球的主人），用于成就判定
     */
    private record PendingStrike(LivingEntity victim, float dealt, boolean truePhysical,
                                 @javax.annotation.Nullable Entity owner) {
    }

    /**
     * 维度级「本 tick 待结算雷击」缓冲。
     *
     * <p>key 用 {@link ResourceKey} 而<b>不是</b> {@code ServerLevel} —— 强引用维度对象
     * 会在维度卸载后留下一个无法回收的世界，而 {@code ResourceKey} 只是个不可变标识。</p>
     *
     * <p>值里的 {@code UUID -> PendingStrike} 用 {@code LinkedHashMap}：
     * 同刻同生物只留一份（取单道最高），且遍历顺序稳定。</p>
     */
    private static final Map<ResourceKey<Level>, Map<UUID, PendingStrike>> PENDING_BY_DIM =
            new HashMap<>();

    private BallThunder() {
    }

    /**
     * 释放一次雷击。
     *
     * @param source 作为闪电起点的空心铜球
     */
    public static void release(ServerLevel level, BallPhysicsCore source, boolean truePhysical) {
        // 【引雷120】触发概率（当前 100% 必触发；以后调这个常量即可）
        RandomSource random = level.getRandom();
        // ⚠️ **范围必须在消费点自己校正**，不能只指望 Config.thunderMaxBolts() 里的 clamp
        //    （外部评审 2026-12-04：min 设得比 max 大时 nextInt 的参数会变 0 或负数，
        //      抛 IllegalArgumentException 直接崩服）。这里显式取 lo/hi 双保险。
        int lo = Config.thunderMinBolts();
        int hi = Config.thunderMaxBolts();
        int boltLow = Math.min(lo, hi);
        int boltHigh = Math.max(lo, hi);
        int boltCount = boltLow + random.nextInt(boltHigh - boltLow + 1);

        List<Candidate> candidates = collect(level, source);
        Vec3 origin = source.position();

        // 同一个实体一次雷击只中一次 —— 粒度是**所有实体**，不只是生物
        // （作者指定：这个「只中一次」要覆盖全部实体，掉落物、箭、船、别的球都算）
        Set<UUID> alreadyHit = new HashSet<>();

        // ===== 单道闪电的基础伤害（公式与原先完全一致，只是提前算出来）=====
        //
        // ⚠️ **分母是「这次放出去的闪电总数」，不是「命中数」。**
        //    放 6 道、中 2 个 ⇒ 每道 10 点。这样「每道不超过 20」也天然成立。
        float per = Math.min(Config.thunderMaxPerBranch(), Config.thunderTotalDamage() / boltCount);
        if (per < Config.thunderMinPerBranch()) {
            per = Config.thunderMinPerBranch();   // 防御性兜底：别掉进原版「小于 1 直接忽略」的区间
        }
        Entity owner = source.getOwner();
        boolean avoidSameSide = owner != null                 && source.traitFired(BallPhysicsCore.TRAIT_KINDNESS)                 && source.profile().kindness();

        // 本批范围伤害半径（作者 2026-12-08）：<= 0 时退化为「只打直接选中的那个」
        double radius = Config.thunderDamageRadius();
        double radiusSqr = radius * radius;

        // ⚠️ 候选按分值**从高到低**排序后依次劈（2026-10-09 修）。
        //
        //    原来每道闪电都调 pickOne（按分值加权随机），有两个毛病：
        //      ① 会**重复**选中同一个目标 —— 4~9 道可能全砸在一处，
        //         而真正该劈的高优先级目标一次都没轮上；
        //      ② 高优先级目标被大量低分候选**淹没**（见 collect 里的权重说明）。
        //
        //    改成「高分优先、逐个往下劈」之后，避雷针 / 导电球 / 金属装备生物
        //    会被优先覆盖，剩下的闪电才轮到更低的档位。
        //    同一个实体只劈一次（选取时就跳过已劈过的，不浪费闪电）。
        List<Candidate> ordered = new ArrayList<>(candidates);
        ordered.sort((a, b) -> Integer.compare(b.score(), a.score()));
        int cursor = 0;

        for (int i = 0; i < boltCount; i++) {
            // 取「还没劈过」的下一个候选
            Candidate target = null;
            while (cursor < ordered.size()) {
                Candidate c = ordered.get(cursor++);
                Entity e = c.entity();
                if (e != null && alreadyHit.contains(e.getUUID())) {
                    continue;   // 这个实体已经中过了，换下一个
                }
                target = c;
                break;
            }

            LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
            if (bolt == null) {
                continue;
            }

            // 候选用完了（或都已劈过）→ 退回纯特效落点
            Vec3 at = target == null ? randomAround(origin, random) : target.position();
            bolt.setPos(at.x, at.y, at.z);
            // 原版的伤害我们自己接管，避免 9 道各自结算把总伤顶到几十上百
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);

            // ===== 落点必须在 addFreshEntity 之后取（作者 2026-12-08）=====
            //
            // 【导电】的 onEntityJoin 可能把这道闪电**挪到**生效中的铜球上，
            // 所以在 addFreshEntity 之后读 position()，伤害中心才和玩家看到的落点完全一致。
            Vec3 strikePos = bolt.position();

            if (target != null && target.entity() != null) {
                alreadyHit.add(target.entity().getUUID());
            }

            // ===== 范围伤害登记 =====
            if (radius > 0.0D) {
                AABB area = new AABB(strikePos, strikePos).inflate(radius);
                for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area)) {
                    if (avoidSameSide && com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isSameSide(owner, living)) {
                        continue;
                    }
                    if (!living.isAlive() || living.isRemoved() || living.isSpectator()) {
                        continue;
                    }
                    // 精确球面距离：用**碰撞箱最短距离**，兼容大体型生物与「闪电落在方块中心」的情况
                    if (living.getBoundingBox().distanceToSqr(strikePos) > radiusSqr) {
                        continue;
                    }
                    recordPending(level, living, per, truePhysical, owner);
                }
            } else if (target != null && target.entity() instanceof LivingEntity living) {
                // 半径为 0：退化回「只有被直接选中的那个吃伤害」
                if (living.isAlive() && !living.isRemoved() && !living.isSpectator()
                        && !(avoidSameSide && com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isSameSide(owner, living))) {
                    recordPending(level, living, per, truePhysical, owner);
                }
            }
        }
    }

    /**
     * 把一个「本刻待结算」的雷击伤害登记进维度缓冲。
     *
     * <p><b>合并规则：同一个生物在同一刻被多道闪电同时波及，只保留单道最高值，绝不叠加</b>
     * （作者 2026-12-08 指定）。所以 9 道闪电全砸在一处也不会变成 9 倍伤害。</p>
     *
     * <p>同值时优先保留「真实物理伤害」的那一份 —— 那是带【穿甲】的更强版本。</p>
     */
    private static void recordPending(ServerLevel level, LivingEntity victim, float per,
                                      boolean truePhysical, Entity owner) {
        // 玩家减伤 80%（作者 2026-10-14 指定）；怪物照常挨满
        float dealt = victim instanceof Player ? per * Config.thunderPlayerDamageFactor() : per;
        Map<UUID, PendingStrike> bucket =
                PENDING_BY_DIM.computeIfAbsent(level.dimension(), k -> new LinkedHashMap<>());
        PendingStrike existing = bucket.get(victim.getUUID());
        if (existing == null
                || dealt > existing.dealt()
                || (dealt == existing.dealt() && truePhysical && !existing.truePhysical())) {
            bucket.put(victim.getUUID(), new PendingStrike(victim, dealt, truePhysical, owner));
        }
    }

    /**
     * 本刻所有雷击的统一结算点。
     *
     * <p>放在 {@code LevelTickEvent.Post} 而不是在 {@code release} 里直接打，是为了能
     * <b>把同一刻内的多道闪电合并成一次伤害</b> —— 见 {@link #recordPending} 的合并规则。</p>
     */
    @SubscribeEvent
    public static void onLevelTickPost(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Map<UUID, PendingStrike> bucket = PENDING_BY_DIM.remove(level.dimension());
        if (bucket == null || bucket.isEmpty()) {
            return;
        }
        for (PendingStrike strike : bucket.values()) {
            LivingEntity victim = strike.victim();
            if (!victim.isAlive() || victim.isRemoved() || victim.level() != level) {
                continue;
            }
            Entity owner = strike.owner();
            com.mcmodworkspace.rotationcraft.PhantomIFrameTracker.hurtWithContext(
                    level, victim, "thunder",
                    strike.truePhysical()
                            ? BallDamageTypes.truePhysical(level, null, owner)
                            : level.damageSources().source(
                                    net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT, owner),
                    strike.dealt());
            // 「天雷滚滚」：用【引雷】的闪电劈死生物（作者 2026-12-05 指定）。
            // LightningBolt 是 setVisualOnly(true)，真正的结算就在上一行 hurtServer，
            // 所以「劈死」只能在这里认。掷球者自己被劈死也算。
            if (victim.isDeadOrDying() && owner instanceof net.minecraft.server.level.ServerPlayer striker) {
                ModAdvancements.award(striker, ModAdvancements.THUNDER_KILL);
            }
        }
    }

    /** 数据包重载 / 服务器停止时清运行时缓存 */
    public static void clearRuntimeCaches() {
        PENDING_BY_DIM.clear();
    }

    // ===== 目标收集与评分 =====

    /**
     * 一个候选目标。
     *
     * @param entity 被劈的实体；为 {@code null} 表示这是个「方块」候选（闪电砸在方块上）
     * @param pos    落点
     * @param score  优先级分值
     */
    private record Candidate(Entity entity, Vec3 pos, int score) {
        Vec3 position() {
            return pos;
        }
    }

    /** 扫一遍周围，把所有候选连同分值收好 */
    private static List<Candidate> collect(ServerLevel level, BallPhysicsCore source) {
        List<Candidate> out = new ArrayList<>();
        AABB box = source.getBoundingBox().inflate(Config.thunderRadius());
        Entity owner = source.getOwner();
        boolean avoidSameSide = owner != null                 && source.traitFired(BallPhysicsCore.TRAIT_KINDNESS)                 && source.profile().kindness();

        // ① 所有实体 —— 作者指定「只中一次」的粒度是**所有实体**，
        //    所以候选池也得涵盖非生物实体（箭 / 船 / 矿车 / 别的投射物……），
        //    它们得分和「无装备生物」同级，只参与去重与落点、不参与伤害分摊。
        //
        //    ⚠️ **掉落物除外**（作者指定）：闪电不去追地上的物品，
        //    否则一场雷会把周围的掉落物全当靶子。
                for (Entity entity : level.getEntitiesOfClass(Entity.class, box)) {
                    if (avoidSameSide && entity instanceof LivingEntity living
                            && com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isSameSide(owner, living)) {
                        continue;
                    }
            if (!level.isLoaded(entity.blockPosition())) {
                continue;
            }
            if (entity == source || entity == owner || entity.isRemoved()) {
                continue;
            }
            if (entity instanceof net.minecraft.world.entity.item.ItemEntity) {
                continue;
            }
            if (entity instanceof LivingEntity living && (!living.isAlive() || living.isSpectator())) {
                continue;
            }
            // 闪电本体不进候选，不然会自己劈自己
            if (entity instanceof LightningBolt) {
                continue;
            }
            out.add(new Candidate(entity, entity.position(), scoreEntity(entity, source)));
        }

        // ③ 方块：避雷针、铜制方块及其它金属块。扫一个立方体范围。
        //
        // ⚠️ **普通方块（0 分）不进候选池**（2026-10-09 修）。
        //
        //    这个范围是 13³ = 2197 格，其中绝大多数是普通方块，而它们的分值是 0。
        //    旧代码把它们全部 add 进候选池，于是「按分值加权随机」里它们各占
        //    最低权重 1 票 —— 数量一大就把真正该劈的目标稀释到几乎选不中：
        //        1 个金属装备生物（10 分）+ 1000 个普通方块 → 命中率 ≈ 1%
        //    表现就是「9 道闪电基本全空劈，几乎没有伤害」。
        //
        //    现在只有**有分值的方块**（避雷针 / 铜块 / 其它金属块）直接进池；
        //    普通方块收进 fallback，只在「一个有意义的目标都没有」时拿来当落点。
        List<Candidate> blockFallback = new ArrayList<>();
        BlockPos center = source.blockPosition();
        int r = 6;
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            int score = scoreBlock(level, state);
            if (score < 0) {
                continue;   // 空气
            }
            Candidate candidate = new Candidate(null, Vec3.atCenterOf(pos), score);
            if (score > SCORE_PLAIN_BLOCK) {
                out.add(candidate);
            } else {
                blockFallback.add(candidate);
            }
        }
        // 一个有意义的目标都没有 → 退回方块当落点，免得闪电凭空打在天上
        if (out.isEmpty()) {
            out.addAll(blockFallback);
        }

        return out;
    }

    /**
     * 实体的分值。
     *
     * <p>有【导电】词条生效中的球与避雷针并列最高（1000）；其它金属球及带
     * {@code #rotation_craft:metal_entities} 标签的金属实体低于铜制方块、高于无装备生物（3）；
     * 身着金属装备的生物为 {@code 10 + 件数}（满热着火再 +3）；其余实体为无装备同级（1）。</p>
     */
    @SuppressWarnings("deprecation")
    private static int scoreEntity(Entity entity, BallPhysicsCore source) {
        if (entity instanceof BallPhysicsCore ball) {
            if (ball.traitFired(BallPhysicsCore.TRAIT_CONDUCTION)) {
                return SCORE_CONDUCTOR;
            }
            if (BallProspecting.isMetalBall(ball.getItem())) {
                return SCORE_OTHER_METAL;
            }
            return SCORE_BARE_ENTITY;
        }
        if (entity instanceof LivingEntity living) {
            int metal = BallProspecting.countMetalEquipment(living);
            if (metal > 0) {
                int score = SCORE_METAL_BASE + metal;
                // 作者指定：处于「满热量导致的着火」再加 3。
                // 判定用本模组的热量 attachment —— 被感应球烤着火的才算，
                // 普通火把点着的不算加成分。
                Float heat = living.getData(ModAttachments.PROSPECTING_HEAT.get());
                if (living.isOnFire() && heat != null && heat > Config.heatPlayerIgnite()) {
                    score += SCORE_ON_FIRE_BONUS;
                }
                return score;
            }
            return SCORE_BARE_ENTITY;
        }
        if (entity.getType().builtInRegistryHolder().is(ModTags.EntityTypes.METAL_ENTITIES)) {
            return SCORE_OTHER_METAL;
        }
        return SCORE_BARE_ENTITY;
    }

    /** 方块的分值；返回负数表示这个方块不是候选 */
    private static int scoreBlock(ServerLevel level, BlockState state) {
        if (state.isAir()) {
            return -1;
        }
        String path = blockPath(state);
        // 避雷针（含 26.2 全系氧化/打蜡变体及子类）：最高优先级
        if (state.getBlock() instanceof LightningRodBlock
                || "lightning_rod".equals(path)
                || path.endsWith("_lightning_rod")) {
            return SCORE_CONDUCTOR;
        }
        if (isCopperBlock(state)) {
            return SCORE_COPPER_BLOCK;
        }
        if (isOtherMetalBlock(level, state, path)) {
            return SCORE_OTHER_METAL;
        }
        // 其它方块也在候选里，但分值最低
        return SCORE_PLAIN_BLOCK;
    }

    /** 是否为非铜金属方块（金属储存块 / 金属矿 / 粗矿块 / 常见铁金金属制品方块及标签扩展） */
    private static boolean isOtherMetalBlock(ServerLevel level, BlockState state, String path) {
        return BallProspecting.isHeatAbsorbing(level, state) || OTHER_METAL_BLOCK_PATHS.contains(path);
    }

    /**
     * 是不是铜制方块（数据包标签优先，名称含 copper 兜底）。
     */
    private static boolean isCopperBlock(BlockState state) {
        return state.is(ModTags.Blocks.COPPER_CONDUCTORS) || blockPath(state).contains("copper");
    }

    /** 方块 id 的路径部分（如 minecraft:copper_block → copper_block） */
    private static String blockPath(BlockState state) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getKey(state.getBlock()).getPath();
    }

    /** 没有任何候选时，让闪电落在起点附近，纯观赏 */
    private static Vec3 randomAround(Vec3 origin, RandomSource random) {
        return new Vec3(
                origin.x + (random.nextDouble() - 0.5) * 6.0,
                origin.y + random.nextDouble() * 2.0,
                origin.z + (random.nextDouble() - 0.5) * 6.0);
    }
}
