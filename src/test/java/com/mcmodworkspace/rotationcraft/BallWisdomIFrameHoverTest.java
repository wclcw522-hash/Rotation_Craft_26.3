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

/** 2.0.0.30 【智慧】半径 2 格 3D 球壳轨道环绕机制测试 */
class BallWisdomIFrameHoverTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("isInInvulnerableFrame：11..20 true，0..10 false")
    void invulnerableFrameRange() {
        for (int t = 11; t <= 20; t++) {
            assertTrue(BallWisdomHelper.isInInvulnerableFrame(t), "t=" + t);
        }
        for (int t = 0; t <= 10; t++) {
            assertFalse(BallWisdomHelper.isInInvulnerableFrame(t), "t=" + t);
        }
        assertFalse(BallWisdomHelper.isInInvulnerableFrame(-1));
        assertEquals(20, BallWisdomHelper.effectiveInvulnerableTicks(20, 0));
        assertEquals(15, BallWisdomHelper.effectiveInvulnerableTicks(0, 15));
        assertEquals(10, BallWisdomHelper.effectiveInvulnerableTicks(10, 0));
        assertTrue(BallWisdomHelper.isInInvulnerableFrame(BallWisdomHelper.effectiveInvulnerableTicks(20, 0)));
        assertFalse(BallWisdomHelper.isNotInInvulnerableFrame(BallWisdomHelper.effectiveInvulnerableTicks(20, 0)));
    }

    @Test
    @DisplayName("shouldEnterOrbitAfterHit 全分支")
    void enterOrbitAfterHitBranches() {
        // 命中成功且剩次数 -> true
        assertTrue(BallWisdomHelper.shouldEnterOrbitAfterHit(true, false, true, true, true, false, 3, false));
        // 命中成功且剩 0 次且不发光 -> false
        assertFalse(BallWisdomHelper.shouldEnterOrbitAfterHit(true, false, true, true, true, false, 0, false));
        // 命中成功且剩 0 次但发光 -> true
        assertTrue(BallWisdomHelper.shouldEnterOrbitAfterHit(true, false, true, true, true, false, 0, true));
        // 无敌帧未触发高伤覆盖 (!hurt && iFrame) -> true（即使次数为 0）
        assertTrue(BallWisdomHelper.shouldEnterOrbitAfterHit(true, false, true, true, false, true, 0, false));
        // 无敌帧触发了高伤覆盖 (hurt=true 且剩 0 次) -> false
        assertFalse(BallWisdomHelper.shouldEnterOrbitAfterHit(true, false, true, true, true, true, 0, false));
        // 虚影 -> false
        assertFalse(BallWisdomHelper.shouldEnterOrbitAfterHit(true, true, true, true, true, false, 5, true));
        // 非智慧 / 目标已死 / 非合法目标 -> false
        assertFalse(BallWisdomHelper.shouldEnterOrbitAfterHit(false, false, true, true, true, false, 5, true));
        assertFalse(BallWisdomHelper.shouldEnterOrbitAfterHit(true, false, false, true, true, false, 5, true));
        assertFalse(BallWisdomHelper.shouldEnterOrbitAfterHit(true, false, true, false, true, false, 5, true));
    }

    @Test
    @DisplayName("shouldIgnoreOrbitCenterCollision：仅拦截环绕中心、放行其他单位")
    void orbitCollisionGate() {
        assertTrue(BallWisdomHelper.shouldIgnoreOrbitCenterCollision(true, true));
        assertFalse(BallWisdomHelper.shouldIgnoreOrbitCenterCollision(true, false));
        assertFalse(BallWisdomHelper.shouldIgnoreOrbitCenterCollision(false, true));
        assertFalse(BallWisdomHelper.shouldIgnoreOrbitCenterCollision(false, false));
    }

    @Test
    @DisplayName("computeOrbitAxis：斜向/纯水平共线/零向量/平射均单位向量且倾角<=18°")
    void orbitAxis() {
        Vec3 normal = BallWisdomHelper.computeOrbitAxis(new Vec3(1, 2, 3), new Vec3(0, 1, 0));
        assertEquals(1.0D, normal.length(), 1.0E-6D);
        assertTrue(Math.abs(normal.y) >= 0.95D, "斜向轴 y=" + normal.y);
        Vec3 collinear = BallWisdomHelper.computeOrbitAxis(new Vec3(1, 0, 0), new Vec3(2, 0, 0));
        assertEquals(1.0D, collinear.length(), 1.0E-6D);
        assertTrue(Math.abs(collinear.y) >= 0.95D, "水平共线轴 y=" + collinear.y);
        Vec3 zeroRel = BallWisdomHelper.computeOrbitAxis(Vec3.ZERO, Vec3.ZERO);
        assertEquals(1.0D, zeroRel.length(), 1.0E-6D);
        assertTrue(Math.abs(zeroRel.y) >= 0.95D, "零向量轴 y=" + zeroRel.y);
        // 倾斜输入也应被钳制到 <=18°
        Vec3 tilted = BallWisdomHelper.computeOrbitAxis(new Vec3(1, 0.2D, 0), new Vec3(0, 1, 0.9D));
        assertTrue(Math.abs(tilted.y) >= 0.95D, "倾斜轴 y=" + tilted.y);
    }

    @Test
    @DisplayName("computeOrbitNextPos：球壳恒 2.0、丝滑角步进、minY 钳位与近距平滑扩张")
    void orbitNextPos() {
        Vec3 center = new Vec3(10.0D, 64.0D, -5.0D);
        Vec3 axis = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 ballPos = center.add(2.0D, 0.0D, 0.0D);
        Vec3 next = BallWisdomHelper.computeOrbitNextPos(center, ballPos, axis, 1.0D, 2.0D);
        assertEquals(2.0D, next.distanceTo(center), 1.0E-6D);
        assertTrue(next.distanceTo(ballPos) > 1.0E-4D, "单刻应沿球壳推进");
        // 高速输入单步旋转角应落在 [0.17, 0.14π] 丝滑区间
        Vec3 highSpeed = BallWisdomHelper.computeOrbitNextPos(center, ballPos, axis, 3.0D, 2.0D);
        Vec3 u = ballPos.subtract(center).normalize();
        Vec3 v = highSpeed.subtract(center).normalize();
        double angle = Math.acos(Math.max(-1.0D, Math.min(1.0D, u.dot(v))));
        assertTrue(angle >= 0.17D && angle <= 0.14D * Math.PI + 1.0E-4D, "angle=" + angle);
        // 已在 2.0 球壳上，多步迭代恒为 2.0
        Vec3 p = ballPos;
        for (int i = 0; i < 12; i++) {
            p = BallWisdomHelper.computeOrbitNextPos(center, p, axis, 1.0D, 2.0D);
            assertEquals(2.0D, p.distanceTo(center), 1.0E-6D);
        }
        // 带 minY 重载：最低不穿破 minY 且严格保持到 center 的 3D 距离为 2.0
        double minY = center.y - 0.55D;
        Vec3 dippedAxis = new Vec3(0.3090169943749474D, 0.9510565162951535D, 0.0D).normalize();
        Vec3 clampedP = center.add(0.0D, -0.4D, 1.9595917942265424D);
        for (int i = 0; i < 20; i++) {
            clampedP = BallWisdomHelper.computeOrbitNextPos(center, clampedP, dippedAxis, 1.2D, 2.0D, minY);
            assertTrue(clampedP.y >= minY - 1.0E-6D, "y=" + clampedP.y + " < minY=" + minY);
            assertEquals(2.0D, clampedP.distanceTo(center), 1.0E-5D, "i=" + i);
        }
        // 近距 0.4 格起步：2~3 步平滑扩张到 2.0 并稳定
        Vec3 near = center.add(0.4D, 0.0D, 0.0D);
        Vec3 step1 = BallWisdomHelper.computeOrbitNextPos(center, near, axis, 0.5D, 2.0D);
        assertTrue(step1.distanceTo(center) > 0.4D && step1.distanceTo(center) <= 2.0D + 1.0E-6D,
                "step1=" + step1.distanceTo(center));
        Vec3 step2 = BallWisdomHelper.computeOrbitNextPos(center, step1, axis, 0.5D, 2.0D);
        assertTrue(step2.distanceTo(center) > step1.distanceTo(center) && step2.distanceTo(center) <= 2.0D + 1.0E-6D,
                "step2=" + step2.distanceTo(center));
        Vec3 step3 = BallWisdomHelper.computeOrbitNextPos(center, step2, axis, 0.5D, 2.0D);
        assertEquals(2.0D, step3.distanceTo(center), 1.0E-6D);
    }

    @Test
    @DisplayName("源码契约：Config 2.0 半径、Core 碰撞门/enterOrbit/tickOrbit、旧无敌帧早退已撤除")
    void sourceContracts() throws Exception {
        String config = read("src/main/java/com/mcmodworkspace/rotationcraft/Config.java");
        assertTrue(config.contains(".defineInRange(\"orbitRadius\", 2.0D, 0.5D, 8.0D);"));
        assertTrue(config.contains(".defineInRange(\"orbitSwitchRadius\", 2.0D, 0.5D, 10.0D);"));
        assertTrue(config.contains("public static double wisdomOrbitRadius()"));

        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        int gateUses = core.split("shouldIgnoreOrbitCenterCollision", -1).length - 1;
        assertTrue(gateUses >= 3, "三处碰撞门应调用 shouldIgnoreOrbitCenterCollision，实际=" + gateUses);
        assertFalse(core.contains("shouldIgnoreLockedIFrameCollision"), "2.0.0.29 旧拦截应已撤除");
        assertTrue(core.contains("BallWisdomHelper.enterOrbit(this"));
        assertTrue(core.contains("BallWisdomHelper.tickOrbit(this"));
        assertTrue(core.contains("this.consumePendingWisdomOrbit();"));
        assertTrue(core.contains("BallWisdomHelper.shouldEnterOrbitAfterHit("));
        assertTrue(core.contains("void clearEntityRehitCooldown(Entity target)"));
        assertTrue(core.contains("void ensureWisdomUsesInitialized()"));
        assertTrue(core.contains("DATA_WISDOM_ORBIT_TARGET_ID"));
        assertTrue(core.contains("boolean isWisdomOrbiting()"));
        assertTrue(core.contains("this.ensureWisdomUsesInitialized();"));
        assertTrue(core.contains("this.setWisdomOrbitTargetEntityId(-1);"));
        assertTrue(core.contains("this.isWisdomOrbiting()"));
        assertTrue(read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallWisdomHelper.java").contains("ball.clearEntityRehitCooldown(target);"));

        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallWisdomHelper.java");
        assertTrue(helper.contains("public static boolean shouldEnterOrbitAfterHit("));
        assertTrue(helper.contains("public static boolean shouldIgnoreOrbitCenterCollision(boolean isOrbiting, boolean isOrbitCenterTarget)"));
        assertTrue(helper.contains("public static Vec3 computeOrbitAxis("));
        assertTrue(helper.contains("public static Vec3 computeOrbitNextPos("));
        assertTrue(helper.contains("static void enterOrbit("));
        assertTrue(helper.contains("static void tickOrbit("));
        assertTrue(helper.contains("ball.wisdomOrbitTargetId != null") || helper.contains("wisdomOrbitTargetId != null"));
        // 2.0.0.29 在 lockOnto / steerLockedTarget 的无敌帧早退应已撤除
        assertFalse(helper.contains("if (!ball.isPhantomReplay() && isInInvulnerableFrame(target.getInvulnerableTime())) {"));
        assertTrue(helper.contains("MIN_ORBIT_AXIS_Y"));
        assertTrue(helper.contains("MAX_ORBIT_AXIS_HORIZ"));
        assertTrue(helper.contains("setWisdomOrbitTargetEntityId"));
        assertTrue(helper.contains("getWisdomOrbitTargetEntityId"));
        String entities = read("src/main/java/com/mcmodworkspace/rotationcraft/ModEntities.java");
        int ballIdx = entities.indexOf("EntityType<BallProjectile>> BALL =");
        assertTrue(ballIdx > 0);
        String ballRegion = entities.substring(ballIdx, Math.min(entities.length(), ballIdx + 600));
        assertTrue(ballRegion.contains(".updateInterval(2)"), "BALL updateInterval 应为 2");
    }
    @Test
    @DisplayName("2.0.0.32：selectRandomOrbitStrikerIndex 调度边界")
    void orbitStrikerIndex() {
        assertTrue(BallWisdomHelper.selectRandomOrbitStrikerIndex(0, n -> 0) == -1);
        assertTrue(BallWisdomHelper.selectRandomOrbitStrikerIndex(-1, n -> 0) == -1);
        assertEquals(0, BallWisdomHelper.selectRandomOrbitStrikerIndex(1, n -> 99));
        assertEquals(0, BallWisdomHelper.selectRandomOrbitStrikerIndex(5, n -> 0));
        assertEquals(2, BallWisdomHelper.selectRandomOrbitStrikerIndex(5, n -> 2));
        assertEquals(4, BallWisdomHelper.selectRandomOrbitStrikerIndex(5, n -> 4));
        assertEquals(4, BallWisdomHelper.selectRandomOrbitStrikerIndex(5, n -> -1));
    }

    @Test
    @DisplayName("2.0.0.32：isOrbitStrikerReservationActive 预约有效期")
    void orbitStrikerReservationActive() {
        assertTrue(BallWisdomHelper.isOrbitStrikerReservationActive(100L, 110L, true, true));
        assertFalse(BallWisdomHelper.isOrbitStrikerReservationActive(110L, 110L, true, true));
        assertFalse(BallWisdomHelper.isOrbitStrikerReservationActive(111L, 110L, true, true));
        assertFalse(BallWisdomHelper.isOrbitStrikerReservationActive(100L, 110L, false, true));
        assertFalse(BallWisdomHelper.isOrbitStrikerReservationActive(100L, 110L, true, false));
    }

    @Test
    @DisplayName("2.0.0.33：computeOrbitAxis(seed) 共线与平射均按 seed 分散、正反旋向且倾角<=18°")
    void orbitAxisSeedScatter() {
        double y1 = 0.0D;
        double y2 = 0.0D;
        for (int seed = 1; seed <= 6; seed++) {
            Vec3 axis = BallWisdomHelper.computeOrbitAxis(new Vec3(1, 0, 0), new Vec3(2, 0, 0), seed);
            assertEquals(1.0D, axis.length(), 1.0E-6D, "seed=" + seed);
            assertTrue(Math.abs(axis.y) >= 0.95D, "seed=" + seed + " y=" + axis.y);
            if (seed == 1) y1 = axis.y;
            if (seed == 2) y2 = axis.y;
        }
        assertTrue(y1 * y2 < 0.0D, "seed1/2 旋向 y 符号应相反：" + y1 + " / " + y2);
        // 平射/微俯角非共线输入同样必须触发 seed 分散，避免多球挤在同一轨道
        java.util.Set<String> flatKeys = new java.util.HashSet<>();
        for (int seed = 1; seed <= 6; seed++) {
            Vec3 flatAxis = BallWisdomHelper.computeOrbitAxis(
                    new Vec3(0.3D, 0.1D, 0.0D), new Vec3(1.2D, -0.1D, 0.0D), seed);
            assertEquals(1.0D, flatAxis.length(), 1.0E-6D);
            assertTrue(Math.abs(flatAxis.y) >= 0.95D, "flat seed=" + seed + " y=" + flatAxis.y);
            flatKeys.add(String.format("%.4f,%.4f,%.4f", flatAxis.x, flatAxis.y, flatAxis.z));
        }
        assertEquals(6, flatKeys.size(), "6 个不同 seed 的平射轴应互不相同");
        // 2 参兼容委托也应满足倾角约束
        Vec3 legacy = BallWisdomHelper.computeOrbitAxis(new Vec3(1, 0, 0), new Vec3(2, 0, 0));
        assertEquals(1.0D, legacy.length(), 1.0E-6D);
        assertTrue(Math.abs(legacy.y) >= 0.95D);
    }

    @Test
    @DisplayName("2.0.0.33：源码契约（预约表/launchOrbitStrike/空气阻力免除/minY钳位/预约清理）")
    void orbitStrikeSourceContracts() throws Exception {
        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallWisdomHelper.java");
        assertTrue(helper.contains("ORBIT_STRIKE_RESERVATIONS"));
        assertTrue(helper.contains("selectRandomOrbitStrikerIndex"));
        assertTrue(helper.contains("isOrbitStrikerReservationActive"));
        assertTrue(helper.contains("launchOrbitStrike"));
        assertTrue(helper.contains("WISDOM_ORBIT_MAX_TICKS"));
        assertTrue(helper.contains("ORBIT_STRIKE_RESERVATION_TICKS"));
        assertTrue(helper.contains("ORBIT_MAX_THETA_PER_TICK"));
        assertTrue(helper.contains("ORBIT_MIN_THETA_PER_TICK"));
        assertTrue(helper.contains("double minY"));
        assertTrue(helper.contains("entity.damageCooldownTime"));
        assertTrue(helper.contains("effectiveInvulnerableTicks"));
        assertTrue(helper.contains("clearOrbitStrikeReservation(level, orbitId)"));
        assertTrue(helper.contains("computeOrbitAxis(relFromCenter, bounceVelocity, 0)"));
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)"));
        assertFalse(core.contains("iFrameCheck.getInvulnerableTime()"));
        assertTrue(core.contains("clearOrbitStrikeReservation"));
        assertTrue(core.contains("this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()"));
        assertTrue(core.contains("if (this.tidalSurgeActive || this.isWisdomOrbiting())"));
    }

    @Test
    @DisplayName("2.0.0.35：全仓 MC 26.3 damageCooldownTime 无敌帧契约")
    void mc263DamageCooldownContracts() throws Exception {
        String stick = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallStickHelper.java");
        assertTrue(stick.contains("living.damageCooldownTime = 0;"));

        String guard = read("src/main/java/com/mcmodworkspace/rotationcraft/BallStickDamageGuard.java");
        assertTrue(guard.contains("event.getEntity().damageCooldownTime = 0;"));

        String shard = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/DripstoneShard.java");
        assertTrue(shard.contains("living.damageCooldownTime > 0"));
        assertTrue(shard.contains("living.damageCooldownTime = 0;"));
        assertTrue(shard.contains("living.damageCooldownTime = savedCooldown;"));

        String phantom = read("src/main/java/com/mcmodworkspace/rotationcraft/PhantomIFrameTracker.java");
        assertTrue(phantom.contains("int savedCooldown = target.damageCooldownTime;"));
        assertTrue(phantom.contains("target.damageCooldownTime = 0;"));
        assertTrue(phantom.contains("target.damageCooldownTime = savedCooldown;"));
    }
    @Test
    @DisplayName("2.0.0.40：canWisdomLockCandidate 与重叠脱离阈值")
    void wisdomHitGateAndOverlapStall() {
        assertTrue(BallWisdomHelper.canWisdomLockCandidate(true, false, false));
        assertFalse(BallWisdomHelper.canWisdomLockCandidate(false, false, false));
        assertFalse(BallWisdomHelper.canWisdomLockCandidate(true, true, false));
        assertFalse(BallWisdomHelper.canWisdomLockCandidate(true, false, true));
        assertFalse(BallWisdomHelper.shouldReleaseOverlapStall(0));
        assertFalse(BallWisdomHelper.shouldReleaseOverlapStall(1));
        assertFalse(BallWisdomHelper.shouldReleaseOverlapStall(2));
        assertTrue(BallWisdomHelper.shouldReleaseOverlapStall(3));
        assertTrue(BallWisdomHelper.shouldReleaseOverlapStall(4));
    }

    @Test
    @DisplayName("2.0.0.40：统一可命中门控/重叠兜底源码契约")
    void wisdomHitGateSourceContracts() throws Exception {
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("boolean isPiercingIgnored(Entity target)"));
        assertTrue(core.contains("boolean canWisdomHitTarget(Entity target)"));
        assertTrue(core.contains("int wisdomOverlapTicks"));
        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallWisdomHelper.java");
        int calls = helper.split("canWisdomHitTarget", -1).length - 1;
        assertTrue(calls >= 4, "canWisdomHitTarget 调用数应 >=4，实际=" + calls);
        assertTrue(helper.contains("shouldReleaseOverlapStall"));
        assertTrue(helper.contains("WISDOM_OVERLAP_STALL_LIMIT"));
    }
}