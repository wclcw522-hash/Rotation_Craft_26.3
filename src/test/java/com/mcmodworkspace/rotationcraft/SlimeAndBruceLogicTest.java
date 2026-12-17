package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 史莱姆近战护栏 + 【好样的布鲁斯】判定 —— 纯逻辑单测（作者 2026-12-17）。
 */
class SlimeAndBruceLogicTest {

    @BeforeAll
    static void bootstrap() {
        TestConfigBootstrap.ensureLoaded();
    }

    @Test
    @DisplayName("史莱姆特效冷却闸门：冷却期内拦截，满 10 刻后放行")
    void slimeTraitCooldownGate() {
        long now = 1000L;
        long readyAt = now + Config.mobSlimeTraitCooldownTicks();
        assertFalse(MobBallSpecials.slimeTraitReady(now, readyAt), "刚触发 → 冷却中");
        assertFalse(MobBallSpecials.slimeTraitReady(now + 9, readyAt), "9 刻时仍冷却中");
        assertTrue(MobBallSpecials.slimeTraitReady(now + 10, readyAt), "满 10 刻放行");
        assertTrue(MobBallSpecials.slimeTraitReady(now + 11, readyAt), "之后都放行");
        // 从未触发过（Long.MIN_VALUE 哨兵）→ 直接放行
        assertTrue(MobBallSpecials.slimeTraitReady(now, Long.MIN_VALUE));
    }

    @Test
    @DisplayName("BallShockChain 非空安全：null attacker / null ball 不抛 NPE")
    void shockChainNullSafe() {
        assertDoesNotThrow(() -> BallShockChain.triggerFromLiving(null, null, null, 5.0F, 2, false, false));
        assertDoesNotThrow(() -> BallShockChain.trigger(null, null, null, 5.0F, 2));
    }


    @Test
    @DisplayName("狗修球 +20：上限封顶；不坚固 / 永久坚固不越界")
    void computeRepairedToughness() {
        assertEquals(20, DogBallBehavior.computeRepairedToughness(10, 20, 20), "10+20 封顶到 20");
        assertEquals(20, DogBallBehavior.computeRepairedToughness(1, 20, 20), "1+20 封顶到 20");
        assertEquals(30, DogBallBehavior.computeRepairedToughness(10, 99, 20), "10+20=30");
        assertEquals(25, DogBallBehavior.computeRepairedToughness(5, 25, 20), "5+20=25 正好满");
        assertEquals(5, DogBallBehavior.computeRepairedToughness(5, 10, 0), "repair=0 不变");
        assertEquals(10, DogBallBehavior.computeRepairedToughness(10, 10, 20), "已满不加");
        assertEquals(20, DogBallBehavior.computeRepairedToughness(-5, 20, 20), "负数当前值按 0 算");
        assertEquals(0, DogBallBehavior.computeRepairedToughness(5, 0, 20), "不坚固（max=0）原样 0");
        assertEquals(-1, DogBallBehavior.computeRepairedToughness(5, -1, 20), "永久坚固（max=-1）原样 -1");
    }

    @Test
    @DisplayName("好样的布鲁斯：将碎且 +20 修满通过；高耐久未修满 / 非将碎 / 不坚固 / 永久坚固 / repairAmount=0 不通过")
    void attaboyBruceLogic() {
        assertTrue(DogBallBehavior.shouldAwardAttaboyBruceFor(1, 20, 20, true), "剩 1 / 上限 20 + 20 修满 → 通过");
        assertTrue(DogBallBehavior.shouldAwardAttaboyBruceFor(5, 20, 20, true), "剩 5 / 上限 20 → 修满 → 通过");
        assertFalse(DogBallBehavior.shouldAwardAttaboyBruceFor(10, 99, 20, true), "99 剩 10，+20=30 未修满 → 不通过");
        assertFalse(DogBallBehavior.shouldAwardAttaboyBruceFor(1, 20, 20, false), "非将碎 → 不通过");
        assertFalse(DogBallBehavior.shouldAwardAttaboyBruceFor(1, 0, 20, true), "不坚固 → 不通过");
        assertFalse(DogBallBehavior.shouldAwardAttaboyBruceFor(1, -1, 20, true), "永久坚固 → 不通过");
        assertFalse(DogBallBehavior.shouldAwardAttaboyBruceFor(1, 20, 0, true), "repairAmount=0 → 不通过");
    }
    @Test
    @DisplayName("发射器蓄力等级：受球最大等级夹取，0 上限强制 0")
    void dispenserChargeLevel() {
        assertEquals(1, BallDispenserBehavior.resolveChargeLevel(3, 1), "默认 1 级蓄力");
        assertEquals(3, BallDispenserBehavior.resolveChargeLevel(3, 20), "配置超上限 → 夹到 3");
        assertEquals(0, BallDispenserBehavior.resolveChargeLevel(0, 1), "球无蓄力等级 → 0");
        assertEquals(0, BallDispenserBehavior.resolveChargeLevel(3, -5), "配置负数 → 0");
        assertEquals(0, BallDispenserBehavior.resolveChargeLevel(3, 0), "配置 0 → 0");
    }

    @Test
    @DisplayName("发射器来源的球【忠诚】失效")
    void dispenserDisablesLoyalty() {
        assertFalse(BallDispenserBehavior.loyaltyActive(true, true), "发射器 + 带忠诚 → 失效");
        assertTrue(BallDispenserBehavior.loyaltyActive(false, true), "手扔 + 带忠诚 → 生效");
        assertFalse(BallDispenserBehavior.loyaltyActive(false, false), "手扔 + 不带忠诚 → 不生效");
        assertFalse(BallDispenserBehavior.loyaltyActive(true, false), "发射器 + 不带忠诚 → 不生效");
    }
}