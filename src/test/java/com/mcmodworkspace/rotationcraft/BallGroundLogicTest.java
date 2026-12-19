package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 球体地面支撑面 / 撞面法线推离 —— 纯逻辑单测（作者 2026-12-17）。
 */
class BallGroundLogicTest {

    private static BallGroundLogic.Box2DTop top(double minX, double minZ, double maxX, double maxZ, double topY) {
        return new BallGroundLogic.Box2DTop(minX, minZ, maxX, maxZ, topY);
    }

    @Test
    @DisplayName("完整方块顶面：贴地 1.0 + GROUND_CLEARANCE 时必须找到 topY = 1.0（静止抖动死循环回归）")
    void fullBlockTop() {
        List<BallGroundLogic.Box2DTop> boxes = List.of(top(0, 0, 1, 1, 1.0D));
        double footY = 1.0D + BallGroundLogic.GROUND_CLEARANCE;
        // 反复查询，结果必须恒定，绝不有时找到有时找不到
        for (int i = 0; i < 5; i++) {
            assertEquals(1.0D, BallGroundLogic.findBestSupportTopY(0.0D, 0.0D, 0.5D, 0.5D, footY, boxes));
        }
    }

    @Test
    @DisplayName("金球放大 2 倍碰撞箱（width = 1.0）：贴地 1.002 同样找到 topY = 1.0，绝不浮空半格")
    void hugeBallTop() {
        List<BallGroundLogic.Box2DTop> boxes = List.of(top(0, 0, 1, 1, 1.0D));
        double footY = 1.0D + BallGroundLogic.GROUND_CLEARANCE;
        assertEquals(1.0D, BallGroundLogic.findBestSupportTopY(0.0D, 0.0D, 1.0D, 1.0D, footY, boxes));
    }

    @Test
    @DisplayName("矮方块系列：灵魂沙 0.875 / 耕地·草径 0.9375 / 下半砖 0.5 / 地毯 0.0625 均精准返回顶面")
    void shortBlockTops() {
        double[] tops = {0.875D, 0.9375D, 0.5D, 0.0625D};
        for (double topY : tops) {
            List<BallGroundLogic.Box2DTop> boxes = List.of(top(0, 0, 1, 1, topY));
            double footY = topY + BallGroundLogic.GROUND_CLEARANCE;
            assertEquals(topY, BallGroundLogic.findBestSupportTopY(0.0D, 0.0D, 0.5D, 0.5D, footY, boxes),
                    "矮方块顶面 " + topY + " 必须被识别");
        }
    }

    @Test
    @DisplayName("相对下方漏斗的透吸边界：灵魂沙/耕地 < 1.0，完整方块 > 1.0")
    void hopperPassThroughBoundary() {
        double sandFoot = 0.875D + BallGroundLogic.GROUND_CLEARANCE;
        double farmFoot = 0.9375D + BallGroundLogic.GROUND_CLEARANCE;
        double fullFoot = 1.0D + BallGroundLogic.GROUND_CLEARANCE;
        assertTrue(sandFoot < 1.0D, "灵魂沙停球高度必须 < 1.0（相对下方漏斗 < 2.0 ⇒ 透吸）");
        assertTrue(farmFoot < 1.0D, "耕地停球高度必须 < 1.0（相对下方漏斗 < 2.0 ⇒ 透吸）");
        assertTrue(fullFoot > 1.0D, "完整方块停球高度必须 > 1.0（相对下方漏斗 > 2.0 ⇒ 不透吸）");
    }

    @Test
    @DisplayName("漏斗多子盒：碗沿踩住 1.0；碗中央只有底板 → NaN；碗底只返回 0.6875 不被侧壁吸上去")
    void hopperMultiBox() {
        // 底板（全域）+ 四周碗沿（仅边缘一圈，高 1.0）
        List<BallGroundLogic.Box2DTop> hopperBoxes = List.of(
                top(0.0D, 0.0D, 1.0D, 1.0D, 0.6875D),
                top(0.0D, 0.0D, 0.125D, 1.0D, 1.0D),
                top(0.875D, 0.0D, 1.0D, 1.0D, 1.0D),
                top(0.0D, 0.0D, 1.0D, 0.125D, 1.0D),
                top(0.0D, 0.875D, 1.0D, 1.0D, 1.0D));

        // ① 球在碗沿上方（footY = 1.002），水平覆盖左侧碗沿 → 踩住碗沿 1.0
        assertEquals(1.0D, BallGroundLogic.findBestSupportTopY(0.0D, 0.3D, 0.5D, 0.8D, 1.002D, hopperBoxes));
        // ② 球滚到漏斗正中央脱离四壁（footY = 1.002，仅覆盖底板 0.6875）→ NaN
        assertTrue(Double.isNaN(BallGroundLogic.findBestSupportTopY(0.3D, 0.3D, 0.7D, 0.7D, 1.002D, hopperBoxes)),
                "碗中央只有 0.6875 底板 → 在窗口外 → 必须 NaN（自然掉进碗里）");
        // ③ 球落到碗底（footY = 0.6895，同时邻接高 1.0 的四壁）→ 只返回底板 0.6875，绝不被侧壁吸上去
        assertEquals(0.6875D, BallGroundLogic.findBestSupportTopY(0.0D, 0.3D, 0.5D, 0.8D, 0.6895D, hopperBoxes));
    }

