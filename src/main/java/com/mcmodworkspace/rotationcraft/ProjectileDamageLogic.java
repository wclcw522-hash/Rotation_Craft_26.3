package com.mcmodworkspace.rotationcraft;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 投射物伤害 / 命中判定的纯逻辑（作者 2026-12-16）——
 * 无 MC 类静态依赖，供 {@code BallPhysicsCore} 与纯单测共用。
 */
public final class ProjectileDamageLogic {

    /** 出手宽限刻数（与 BallPhysicsCore.SPAWN_GRACE_TICKS 同值） */
    public static final int SPAWN_GRACE_TICKS = 2;

    /** 同射手刚出膛的齐射球（如多重射击 3 球同坐标出生）互免碰撞/粘附刻数 */
    public static final int SAME_VOLLEY_GRACE_TICKS = 5;

    /** 同射手刚出膛的齐射球前几刻互相免撞/免粘 */
    public static boolean sameVolleyGraceBlocksHit(int selfTickCount, int otherTickCount, boolean sameOwner) {
        return sameOwner && selfTickCount < SAME_VOLLEY_GRACE_TICKS && otherTickCount < SAME_VOLLEY_GRACE_TICKS;
    }

    private ProjectileDamageLogic() {
    }

    /** 出手宽限期是否挡住这次命中 —— 只豁免与发射者自己的碰撞 */
    public static boolean spawnGraceBlocksHit(int tickCount, boolean targetIsOwner) {
        return tickCount < SPAWN_GRACE_TICKS && targetIsOwner;
    }

    /** 粘附期间 effectiveSpeed 的取值（速度被清零后不能归零，否则直接伤害恒 0） */
    public static double stickSpeedFor(double stickImpactSpeed, double physicalVelocity) {
        return stickImpactSpeed > 1.0E-4D ? stickImpactSpeed : physicalVelocity;
    }

    /** 穿透额度耗尽后走哪条分支 —— true=坚固球反弹；false=不坚固球先结算伤害再碎裂 */
    public static boolean pierceExhaustedRebounds(boolean isTough) {
        return isTough;
    }

    /**
     * damageFromOwner() 的伤害类型档位：0=穿甲 1=电击 2=玩家 3=怪物 4=无主。
     * 全部走三参 source(key, this, owner)，使 getDirectEntity() == 球、getEntity() == 发射者。
     */
    public static int damageTypeSlot(boolean pierce, boolean shock, boolean ownerIsPlayer, boolean ownerIsLiving) {
        if (pierce) {
            return 0;
        }
        if (shock) {
            return 1;
        }
        if (ownerIsPlayer) {
            return 2;
        }
        if (ownerIsLiving) {
            return 3;
        }
        return 4;
    }
    public static int effectiveVolleyAge(int tickCount, int airburstReleaseTick) {
        if (airburstReleaseTick >= 0) {
            return Math.max(0, tickCount - airburstReleaseTick);
        }
        return Math.max(0, tickCount);
    }

    public record DeflectionResult(Vec3 ballVel, Vec3 otherVel) {
    }

    public static DeflectionResult computeProjectileDeflection(
            Vec3 ballPos, Vec3 ballVel, double ballMass, double ballBounce,
            Vec3 otherPos, Vec3 otherVel, double otherMass,
            boolean keepAwayFromProtected, @Nullable Vec3 protectedCenter) {
        Vec3 delta = otherPos.subtract(ballPos);
        Vec3 normal;
        if (delta.lengthSqr() > 1.0E-9D) {
            normal = delta.normalize();
        } else if (ballVel.lengthSqr() > 1.0E-9D) {
            normal = ballVel.normalize();
        } else {
            normal = new Vec3(0.0D, 1.0D, 0.0D);
        }
        double m1 = Math.max(1.0D, ballMass);
        double m2 = Math.max(1.0D, otherMass);
        double e = Math.max(0.35D, Math.min(1.0D, ballBounce / 10.0D));
        double v1n = ballVel.dot(normal);
        double v2n = otherVel.dot(normal);
        double impulse = (1.0D + e) * (v2n - v1n) / (1.0D / m1 + 1.0D / m2);
        Vec3 u1 = ballVel.add(normal.scale(impulse / m1));
        Vec3 u2 = otherVel.subtract(normal.scale(impulse / m2));
        if (keepAwayFromProtected && protectedCenter != null) {
            Vec3 toProtected = protectedCenter.subtract(otherPos);
            if (toProtected.lengthSqr() > 1.0E-9D) {
                Vec3 dir = toProtected.normalize();
                double dot = u2.dot(dir);
                if (dot > 0.0D) {
                    u2 = u2.subtract(dir.scale(2.0D * dot + 0.05D));
                }
            }
        }
        return new DeflectionResult(u1, u2);
    }
    public record InterceptDurabilityResult(int remainingToughness, boolean shouldBurst) {
    }

    public static InterceptDurabilityResult computeInterceptDurability(int currentToughness, int extraCost) {
        if (currentToughness == BallBehavior.TOUGH_FOREVER) {
            return new InterceptDurabilityResult(BallBehavior.TOUGH_FOREVER, false);
        }
        if (currentToughness <= BallBehavior.NOT_TOUGH) {
            return new InterceptDurabilityResult(BallBehavior.NOT_TOUGH, true);
        }
        int totalCost = 1 + Math.max(0, extraCost);
        int remaining = Math.max(0, currentToughness - totalCost);
        return new InterceptDurabilityResult(remaining, remaining == 0);
    }
    public static boolean shouldApplyMinimumThrowCost(int currentToughness, boolean alreadyConsumed,
                                                      boolean airburstSilenced, boolean phantomOwned,
                                                      boolean isFlail) {
        return currentToughness > BallBehavior.NOT_TOUGH
                && !alreadyConsumed
                && !airburstSilenced
                && !phantomOwned
                && !isFlail;
    }
}