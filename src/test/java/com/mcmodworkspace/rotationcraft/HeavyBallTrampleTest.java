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
        assertTrue(head.contains("Config.heavyPullMaxSpeed()"));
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