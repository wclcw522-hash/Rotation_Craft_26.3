package com.mcmodworkspace.rotationcraft;

import java.util.ArrayList;
import java.util.List;

import java.util.List;

/**
 * <b>【逆流】的纯逻辑中心</b>（零 MC 运行时依赖，供单元测试直接调用）。
 *
 * <p>只放「输入数字 → 返回数字」的判定，不碰任何世界 / 实体对象：
 * 领域边界、内壁停驻、倒卷插值、移动输入反转、环形缓冲索引、幽灵方块倒放语义。</p>
 */
public final class TimeInvertLogic {

    private TimeInvertLogic() {
    }

    /** 玩家是否已离开以 {@code (cx,cy,cz)} 为球心、{@code radius} 为半径的球壳领域 */
    public static boolean isOutOfDomain(double px, double py, double pz,
                                        double cx, double cy, double cz, double radius) {
        double dx = px - cx;
        double dy = py - cy;
        double dz = pz - cz;
        return dx * dx + dy * dy + dz * dz > radius * radius;
    }

    /**
     * 逆流球是否已贴上领域内壁：距离球心 {@code >= radius - 0.35} 时停驻等待回收。
     */
    public static boolean isProjectileOutsideDomain(double bx, double by, double bz,
                                                    double cx, double cy, double cz, double radius) {
        double limit = Math.max(0.0D, radius - 0.35D);
        double dx = bx - cx;
        double dy = by - cy;
        double dz = bz - cz;
        return dx * dx + dy * dy + dz * dz >= limit * limit;
    }

