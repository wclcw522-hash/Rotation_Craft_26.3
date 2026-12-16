package com.mcmodworkspace.rotationcraft;

/**
 * 投射物伤害 / 命中判定的纯逻辑（作者 2026-12-16）——
 * 无 MC 类静态依赖，供 {@code BallPhysicsCore} 与纯单测共用。
 */
public final class ProjectileDamageLogic {

    /** 出手宽限刻数（与 BallPhysicsCore.SPAWN_GRACE_TICKS 同值） */
    public static final int SPAWN_GRACE_TICKS = 2;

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
}