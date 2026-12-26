package com.mcmodworkspace.rotationcraft.mixin;

import com.mcmodworkspace.rotationcraft.BallMobAI;
import com.mcmodworkspace.rotationcraft.BlazeAccess;
import com.mcmodworkspace.rotationcraft.Config;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * <b>烈焰人持球攻击 —— 接进原版 {@code BlazeAttackGoal}</b>（作者 2026-12-16）。
 *
 * <h2>为什么保留原版 Goal</h2>
 * <p>不删除、不替换原版 {@code Blaze$BlazeAttackGoal} —— 铁魔法等对
 * {@code BlazeAttackGoal} 或原版烈焰弹（{@code SmallFireball}）做改动的模组完全生效。
 * 这里只在 {@code tick()} 的 HEAD 做两件事：</p>
 * <ul>
 *   <li><b>满 12 球过载瞬发</b>：无视剩余 CD / 60 刻蓄力，立刻亮火进入攻击态；</li>
 *   <li><b>四档攻击分流</b>：仅当「射程内 && 到出手刻」时介入 ——
 *       球袋空或 {@code attackStep == 0} 放行原版；{@code attackStep >= 1} 时本发改由
 *       我们发射球袋最前面的一颗球（不触发原版 {@code SmallFireball} 与 1018 空喷火音效），
 *       球袋发空但不足 {@code blazeBurstMin} 发时保持「放行原版」由原版/铁魔法补足烈焰弹，
 *       发完且达到最少发数时重置 {@code attackStep = 0}、{@code attackTime = 冷却}、熄火。</li>
 * </ul>
 */
@Mixin(targets = "net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal")
public abstract class BlazeAttackGoalMixin {

    @Shadow
    @Final
    private Blaze blaze;

    @Shadow
    private int attackStep;

    @Shadow
    private int attackTime;

    @Shadow
    private int lastSeen;

    /** 配置的 blazeBurstMin > 3 时，用于把一轮补足到配置发数的独立计数（作者 2026-12-16） */
    @Unique
    private int rotationcraft$burstShots;

    @Shadow
    private double getFollowDistance() {
        throw new AssertionError();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void rotationcraft$blazeBallAttack(CallbackInfo ci) {
        if (com.mcmodworkspace.rotationcraft.BallExtraTraits.isSealed(this.blaze)) {
            this.attackStep = 0;
            this.attackTime = Math.max(this.attackTime, 10);
            ((BlazeAccess) this.blaze).rotationcraft$setCharged(false);
            ci.cancel();
            return;
        }
        LivingEntity target = this.blaze.getTarget();
        boolean hasLos = target != null && target.isAlive()
                && this.blaze.getSensing().hasLineOfSight(target);
        double distSqr = target == null ? Double.MAX_VALUE : this.blaze.distanceToSqr(target);
        double follow = this.getFollowDistance();
        boolean inRange = hasLos && distSqr >= 4.0D && distSqr < follow * follow;

        // ===== 满 12 球过载瞬发（无视 CD 与蓄力前摇）=====
        if (BallMobAI.hasBlazeOverload(this.blaze)) {
            if (BallMobAI.blazeBagSize(this.blaze) < Config.blazeMaxBalls()) {
                BallMobAI.clearBlazeOverload(this.blaze);
            } else if (inRange) {
                BallMobAI.consumeBlazeOverload(this.blaze);
                ((BlazeAccess) this.blaze).rotationcraft$setCharged(true);
                if (this.attackStep < 1) {
                    this.attackStep = 1;
                }
                this.attackTime = 1;
            }
        }

        // 仅「射程内 && 到出手刻（attackTime <= 1）」才介入；其余刻全部放行原版 tick()
        if (!inRange || this.attackTime > 1) {
            return;
        }
        if (BallMobAI.blazeBagSize(this.blaze) <= 0) {
            // 作者 2026-12-16：burstMin > 3 时，别让原版在 attackStep 4→5 提前熄火 ——
            // 把 attackStep 压回 2，让原版继续补烈焰弹，直到本轮独立计数达到 burstMin。
            // 默认 burstMin = 3 时这一步完全不做，行为与原版 100% 相同。
            int burstMin = Config.blazeBurstMin();
            if (burstMin > 3) {
                if (this.attackStep >= 4) {
                    if (this.rotationcraft$burstShots < burstMin) {
                        this.attackStep = 2;
                    } else {
                        this.rotationcraft$burstShots = 0;
                    }
                } else if (this.attackStep >= 1) {
                    this.rotationcraft$burstShots++;
                }
            }
            return;   // 0 球：原版 / 铁魔法烈焰弹 100% 原样执行
        }
        if (this.attackStep == 0) {
            return;   // 让原版进入蓄力（attackStep = 1 / attackTime = 60 / setCharged(true)）
        }

        // ===== 真正发射一发：改由我们打出一颗球 =====
        this.lastSeen = 0;
        BallMobAI.fireOneBlazeBall(this.blaze, target);
        this.attackStep++;
        int remaining = BallMobAI.blazeBagSize(this.blaze);
        int firedCount = this.attackStep - 1;
        if (BallMobAI.blazeBurstContinues(remaining, firedCount, Config.blazeBurstMin())) {
            // 还有球，或球袋已空但不足最少发数 → 保持亮火，交给后续发次（必要时放行原版补烈焰弹）
            ((BlazeAccess) this.blaze).rotationcraft$setCharged(true);
            this.attackTime = Config.blazeShotInterval();
        } else {
            // 球袋发空且达到最少发数 → 本轮结束，重置状态进冷却并熄火
            this.attackStep = 0;
            this.attackTime = Config.blazeCooldownTicks();
            ((BlazeAccess) this.blaze).rotationcraft$setCharged(false);
        }
        this.blaze.getLookControl().setLookAt(target, 10.0F, 10.0F);
        ci.cancel();
    }

    /** 尊重 {@code Config.blazeChargeTicks()}：仅当配置值不是原版 60 时，在 TAIL 调整刚被原版设为 60 的 attackTime */
    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void rotationcraft$tuneChargeTicks(CallbackInfo ci) {
        int configured = Config.blazeChargeTicks();
        if (configured != 60 && this.attackStep == 1 && this.attackTime == 60) {
            this.attackTime = configured;
        }
    }
}