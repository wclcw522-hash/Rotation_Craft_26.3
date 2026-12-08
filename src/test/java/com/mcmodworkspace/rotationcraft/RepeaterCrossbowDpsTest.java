package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <b>诸葛连弩 / 快速装填的 DPS 数学</b>（作者 2026-12-20）。
 *
 * <p>盯三件事：</p>
 * <ol>
 *   <li>两条附魔并存时，装填刻数都是正整数（不会出现 0 刻瞬发）；</li>
 *   <li>【诸葛连弩】等级越高，<b>理论 DPS 仍单调上升</b> —— 减伤是代价，不是负收益；</li>
 *   <li>【强弩】【极速】【轻盈】的倍率没有被误改。</li>
 * </ol>
 */
class RepeaterCrossbowDpsTest {

    @BeforeAll
    static void bootstrap() {
        TestConfigBootstrap.ensureLoaded();
    }

    @Test
    @DisplayName("combinedChargeTicks 在 Q,R ∈ [0..3] 全表都是正整数")
    void combinedChargeTicksAlwaysPositive() {
        for (int q = 0; q <= 3; q++) {
            for (int r = 0; r <= 3; r++) {
                int ticks = ModEnchantments.combinedChargeTicks(q, r);
                assertTrue(ticks >= ModEnchantments.MIN_CHARGE_TICKS,
                        "Q=" + q + " R=" + r + " 的刻数应 >= " + ModEnchantments.MIN_CHARGE_TICKS + "，实际 " + ticks);
            }
        }
    }

    @Test
    @DisplayName("满配 Q=3,R=3 恒为 5 刻")
    void fullConfigIsFiveTicks() {
        assertEquals(5, ModEnchantments.combinedChargeTicks(3, 3),
                "满配应为 1.25 × 0.4 × 0.55 = 0.275 秒 → 5 刻");
    }

    @Test
    @DisplayName("repeaterDamageFactor：0..3 级为 1.0 / 0.9 / 0.8 / 0.7")
    void repeaterDamageFactorValues() {
        assertEquals(1.0F, ModEnchantments.repeaterDamageFactor(0), 1.0E-6F);
        assertEquals(0.9F, ModEnchantments.repeaterDamageFactor(1), 1.0E-6F);
        assertEquals(0.8F, ModEnchantments.repeaterDamageFactor(2), 1.0E-6F);
        assertEquals(0.7F, ModEnchantments.repeaterDamageFactor(3), 1.0E-6F);
    }

    @Test
    @DisplayName("repeaterDamageFactor 超大等级被夹到 >= 0（不会变成负伤害）")
    void repeaterDamageFactorNeverNegative() {
        for (int lv : new int[]{4, 10, 50, 1000}) {
            assertTrue(ModEnchantments.repeaterDamageFactor(lv) >= 0.0F,
                    "等级 " + lv + " 的伤害倍率不应为负数");
        }
    }

    @Test
    @DisplayName("理论 DPS 随诸葛连弩等级严格单调上升")
    void dpsStrictlyIncreasesWithRepeaterLevel() {
        for (int q = 0; q <= 3; q++) {
            double prevDps = -1.0D;
            for (int r = 0; r <= 3; r++) {
                int ticks = ModEnchantments.combinedChargeTicks(q, r);
                double dps = (20.0D / ticks) * ModEnchantments.repeaterDamageFactor(r);
                assertTrue(dps > prevDps,
                        "Q=" + q + "：R=" + r + " 的 DPS " + dps + " 应 > 上一级 " + prevDps);
                prevDps = dps;
            }
        }
    }

    @Test
    @DisplayName("【强弩】倍率：无附魔 1.0，且随等级严格上升")
    void launchMultiplierMonotonic() {
        assertEquals(1.0F, ModEnchantments.launchMultiplier(0), 1.0E-6F);
        float prev = 1.0F;
        for (int lv = 1; lv <= 3; lv++) {
            float cur = ModEnchantments.launchMultiplier(lv);
            assertTrue(cur > prev, "强弩 " + lv + " 级倍率应大于 " + (lv - 1) + " 级");
            prev = cur;
        }
    }

    @Test
    @DisplayName("【极速】倍率：无附魔 1.0、一级 1.10、五级 1.70")
    void swiftnessMultiplierValues() {
        assertEquals(1.0F, ModEnchantments.swiftnessMultiplier(0), 1.0E-6F);
        assertEquals(1.10F, ModEnchantments.swiftnessMultiplier(1), 1.0E-6F);
        assertEquals(1.70F, ModEnchantments.swiftnessMultiplier(5), 1.0E-6F);
    }

    @Test
    @DisplayName("【轻盈】重量减半向上取整，且不低于 1")
    void lightnessWeightRoundsUp() {
        assertEquals(3, ModEnchantments.lightnessWeight(5), "5 → 3（向上取整）");
        assertEquals(1, ModEnchantments.lightnessWeight(2), "2 → 1");
        assertEquals(1, ModEnchantments.lightnessWeight(1), "1 → 1");
        assertEquals(ModEnchantments.LIGHTNESS_MIN_WEIGHT, ModEnchantments.lightnessWeight(0), "0 → 下限");
        for (int w = 0; w <= 20; w++) {
            assertTrue(ModEnchantments.lightnessWeight(w) >= ModEnchantments.LIGHTNESS_MIN_WEIGHT,
                    "重量 " + w + " 折算后不应低于下限");
        }
    }
}
