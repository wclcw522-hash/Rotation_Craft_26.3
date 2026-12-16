package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 史莱姆近战护栏 + 【好样的布鲁斯】判定 —— 纯逻辑单测（作者 2026-12-17）。
 */
class SlimeAndBruceLogicTest {

    @Test
    @DisplayName("史莱姆特效冷却闸门：冷却期内拦截，满 10 刻后放行")
    void slimeTraitCooldownGate() {
        long now = 1000L;
        long readyAt = now + MobBallSpecials.SLIME_TRAIT_COOLDOWN_TICKS;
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
    @DisplayName("好样的布鲁斯：耐久上限 ≤ 20 且将碎通过；非将碎 / 上限 > 20 / 不坚固 / 永久坚固均不通过")
    void attaboyBruceLogic() {
        assertTrue(DogBallBehavior.shouldAwardAttaboyBruceFor(20, true), "上限 20 + 将碎 → 通过");
        assertTrue(DogBallBehavior.shouldAwardAttaboyBruceFor(1, true), "上限 1 + 将碎 → 通过");
        assertFalse(DogBallBehavior.shouldAwardAttaboyBruceFor(20, false), "非将碎 → 不通过");
        assertFalse(DogBallBehavior.shouldAwardAttaboyBruceFor(21, true), "上限 > 20 → 不通过");
        assertFalse(DogBallBehavior.shouldAwardAttaboyBruceFor(0, true), "不坚固（0）→ 不通过");
        assertFalse(DogBallBehavior.shouldAwardAttaboyBruceFor(-1, true), "永久坚固（-1）→ 不通过");
    }
}