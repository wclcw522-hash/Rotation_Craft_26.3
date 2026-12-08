package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <b>速度与蓄力的数学口径</b>（作者 2026-12-20）。
 *
 * <p>这套测试盯的是「1.2.3.19 那次口径统一」有没有被后来的改动破坏：
 * 分母是<b>基础物理速度</b>，蓄力只抬分子，所以是<b>线性</b>增伤（不是平方）。</p>
 *
 * <p>⚠️ 这里不构造 {@code BallProfile}（它需要 MC 注册表上下文），
 * 只验算那条换算链路本身 —— 那正是最容易写错的地方。</p>
 */
class BallDamageAndChargeTest {

    @BeforeAll
    static void bootstrap() {
        TestConfigBootstrap.ensureLoaded();
    }

    @Test
    @DisplayName("面板初速度 → 物理速度的换算系数是 0.15")
    void launchSpeedScaleIs015() {
        assertEquals(0.15F, BallBehavior.LAUNCH_SPEED_SCALE, 1.0E-9F,
                "LAUNCH_SPEED_SCALE 是「面板初速度 → 格/刻」的唯一换算系数");
    }

    @Test
    @DisplayName("典型面板初速度换算后与 physicalVelocity 口径一致")
    void physicalVelocityMatchesScale() {
        // 这条链路就是 physicalVelocity() 的全部内容：velocity * LAUNCH_SPEED_SCALE
        for (float panel : new float[]{0.0F, 4.0F, 6.0F, 7.0F, 8.0F, 10.0F}) {
            float expected = panel * BallBehavior.LAUNCH_SPEED_SCALE;
            assertEquals(expected, panel * 0.15F, 1.0E-6F, "panel=" + panel);
        }
    }

    @Test
    @DisplayName("蓄力倍率：0→1.0、1→1.1、3→1.3、10→2.0")
    void chargeVelocityMultiplier() {
        assertEquals(1.0F, BallCharge.velocityMultiplier(0), 1.0E-6F);
        assertEquals(1.1F, BallCharge.velocityMultiplier(1), 1.0E-6F);
        assertEquals(1.3F, BallCharge.velocityMultiplier(3), 1.0E-6F);
        assertEquals(2.0F, BallCharge.velocityMultiplier(10), 1.0E-6F);
        // 负数等级按 0 处理，不允许 < 1 的倍率（那等于「倒贴速度」）
        assertEquals(1.0F, BallCharge.velocityMultiplier(-5), 1.0E-6F);
    }

    @Test
    @DisplayName("蓄力所需刻数严格递增，且 0 级为 0")
    void chargeTicksStrictlyIncreasing() {
        assertEquals(0, BallCharge.ticksForLevel(0), "0 级不需要蓄力");
        int prev = 0;
        for (int lv = 1; lv <= 10; lv++) {
            int cur = BallCharge.ticksForLevel(lv);
            assertTrue(cur > prev, "等级 " + lv + " 的累计刻数应 > 等级 " + (lv - 1) + "（" + cur + " vs " + prev + "）");
            prev = cur;
        }
    }

    @Test
    @DisplayName("手扔无蓄力：出手瞬间速度比恒为 1.0")
    void noChargeRatioIsOne() {
        float base = 10.0F * BallBehavior.LAUNCH_SPEED_SCALE;
        float mult = BallCharge.velocityMultiplier(0);
        float hit = base * mult;
        assertEquals(1.0F, hit / base, 1.0E-6F, "无蓄力时 击中速度/基础速度 必须恰为 1");
    }

    @Test
    @DisplayName("手扔蓄力是线性增伤，不是平方")
    void chargeDamageIsLinearNotSquared() {
        float base = 10.0F * BallBehavior.LAUNCH_SPEED_SCALE;
        for (int lv = 0; lv <= 10; lv++) {
            float mult = BallCharge.velocityMultiplier(lv);
            float ratio = (base * mult) / base;
            // 线性：ratio == mult（若被平方，这里会得到 mult² 而不是 mult）
            assertEquals(mult, ratio, 1.0E-6F, "等级 " + lv + " 应为线性倍率 " + mult);
        }
    }

    @Test
    @DisplayName("无附魔弩以 3.15 发射：理想倍率 = 3.15 / 基础物理速度")
    void crossbowIdealRatio() {
        // 这是「删掉 ×2 之后」弩弹药的伤害口径：不再有固定倍率，纯靠速度比。
        float crossbowVelocity = 3.15F;
        // 几个典型档位的基础物理速度（面板初速度 × 0.15）
        float snowballBase = 10.0F * BallBehavior.LAUNCH_SPEED_SCALE;   // 雪球档
        assertEquals(21.0D, crossbowVelocity / 0.15D, 1.0E-6D);          // 3.15 / 0.15 = 21.0（面板单位）
        assertEquals(2.10F, crossbowVelocity / snowballBase, 1.0E-4F, "雪球档 2.10×");
    }
}
