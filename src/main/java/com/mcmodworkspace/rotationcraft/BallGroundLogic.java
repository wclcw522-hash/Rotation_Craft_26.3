package com.mcmodworkspace.rotationcraft;

import java.util.List;

/**
 * <b>球体地面支撑面的统一纯逻辑</b>（作者 2026-12-17）。
 *
 * <p>把「脚下有没有支撑面 / 支撑面在哪个高度 / 撞面法线该推多远」从 MC 运行时里抽出来，
 * 让 {@code BallPhysicsCore} 的 {@code findSupportSurface} / {@code rollTick} / 落定检测
 * 以及 {@code FlailHeadEntity} 的撞面推离共用同一套口径，且可直接被 JUnit 覆盖。</p>
 */
public final class BallGroundLogic {

    /**
     * 贴地防浮点误差微间隙：1/500 格。
     * 耕地 {@code 0.9375 + 0.002 = 0.9395 < 1.0}（稳稳落入下方漏斗的原版 SUCK_AABB），
     * 完整方块 {@code 1.0 + 0.002 = 1.002 > 1.0}（不会被方块漏斗隔块透吸）。
     */
    public static final double GROUND_CLEARANCE = 0.002D;

    /** 向下探测深度：覆盖贴地微间隙，同时小于漏斗碗深 0.3125 与半砖高度 0.5 */
    public static final double SUPPORT_PROBE_BELOW = 0.08D;

    /** 向上允许微吸附高度：能把轻微嵌入 0.01~0.05 的球托回顶面，但绝不会把球吸上侧墙 / 漏斗碗壁 / 更高台阶 */
    public static final double SUPPORT_MAX_STEP_UP = 0.06D;

    /** 球水平投影极小内缩量：防止贴墙滚动时误把侧墙顶面当脚下支撑 */
    public static final double HORIZONTAL_INSET = 1.0E-4D;

    private BallGroundLogic() {
    }

    /** 一个支撑盒的二维投影（顶部平面） */
    public record Box2DTop(double minX, double minZ, double maxX, double maxZ, double topY) {
    }

    /**
     * 找出托住球脚底的最佳支撑面高度（取满足条件的最大 topY）。
     *
     * @return 最佳 topY；没有任何满足条件的盒子时返回 {@link Double#NaN}
     */
    public static double findBestSupportTopY(double ballMinX, double ballMinZ, double ballMaxX, double ballMaxZ,
                                             double ballFootY, List<Box2DTop> boxes) {
        if (boxes == null || boxes.isEmpty()) {
            return Double.NaN;
        }
        double hx0 = ballMinX + HORIZONTAL_INSET;
        double hx1 = ballMaxX - HORIZONTAL_INSET;
        if (hx0 >= hx1) {
            hx0 = ballMinX;
            hx1 = ballMaxX;
        }
        double hz0 = ballMinZ + HORIZONTAL_INSET;
        double hz1 = ballMaxZ - HORIZONTAL_INSET;
        if (hz0 >= hz1) {
            hz0 = ballMinZ;
            hz1 = ballMaxZ;
        }
        double minAllowedY = ballFootY - SUPPORT_PROBE_BELOW;
        double maxAllowedY = ballFootY + SUPPORT_MAX_STEP_UP;

        double best = Double.NaN;
        for (Box2DTop b : boxes) {
            if (isBoxSupporting(hx0, hz0, hx1, hz1, minAllowedY, maxAllowedY,
                    b.minX(), b.minZ(), b.maxX(), b.maxZ(), b.topY())) {
                if (Double.isNaN(best) || b.topY() > best) {
                    best = b.topY();
                }
            }
        }
        return best;
    }

    /** 单个支撑盒是否同时满足「水平严格相交 + 顶面落在合法窗口」 */
    public static boolean isBoxSupporting(double hx0, double hz0, double hx1, double hz1,
                                          double minAllowedY, double maxAllowedY,
                                          double boxMinX, double boxMinZ, double boxMaxX, double boxMaxZ,
                                          double boxTopY) {
        return boxMaxX > hx0 && boxMinX < hx1 && boxMaxZ > hz0 && boxMinZ < hz1
                && boxTopY >= minAllowedY && boxTopY <= maxAllowedY;
    }

    /**
     * 撞面法线推离向量（作者 2026-12-17）。
     * <ul>
     *   <li>{@code stepY > 0}（撞地面 UP）：{@code dy = margin}（y 是底面，绝不加 bbHeight*0.5）</li>
     *   <li>{@code stepY < 0}（撞天花板 DOWN）：{@code dy = -(bbHeight + margin)}</li>
     *   <li>{@code stepX != 0}：{@code dx = stepX * (bbWidth * 0.5 + margin)}</li>
     *   <li>{@code stepZ != 0}：{@code dz = stepZ * (bbWidth * 0.5 + margin)}</li>
     * </ul>
     */
    public static double[] faceNudge(int stepX, int stepY, int stepZ,
                                     double bbWidth, double bbHeight, double margin) {
        double dx = stepX != 0 ? stepX * (bbWidth * 0.5D + margin) : 0.0D;
        double dy;
        if (stepY > 0) {
            dy = margin;
        } else if (stepY < 0) {
            dy = -(bbHeight + margin);
        } else {
            dy = 0.0D;
        }
        double dz = stepZ != 0 ? stepZ * (bbWidth * 0.5D + margin) : 0.0D;
        return new double[]{dx, dy, dz};
    }
}