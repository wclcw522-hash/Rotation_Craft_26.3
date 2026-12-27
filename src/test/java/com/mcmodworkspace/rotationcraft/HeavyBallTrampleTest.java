package com.mcmodworkspace.rotationcraft;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 2.0.1.14 沉重球、践踏、沉重与流星锤绳长 */
class HeavyBallTrampleTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("2.0.1.14：践踏初始蓄力与半径公式")
    void trampleMath() {
        assertEquals(0, BallTrampleHelper.initialChargeFromAir(0, 20, 20, 4));
        assertEquals(1, BallTrampleHelper.initialChargeFromAir(4, 20, 20, 4));
        assertEquals(20, BallTrampleHelper.initialChargeFromAir(999, 20, 20, 4));
        assertEquals(5, BallTrampleHelper.initialChargeFromAir(20, 20, 5, 4));
        assertEquals(1.0D, BallTrampleHelper.trampleRadius(0, 1.0D, 0.2D), 1.0E-9D);
        assertEquals(5.0D, BallTrampleHelper.trampleRadius(20, 1.0D, 0.2D), 1.0E-9D);
    }

    @Test
    @DisplayName("2.0.1.14：组合球流星锤绳长均值向上取整")
    void comboFlailRopeMeans() {
        assertEquals(30, BallFragments.combineFlailRopeLength(new double[]{30, 30}));
        assertEquals(45, BallFragments.combineFlailRopeLength(new double[]{45, 45}));
        assertEquals(38, BallFragments.combineFlailRopeLength(new double[]{60, 30, 30, 30}));
        assertEquals(45, BallFragments.combineFlailRopeLength(new double[]{60, 60, 30, 30}));
        assertEquals(53, BallFragments.combineFlailRopeLength(new double[]{60, 60, 60, 30}));
        assertEquals(60, BallFragments.combineFlailRopeLength(new double[]{60, 60, 60, 60}));
    }

    @Test
    @DisplayName("2.0.1.14：唯一特性【沉重】不继承进组合球")
    void heavyFlagNotInherited() {
        int merged = BallBehavior.BallProfile.FLAG_HEAVY | 1;
        int out = BallFragments.comboFlags(merged);
        assertEquals(0, out & BallBehavior.BallProfile.FLAG_HEAVY);
        assertEquals(1, out & 1);
    }

    @Test
    @DisplayName("2.0.1.21：智慧发光特攻额外耐久与紫水晶伤害3")
    void wisdomGlowDurabilityCost() throws Exception {
        assertEquals(0, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.extraGlowDurabilityCost(0));
        assertEquals(0, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.extraGlowDurabilityCost(1));
        assertEquals(2, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.extraGlowDurabilityCost(3));
        assertEquals(4, com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.extraGlowDurabilityCost(5));
        String behavior = read("src/main/java/com/mcmodworkspace/rotationcraft/BallBehavior.java");
        int s = behavior.indexOf("override(ModItems.AMETHYST_BALL.get(), DEFAULT");
        int e = behavior.indexOf(".withToughness(10)", s);
        assertTrue(s > 0 && e > s);
        String amethyst = behavior.substring(s, e);
        assertTrue(amethyst.contains(".withDamage(3.0F)"));
        assertTrue(!amethyst.contains(".withDamage(5.0F)"));
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("extraGlowDurabilityCost(pendingGlowUses)"));
        assertTrue(core.contains("consumeDurability(\"智慧发光特攻\", extraCost)"));
        String head = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/FlailHeadEntity.java");
        assertTrue(head.contains("consumeToughness(String cause, int amount, boolean throttle)"));
        assertTrue(head.contains("consumeDurability(String cause, int amount)"));
        assertTrue(head.contains("live.hurtAndBreak(amount, serverLevel, serverPlayer"));
    }
    @Test
    @DisplayName("2.0.1.20：沉重回收严格按落地顺序调度")
    void heavyPullPriorityOrder() {
        java.util.UUID a = java.util.UUID.fromString("00000000-0000-0000-0000-000000000001");
        java.util.UUID b = java.util.UUID.fromString("00000000-0000-0000-0000-000000000002");
        java.util.UUID c = java.util.UUID.fromString("00000000-0000-0000-0000-000000000003");
        assertTrue(BallTrampleHelper.isHigherHeavyPullPriority(1, 1L, c, 1, 2L, b));
        assertTrue(BallTrampleHelper.isHigherHeavyPullPriority(1, 1L, c, 1, 3L, a));
        assertTrue(BallTrampleHelper.isHigherHeavyPullPriority(1, 2L, b, 1, 3L, a));
        assertTrue(BallTrampleHelper.isHigherHeavyPullPriority(0, 9L, b, 1, 1L, a));
        assertTrue(BallTrampleHelper.isHigherHeavyPullPriority(1, 5L, b, 1, 0L, a));
        assertTrue(BallTrampleHelper.isHigherHeavyPullPriority(1, 0L, a, 1, 0L, b));
        assertTrue(!BallTrampleHelper.isHigherHeavyPullPriority(1, 2L, b, 1, 1L, c));
    }

    @Test
    @DisplayName("2.0.1.20：落地序号与每 tick 唯一胜出调度源码契约")
    void heavyLandOrderSchedulerContracts() throws Exception {
        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTrampleHelper.java");
        assertTrue(helper.contains("HEAVY_LAND_SEQ"));
        assertTrue(helper.contains("nextHeavyLandOrder"));
        assertTrue(helper.contains("syncHeavyLandOrderFloor"));
        assertTrue(helper.contains("PENDING_HEAVY_PULLS"));
        assertTrue(helper.contains("ACTIVE_HEAVY_WINNER"));
        assertTrue(helper.contains("submitHeavyPullRequest"));
        assertTrue(helper.contains("isActiveOrUnclaimedHeavyWinner"));
        assertTrue(helper.contains("releaseHeavyPullWinner"));
        assertTrue(helper.contains("ServerTickEvent.Post"));
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("long heavyLandOrder"));
        assertTrue(core.contains("rc_heavy_land_order"));
        assertTrue(core.contains("markHeavyLandedIfNeeded"));
        assertTrue(core.contains("getHeavyLandOrder"));
        String head = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/FlailHeadEntity.java");
        assertTrue(head.contains("this.heavyLandOrder = 0L;"));
        assertTrue(head.contains("submitHeavyPullRequest"));
        assertTrue(head.contains("releaseHeavyPullWinner"));
        String ret = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallReturnHelper.java");
        assertTrue(ret.contains("isActiveOrUnclaimedHeavyWinner"));
        assertTrue(ret.contains("submitHeavyPullRequest"));
        assertTrue(ret.contains("releaseHeavyPullWinner"));
        String bracelet = read("src/main/java/com/mcmodworkspace/rotationcraft/MagneticBraceletItem.java");
        assertTrue(bracelet.contains("getHeavyLandOrder()"));
        assertTrue(bracelet.contains("PRIORITY_BALL"));
    }
    @Test
    @DisplayName("2.0.1.19：强制拖拽步进与正常伤害源码契约")
    void heavyDragStepContracts() throws Exception {
        net.minecraft.world.phys.Vec3 shortStep = BallTrampleHelper.computeHeavyDragStep(
                new net.minecraft.world.phys.Vec3(0, 0, 0), new net.minecraft.world.phys.Vec3(0.4D, 0, 0),
                2.0D, 3.6D);
        assertEquals(0.4D, shortStep.length(), 1.0E-9D);
        net.minecraft.world.phys.Vec3 straight = BallTrampleHelper.computeHeavyDragStep(
                new net.minecraft.world.phys.Vec3(0, 0, 0), new net.minecraft.world.phys.Vec3(4, 1, 0),
                1.8D, 3.6D);
        assertEquals(0.0D, straight.y - 1.8D * (1.0D / Math.sqrt(17.0D)), 1.0E-9D);
        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTrampleHelper.java");
        assertTrue(helper.contains("sp.connection.teleport"));
        assertTrue(helper.contains("Relative.ROTATION"));
        assertTrue(helper.contains("applyEffectsFromBlocks(oldPos, nextPos)"));
        assertTrue(helper.contains("isSuffocating(serverLevel, bp)"));
        assertTrue(helper.contains("living.fallDistance +="));
        assertTrue(!helper.contains("HEAVY_FALL_PROTECT"));
        assertTrue(!helper.contains("onLivingFall"));
        assertTrue(!helper.contains("markHeavyFallProtection"));
        assertTrue(!helper.contains("noPhysics = true"));
        assertTrue(helper.contains("applyMaceLikeFallMitigation"));
    }
    @Test
    @DisplayName("2.0.1.18：沉重球穿透20与组合均分")
    void heavyPenetration() throws Exception {
        assertTrue(read("src/main/java/com/mcmodworkspace/rotationcraft/BallBehavior.java")
                .contains(".withPenetration(20)"));
        BallBehavior.BallProfile heavy = new BallBehavior.BallProfile(
                3.0F, 0, 10.0F, 1.0F, 4, 0, 6, 3, 100, null, java.util.List.of(),
                0, 0, 0, 0.0D, null, 1.0F, 0.0F, false, 0, false, false, 0, 0,
                false, 20, 0, 0, false, false, false, 0, 0.0D, 0, 0.0D, 0, 0, 0);
        assertEquals(20, heavy.penetration());
        BallFragments.Fragment half = BallFragments.of(heavy, false).scaled(0.5D);
        BallFragments.Fragment quarter = BallFragments.of(heavy, false).scaled(0.25D);
        assertEquals(10.0D, half.penetration(), 1.0E-9D);
        assertEquals(5.0D, quarter.penetration(), 1.0E-9D);
        assertEquals(10.0D, BallFragments.combinePair(half, BallFragments.Fragment.EMPTY).penetration(), 1.0E-9D);
        assertEquals(5.0D, BallFragments.combineQuad(quarter, BallFragments.Fragment.EMPTY,
                BallFragments.Fragment.EMPTY, BallFragments.Fragment.EMPTY).penetration(), 1.0E-9D);
    }
    @Test
    @DisplayName("2.0.1.17：半倍重锤坠落增伤分段与下落距离")
    void maceHalfFallBonusSegments() {
        assertEquals(0.0F, BallTrampleHelper.maceHalfFallBonusDamage(1.5D, 0.5D), 1.0E-6F);
        assertEquals(4.0F, BallTrampleHelper.maceHalfFallBonusDamage(2.0D, 0.5D), 1.0E-6F);
        assertEquals(6.0F, BallTrampleHelper.maceHalfFallBonusDamage(3.0D, 0.5D), 1.0E-6F);
        assertEquals(8.0F, BallTrampleHelper.maceHalfFallBonusDamage(5.0D, 0.5D), 1.0E-6F);
        assertEquals(11.0F, BallTrampleHelper.maceHalfFallBonusDamage(8.0D, 0.5D), 1.0E-6F);
        assertEquals(16.0F, BallTrampleHelper.maceHalfFallBonusDamage(18.0D, 0.5D), 1.0E-6F);
        assertEquals(8.0F, BallTrampleHelper.maceHalfFallBonusDamage(2.0D, 1.0D), 1.0E-6F);
        assertEquals(15.0D, BallTrampleHelper.computeEffectiveTrampleFallDistance(20.0D, 5.0D, 0.0D, false), 1.0E-9D);
        assertEquals(18.0D, BallTrampleHelper.computeEffectiveTrampleFallDistance(20.0D, 5.0D, 18.0D, false), 1.0E-9D);
        assertEquals(15.0D, BallTrampleHelper.computeEffectiveTrampleFallDistance(20.0D, 5.0D, 18.0D, true), 1.0E-9D);
        assertEquals(0.0D, BallTrampleHelper.computeEffectiveTrampleFallDistance(Double.NEGATIVE_INFINITY, 5.0D, 0.0D, false), 1.0E-9D);
    }

    @Test
    @DisplayName("2.0.1.17：BLOCK触发、峰值高度、重锤减伤源码契约")
    void maceMitigationContracts() throws Exception {
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("double tramplePeakY"));
        assertTrue(core.contains("rc_trample_peak_y"));
        assertTrue(core.contains("effectiveTrampleFallDistance"));
        assertTrue(core.contains("setTramplePeakY(ball.getY())") || read("src/main/java/com/mcmodworkspace/rotationcraft/BallThrowHandler.java").contains("setTramplePeakY(ball.getY())"));
        assertTrue(read("src/main/java/com/mcmodworkspace/rotationcraft/entity/FlailHeadEntity.java").contains("setTramplePeakY(this.getY())"));
        assertTrue(core.contains("hitResult.getType() == HitResult.Type.BLOCK"));
        assertTrue(core.contains("netherBlock.getLocation(), this.impactDamage()"));
        assertTrue(!core.contains("protected void onHitBlock("));
        assertTrue(core.contains("maceHalfFallBonusDamage("));
        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTrampleHelper.java");
        assertTrue(helper.contains("maceHalfFallBonusDamage"));
        assertTrue(helper.contains("applyMaceLikeFallMitigation"));
        assertTrue(helper.contains("owner.setIgnoreFallDamageFromCurrentImpulse(true, impactPos)"));
        assertTrue(helper.contains("effectiveFall > 5.0D"));
        String config = read("src/main/java/com/mcmodworkspace/rotationcraft/Config.java");
        assertTrue(config.contains(".defineInRange(\"trampleMaceDamageRatio\", 0.5D, 0.0D, 2.0D)"));
    }
    @Test
    @DisplayName("2.0.1.16：高空初始蓄力与蓄力等级衔接、2倍反向回收与3.6上限")
    void highAirChargeAndDoublePull() {
        assertEquals(10, BallTrampleHelper.initialChargeFromAir(40, 20, 20, 4));
        assertEquals(20, BallTrampleHelper.initialChargeFromAir(80, 20, 20, 4));
        int init = BallTrampleHelper.initialChargeFromAir(80, 20, 20, 4);
        assertEquals(20, BallCharge.levelAt(BallCharge.ticksForLevel(init), 20));
        int ten = BallTrampleHelper.initialChargeFromAir(40, 20, 20, 4);
        assertEquals(10, BallCharge.levelAt(BallCharge.ticksForLevel(ten), 20));
        net.minecraft.world.phys.Vec3 doubled = BallTrampleHelper.computeHeavyDragStep(
                new net.minecraft.world.phys.Vec3(0, 0, 0), new net.minecraft.world.phys.Vec3(10, 0, 0),
                1.07D * 2.0D, 3.6D);
        assertEquals(2.14D, doubled.length(), 1.0E-9D);
        net.minecraft.world.phys.Vec3 capped = BallTrampleHelper.computeHeavyDragStep(
                new net.minecraft.world.phys.Vec3(0, 0, 0), new net.minecraft.world.phys.Vec3(10, 0, 0),
                99.0D, 3.6D);
        assertEquals(3.6D, capped.length(), 1.0E-9D);
    }

    @Test
    @DisplayName("2.0.1.16：双端缓存、无碰撞扫描与入口源码契约")
    void trampleEntryContracts() throws Exception {
        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTrampleHelper.java");
        assertTrue(helper.contains("CLIENT_INITIAL_CHARGE"));
        assertTrue(helper.contains("SERVER_INITIAL_CHARGE"));
        assertTrue(helper.contains("getCollisionShape(player.level(), pos).isEmpty()"));
        assertTrue(helper.contains("heavyPullSpeedMultiplier()"));
        assertTrue(helper.contains("PlayerLoggedOutEvent"));
        String thrower = read("src/main/java/com/mcmodworkspace/rotationcraft/BallThrowHandler.java");
        assertTrue(thrower.contains("__clusterPlayer"));
        assertTrue(thrower.contains("__flailPlayer"));
        assertTrue(thrower.contains("onFinishCleanup"));
        String flail = read("src/main/java/com/mcmodworkspace/rotationcraft/FlailItem.java");
        assertTrue(flail.contains("captureInitialCharge(player, profileOf(stack));"));
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("netherBlock.getLocation(), this.impactDamage()"));
        String stick = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallStickHelper.java");
        assertTrue(stick.contains("triggerTrample(ball, level, ball.position(), ball.impactDamage())"));
        String config = read("src/main/java/com/mcmodworkspace/rotationcraft/Config.java");
        assertTrue(config.contains(".defineInRange(\"heavyPullMaxSpeed\", 3.6D"));
        assertTrue(config.contains(".defineInRange(\"heavyPullSpeedMultiplier\", 2.0D"));
    }
    @Test
    @DisplayName("2.0.1.15：沉重牵引速度向量（平地抬升、上限、非平地、零向量）")
    void heavyPullVelocityMath() {
        net.minecraft.world.phys.Vec3 flat = BallTrampleHelper.computeHeavyDragStep(
                new net.minecraft.world.phys.Vec3(0, 0, 0), new net.minecraft.world.phys.Vec3(3, 0, 0),
                1.0D, 1.8D);
        assertEquals(1.0D, flat.x, 1.0E-9D);
        assertEquals(0.0D, flat.y, 1.0E-9D);
        assertEquals(0.0D, flat.z, 1.0E-9D);

        net.minecraft.world.phys.Vec3 capped = BallTrampleHelper.computeHeavyDragStep(
                new net.minecraft.world.phys.Vec3(0, 0, 0), new net.minecraft.world.phys.Vec3(10, 0, 0),
                99.0D, 1.8D);
        assertEquals(1.8D, capped.length(), 1.0E-9D);

        net.minecraft.world.phys.Vec3 direct = BallTrampleHelper.computeHeavyDragStep(
                new net.minecraft.world.phys.Vec3(0, 0, 0), new net.minecraft.world.phys.Vec3(0, 2, 0),
                1.0D, 1.8D);
        assertEquals(0.0D, direct.x, 1.0E-9D);
        assertEquals(1.0D, direct.y, 1.0E-9D);

        net.minecraft.world.phys.Vec3 zero = BallTrampleHelper.computeHeavyDragStep(
                new net.minecraft.world.phys.Vec3(1, 1, 1), new net.minecraft.world.phys.Vec3(1, 1, 1),
                1.0D, 1.8D);
        assertEquals(0.0D, zero.length(), 1.0E-9D);
    }

    @Test
    @DisplayName("2.0.1.15：syncVelocity 同步与沉重分支源码契约")
    void heavySyncContracts() throws Exception {
        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTrampleHelper.java");
        assertTrue(helper.contains("living.syncVelocity = true;"));
        assertTrue(helper.contains("living.needsSync = true;"));
        assertTrue(helper.contains("target.syncVelocity = true;"));
        String head = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/FlailHeadEntity.java");
        assertTrue(head.contains("submitHeavyPullRequest"));
        assertTrue(head.contains("this.move(net.minecraft.world.entity.MoverType.SELF, headVel)"));
        String bracelet = read("src/main/java/com/mcmodworkspace/rotationcraft/MagneticBraceletItem.java");
        assertTrue(bracelet.contains("submitHeavyPullRequest"));
        assertTrue(bracelet.contains("BallReturnHelper.deliverHeavyBall"));
        String ret = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallReturnHelper.java");
        assertTrue(ret.contains("if (!ball.homingBack && ball.homingTicks == 0)"));
        int heavy = ret.indexOf("if (ball.profile().hasHeavy()) {");
        int back = ret.indexOf("ball.homingBack = true;");
        assertTrue(heavy > 0 && back > heavy);
        assertTrue(ret.contains("submitHeavyPullRequest"));
    }
    @Test
    @DisplayName("2.0.1.14：沉重球资源与流星锤绳长接口契约")
    void heavySourceContracts() throws Exception {
        String fragments = read("src/main/java/com/mcmodworkspace/rotationcraft/BallFragments.java");
        assertTrue(fragments.contains("ModItems.HEAVY_BALL.get()"));
        assertTrue(fragments.contains("\"沉重\""));
        assertTrue(fragments.contains("\"heavy\""));
        assertTrue(fragments.contains("withFlailRopeLength((int) ceilValue(flailRopeLength))"));
        String item = read("src/main/java/com/mcmodworkspace/rotationcraft/ModItems.java");
        assertTrue(item.contains("\"heavy_ball\""));
        String ai = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTrampleHelper.java");
        assertTrue(ai.contains("initialChargeFromAir"));
        assertTrue(ai.contains("triggerTrample"));
        String flail = read("src/main/java/com/mcmodworkspace/rotationcraft/FlailItem.java");
        assertTrue(flail.contains("effectiveFlailRopeLength"));
        assertTrue(flail.contains("setMaxRopeLength"));
        assertTrue(flail.contains("findHeadSearchRadius"));
        String head = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/FlailHeadEntity.java");
        assertTrue(head.contains("MAX_ROPE_LENGTH"));
        assertTrue(head.contains("FlailMaxRope"));
        assertTrue(head.contains("SHRIEK_SNAP_THRESHOLD, this.maxRopeLength + 10.0D"));
        assertTrue(read("src/main/java/com/mcmodworkspace/rotationcraft/BallTrampleHelper.java").contains("Config.heavyPullMaxSpeed()"));
    }

    @Test
    @DisplayName("2.0.1.14：下标 26 与资源文件完整")
    void heavyIndexResources() throws Exception {
        for (String f : new String[]{
                "src/main/resources/assets/rotation_craft/items/heavy_ball.json",
                "src/main/resources/assets/rotation_craft/models/item/heavy_ball.json",
                "src/main/resources/assets/rotation_craft/models/item/ball_half_26.json",
                "src/main/resources/assets/rotation_craft/models/item/ball_quarter_26.json",
                "src/main/resources/assets/rotation_craft/models/item/ball3d_heavy.json",
                "src/main/resources/assets/rotation_craft/models/item/ball3d_heavy_q1.json",
                "src/main/resources/assets/rotation_craft/models/item/ball3d_heavy_q4.json",
                "src/main/resources/data/rotation_craft/recipe/heavy_ball.json"}) {
            assertTrue(Files.exists(Path.of(f)), "missing " + f);
        }
        assertFalse(read("src/main/resources/assets/rotation_craft/items/combo_ball.json").isEmpty());
    }
}