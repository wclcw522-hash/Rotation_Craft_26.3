package com.mcmodworkspace.rotationcraft;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 球筒的全部纯逻辑：灌药、重量消耗、扇面角度、3D 旋转、冷却、合成耐久。 */
public final class BallTubeLogic {

    private BallTubeLogic() {
    }

    public record LoadResult(int consumed, int newCharge) {
    }

    public record ShotSlot(double rightAngleDeg, boolean isMultishotSide) {
    }

    /** 火药一次灌满计算（缺口向上取整，保证 0<missing<64 时也消耗 1 个火药补满） */
    public static LoadResult computeGunpowderLoad(int currentCharge, int maxCharge,
                                                  int availableGunpowder, int chargePerGunpowder) {
        if (availableGunpowder <= 0 || currentCharge >= maxCharge) {
            return new LoadResult(0, currentCharge);
        }
        int missing = maxCharge - currentCharge;
        int per = Math.max(1, chargePerGunpowder);
        int needed = (missing + per - 1) / per;
        int consumed = Math.min(availableGunpowder, needed);
        int newCharge = Math.min(maxCharge, currentCharge + consumed * per);
        return new LoadResult(consumed, newCharge);
    }

    /** 单球装药量消耗（普通球筒；有【轻盈】时取轻盈减半后的重量，不低于 0） */
    public static int ballWeightCost(int baseWeight, boolean hasLightness) {
        return ballWeightCost(baseWeight, hasLightness, false, 1);
    }

    /** 单球装药量消耗（空爆球筒按 costMultiplier 放大，仍吃【轻盈】减半） */
    public static int ballWeightCost(int baseWeight, boolean hasLightness, boolean airburst, int costMultiplier) {
        int w = Math.max(0, baseWeight);
        if (hasLightness) {
            w = Math.max(0, ModEnchantments.lightnessWeight(w));
        }
        return airburst ? w * Math.max(0, costMultiplier) : w;
    }

    /** 球筒装药上限（空爆球筒相对同等联装普通球筒乘以 capMultiplier） */
    public static int maxCharge(int maxPerBarrel, int barrels, boolean airburst, int capMultiplier) {
        int base = Math.max(0, maxPerBarrel) * Math.max(0, barrels);
        return airburst ? base * Math.max(0, capMultiplier) : base;
    }

    /** 15° 中心优先管位 + 多重射击最外侧两颗分身球角度表 */
    public static List<ShotSlot> shotSlots(int firedBalls, boolean hasMultishot, double spreadDeg) {
        List<ShotSlot> out = new ArrayList<>();
        int k = Math.max(0, firedBalls);
        if (k <= 0) {
            return out;
        }
        int leftCount = (k - 1) / 2;
        int rightCount = k / 2;
        out.add(new ShotSlot(0.0D, false));
        int pairs = Math.max(leftCount, rightCount);
        for (int i = 1; i <= pairs; i++) {
            if (i <= rightCount) {
                out.add(new ShotSlot(i * spreadDeg, false));
            }
            if (i <= leftCount) {
                out.add(new ShotSlot(-i * spreadDeg, false));
            }
        }
        if (hasMultishot) {
            out.add(new ShotSlot((rightCount + 1) * spreadDeg, true));
            out.add(new ShotSlot(-(leftCount + 1) * spreadDeg, true));
        }
        return out;
    }

    /** 绕归一化 up 轴按右手定则旋转 -rightAngleDegrees，保持垂直于视线的精确扇面 */
    public static Vec3 rotateShotDirection(Vec3 forward, Vec3 up, double rightAngleDegrees) {
        Vec3 f = forward.normalize();
        Vec3 u = up.subtract(f.scale(up.dot(f)));
        if (u.lengthSqr() < 1.0E-8D) {
            u = f.cross(new Vec3(0.0D, 1.0D, 0.0D));
            if (u.lengthSqr() < 1.0E-8D) {
                u = f.cross(new Vec3(1.0D, 0.0D, 0.0D));
            }
        }
        u = u.normalize();
        double theta = -Math.toRadians(rightAngleDegrees);
        double cos = Math.cos(theta);
        double sin = Math.sin(theta);
        Vec3 cross = u.cross(f);
        return f.scale(cos)
                .add(cross.scale(sin))
                .add(u.scale(u.dot(f) * (1.0D - cos)))
                .normalize();
    }

    /** 冷却缩减：与原版快速装填、【诸葛连弩】同源乘算，下限 1 刻 */
    public static int cooldownTicks(int baseTicks, int quickChargeLv, int repeaterLv,
                                    float quickPerLv, float repeaterPerLv) {
        double factor = Math.max(0.0D, 1.0D - (double) quickPerLv * quickChargeLv)
                * Math.max(0.0D, 1.0D - (double) repeaterPerLv * repeaterLv);
        return Math.max(1, (int) Math.floor(baseTicks * factor + 1.0E-6D));
    }

    /** 正二十面体 20 个面心方向（8 立方顶点 + 12 矩形方向，单位向量、中心对称） */
    public static final List<Vec3> ICOSAHEDRON_FACE_DIRECTIONS = buildIcosahedronDirections();