    @Test
    @DisplayName("侧墙/台阶不误吸：紧贴高 1.0 墙面且脚下悬空时返回 NaN；仅在边界外贴时不误判相交")
    void wallNotSupporting() {
        List<BallGroundLogic.Box2DTop> wall = List.of(top(0.0D, 0.0D, 0.125D, 1.0D, 1.0D));
        // 脚下悬空在 1.2 高度，水平紧贴墙面 → 高 1.0 的墙顶不在窗口 [1.12, 1.26] → NaN
        assertTrue(Double.isNaN(BallGroundLogic.findBestSupportTopY(0.125D, 0.3D, 0.625D, 0.8D, 1.2D, wall)));
        // 仅在边界上刚好接触（ballMinX == boxMaxX）→ 严格相交为 false
        assertTrue(Double.isNaN(BallGroundLogic.findBestSupportTopY(0.125D, 0.3D, 0.625D, 0.8D, 1.002D, wall)));
        // 空列表 → NaN
        assertTrue(Double.isNaN(BallGroundLogic.findBestSupportTopY(0.0D, 0.0D, 0.5D, 0.5D, 1.002D, List.of())));
    }

    @Test
    @DisplayName("faceNudge 坐标系：UP 只推 +margin；DOWN 推 -(bbHeight+margin)；水平推 ±(bbWidth*0.5+margin)")
    void faceNudgeCoordinates() {
        double margin = 0.02D;
        double w = 0.5D;
        double h = 0.5D;
        double[] up = BallGroundLogic.faceNudge(0, 1, 0, w, h, margin);
        assertEquals(0.0D, up[0], 1.0E-12D);
        assertEquals(margin, up[1], 1.0E-12D, "撞地面只推 margin，绝不加 bbHeight*0.5");
        assertEquals(0.0D, up[2], 1.0E-12D);

        double[] down = BallGroundLogic.faceNudge(0, -1, 0, w, h, margin);
        assertEquals(-(h + margin), down[1], 1.0E-12D, "撞天花板推 -(bbHeight+margin)");
        assertEquals(0.0D, down[0], 1.0E-12D);

        double[] east = BallGroundLogic.faceNudge(1, 0, 0, w, h, margin);
        assertEquals(w * 0.5D + margin, east[0], 1.0E-12D);
        assertEquals(0.0D, east[1], 1.0E-12D);

        double[] west = BallGroundLogic.faceNudge(-1, 0, 0, w, h, margin);
        assertEquals(-(w * 0.5D + margin), west[0], 1.0E-12D);

        double[] south = BallGroundLogic.faceNudge(0, 0, 1, w, h, margin);
        assertEquals(w * 0.5D + margin, south[2], 1.0E-12D);
        assertEquals(0.0D, south[1], 1.0E-12D);

        double[] north = BallGroundLogic.faceNudge(0, 0, -1, w, h, margin);
        assertEquals(-(w * 0.5D + margin), north[2], 1.0E-12D);
    }
    // ============================================================
    //  contactSafeCandidates（作者 2026-12-18：尖啸落点 / 撞墙安全退墙）
    // ============================================================

    @Test
    @DisplayName("撞四个水平侧墙：普通球 0.5×0.5 与 2 倍大金球 1.0×1.0 首选候选整颗碰撞箱严格在墙外")
    void contactSafeHorizontalWalls() {
        double m = 0.02D;
        double[] sizes = {0.5D, 1.0D};
        // WEST（stepX=-1，球从西侧撞 x=10 的墙）
        for (double s : sizes) {
            List<double[]> c = BallGroundLogic.contactSafeCandidates(10, 1, 1, 1, 0, 0, -1, 0, 0, s, s, m);
            double[] p = c.get(0);
            assertTrue(p[0] + s * 0.5D <= 10.0D - m + 1.0E-9D,
                    "WEST: 球 maxX 必须 <= 10-margin（size=" + s + "）");
        }
        // EAST（stepX=+1，球从东侧撞）
        for (double s : sizes) {
            List<double[]> c = BallGroundLogic.contactSafeCandidates(10, 1, 1, -1, 0, 0, 1, 0, 0, s, s, m);
            double[] p = c.get(0);
            assertTrue(p[0] - s * 0.5D >= 10.0D + m - 1.0E-9D,
                    "EAST: 球 minX 必须 >= 10+margin（size=" + s + "）");
        }
        // NORTH（stepZ=-1）
        for (double s : sizes) {
            List<double[]> c = BallGroundLogic.contactSafeCandidates(1, 1, 10, 0, 0, 1, 0, 0, -1, s, s, m);
            double[] p = c.get(0);
            assertTrue(p[2] + s * 0.5D <= 10.0D - m + 1.0E-9D,
                    "NORTH: 球 maxZ 必须 <= 10-margin（size=" + s + "）");
        }
        // SOUTH（stepZ=+1）
        for (double s : sizes) {
            List<double[]> c = BallGroundLogic.contactSafeCandidates(1, 1, 10, 0, 0, -1, 0, 0, 1, s, s, m);
            double[] p = c.get(0);
            assertTrue(p[2] - s * 0.5D >= 10.0D + m - 1.0E-9D,
                    "SOUTH: 球 minZ 必须 >= 10+margin（size=" + s + "）");
        }
    }

