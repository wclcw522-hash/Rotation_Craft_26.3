package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 1.2.3.89：紫水晶【智慧】高速飞行丢锁修复的纯逻辑测试 */
class BallWisdomHelperTest {

    @Test
    @DisplayName("effectiveRelockInterval：低速保持配置值，高速单调缩短至 1，异常参数安全下限 1")
    void relockInterval() {
        assertEquals(10, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveRelockInterval(0.6D, 10, 10.0D));
        assertEquals(10, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveRelockInterval(0.3D, 10, 10.0D));
        assertEquals(2, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveRelockInterval(2.0D, 10, 10.0D));
        assertEquals(1, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveRelockInterval(4.0D, 10, 10.0D));
        assertEquals(1, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveRelockInterval(8.0D, 10, 10.0D));
        assertEquals(2, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveRelockInterval(2.0D, 5, 10.0D));
        assertEquals(10, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveRelockInterval(2.0D, 10, 0.0D));
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveRelockInterval(2.0D, 0, 10.0D) >= 1);
        assertEquals(1, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveRelockInterval(1000.0D, 10, 10.0D));
    }

    @Test
    @DisplayName("pointToSegmentDistanceSqr：高速单刻从 -10 飞到 +10，目标 (0,3,0) 线段距离平方为 9")
    void segmentDistance() {
        double d = com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.pointToSegmentDistanceSqr(
                new Vec3(0.0D, 3.0D, 0.0D),
                new Vec3(-10.0D, 0.0D, 0.0D),
                new Vec3(10.0D, 0.0D, 0.0D));
        assertEquals(9.0D, d, 1.0E-9D);
        // 端点距平方仍是 109（旧版只看端点会漏锁）
        assertEquals(109.0D, new Vec3(0.0D, 3.0D, 0.0D).distanceToSqr(-10.0D, 0.0D, 0.0D), 1.0E-9D);
        // 线段退化：两端点重合等于点距平方
        double deg = com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.pointToSegmentDistanceSqr(
                new Vec3(3.0D, 4.0D, 0.0D),
                new Vec3(0.0D, 0.0D, 0.0D),
                new Vec3(0.0D, 0.0D, 0.0D));
        assertEquals(25.0D, deg, 1.0E-9D);
        // 超出端点时夹到端点
        double beyond = com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.pointToSegmentDistanceSqr(
                new Vec3(20.0D, 0.0D, 0.0D),
                new Vec3(-10.0D, 0.0D, 0.0D),
                new Vec3(10.0D, 0.0D, 0.0D));
        assertEquals(100.0D, beyond, 1.0E-9D);
    }

    @Test
    @DisplayName("effectiveChaseRange：随速度放大并受 max(64,2R) 封顶")
    void chaseRange() {
        assertEquals(15.0D, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveChaseRange(10.0D, 0.0D), 1.0E-9D);
        assertEquals(40.0D, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveChaseRange(10.0D, 10.0D), 1.0E-9D);
        assertEquals(64.0D, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveChaseRange(10.0D, 20.0D), 1.0E-9D);
        assertEquals(15.0D, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveChaseRange(10.0D, -5.0D), 1.0E-9D);
        assertEquals(190.0D, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveChaseRange(100.0D, 30.0D), 1.0E-9D);
    }
    @Test
    @DisplayName("isBetterCandidate：未击中优先，其次 tier > 距离 > 敌对")
    void candidatePriority() {
        // 未击中较远普通档 > 已击中更近红光档
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, 0, 9.0D, false, false, 2, 1.0D, true));
        assertFalse(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                false, 2, 1.0D, true, true, 0, 9.0D, false));
        // 同状态：tier 高优先（红光 > 其它发光 > 普通）
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, 2, 5.0D, true, true, 1, 1.0D, true));
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, 1, 5.0D, true, true, 0, 1.0D, true));
        assertFalse(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, 0, 1.0D, true, true, 1, 5.0D, true));
        // 同 tier：距离近优先
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, 0, 2.0D, false, true, 0, 3.0D, true));
        // 同 tier 同距离：敌对优先
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, 0, 2.0D, true, true, 0, 2.0D, false));
        assertFalse(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, 0, 2.0D, false, true, 0, 2.0D, true));
    }
    @Test
    @DisplayName("shouldDisableGravity：最后一次锁定保持失重；释放后立刻恢复；空追超时/初始未命中不失重")
    void gravityDecision() {
        // 最后一次锁定：usesLeft == 0 但 hasActiveLock == true → 保持失重
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.shouldDisableGravity(
                true, false, 0, 5, false, 999, 100));
        // 命中/失效释放后：usesLeft == 0 且无锁定 → 立刻恢复重力
        assertFalse(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.shouldDisableGravity(
                false, false, 0, 5, false, 0, 100));
        // 空追超时：有剩余次数但 noTargetTicks 达到上限 → 恢复重力
        assertFalse(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.shouldDisableGravity(
                false, false, 3, 5, false, 100, 100));
        // 空追未超时（已命中过）：保持失重
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.shouldDisableGravity(
                false, false, 3, 5, false, 99, 100));
        // 初始未命中、未锁定：既没扣次数也没发光 → 不失重
        assertFalse(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.shouldDisableGravity(
                false, false, 5, 5, false, 0, 100));
        // 发光必中追击中（未锁定但 glowChasing）：失重
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.shouldDisableGravity(
                false, true, 5, 5, true, 999, 100));
    }

    @Test
    @DisplayName("effectiveTrackingSpeed：低速拉升至 [0.85,1.25] 保底，高速不压低")
    void trackingSpeed() {
        // physicalVelocity=1.0 → 保底 max(0.85, min(1.25, 0.85)) = 0.85
        assertEquals(0.85D, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveTrackingSpeed(0.2D, 1.0D), 1.0E-9D);
        // physicalVelocity=2.0 → 保底 1.25 封顶
        assertEquals(1.25D, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveTrackingSpeed(0.2D, 2.0D), 1.0E-9D);
        // 高速球保持原高速
        assertEquals(3.5D, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveTrackingSpeed(3.5D, 1.0D), 1.0E-9D);
        // physicalVelocity=0 → 保底 0.85
        assertEquals(0.85D, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveTrackingSpeed(0.1D, 0.0D), 1.0E-9D);
        // 负 physicalVelocity 按 0 处理
        assertEquals(0.85D, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper
                .effectiveTrackingSpeed(0.1D, -5.0D), 1.0E-9D);
    }
    @Test
    @DisplayName("isNotInInvulnerableFrame 边界：0/10 可受伤，11/20 处于无敌帧")
    void invulnerableFrameBoundary() {
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isNotInInvulnerableFrame(0));
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isNotInInvulnerableFrame(10));
        assertFalse(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isNotInInvulnerableFrame(11));
        assertFalse(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isNotInInvulnerableFrame(20));
    }

    @Test
    @DisplayName("10 参 isBetterCandidate 四档全序：(非无敌,未中) > (非无敌,已中) > (无敌,未中) > (无敌,已中)")
    void invulnerableFramePriorityOrder() {
        // (非无敌, 未击中) 压过 (非无敌, 已击中)，后者更近且红光
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, true, 0, 9.0D, false,
                true, false, 2, 1.0D, true));
        assertFalse(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, false, 2, 1.0D, true,
                true, true, 0, 9.0D, false));
        // (非无敌, 已击中) 压过 (无敌, 未击中)
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, false, 0, 9.0D, false,
                false, true, 2, 1.0D, true));
        assertFalse(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                false, true, 2, 1.0D, true,
                true, false, 0, 9.0D, false));
        // (无敌, 未击中) 压过 (无敌, 已击中)
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                false, true, 0, 9.0D, false,
                false, false, 2, 1.0D, true));
        // 同 (非无敌, 未击中) 组内：红光(2) > 其它发光(1) > 普通(0) > 距离 > 敌对
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, true, 2, 8.0D, false,
                true, true, 1, 1.0D, true));
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, true, 1, 8.0D, false,
                true, true, 0, 1.0D, true));
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, true, 0, 2.0D, false,
                true, true, 0, 3.0D, true));
        assertTrue(com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isBetterCandidate(
                true, true, 0, 2.0D, true,
                true, true, 0, 2.0D, false));
    }
}