    /**
     * 倒卷轨迹采样：{@code path} 正向轨迹点（旧 → 新），{@code progress01} 为倒卷进度。
     *
     * <p>{@code 0} = 最新一点（球停住的位置），{@code 1} = 最早一点（球出手的位置），
     * 中间线性插值到三维坐标。空轨迹返回 {@code null}。</p>
     */
    public static double[] sampleRecallPosition(List<double[]> path, double progress01) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        double p = Math.max(0.0D, Math.min(1.0D, progress01));
        int n = path.size();
        if (n == 1) {
            double[] only = path.get(0);
            return new double[]{only[0], only[1], only[2]};
        }
        double f = (1.0D - p) * (n - 1);
        int i0 = (int) Math.floor(f);
        if (i0 < 0) {
            i0 = 0;
        } else if (i0 > n - 1) {
            i0 = n - 1;
        }
        int i1 = Math.min(i0 + 1, n - 1);
        double t = f - i0;
        double[] a = path.get(i0);
        double[] b = path.get(i1);
        return new double[]{
                a[0] + (b[0] - a[0]) * t,
                a[1] + (b[1] - a[1]) * t,
                a[2] + (b[2] - a[2]) * t
        };
    }

    /** 【逆流】移动输入反转：返回 {@code {反转后的 forward, 反转后的 left}} */
    public static float[] invertMoveInputs(float forward, float left) {
        return new float[]{-forward, -left};
    }

    /** 140 刻环形缓冲区下标换算（带越界保护，任意正负 steps 均可） */
    public static int ringIndex(int cursor, int steps, int capacity) {
        if (capacity <= 0) {
            return 0;
        }
        int m = (cursor + steps) % capacity;
        if (m < 0) {
            m += capacity;
        }
        return m;
    }

    /** 正倒放索引：把 {@code cursor + delta} 夹在 {@code [0, size-1]}；空缓冲返回 -1 */
    public static int replayIndex(int cursor, int delta, int size) {
        if (size <= 0) {
            return -1;
        }
        int c = Math.max(0, Math.min(size - 1, cursor));
        return Math.max(0, Math.min(size - 1, c + delta));
    }

    /** 倒放「破坏方块」时：只有空气 / 可替换方块才能被放成幽灵方块 */
    public static boolean ghostMayReplace(boolean airOrReplaceable) {
        return airOrReplaceable;
    }

    /** 倒放「放置方块」时：幽灵方块被拆无掉落，真实方块正常掉落 */
    public static boolean replayBreakDrops(boolean ghost) {
        return !ghost;
    }
    /** 动作帧下标反转（蓝虚影倒放时 frameIndex 需要按帧数翻转） */
    public static int reversedActionFrame(int frameIndex, int frameCount) {
        if (frameCount <= 0) {
            return 0;
        }
        int clamped = Math.max(0, Math.min(frameCount - 1, frameIndex));
        return frameCount - 1 - clamped;
    }

    /** 蓝色 CD 遮罩高度比例（remaining / total，0..1；total<=0 视作 0） */
    public static double blueCdHeightFraction(int remainingTicks, int totalTicks) {
        if (totalTicks <= 0) {
            return 0.0D;
        }
        double f = (double) remainingTicks / (double) totalTicks;
        return Math.max(0.0D, Math.min(1.0D, f));
    }

    /** 幽灵方块防刷：带方块实体的方块一律不许以幽灵方块放置 */
    public static boolean ghostAllowsBlockEntity(boolean hasBlockEntity) {
        return !hasBlockEntity;
    }
    /** 动作的绝对刻是否落在当前 140 刻录制窗口 [minTick, maxTick] 内 */
    public static boolean actionInWindow(int actionTick, int minTick, int maxTick) {
        return actionTick >= minTick && actionTick <= maxTick;
    }

    /**
     * 虚影单向游标推进（纯逻辑）。
     *
     * @return {@code {新游标, holding(1=到头停驻 / 0=未到)}}
     */
    public static int[] advancePhantom(int cursor, int dir, int size) {
        if (size <= 0) {
            return new int[]{0, 1};
        }
        int c = Math.max(0, Math.min(size - 1, cursor));
        if (dir < 0) {
            int next = c - 1;
            if (next < 0) {
                return new int[]{0, 1};
            }
            return new int[]{next, 0};
        }
        if (dir > 0) {
            int next = c + 1;
            if (next > size - 1) {
                return new int[]{size - 1, 1};
            }
            return new int[]{next, 0};
        }
        return new int[]{c, 0};
    }

    /** 弹射物轨迹下标：curTick 在 [start, end] 内返回 curTick - start，否则返回 -1（应回收） */
    public static int projectileIndex(int curTick, int startTick, int endTick) {
        if (curTick < startTick || curTick > endTick) {
            return -1;
        }
        return curTick - startTick;
    }
    /** 同批次虚影能否同步消散：非空且全部到达尽头停驻才返回 true */
    public static boolean sessionAllHolding(boolean[] holdingStates) {
        if (holdingStates == null || holdingStates.length == 0) {
            return false;
        }
        for (boolean b : holdingStates) {
            if (!b) {
                return false;
            }
        }
        return true;
    }
    /** 虚影弹射物是否应做线段扫掠：首帧兜底（allowZeroStepHit）或步进速度达到 0.02 */
    public static boolean phantomShouldSweep(double stepSpeed, boolean allowZeroStepHit) {
        return allowZeroStepHit || stepSpeed >= 0.02D;
    }

    /** 虚影弹射物等效速度：步进速度太小则回落峰值速度 / 基础物理速度 */
    public static double phantomEffectiveSpeed(double stepSpeed, double fallbackSpeed, double basePhysicalSpeed) {
        double fb = fallbackSpeed > 0.05D ? fallbackSpeed : basePhysicalSpeed;
        if (stepSpeed >= 0.02D) {
            return Math.max(stepSpeed, fb);
        }
        return fb;
    }

    /** 原版箭虚影的伤害：基础伤害 × 等效速度（向上取整、保底 1） */
    public static float phantomArrowDamage(double baseDamage, double stepSpeed, double peakSpeed) {
        double base = baseDamage > 0.0D ? baseDamage : 2.0D;
        double eff = Math.max(stepSpeed, peakSpeed > 0.05D ? peakSpeed : 2.0D);
        return (float) Math.max(1.0D, Math.ceil(eff * base));
    }
    /** 虚影步态速度：水平步距小于 0.005 视为静止，否则映射到 0..1 */
    public static float phantomWalkSpeed(double horizontalStepDist) {
        if (horizontalStepDist < 0.005D) {
            return 0.0F;
        }
        return (float) Math.min(1.0D, horizontalStepDist * 4.0D);
    }

    /** 虚影动作挥手进度：remaining / duration 的补值（0..1），参数无效返回 0 */
    public static float phantomActionSwingProgress(int remainingTicks, int durationTicks) {
        if (remainingTicks <= 0 || durationTicks <= 0) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, 1.0F - (float) remainingTicks / (float) durationTicks));
    }
    /** 虚影近战伤害：优先录制到的真实入参伤害，其次保底值，最后 1.0 */
    public static float phantomMeleeDamage(float recordedDamage, float fallbackDamage) {
        if (recordedDamage > 0.0F) {
            return recordedDamage;
        }
        if (fallbackDamage > 0.0F) {
            return fallbackDamage;
        }
        return 1.0F;
    }

    /** 虚影近战是否命中目标：眼到包围盒距离、正对点积或录制击中点距离任一满足即命中 */
    public static boolean phantomMeleeHitsTarget(double eyeToBoxDistSqr, double reach,
                                                 double forwardDot, double distToRecordedHitSqr) {
        double limit = reach + 0.75D;
        if (eyeToBoxDistSqr > limit * limit) {
            return false;
        }
        return forwardDot >= 0.15D || distToRecordedHitSqr <= 2.25D;
    }
    /** 防湮灭保护是否生效：玩家级宽限刻内，或虚影生成未满 delay 刻 */
    public static boolean isAnnihilationGraceActive(long nowTick, long graceUntilTick,
                                                    int phantomTickCount, int delayTicks) {
        return nowTick < graceUntilTick || phantomTickCount < delayTicks;
    }
    public static final int DMG_PLAYER_ATTACK = 0;
    public static final int DMG_SPEAR = 1;
    public static final int DMG_MACE_SMASH = 2;

    /** 近战伤害类型分类：长矛 > 重锤猛击 > 玩家普通攻击，其余返回 -1 */
    public static int classifyMeleeDamageKind(boolean isPlayerAttack, boolean isSpear, boolean isMaceSmash) {
        if (isSpear) {
            return DMG_SPEAR;
        }
        if (isMaceSmash) {
            return DMG_MACE_SMASH;
        }
        if (isPlayerAttack) {
            return DMG_PLAYER_ATTACK;
        }
        return -1;
    }

    /** 倒放（逆流）击退方向符号：-1 = 反向拉拽，+1 = 正常远离 */
    public static double knockbackDirectionSign(boolean reversePlay) {
        return reversePlay ? -1.0D : 1.0D;
    }
    /** 弹射物轨迹是否已滑出窗口（比当前窗口最早刻还早 20 刻以上） */
    public static boolean isProjectileExpired(int endRecordTick, int windowMinTick) {
        return endRecordTick < windowMinTick - 20;
    }
    /** 逆流球是否受保护（逆流中或倒卷回收中一律不可被拾取/交付） */
    public static boolean isInvertBallProtected(boolean inActive, boolean inRecall) {
        return inActive || inRecall;
    }
    /** 倒卷进度 progress 对应的轨迹采样（0=最新点，1=最早点） */
    private static double[] sampleAtProgress(List<double[]> path, double progress01) {
        int n = path.size();
        if (n == 1) {
            double[] only = path.get(0);
            return new double[]{only[0], only[1], only[2]};
        }
        double p = Math.max(0.0D, Math.min(1.0D, progress01));
        double f = (1.0D - p) * (n - 1);
        int i0 = (int) Math.floor(f);
        if (i0 < 0) i0 = 0;
        if (i0 > n - 1) i0 = n - 1;
        int i1 = Math.min(i0 + 1, n - 1);
        double t = f - i0;
        double[] a = path.get(i0);
        double[] b = path.get(i1);
        return new double[]{
                a[0] + (b[0] - a[0]) * t,
                a[1] + (b[1] - a[1]) * t,
                a[2] + (b[2] - a[2]) * t
        };
    }

    /**
     * 倒卷段采样：从 prevProgress 到 curProgress 依次经过的有序点（起点 + 中间原始折点 + 终点），
     * 保证多段折线与尖啸反射点不被线性插值跳过。
     */
    public static List<double[]> sampleRecallSegmentPoints(List<double[]> path,
                                                            double prevProgress01, double curProgress01) {
        List<double[]> out = new ArrayList<>();
        if (path == null || path.isEmpty()) {
            return out;
        }
        int n = path.size();
        if (n == 1) {
            double[] only = path.get(0);
            out.add(new double[]{only[0], only[1], only[2]});
            return out;
        }
        double p0 = Math.max(0.0D, Math.min(1.0D, prevProgress01));
        double p1 = Math.max(0.0D, Math.min(1.0D, curProgress01));
        if (p1 <= p0 + 1.0E-12D) {
            return out;
        }
        double f0 = (1.0D - p0) * (n - 1);
        double f1 = (1.0D - p1) * (n - 1);
        out.add(sampleAtProgress(path, p0));
        // f 由 f0 单调下降到 f1：把严格夹在中间的整数顶点按经过顺序补进去
        for (int k = (int) Math.ceil(f0) - 1; k > f1 + 1.0E-12D; k--) {
            if (k < 0 || k >= n) {
                continue;
            }
            double[] v = path.get(k);
            out.add(new double[]{v[0], v[1], v[2]});
        }
        out.add(sampleAtProgress(path, p1));
        return out;
    }

    /** 两段向量是否构成「拐角」（长度都 >= 0.02 且归一化点积 < 0.5） */
    public static boolean isTrajectoryCorner(double ax, double ay, double az,
                                             double bx, double by, double bz) {
        double la = Math.sqrt(ax * ax + ay * ay + az * az);
        double lb = Math.sqrt(bx * bx + by * by + bz * bz);
        if (la < 0.02D || lb < 0.02D) {
            return false;
        }
        double dot = (ax * bx + ay * by + az * bz) / (la * lb);
        return dot < 0.5D;
    }
    /** 实录目标是否仍在允许范围内（负半径视为无效） */
    public static boolean isRecordedTargetWithinRange(double distSqr, double maxRange) {
        return maxRange >= 0.0D && distSqr <= maxRange * maxRange;
    }
    /** 虚影弹射物单趟最多可命中几个实体的纯逻辑上限 */
    public static int phantomMaxEntityHits(boolean tough, int pierceLevel, int recordedHitCount) {
        if (pierceLevel > 0) {
            return Math.max(pierceLevel + 1, Math.max(1, recordedHitCount));
        }
        if (!tough) {
            return Math.max(1, recordedHitCount);
        }
        return Math.max(4, recordedHitCount);
    }
    /** 虚影回放方块动作时是否应放置幽灵方块：倒放(挖→放/放→挖)，正放(挖→挖/放→放) */
    public static boolean blockReplayShouldPlaceGhost(boolean isBreakAction, boolean reversePlay) {
        return reversePlay ? isBreakAction : !isBreakAction;
    }

    // ============================================================
    //  【逆流】迷失惩罚（非踢出模式）纯逻辑
    // ============================================================

    /** 非踢出迷失惩罚的倒计时：3 秒 = 60 刻 */
    /** 投掷后自捡宽限：普通球 4 刻、流星锤 10 刻（按出手后的刻数判定，不看实体 tickCount） */
    public static final long SELF_PICKUP_GRACE_TICKS = 4L;
    public static final long SELF_PICKUP_GRACE_FLAIL_TICKS = 10L;

    public static boolean canSelfPickup(long elapsedTicks, boolean flailSource) {
        return elapsedTicks >= (flailSource ? SELF_PICKUP_GRACE_FLAIL_TICKS : SELF_PICKUP_GRACE_TICKS);
    }

    /** 非踢出迷失惩罚的倒计时：3 秒 = 60 刻 */
    public static final long LOST_PUNISH_DURATION_TICKS = 60L;
    /** 惩罚期间随机传送间隔：0.2 秒 = 4 刻 */
    public static final long LOST_PUNISH_TELEPORT_INTERVAL_TICKS = 4L;
    /** 随机偏移范围：水平 ±300 格、竖直 ±80 格 */
    public static final double LOST_PUNISH_HORIZONTAL_RANGE = 300.0D;
    public static final double LOST_PUNISH_VERTICAL_RANGE = 80.0D;

    /** 迷失惩罚剩余秒数（向上取整；已结束返回 0） */
    public static int lostPunishRemainSeconds(long endTick, long nowTick) {
        long remain = endTick - nowTick;
        if (remain <= 0L) {
            return 0;
        }
        return (int) Math.ceil(remain / 20.0D);
    }

    /** 本刻是否应做一次随机传送（距上次传送满 4 刻） */
    public static boolean shouldLostPunishTeleport(long nowTick, long lastTpTick) {
        return nowTick - lastTpTick >= LOST_PUNISH_TELEPORT_INTERVAL_TICKS;
    }

    /** 随机偏移：rand∈[0,1] → {dx∈[-300,300], dy∈[-80,80], dz∈[-300,300]} */
    public static double[] lostPunishOffset(double randX, double randY, double randZ) {
        double rx = clamp01(randX);
        double ry = clamp01(randY);
        double rz = clamp01(randZ);
        return new double[]{
                (rx * 2.0D - 1.0D) * LOST_PUNISH_HORIZONTAL_RANGE,
                (ry * 2.0D - 1.0D) * LOST_PUNISH_VERTICAL_RANGE,
                (rz * 2.0D - 1.0D) * LOST_PUNISH_HORIZONTAL_RANGE
        };
    }

    private static double clamp01(double v) {
        return v <= 0.0D ? 0.0D : (v >= 1.0D ? 1.0D : v);
    }

    /** 目标坐标裁剪：Y 夹在 [minY + 1, maxY - 2]，X/Z 夹在给定边界范围内 */
    public static double[] clipLostPunishPosition(double tx, double ty, double tz,
                                                  int levelMinY, int levelMaxY,
                                                  double borderMinX, double borderMaxX,
                                                  double borderMinZ, double borderMaxZ) {
        double minY = levelMinY + 1.0D;
        double maxY = levelMaxY - 2.0D;
        double y = Math.max(minY, Math.min(maxY, ty));
        double x = Math.max(borderMinX, Math.min(borderMaxX, tx));
        double z = Math.max(borderMinZ, Math.min(borderMaxZ, tz));
        return new double[]{x, y, z};
    }
}
