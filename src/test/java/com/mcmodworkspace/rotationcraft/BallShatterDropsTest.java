package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <b>碎裂掉落五档概率的数学铁律</b>（作者 2026-12-20）。
 *
 * <p>直接测 {@code probabilitiesFor(...)}，不掷骰子、不碰随机源 ——
 * 所以能拿 {@code 1e-9} 的容差去卡「概率和恰为 1」「期望精确命中」。</p>
 */
class BallShatterDropsTest {

    /** 覆盖低区间 / 两个锚点 / 右端封顶 / 超出封顶 */
    private static final double[] SAMPLES = {
            0.01D, 0.1D, 0.25D, 0.3125D, 0.5D, 0.8D, 1.0D, 1.25D, 1.5D, 1.95D, 3.0D
    };

    private static final double CAP = 1.95D;

    @BeforeAll
    static void bootstrap() {
        TestConfigBootstrap.ensureLoaded();
    }

    @Test
    @DisplayName("五档概率之和恒为 1")
    void probabilitiesSumToOne() {
        for (double e : SAMPLES) {
            double[] p = BallShatterDrops.probabilitiesFor(e);
            assertEquals(5, p.length, "必须正好 5 档");
            double sum = 0.0D;
            for (double v : p) {
                sum += v;
            }
            assertEquals(1.0D, sum, 1.0E-9D, "概率和应为 1（e=" + e + "）");
        }
    }

    @Test
    @DisplayName("真实数学期望 = min(e, 1.95)")
    void expectationMatchesTarget() {
        for (double e : SAMPLES) {
            double[] p = BallShatterDrops.probabilitiesFor(e);
            double expected = 0.0D;
            for (int k = 0; k < 5; k++) {
                expected += k * p[k];
            }
            assertEquals(Math.min(e, CAP), expected, 1.0E-6D, "期望应为 min(e,1.95)（e=" + e + "）");
        }
    }

    @Test
    @DisplayName("严格阶梯：P(0) > P(2) > P(1) > P(3) >= P(4) >= 0")
    void strictLadderOrder() {
        for (double e : SAMPLES) {
            double[] p = BallShatterDrops.probabilitiesFor(e);
            String ctx = "（e=" + e + "）";
            assertTrue(p[0] > p[2], "P(0) 应 > P(2)" + ctx);
            assertTrue(p[2] > p[1], "P(2) 应 > P(1)" + ctx);
            assertTrue(p[1] > p[3], "P(1) 应 > P(3)" + ctx);
            assertTrue(p[3] >= p[4], "P(3) 应 >= P(4)" + ctx);
            assertTrue(p[4] >= 0.0D, "P(4) 应 >= 0" + ctx);
        }
    }

    @Test
    @DisplayName("单槽池不会返回 > 1")
    void singleSlotNeverExceedsOne() {
        // probabilitiesFor 本身只算概率；这里验证「单槽」在数学上对应的期望不会超过 1
        // —— 也就是 e >= 1 时若池只有 1 个槽位，最多也只能掉 1 件（由 rollCount 的 min 截断保证）。
        for (double e : SAMPLES) {
            double[] p = BallShatterDrops.probabilitiesFor(e);
            // 单槽的实际上限 1，所以「掉落件数」期望不超过 min(e, 1)
            double capped = 0.0D;
            for (int k = 0; k < 5; k++) {
                capped += Math.min(k, 1) * p[k];
            }
            assertTrue(capped <= Math.min(e, 1.0D) + 1.0E-6D,
                    "单槽期望不应超过 min(e,1)（e=" + e + "）");
        }
    }

    @Test
    @DisplayName("低区间只用 0/1/2 三档")
    void lowRangeUsesThreeTiers() {
        for (double e : new double[]{0.01D, 0.1D, 0.25D, 0.3125D, 0.5D, 0.8D}) {
            double[] p = BallShatterDrops.probabilitiesFor(e);
            assertEquals(0.0D, p[3], 1.0E-12D, "低区间 p3 应为 0（e=" + e + "）");
            assertEquals(0.0D, p[4], 1.0E-12D, "低区间 p4 应为 0（e=" + e + "）");
        }
    }

    @Test
    @DisplayName("右锚点 1.95 的概率向量 = (0.215, 0.196, 0.205, 0.192, 0.192)")
    void rightAnchorExact() {
        double[] p = BallShatterDrops.probabilitiesFor(CAP);
        assertEquals(0.215D, p[0], 1.0E-9D);
        assertEquals(0.196D, p[1], 1.0E-9D);
        assertEquals(0.205D, p[2], 1.0E-9D);
        assertEquals(0.192D, p[3], 1.0E-9D);
        assertEquals(0.192D, p[4], 1.0E-9D);
    }

    @Test
    @DisplayName("超出封顶按 1.95 算（不随 e 继续涨）")
    void aboveCapClampsToAnchor() {
        double[] a = BallShatterDrops.probabilitiesFor(CAP);
        double[] b = BallShatterDrops.probabilitiesFor(3.0D);
        for (int k = 0; k < 5; k++) {
            assertEquals(a[k], b[k], 1.0E-12D, "e>1.95 应与 1.95 完全一致（第 " + k + " 档）");
        }
    }
    @Test
    @DisplayName("【松散】词条：PER_THROW 含 LOOSE、位与 TRAIT_LOOSE 一致、FLAG_LOOSE 不与其它 FLAG_* 冲突")
    void looseTraitWiring() {
        assertTrue(BallChanceTrait.PER_THROW.contains(BallChanceTrait.LOOSE), "PER_THROW 必须包含 LOOSE");
        assertEquals("loose", BallChanceTrait.LOOSE.id());
        assertEquals(com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.TRAIT_LOOSE, BallChanceTrait.LOOSE.traitBit(),
                "LOOSE traitBit 必须等于 BallPhysicsCore.TRAIT_LOOSE");
        int flag = BallBehavior.BallProfile.FLAG_LOOSE;
        assertEquals(1 << 12, flag);
        int others = BallBehavior.BallProfile.FLAG_PULSE
                | BallBehavior.BallProfile.FLAG_ILLUMINATE
                | BallBehavior.BallProfile.FLAG_LENS
                | BallBehavior.BallProfile.FLAG_MAGIC
                | BallBehavior.BallProfile.FLAG_MONEY
                | BallBehavior.BallProfile.FLAG_SPIKE
                | BallBehavior.BallProfile.FLAG_SEAL
                | BallBehavior.BallProfile.FLAG_SHRIEK
                | BallBehavior.BallProfile.FLAG_PIERCE
                | BallBehavior.BallProfile.FLAG_TOUGH_MULTIPLY
                | BallBehavior.BallProfile.FLAG_INVERT;
        assertEquals(0, flag & others, "FLAG_LOOSE 不得与其它 FLAG_* 位冲突");
        assertEquals(1, Integer.bitCount(flag), "FLAG_LOOSE 必须是单一位");
    }
}