    @Test
    @DisplayName("撞天花板（DOWN）：首选点顶面 <= 5.0 - margin")
    void contactSafeCeiling() {
        double m = 0.02D;
        double h = 0.5D;
        List<double[]> c = BallGroundLogic.contactSafeCandidates(2, 5, 2, 0, 1, 0, 0, -1, 0, 0.5D, h, m);
        double[] p = c.get(0);
        assertTrue(p[1] + h <= 5.0D - m + 1.0E-9D, "天花板: candY + bbHeight 必须 <= 5-margin");
    }

    @Test
    @DisplayName("撞地面（UP）：首选点底面 >= 1.0 + margin（不额外抬高半颗球）")
    void contactSafeFloor() {
        double m = 0.02D;
        List<double[]> c = BallGroundLogic.contactSafeCandidates(2, 1, 2, 0, -1, 0, 0, 1, 0, 0.5D, 0.5D, m);
        double[] p = c.get(0);
        assertTrue(p[1] >= 1.0D + m - 1.0E-9D, "地面: 底面 candY 必须 >= 1+margin");
        assertEquals(1.0D + m, p[1], 1.0E-9D, "撞地面只推 margin，绝不额外加半个球高");
    }

    @Test
    @DisplayName("斜射凹墙角：后续退回候选点距离命中点严格递增且方向与入射方向相反")
    void contactSafeCornerRetreat() {
        double m = 0.02D;
        // 无碰撞面法线：全部候选都是 -u 阶梯退回点
        List<double[]> c = BallGroundLogic.contactSafeCandidates(10, 2, 10, 1, 0, 1, 0, 0, 0, 0.5D, 0.5D, m);
        assertEquals(3, c.size(), "无面 + 有效入射方向 → 3 级退回候选");
        double prevDist = -1;
        for (double[] p : c) {
            double dist = Math.sqrt((p[0] - 10) * (p[0] - 10) + (p[1] - 2) * (p[1] - 2) + (p[2] - 10) * (p[2] - 10));
            assertTrue(dist > prevDist, "候选距离必须严格递增");
            prevDist = dist;
            // 方向必须与入射方向 (1,0,1) 相反：点积 < 0
            double dot = (p[0] - 10) * 1.0D + (p[2] - 10) * 1.0D;
            assertTrue(dot < 0, "退回方向必须与入射方向相反");
        }
        // 有面：首选是面法线点，后面 3 个是阶梯退回点
        List<double[]> withFace = BallGroundLogic.contactSafeCandidates(10, 2, 10, 1, 0, 1, -1, 0, 0, 0.5D, 0.5D, m);
        assertEquals(4, withFace.size(), "有面 + 有效入射方向 → 1 个首选 + 3 级退回");
        double d1 = dist(withFace.get(1), 10, 2, 10);
        double d2 = dist(withFace.get(2), 10, 2, 10);
        double d3 = dist(withFace.get(3), 10, 2, 10);
        assertTrue(d1 < d2 && d2 < d3, "退回候选距离必须严格递增");
    }

    @Test
    @DisplayName("无面且无有效方向：兜底只返回原始命中点")
    void contactSafeFallback() {
        List<double[]> c = BallGroundLogic.contactSafeCandidates(3, 4, 5, 0, 0, 0, 0, 0, 0, 0.5D, 0.5D, 0.02D);
        assertEquals(1, c.size());
        assertEquals(3.0D, c.get(0)[0], 1.0E-12D);
        assertEquals(4.0D, c.get(0)[1], 1.0E-12D);
        assertEquals(5.0D, c.get(0)[2], 1.0E-12D);
    }

    private static double dist(double[] p, double x, double y, double z) {
        return Math.sqrt((p[0] - x) * (p[0] - x) + (p[1] - y) * (p[1] - y) + (p[2] - z) * (p[2] - z));
    }
}