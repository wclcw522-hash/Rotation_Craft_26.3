package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 末影珍珠苦力怕专属机制 —— 纯逻辑单测（作者 2026-12-16）。
 */
class PearlCreeperLogicTest {

    @Test
    @DisplayName("苦力怕可正常接收原版末影珍珠：掉落球拆单只拿 1 颗")
    void creeperTakesOneFromDroppedStack() {
        assertEquals(1, BallMobAI.droppedPickSingleCount(64), "一组 64 颗只拿 1 颗");
        assertEquals(1, BallMobAI.droppedPickSingleCount(2), "2 颗只拿 1 颗");
        assertEquals(1, BallMobAI.droppedPickSingleCount(1));
        assertEquals(0, BallMobAI.droppedPickSingleCount(0));
        // 苦力怕 + 原版末影珍珠不再被过滤
        assertTrue(BallMobAI.isCollectibleBallState(true, false, false, false, false, false, false));
    }

    @Test
    @DisplayName("原版末影珍珠走专属分支；带珍珠组件的组合球走普通分支")
    void pearlHoldDispatch() {
        assertTrue(CreeperBallBehavior.isPearlCreeperHold(true, true), "原版末影珍珠");
        assertFalse(CreeperBallBehavior.isPearlCreeperHold(true, false), "组合球走普通持球分支");
        assertFalse(CreeperBallBehavior.isPearlCreeperHold(false, true), "手里没球");
    }

    @Test
    @DisplayName("冻结等待超时：>100 刻算超时，=100 刻不算")
    void pearlWaitTimeout() {
        assertFalse(CreeperBallBehavior.pearlWaitExpired(0, 0));
        assertFalse(CreeperBallBehavior.pearlWaitExpired(100, 0));
        assertTrue(CreeperBallBehavior.pearlWaitExpired(101, 0));
        assertTrue(CreeperBallBehavior.pearlWaitExpired(1000, 800));
        assertFalse(CreeperBallBehavior.pearlWaitExpired(500, 450));
    }
}