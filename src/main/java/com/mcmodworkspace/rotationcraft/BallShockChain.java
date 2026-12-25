package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper;
import com.mcmodworkspace.rotationcraft.entity.ShockArcEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * <b>【电击x】的弹射闪电链</b>（作者 2026-12-20）。
 *
 * <h2>规则</h2>
 * <ul>
 *   <li>【电击2】= <b>直接命中 1 下 + 最多再弹射 2 次</b> —— 首跳<b>不</b>消耗次数；</li>
 *   <li>每跳伤害 = <b>对上一目标造成的伤害</b> × {@code traits.shock.damageDecay}（默认 0.5）——
 *       用「造成伤害」而不是「目标掉了多少血」，这样打在抗性/护甲不同的目标上也不会失真；</li>
 *   <li>索敌半径 {@code traits.shock.chainRadius}（默认 10 格），按<b>碰撞箱到球心的真实距离</b>判球体；</li>
 *   <li><b>绝不</b>击中掷出者；带【善良】时还避开同阵营；</li>
 *   <li>同一道链里已经打过的目标会被记下来 —— <b>只有在没有新目标时才回头打旧的</b>，
 *       避免在两个目标之间来回弹（那会看起来像bug）。</li>
 * </ul>
 *
 * <h2>为什么单独成类</h2>
 * <p>弹射逻辑有 60+ 行、还带两个可单测的纯函数。塞进 `BallPhysicsCore` 只会让它重新变胖 ——
 * 那和 1.2.3.20 的瘦身方向正好相反。</p>
 *
 * <h2>两个纯函数（`gradle test` 直接可测）</h2>
 * <ul>
 *   <li>{@link #decaySeries} —— 衰减序列；</li>
 *   <li>{@link #pickIndex} —— 两档优先级选目标。</li>
 * </ul>
 */
public final class BallShockChain {

    /** 低于这个伤害就不再继续弹 —— 再弹也是 0 伤害，纯浪费实体 */
    private static final float MIN_DAMAGE = 1.0E-4F;

    private BallShockChain() {
    }

    /**
     * <b>触发一道闪电链</b>。
     *
     * @param level         服务端世界
     * @param ball          掷出的球（提供 owner / 穿甲 / 【善良】判据）
     * @param primaryTarget 刚被直接命中的目标（首跳从这里出发，<b>不</b>计入弹射次数）
     * @param initialDealt  对 {@code primaryTarget} <b>造成的伤害</b>（不是它掉了多少血）
     * @param chainCount    【电击N】的 N（最多再弹射几次）
     */
    public static void trigger(ServerLevel level, BallPhysicsCore ball, LivingEntity primaryTarget,
                               float initialDealt, int chainCount) {
        if (ball == null || chainCount <= 0 || initialDealt <= MIN_DAMAGE || primaryTarget == null) {
            return;
        }
        Entity owner = ball.getOwner();
        // 【善良】避友：只对「掷出者存在 + 本趟善良生效 + profile 带善良」三条同时成立时启用
        boolean avoidSameSide = owner != null
                && ball.traitFired(BallPhysicsCore.TRAIT_KINDNESS)
                && ball.profile().kindness();
        boolean pierce = ball.piercesArmor();
        triggerCore(level, ball, owner, primaryTarget, initialDealt, chainCount, pierce, avoidSameSide);
    }

    /**
     * <b>供生物近战 / 无球实体调用的重载</b>（作者 2026-12-17）：
     * 以 {@code attacker} 作为 owner 与伤害来源的 directEntity / causingEntity，绝不传 null。
     *
     * @param avoidSameSide true 时按「 attacker instanceof Enemy vs candidate instanceof Enemy」避同阵营
     */
    public static void triggerFromLiving(ServerLevel level, LivingEntity attacker, LivingEntity primaryTarget,
                                         float initialDealt, int chainCount,
                                         boolean pierce, boolean avoidSameSide) {
        if (attacker == null || primaryTarget == null) {
            return;
        }
        triggerCore(level, attacker, attacker, primaryTarget, initialDealt, chainCount, pierce, avoidSameSide);
    }

    /** 公共核心：电击链的逐跳弹射（球路径与生物近战路径共用） */
    private static void triggerCore(ServerLevel level, @Nullable Entity directSource, @Nullable Entity owner,
                                    LivingEntity primaryTarget, float initialDealt, int chainCount,
                                    boolean pierce, boolean avoidSameSide) {
        if (chainCount <= 0 || initialDealt <= MIN_DAMAGE || primaryTarget == null) {
            return;
        }

        Set<UUID> hitIds = new HashSet<>();
        hitIds.add(primaryTarget.getUUID());   // 首跳目标已算「打过」

        Entity current = primaryTarget;
        float prevDealt = initialDealt;
        int remaining = chainCount;

        while (remaining > 0) {
            Vec3 origin = current.getBoundingBox().getCenter();
            LivingEntity next = findNext(level, owner, origin, current, hitIds, avoidSameSide);
            if (next == null) {
                return;   // 半径内没有合法候选 —— 收手
            }
            Vec3 dest = next.getBoundingBox().getCenter();
            spawnArc(level, origin, dest);
            // 轻量电弧音：音量小、音调高，好几跳连着响也不会吵
            level.playSound(null, dest.x, dest.y, dest.z,
                    SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.NEUTRAL,
                    0.35F, 1.6F + level.getRandom().nextFloat() * 0.3F);

            float nextDamage = prevDealt * Config.shockChainDamageDecay();
            if (nextDamage <= MIN_DAMAGE) {
                return;
            }
            DamageSource src = pierce
                    ? BallDamageTypes.truePhysical(level, directSource, owner)
                    : level.damageSources().source(DamageTypes.LIGHTNING_BOLT, directSource, owner);

            // ⚠️ 绕过原版无敌帧防吞伤（作者 2026-12-20 指定）：
            //    伤害每跳减半，所以「弹回刚被打过的目标」时必然低于上一次 ——
            //    原版 hurtServer 会因为 invulnerableTime 还在而直接返回 false，
            //    表现出来就是「A→B→A 的第二次完全没伤害」。
            //    这里临时清零、失败时还原（与 DripstoneShard 同一套写法）。
            boolean didHurt;
            if (com.mcmodworkspace.rotationcraft.PhantomIFrameTracker.hasActiveChannel()) {
                didHurt = com.mcmodworkspace.rotationcraft.PhantomIFrameTracker
                        .hurtWithContext(level, next, "shock", src, nextDamage);
            } else {
                int savedCooldown = next.damageCooldownTime;
int savedInvul = next.getInvulnerableTime();
next.damageCooldownTime = 0;
next.setInvulnerableTime(0);
didHurt = next.hurtServer(level, src, nextDamage);
if (!didHurt) {
next.damageCooldownTime = savedCooldown;
next.setInvulnerableTime(savedInvul);
}
            }

            hitIds.add(next.getUUID());
            prevDealt = nextDamage;
            current = next;
            remaining--;
        }
    }

    // ============================================================
    //  索敌
    // ============================================================

    /** 在 {@code origin} 周围按两档优先级挑下一个目标；没有合法候选时返回 {@code null} */
    @Nullable
    private static LivingEntity findNext(ServerLevel level, Entity owner,
                                         Vec3 origin, Entity current, Set<UUID> hitIds,
                                         boolean avoidSameSide) {
        double radius = Config.shockChainRadius();
        double radiusSqr = radius * radius;
        List<LivingEntity> candidates = new ArrayList<>();
        List<Boolean> alreadyHit = new ArrayList<>();
        List<Double> distances = new ArrayList<>();

        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(origin, origin).inflate(radius))) {
            if (candidate == current) {
                continue;                                   // 不弹自己
            }
            if (!candidate.isAlive() || candidate.isSpectator()) {
                continue;
            }
            if (candidate instanceof Player p && p.isCreative()) {
                continue;                                   // 创造模式玩家不挨打
            }
            if (owner != null && candidate == owner) {
                continue;                                   // 闪电链绝不击中掷出者
            }
            if (avoidSameSide && owner != null
                    && BallWisdomHelper.isSameSide(owner, candidate)) {
                continue;                                   // 【善良】：避开同阵营
            }
            // 精确判球体 —— AABB 只是立方体粗筛，角落会远到 √3 × radius
            double distSqr = candidate.getBoundingBox().distanceToSqr(origin);
            if (distSqr > radiusSqr) {
                continue;
            }
            candidates.add(candidate);
            alreadyHit.add(hitIds.contains(candidate.getUUID()));
            distances.add(Math.sqrt(distSqr));
        }
        if (candidates.isEmpty()) {
            return null;
        }
        boolean[] hitArr = new boolean[alreadyHit.size()];
        for (int i = 0; i < hitArr.length; i++) {
            hitArr[i] = alreadyHit.get(i);
        }
        double[] distArr = new double[distances.size()];
        for (int i = 0; i < distArr.length; i++) {
            distArr[i] = distances.get(i);
        }
        int picked = pickIndex(hitArr, distArr);
        return picked < 0 ? null : candidates.get(picked);
    }

    // ============================================================
    //  纯函数（JUnit 直接可测，不需要 MC 上下文）
    // ============================================================

    /**
     * <b>两档优先级选目标</b>（作者 2026-12-20 指定）。
     *
     * <ol>
     *   <li><b>第一档</b>：本链<b>还没打过</b>的目标里，取距离最近的；</li>
     *   <li><b>第二档</b>：只有当第一档一个都没有时，才从<b>已经打过</b>的目标里取最近的
     *       （这就是 A→B→A 那种回弹，允许但降级）；</li>
     *   <li>两档都空 → {@code -1}。</li>
     * </ol>
     *
     * <p>档位<b>严格优先</b>于距离 —— 极近的「旧目标」绝不会压过稍远的「新目标」。</p>
     *
     * @param alreadyHit 每个候选是否已被本链击中过
     * @param distance   每个候选到链起点的距离（与 {@code alreadyHit} 等长）
     * @return 选中的下标；没有候选时 {@code -1}
     */
    public static int pickIndex(boolean[] alreadyHit, double[] distance) {
        if (alreadyHit == null || distance == null
                || alreadyHit.length == 0 || alreadyHit.length != distance.length) {
            return -1;
        }
        int bestNew = -1;
        double bestNewDist = Double.MAX_VALUE;
        for (int i = 0; i < alreadyHit.length; i++) {
            if (!alreadyHit[i] && distance[i] < bestNewDist) {
                bestNew = i;
                bestNewDist = distance[i];
            }
        }
        if (bestNew >= 0) {
            return bestNew;
        }
        int bestOld = -1;
        double bestOldDist = Double.MAX_VALUE;
        for (int i = 0; i < alreadyHit.length; i++) {
            if (alreadyHit[i] && distance[i] < bestOldDist) {
                bestOld = i;
                bestOldDist = distance[i];
            }
        }
        return bestOld;
    }

    /**
     * <b>伤害衰减序列</b>。
     *
     * <p>第 {@code k} 跳的伤害 = {@code initial × decay^k}（k 从 1 开始），
     * 一旦某跳 {@code <= 1e-4} 就<b>立即截断</b>（后面的都不会更大，没有意义）。</p>
     *
     * @param initial 首次「造成伤害」（对目标 1 的）
     * @param decay   每跳衰减倍率（{@code traits.shock.damageDecay}）
     * @param count   最多几跳（【电击N】的 N）
     * @return 实际会发生的每一跳伤害；长度可能小于 {@code count}
     */
    public static float[] decaySeries(float initial, float decay, int count) {
        if (count <= 0 || initial <= MIN_DAMAGE) {
            return new float[0];
        }
        List<Float> out = new ArrayList<>();
        float prev = initial;
        int remaining = count;
        while (remaining > 0) {
            float next = prev * decay;
            if (next <= MIN_DAMAGE) {
                break;
            }
            out.add(next);
            prev = next;
            remaining--;
        }
        float[] arr = new float[out.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = out.get(i);
        }
        return arr;
    }

    // ============================================================
    //  视觉
    // ============================================================

    /** 在两个碰撞箱中心之间生成一条 6 刻的纯视觉电弧 */
    private static void spawnArc(ServerLevel level, Vec3 from, Vec3 to) {
        if (level.getEntitiesOfClass(ShockArcEntity.class,
                new net.minecraft.world.phys.AABB(from.x - 16.0D, from.y - 16.0D, from.z - 16.0D,
                        from.x + 16.0D, from.y + 16.0D, from.z + 16.0D)).size() >= 32) {
            return;
        }
        ShockArcEntity arc = ModEntities.SHOCK_ARC.get().create(level,
                net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (arc == null) {
            return;
        }
        arc.setArc(from, to);
        level.addFreshEntity(arc);
    }
}
