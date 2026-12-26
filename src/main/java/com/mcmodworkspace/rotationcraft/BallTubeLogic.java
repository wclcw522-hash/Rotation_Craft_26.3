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

    /** 自然空爆（定时引信）时的正下方锚点顶点方向 */
    public static final Vec3 AIRBURST_DOWN_ANCHOR = new Vec3(0.0D, -1.0D, 0.0D);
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
        return pickAirburstDirections(count, null, rng);
    }

    /** 指定锚点方向的空爆方向选取；第 0 号固定为锚点方向 */
    public static List<Vec3> pickAirburstDirections(int count, Vec3 anchorDir, java.util.Random rng) {
        if (count <= 0) {
            return List.of();
        }
        if (anchorDir == null || anchorDir.lengthSqr() < 1.0E-12D) {
            if (count >= 20) {
                return List.copyOf(ICOSAHEDRON_FACE_DIRECTIONS);
            }
            List<Vec3> copy = new ArrayList<>(ICOSAHEDRON_FACE_DIRECTIONS);
            java.util.Collections.shuffle(copy, rng);
            return List.copyOf(copy.subList(0, count));
        }
        List<Vec3> rotated = rotateIcosahedronToAnchor(anchorDir);
        if (count >= rotated.size()) {
            return List.copyOf(rotated);
        }
        if (count == 1) {
            return List.of(rotated.get(0));
        }
        List<Vec3> out = new ArrayList<>(count);
        out.add(rotated.get(0));
        List<Vec3> rest = new ArrayList<>(rotated.subList(1, rotated.size()));
        java.util.Collections.shuffle(rest, rng);
        out.addAll(rest.subList(0, count - 1));
        return List.copyOf(out);
    }

    /** 空爆子球顶点与目标绑定；targetIndex = -1 表示自由散射顶点 */
    public record AirburstAssignedSlot(Vec3 direction, int targetIndex) {
    }

    /** 近炸多目标：主目标占第 0 号顶点，其余按距离依次占最近未占用顶点 */
    public static List<AirburstAssignedSlot> assignAirburstTargets(
            List<Vec3> rotatedDirs, int count, List<Vec3> targetDirs, java.util.Random rng) {
        if (count <= 0 || rotatedDirs == null || rotatedDirs.isEmpty()) {
            return List.of();
        }
        int total = rotatedDirs.size();
        int limit = Math.min(count, total);
        boolean[] used = new boolean[total];
        List<AirburstAssignedSlot> out = new ArrayList<>(limit);
        if (targetDirs != null && !targetDirs.isEmpty()) {
            used[0] = true;
            out.add(new AirburstAssignedSlot(rotatedDirs.get(0), 0));
            for (int k = 1; k < targetDirs.size() && out.size() < limit; k++) {
                Vec3 raw = targetDirs.get(k);
                if (raw == null || raw.lengthSqr() < 1.0E-12D) {
                    continue;
                }
                Vec3 unitTarget = raw.normalize();
                int bestIdx = -1;
                double bestDot = -Double.MAX_VALUE;
                for (int i = 0; i < total; i++) {
                    if (used[i]) {
                        continue;
                    }
                    double dot = rotatedDirs.get(i).dot(unitTarget);
                    if (dot > bestDot) {
                        bestDot = dot;
                        bestIdx = i;
                    }
                }
                if (bestIdx >= 0) {
                    used[bestIdx] = true;
                    out.add(new AirburstAssignedSlot(rotatedDirs.get(bestIdx), k));
                }
            }
        }
        if (out.size() < limit) {
            List<Integer> remaining = new ArrayList<>(total - out.size());
            for (int i = 0; i < total; i++) {
                if (!used[i]) {
                    remaining.add(i);
                }
            }
            int need = limit - out.size();
            if (remaining.size() > need) {
                java.util.Collections.shuffle(remaining, rng);
            }
            for (int i = 0; i < need; i++) {
                out.add(new AirburstAssignedSlot(rotatedDirs.get(remaining.get(i)), -1));
            }
        }
        return List.copyOf(out);
    }
    /** 将正二十面体刚体旋转，使第 0 号顶点精确指向 anchorDir */
    public static List<Vec3> rotateIcosahedronToAnchor(Vec3 anchorDir) {
        if (anchorDir == null || anchorDir.lengthSqr() < 1.0E-12D) {
            return ICOSAHEDRON_FACE_DIRECTIONS;
        }
        Vec3 base = ICOSAHEDRON_FACE_DIRECTIONS.get(0);
        Vec3 target = anchorDir.normalize();
        double dot = Mth.clamp(base.dot(target), -1.0D, 1.0D);
        if (dot > 1.0D - 1.0E-9D) {
            return ICOSAHEDRON_FACE_DIRECTIONS;
        }
        List<Vec3> out = new ArrayList<>(ICOSAHEDRON_FACE_DIRECTIONS.size());
        if (dot < -1.0D + 1.0E-9D) {
            Vec3 axis = base.cross(new Vec3(1.0D, 0.0D, 0.0D));
            if (axis.lengthSqr() < 1.0E-6D) {
                axis = base.cross(new Vec3(0.0D, 1.0D, 0.0D));
            }
            axis = axis.normalize();
            for (Vec3 v : ICOSAHEDRON_FACE_DIRECTIONS) {
                out.add(axis.scale(2.0D * axis.dot(v)).subtract(v).normalize());
            }
            return List.copyOf(out);
        }
        Vec3 cross = base.cross(target);
        double sin = cross.length();
        Vec3 axis = cross.scale(1.0D / sin);
        double cos = dot;
        for (Vec3 v : ICOSAHEDRON_FACE_DIRECTIONS) {
            Vec3 rotated = v.scale(cos)
                    .add(axis.cross(v).scale(sin))
                    .add(axis.scale(axis.dot(v) * (1.0D - cos)));
            out.add(rotated.normalize());
        }
        return List.copyOf(out);
    }

    /** 按 MC ThrowableProjectile 的离散推进顺序求解精确弹道发射方向 */
    public static Vec3 solveBallisticAimDirection(
            Vec3 startPos, Vec3 targetPos, Vec3 targetVel,
            double speed, double gravity, double drag) {
        Vec3 delta = targetPos.subtract(startPos);
        if (delta.lengthSqr() < 1.0E-8D) {
            if (targetVel.lengthSqr() > 1.0E-8D) {
                return targetVel.normalize();
            }
            return null;
        }
        if (speed <= 1.0E-6D) {
            return delta.normalize();
        }
        double g = Math.max(0.0D, gravity);
        double r = Mth.clamp(drag, 0.05D, 1.0D);
        final int MAX_TICKS = 60;
        double[] a = new double[MAX_TICKS + 1];
        double[] b = new double[MAX_TICKS + 1];
        for (int k = 1; k <= MAX_TICKS; k++) {
            a[k] = a[k - 1] + Math.pow(r, k - 1);
            b[k] = b[k - 1] + a[k - 1];
        }
        java.util.function.BiFunction<Double, Boolean, double[]> ab = (t, unused) -> {
            double kd = Math.floor(t);
            int k = Math.min(MAX_TICKS - 1, (int) kd);
            if (t >= MAX_TICKS) {
                k = MAX_TICKS - 1;
            }
            double f = t - k;
            double A = (1.0D - f) * a[k] + f * a[k + 1];
            double B = (1.0D - f) * b[k] + f * b[k + 1];
            return new double[]{A, B};
        };
        java.util.function.BiFunction<Double, Boolean, Double> residual = (t, unused) -> {
            double[] abv = ab.apply(t, unused);
            Vec3 disp = delta.add(targetVel.scale(t)).add(0.0D, abv[1] * g, 0.0D);
            return disp.length() - speed * abv[0];
        };
        double tBest = 0.05D;
        double bestRatio = Double.MAX_VALUE;
        double tStar = -1.0D;
        double prevT = 0.05D;
        double prevF = residual.apply(prevT, false);
        for (double t = 0.05D; t <= 60.0D + 1.0E-9D; t += 0.25D) {
            double[] abv = ab.apply(t, false);
            double F = residual.apply(t, false);
            double ratio = F / Math.max(1.0E-6D, abv[0]);
            if (ratio < bestRatio) {
                bestRatio = ratio;
                tBest = t;
            }
            if (tStar < 0.0D) {
                if (Math.abs(t - 0.05D) < 1.0E-9D && F <= 0.0D) {
                    double lo = 1.0E-4D;
                    double hi = 0.05D;
                    for (int i = 0; i < 24; i++) {
                        double mid = (lo + hi) * 0.5D;
                        if (residual.apply(mid, false) > 0.0D) {
                            lo = mid;
                        } else {
                            hi = mid;
                        }
                    }
                    tStar = (lo + hi) * 0.5D;
                } else if (t > 0.05D && prevF > 0.0D && F <= 0.0D) {
                    double lo = prevT;
                    double hi = t;
                    for (int i = 0; i < 24; i++) {
                        double mid = (lo + hi) * 0.5D;
                        if (residual.apply(mid, false) > 0.0D) {
                            lo = mid;
                        } else {
                            hi = mid;
                        }
                    }
                    tStar = (lo + hi) * 0.5D;
                }
            }
            prevT = t;
            prevF = F;
        }
        double chosenT = tStar >= 0.0D ? tStar : tBest;
        double[] chosenAB = ab.apply(chosenT, false);
        Vec3 disp = delta.add(targetVel.scale(chosenT)).add(0.0D, chosenAB[1] * g, 0.0D);
        if (disp.lengthSqr() > 1.0E-12D) {
            return disp.normalize();
        }
        if (delta.lengthSqr() > 1.0E-12D) {
            return delta.normalize();
        }
        return null;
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
