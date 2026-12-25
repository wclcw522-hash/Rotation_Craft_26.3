package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** 2.0.0.36 【尖啸】+【智慧】追踪/折射与撞墙反射顺序专项测试 */
class BallShriekWisdomRefractTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("computeShriekPostBounceDir：空中转向优先、地下转向回退镜面反射、null 标准反射")
    void postBounceDir() {
        Vec3 floorNormal = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 incomingDown = new Vec3(0.0D, -1.0D, 0.0D);

        Vec3 steeredAir = new Vec3(1.0D, 0.5D, 0.0D);
        Vec3 outAir = BallExtraTraits.computeShriekPostBounceDir(incomingDown, floorNormal, steeredAir);
        assertEquals(steeredAir.normalize(), outAir, "指向空中的追踪方向应保持");
        assertTrue(outAir.y > 0.0D);

        Vec3 steeredGround = new Vec3(1.0D, -0.5D, 0.0D);
        Vec3 outGround = BallExtraTraits.computeShriekPostBounceDir(incomingDown, floorNormal, steeredGround);
        assertEquals(incomingDown.subtract(floorNormal.scale(2.0D * incomingDown.dot(floorNormal))).normalize(),
                outGround, "指向地底应回退镜面反射");
        assertTrue(outGround.y > 0.0D);

        Vec3 reflected = BallExtraTraits.computeShriekPostBounceDir(incomingDown, floorNormal, null);
        assertEquals(1.0D, reflected.length(), 1.0E-6D);
        assertEquals(new Vec3(0.0D, 1.0D, 0.0D), reflected);
    }

    @Test
    @DisplayName("projectOntoSegment：起点前/终点后/中间精确投影")
    void projectOntoSegment() {
        Vec3 start = new Vec3(0.0D, 0.0D, 0.0D);
        Vec3 dir = new Vec3(1.0D, 0.0D, 0.0D);
        assertEquals(0.0D, BallExtraTraits.projectOntoSegment(new Vec3(-5.0D, 2.0D, 0.0D), start, dir, 10.0D), 1.0E-9D);
        assertEquals(10.0D, BallExtraTraits.projectOntoSegment(new Vec3(15.0D, -3.0D, 4.0D), start, dir, 10.0D), 1.0E-9D);
        assertEquals(4.0D, BallExtraTraits.projectOntoSegment(new Vec3(4.0D, 7.0D, -2.0D), start, dir, 10.0D), 1.0E-9D);
        assertEquals(0.0D, BallExtraTraits.projectOntoSegment(new Vec3(4.0D, 0.0D, 0.0D), start, dir, 0.0D), 1.0E-9D);
    }

    @Test
    @DisplayName("isShriekCandidateInRange：严格以当前射线点为圆心（120 格远仍生效）")
    void shriekCandidateRange() {
        Vec3 rayPoint = new Vec3(120.0D, 64.0D, 0.0D);
        assertTrue(BallWisdomHelper.isShriekCandidateInRange(
                rayPoint, new Vec3(126.0D, 64.0D, 0.0D), 10.0D));
        assertFalse(BallWisdomHelper.isShriekCandidateInRange(
                rayPoint, new Vec3(135.0D, 64.0D, 0.0D), 10.0D));
        assertFalse(BallWisdomHelper.isShriekCandidateInRange(null, rayPoint, 10.0D));
        assertFalse(BallWisdomHelper.isShriekCandidateInRange(rayPoint, rayPoint, 0.0D));
        assertFalse(BallWisdomHelper.isShriekCandidateInRange(rayPoint, rayPoint, -1.0D));
    }

    @Test
    @DisplayName("源码契约：尖啸追踪/折射与去除 64 格距离门")
    void sourceContracts() throws Exception {
        String extra = read("src/main/java/com/mcmodworkspace/rotationcraft/BallExtraTraits.java");
        assertTrue(extra.contains("computeShriekPostBounceDir"));
        assertTrue(extra.contains("projectOntoSegment"));
        assertTrue(extra.contains("findShriekWisdomTarget"));
        assertTrue(extra.contains("shriekVisited"));
        assertTrue(extra.contains("steerPathWithExclude"));
        assertTrue(extra.contains("triggerImpact"));

        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallWisdomHelper.java");
        int findIdx = helper.indexOf("public static LivingEntity findShriekWisdomTarget");
        int steerIdx = helper.indexOf("static Vec3 steerToward(");
        assertTrue(findIdx > 0 && steerIdx > findIdx);
        String findAndSteer = helper.substring(findIdx, Math.min(helper.length(), steerIdx + 900));
        assertFalse(findAndSteer.contains("candidate.position().distanceToSqr(ball.position())"),
                "尖啸查找/steerToward 不应保留 64 格发射点距离门");
        assertTrue(helper.contains("isShriekCandidateInRange"));
        assertTrue(helper.contains("ClipContext.Block.COLLIDER"));

        String config = read("src/main/java/com/mcmodworkspace/rotationcraft/Config.java");
        assertTrue(config.contains(".defineInRange(\"maxRange\", 64.0D, 8.0D, 4096.0D);"));
        assertTrue(extra.contains("SHRIEK_MAX_RANGE = 64.0D"));
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("public int getWisdomRemainingForShriek()"));
    }
    @Test
    @DisplayName("2.0.0.39：canRearmShriekOnWisdomLock 全分支")
    void rearmShriekBranches() {
        long never = Long.MIN_VALUE;
        assertTrue(BallWisdomHelper.canRearmShriekOnWisdomLock(
                true, false, false, false, false, false, 0, 5, 100L, never, 4));
        assertFalse(BallWisdomHelper.canRearmShriekOnWisdomLock(
                false, false, false, false, false, false, 0, 5, 100L, never, 4), "无尖啸");
        assertFalse(BallWisdomHelper.canRearmShriekOnWisdomLock(
                true, true, false, false, false, false, 0, 5, 100L, never, 4), "沉默");
        assertFalse(BallWisdomHelper.canRearmShriekOnWisdomLock(
                true, false, true, false, false, false, 0, 5, 100L, never, 4), "展开");
        assertFalse(BallWisdomHelper.canRearmShriekOnWisdomLock(
                true, false, false, true, false, false, 0, 5, 100L, never, 4), "粘附");
        assertFalse(BallWisdomHelper.canRearmShriekOnWisdomLock(
                true, false, false, false, true, false, 0, 5, 100L, never, 4), "喷烟");
        assertFalse(BallWisdomHelper.canRearmShriekOnWisdomLock(
                true, false, false, false, false, true, 0, 5, 100L, never, 4), "回归");
        assertFalse(BallWisdomHelper.canRearmShriekOnWisdomLock(
                true, false, false, false, false, false, 5, 5, 100L, never, 4), "达上限");
        assertFalse(BallWisdomHelper.canRearmShriekOnWisdomLock(
                true, false, false, false, false, false, 0, 0, 100L, never, 4), "maxRearms=0");
        assertFalse(BallWisdomHelper.canRearmShriekOnWisdomLock(
                true, false, false, false, false, false, 0, 5, 103L, 100L, 4), "冷却未满");
        assertTrue(BallWisdomHelper.canRearmShriekOnWisdomLock(
                true, false, false, false, false, false, 0, 5, 104L, 100L, 4), "冷却已满");
    }

    @Test
    @DisplayName("2.0.0.39：重武装/测距口径/粒子密度源码契约")
    void rearmAndParticleSourceContracts() throws Exception {
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("tryRearmShriekFromWisdom"));
        assertTrue(core.contains("wisdomShriekRearmCount"));
        assertTrue(core.contains("lastShriekTriggerTick"));
        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallWisdomHelper.java");
        assertTrue(helper.contains("canRearmShriekOnWisdomLock"));
        assertTrue(helper.contains("WISDOM_SHRIEK_REARM_COOLDOWN_TICKS"));
        assertTrue(helper.contains("isShriekCandidateInRange(point, candCenter, wisdomRadius)"));
        String extra = read("src/main/java/com/mcmodworkspace/rotationcraft/BallExtraTraits.java");
        assertTrue(extra.contains("Math.max(3, (int) (from.distanceTo(end) / 1.5D))"));
    }
}