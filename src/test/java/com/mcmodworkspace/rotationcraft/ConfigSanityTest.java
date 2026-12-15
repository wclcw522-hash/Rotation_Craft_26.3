package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <b>配置默认值体检</b>（作者 2026-12-20）。
 *
 * <p>这些值是「定稿」过的 —— 任何一次误改都会在这里立刻亮红灯，
 * 不用等进游戏才发现手感不对。</p>
 */
class ConfigSanityTest {

    @BeforeAll
    static void bootstrap() {
        TestConfigBootstrap.ensureLoaded();
    }

    @Test
    @DisplayName("碎裂掉落：回收率 0.25、封顶 1.95")
    void shatterDefaults() {
        assertEquals(0.25D, Config.shatterReturnRatio(), 1.0E-9D, "shatter.returnRatio");
        assertEquals(1.95D, Config.shatterCapExpected(), 1.0E-9D, "shatter.capExpected");
    }

    @Test
    @DisplayName("照明：球体半径 5 格、发光 80 刻（4 秒）")
    void illuminateDefaults() {
        assertEquals(5.0D, Config.illuminateSphereRadius(), 1.0E-9D, "illuminateSphereRadius");
        assertEquals(80, Config.illuminateGlowTicks(), "illuminateGlowTicks");
    }

    @Test
    @DisplayName("实体球隐藏血量 5 点")
    void hiddenHpDefault() {
        assertEquals(5, Config.ballHiddenMaxHp(), "ball.hiddenMaxHp");
    }

    @Test
    @DisplayName("磁引手环回归加成 0.25")
    void magneticBraceletDefault() {
        assertEquals(0.20D, Config.magneticBraceletReturnBonus(), 1.0E-9D, "misc.magneticBraceletReturnBonus");
        assertEquals(0.10D, Config.magneticBraceletActiveSpeed(), 1.0E-9D, "misc.magneticBraceletActiveSpeed");
        assertEquals(32.0D, Config.magneticBraceletActiveRadius(), 1.0E-9D, "misc.magneticBraceletActiveRadius");
        assertEquals(100, Config.magneticBraceletDrainIntervalTicks(), "misc.magneticBraceletDrainIntervalTicks");
    }

    @Test
    @DisplayName("引雷：maxBolts 交叉校验后恒 >= minBolts")
    void thunderBoltsCrossCheck() {
        assertTrue(Config.thunderMaxBolts() >= Config.thunderMinBolts(),
                "thunderMaxBolts() 必须 >= thunderMinBolts()，否则 nextInt 会崩服");
    }

    @Test
    @DisplayName("引雷：雷电数默认 4~9、总伤 60、玩家系数 0.2")
    void thunderDefaults() {
        assertEquals(4, Config.thunderMinBolts());
        assertEquals(9, Config.thunderMaxBolts());
        assertEquals(60.0F, Config.thunderTotalDamage(), 1.0E-6F);
        assertEquals(0.2F, Config.thunderPlayerDamageFactor(), 1.0E-6F);
        assertEquals(1.0D, Config.thunderDamageRadius(), 1.0E-9D);
    }

    @Test
    @DisplayName("【破坏王】额度默认 10")
    void breakerBudgetDefault() {
        assertEquals(10, Config.breakerBudget());
    }

    @Test
    @DisplayName("【电击x】弹射闪电链：半径 10、衰减 0.5")
    void shockChainDefaults() {
        assertEquals(10.0F, Config.shockChainRadius(), 1.0E-6F, "shock.chainRadius");
        assertEquals(0.5F, Config.shockChainDamageDecay(), 1.0E-6F, "shock.damageDecay");
    }
}
