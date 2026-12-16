package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.level.pathfinder.Path;

import java.util.EnumSet;

/**
 * <b>主动去捡球</b>（作者 2026-12-16）—— 给具备寻路能力的普通可持球敌对怪用。
 *
 * <p>优先级 2、带 {@link Goal.Flag#MOVE}：追球期间干净暂停原版近战寻路
 * （{@code MeleeAttackGoal}），彻底消除追球与打人之间的来回抽搐。</p>
 *
 * <p>防白跑：球必须比战斗目标近一半以上才启动；带路径可达校验、单次 60 刻超时、
 * 40 刻失败冷却与滞后退出阈值（0.65）。</p>
 */
public class MobSeekBallGoal extends Goal {

    /** 单次追球的最长时长（刻 = 3 秒） */
    private static final int MAX_SEEK_TICKS = 60;

    /** 追球失败后的冷却（刻 = 2 秒） */
    private static final int FAIL_COOLDOWN_TICKS = 40;

    /** 启动阈值：球必须比目标近一半以上 */
    private static final double START_RATIO = 0.5D;

    /** 继续阈值（滞后防抖） */
    private static final double KEEP_RATIO = 0.65D;

    private final Mob mob;
    private Entity pendingBall;
    private Entity targetBall;
    private LivingEntity combatTarget;
    private int seekTicks;
    private int cooldownUntil;

    public MobSeekBallGoal(Mob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (BallExtraTraits.isSealed(this.mob)) {
            return false;   // 被封印期间不主动跑去追球（作者 2026-12-16）
        }
        if (!needsBall(this.mob) || this.mob.tickCount < this.cooldownUntil) {
            return false;
        }
        if (this.mob.tickCount % Math.max(1, Config.mobSeekScanInterval()) != 0) {
            return false;
        }
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        if (this.mob.distanceTo(target) < 3.5D) {
            return false;
        }
        Entity best = BallMobAI.findSeekableBall(this.mob, Config.mobSeekRadius());
        if (best == null) {
            return false;
        }
        if (!(this.mob.distanceTo(best) < this.mob.distanceTo(target) * START_RATIO)) {
            return false;
        }
        Path path = this.mob.getNavigation().createPath(best, 0);
        if (path == null) {
            return false;
        }
        // 路径可达校验：防止隔墙死撞
        // 作者 2026-12-16：空节点判空放进纯函数，防 NPE 崩服
        if (!isPathUsable(path.canReach(), path.getEndNode(), best.blockPosition())) {
            return false;
        }
        this.pendingBall = best;   // 暂存给 start() 复用（不重新搜索）
        return true;
    }

    @Override
    public void start() {
        this.combatTarget = this.mob.getTarget();
        // 作者 2026-12-16：复用 canUse() 校验过的那颗球（避免重新搜索选中另一颗隔墙不可达的球）
        Entity pending = this.pendingBall;
        if (pending != null && pending.isAlive() && BallMobAI.isBallStillSeekable(this.mob, pending)) {
            this.targetBall = pending;
        } else {
            this.targetBall = BallMobAI.findSeekableBall(this.mob, Config.mobSeekRadius());
        }
        this.pendingBall = null;
        this.seekTicks = 0;
        if (this.targetBall != null) {
            this.mob.getNavigation().moveTo(this.targetBall, Config.mobSeekSpeed());
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (!needsBall(this.mob)) {
            return false;
        }
        LivingEntity target = this.combatTarget;
        if (target == null || !target.isAlive() || this.mob.distanceTo(target) < 3.0D) {
            return false;
        }
        if (this.seekTicks > MAX_SEEK_TICKS) {
            return false;
        }
        Entity ball = this.targetBall;
        if (ball == null || !ball.isAlive() || !BallMobAI.isBallStillSeekable(this.mob, ball)) {
            return false;
        }
        if (!(this.mob.distanceTo(ball) < this.mob.distanceTo(target) * KEEP_RATIO)) {
            return false;
        }
        return this.mob.distanceTo(ball) <= Config.mobSeekRadius() + 2.0D;
    }

    @Override
    public void stop() {
        this.mob.getNavigation().stop();
        if (this.targetBall != null && needsBall(this.mob)) {
            // 超时 / 被挡 / 玩家贴脸被迫放弃 → 短暂失败冷却，防止临界距离反复抽搐
            this.cooldownUntil = this.mob.tickCount + FAIL_COOLDOWN_TICKS;
        }
        this.targetBall = null;
        this.combatTarget = null;
        this.seekTicks = 0;
    }

    @Override
    public void tick() {
        Entity ball = this.targetBall;
        if (ball == null) {
            return;
        }
        this.seekTicks++;
        if (this.seekTicks % 5 == 0 || this.mob.getNavigation().isDone()) {
            this.mob.getNavigation().moveTo(ball, Config.mobSeekSpeed());
        }
        this.mob.getLookControl().setLookAt(ball.getX(), ball.getY(), ball.getZ());
    }

    /** 怪物当前是否处于「需要捡球」状态（普通怪主手无球；掠夺者非球弹药且口袋为空） */
    /** 纯逻辑：路径是否可用（作者 2026-12-16：空节点不抛 NPE，直接判不可达） */
    public static boolean isPathUsable(boolean canReach, net.minecraft.world.level.pathfinder.Node end,
                                       net.minecraft.core.BlockPos ballPos) {
        if (end == null) {
            return false;
        }
        return canReach || end.asBlockPos().distSqr(ballPos) <= 4.0D;
    }

    static boolean needsBall(Mob mob) {
        if (mob instanceof Pillager pillager) {
            if (Boolean.TRUE.equals(pillager.getExistingDataOrNull(ModAttachments.BALL_AMMO_MOB.get()))) {
                return false;
            }
            return pillager.getData(ModAttachments.PILLAGER_POCKET_BALL.get()).isEmpty();
        }
        return !BallAmmo.isBall(mob.getMainHandItem());
    }
}
