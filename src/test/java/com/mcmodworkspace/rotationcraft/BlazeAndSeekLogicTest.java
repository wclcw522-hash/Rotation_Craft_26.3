package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 烈焰人四档攻击流转 + 怪物寻球过滤 / 最近候选 —— 纯逻辑单测（作者 2026-12-16）。
 */
class BlazeAndSeekLogicTest {

    // ===== 烈焰人 =====

    @Test
    @DisplayName("烈焰人四档：0 球放行原版（总共 3 发全烈焰弹）")
    void blazeZeroBalls() {
        assertEquals(3, BallMobAI.blazeBurstShotTotal(0, 3));
        assertTrue(BallMobAI.blazeBurstContinues(0, 0, 3));
    }

    @Test
    @DisplayName("烈焰人四档：1 球 → 1 球 + 补 2 发烈焰弹")
    void blazeOneBall() {
        assertEquals(3, BallMobAI.blazeBurstShotTotal(1, 3));
        assertEquals(2, BallMobAI.blazeBurstShotTotal(1, 3) - 1, "补足 2 发");
        assertTrue(BallMobAI.blazeBurstContinues(0, 1, 3));
        assertTrue(BallMobAI.blazeBurstContinues(0, 2, 3));
        assertFalse(BallMobAI.blazeBurstContinues(0, 3, 3));
    }

    @Test
    @DisplayName("烈焰人四档：2 球 → 2 球 + 补 1 发烈焰弹")
    void blazeTwoBalls() {
        assertEquals(3, BallMobAI.blazeBurstShotTotal(2, 3));
        assertEquals(1, BallMobAI.blazeBurstShotTotal(2, 3) - 2, "补足 1 发");
        assertTrue(BallMobAI.blazeBurstContinues(0, 2, 3));
        assertFalse(BallMobAI.blazeBurstContinues(0, 3, 3));
    }

    @Test
    @DisplayName("烈焰人四档：3~11 球发完即停，不再补烈焰弹")
    void blazeThreeToElevenBalls() {
        for (int balls = 3; balls <= 11; balls++) {
            assertEquals(balls, BallMobAI.blazeBurstShotTotal(balls, 3), "balls=" + balls);
            assertFalse(BallMobAI.blazeBurstContinues(0, balls, 3), "balls=" + balls);
            assertTrue(BallMobAI.blazeBurstContinues(1, balls, 3), "还有球必须继续 balls=" + balls);
        }
    }

    @Test
    @DisplayName("烈焰人四档：12 球过载 —— 达到上限即触发过载，连发 12 颗")
    void blazeTwelveBallsOverload() {
        assertEquals(12, BallMobAI.blazeBurstShotTotal(12, 3));
        assertFalse(BallMobAI.blazeBurstContinues(0, 12, 3));
        assertTrue(BallMobAI.blazeAddToOverload(11, 1, 12));
        assertTrue(BallMobAI.blazeAddToOverload(10, 2, 12));
        assertFalse(BallMobAI.blazeAddToOverload(2, 1, 12));
        assertFalse(BallMobAI.blazeAddToOverload(12, 0, 12));
    }

    @Test
    @DisplayName("掉落物堆叠拆分补满 12 球：剩余数正确")
    void blazeStackSplit() {
        int taken = BallMobAI.blazeAddBallTaken(10, 5, 12);
        assertEquals(2, taken);
        assertEquals(3, 5 - taken);
        assertEquals(0, BallMobAI.blazeAddBallTaken(12, 5, 12));
        assertEquals(12, BallMobAI.blazeAddBallTaken(0, 16, 12));
        assertEquals(1, BallMobAI.blazeAddBallTaken(0, 1, 12));
    }

    // ===== 寻球过滤 / 最近候选 =====

    @Test
    @DisplayName("寻球过滤：排除锤头 / 忠诚球 / 锁定金球 / 自家球 / 死球")
    void seekFilterExcludes() {
        assertTrue(BallMobAI.isCollectibleBallState(true, false, false, false, false, false, false));
        assertFalse(BallMobAI.isCollectibleBallState(true, true, false, false, false, false, false));
        assertFalse(BallMobAI.isCollectibleBallState(true, false, true, false, false, false, false));
        assertFalse(BallMobAI.isCollectibleBallState(true, false, false, true, false, false, false));
        assertFalse(BallMobAI.isCollectibleBallState(true, false, false, false, true, false, false));
        assertFalse(BallMobAI.isCollectibleBallState(false, false, false, false, false, false, false));
    }

    @Test
    @DisplayName("寻球过滤：远距主动寻球排除高速球，近处拾取不排除")
    void seekFilterFastBall() {
        assertFalse(BallMobAI.isCollectibleBallState(true, false, false, false, false, true, true));
        assertTrue(BallMobAI.isCollectibleBallState(true, false, false, false, false, true, false));
    }

    @Test
    @DisplayName("最近候选：第 0 个不可捡球不再卡死，选最近的可捡球")
    void nearestCollectibleSkipsIneligible() {
        List<String> candidates = List.of("锤头", "忠诚球", "远处可捡", "近处可捡");
        String picked = BallMobAI.nearestCollectible(
                candidates,
                s -> s.endsWith("可捡"),
                s -> switch (s) {
                    case "锤头" -> 1.0;
                    case "忠诚球" -> 2.0;
                    case "远处可捡" -> 5.0;
                    default -> 3.0;
                });
        assertEquals("近处可捡", picked);
        assertNull(BallMobAI.nearestCollectible(candidates.subList(0, 2), s -> s.endsWith("可捡"), s -> 1.0));
    }
}