    private static List<Vec3> buildIcosahedronDirections() {
        double invSqrt3 = 1.0D / Math.sqrt(3.0D);
        double phi = (1.0D + Math.sqrt(5.0D)) / 2.0D;
        double invPhi = 1.0D / phi;
        List<Vec3> out = new ArrayList<>(20);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    out.add(new Vec3(sx * invSqrt3, sy * invSqrt3, sz * invSqrt3));
                }
            }
        }
        for (int s1 = -1; s1 <= 1; s1 += 2) {
            for (int s2 = -1; s2 <= 1; s2 += 2) {
                out.add(new Vec3(0.0D, s1 * phi * invSqrt3, s2 * invPhi * invSqrt3));
                out.add(new Vec3(s1 * invPhi * invSqrt3, 0.0D, s2 * phi * invSqrt3));
                out.add(new Vec3(s1 * phi * invSqrt3, s2 * invPhi * invSqrt3, 0.0D));
            }
        }
        return List.copyOf(out);
    }

    public record AirburstPlan(int projectileCount, int remainingParentToughness, boolean destroyParent) {
    }

    /** 空爆耐久扣除与分身子弹数量规划 */
    public static AirburstPlan computeAirburstPlan(int curToughness, int cost) {
        if (curToughness == BallBehavior.TOUGH_FOREVER) {
            return new AirburstPlan(20, BallBehavior.TOUGH_FOREVER, false);
        }
        if (curToughness >= cost) {
            int rem = curToughness - cost;
            return new AirburstPlan(20, rem, rem <= 0);
        }
        if (curToughness > 0) {
            return new AirburstPlan(curToughness, 0, true);
        }
        return new AirburstPlan(1, 0, true);
    }

    /** 无放回随机挑选空爆方向：>=20 返回全部方向拷贝，否则洗牌取前 count 个 */
    public static List<Vec3> pickAirburstDirections(int count, java.util.Random rng) {
        if (count <= 0) {
            return List.of();
        }
        if (count >= 20) {
            return List.copyOf(ICOSAHEDRON_FACE_DIRECTIONS);
        }
        List<Vec3> copy = new ArrayList<>(ICOSAHEDRON_FACE_DIRECTIONS);
        java.util.Collections.shuffle(copy, rng);
        return List.copyOf(copy.subList(0, count));
    }

    /** 正十二面体边长 edgeLength 对应的外接球半径 R = edgeLength * sqrt(3) * (1 + sqrt(5)) / 4 */
    public static double dodecahedronCircumradius(double edgeLength) {
        if (edgeLength <= 0.0D) {
            return 0.0D;
        }
        double phi = (1.0D + Math.sqrt(5.0D)) / 2.0D;
        return edgeLength * Math.sqrt(3.0D) * phi / 2.0D;
    }

    public static final double AIRBURST_WALL_MARGIN = 0.35D;
    public static final double AIRBURST_MIN_EXPAND_RADIUS = 0.25D;

    public static double clampedAirburstRadius(
            double idealRadius, boolean hitBlock, double hitDistance, double wallMargin) {
        double ideal = Math.max(0.0D, idealRadius);
        if (!hitBlock) {
            return ideal;
        }
        double safe = Math.min(ideal, Math.max(0.0D, hitDistance) - Math.max(0.0D, wallMargin));
        return Math.max(Math.min(ideal, AIRBURST_MIN_EXPAND_RADIUS), safe);
    }

    public enum AirburstStagePhase {
        EXPANDING,
        PAUSING,
        RELEASE
    }

    public record AirburstStageStep(AirburstStagePhase phase, Vec3 position, Vec3 velocity) {
    }

    /**
     * 计算空爆子球在沉默展开/停顿期第 stepTick 刻（从 1 开始递增）的位置与速度
     */
    public static AirburstStageStep computeAirburstStageStep(
            Vec3 origin, Vec3 dir, double circumradius, int stepTick, int expandTicks, int pauseTicks) {
        int exp = Math.max(1, expandTicks);
        int pause = Math.max(0, pauseTicks);
        Vec3 unitDir = dir.lengthSqr() > 1.0E-9D ? dir.normalize() : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 vertex = origin.add(unitDir.scale(circumradius));
        if (stepTick <= exp) {
            double progress = Math.max(0.0D, Math.min(1.0D, (double) stepTick / exp));
            Vec3 pos = origin.add(unitDir.scale(circumradius * progress));
            Vec3 vel = (stepTick < exp) ? unitDir.scale(circumradius / exp) : Vec3.ZERO;
            return new AirburstStageStep(AirburstStagePhase.EXPANDING, pos, vel);
        }
        if (stepTick <= exp + pause) {
            return new AirburstStageStep(AirburstStagePhase.PAUSING, vertex, Vec3.ZERO);
        }
        return new AirburstStageStep(AirburstStagePhase.RELEASE, vertex, Vec3.ZERO);
    }

    /** 联装合成加权平均耐久：中心管占 centerBarrels，左右各 1 */
    public static int weightedAverageDamage(int maxDurability, int centerBarrels,
                                            int centerDamage, int leftDamage, int rightDamage) {
        int remCenter = Math.max(0, maxDurability - centerDamage);
        int remLeft = Math.max(0, maxDurability - leftDamage);
        int remRight = Math.max(0, maxDurability - rightDamage);
        int avgRem = (remCenter * centerBarrels + remLeft + remRight) / (centerBarrels + 2);
        avgRem = Math.max(1, Math.min(maxDurability, avgRem));
        return maxDurability - avgRem;
    }
}
