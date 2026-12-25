package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** 2.0.0.24/25 球筒与空爆球筒纯逻辑、资源完整性与版本规则测试 */
class BallTubeTest {

    private static final double SPREAD = 10.0D;

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("火药灌装：满药不耗、普通一次灌满、缺口<64耗1个补满、单管/联装上限")
    void gunpowderLoad() {
        BallTubeLogic.LoadResult full = BallTubeLogic.computeGunpowderLoad(1024, 1024, 64, 64);
        assertEquals(0, full.consumed());
        assertEquals(1024, full.newCharge());

        BallTubeLogic.LoadResult none = BallTubeLogic.computeGunpowderLoad(0, 1024, 0, 64);
        assertEquals(0, none.consumed());
        assertEquals(0, none.newCharge());

        BallTubeLogic.LoadResult wholeGroup = BallTubeLogic.computeGunpowderLoad(0, 1024, 64, 64);
        assertEquals(16, wholeGroup.consumed());
        assertEquals(1024, wholeGroup.newCharge());

        BallTubeLogic.LoadResult smallGap = BallTubeLogic.computeGunpowderLoad(1000, 1024, 5, 64);
        assertEquals(1, smallGap.consumed());
        assertEquals(1024, smallGap.newCharge());

        BallTubeLogic.LoadResult nine = BallTubeLogic.computeGunpowderLoad(0, 1024 * 9, 1000, 64);
        assertEquals(144, nine.consumed());
        assertEquals(1024 * 9, nine.newCharge());
    }

    @Test
    @DisplayName("装药量消耗：普通5联装5颗重量6=30，轻盈=15；空爆×20与轻盈减半；空爆上限4×")
    void ballWeightCostAndAirburstCap() {
        assertEquals(6, BallTubeLogic.ballWeightCost(6, false));
        assertEquals(3, BallTubeLogic.ballWeightCost(6, true));
        assertEquals(0, BallTubeLogic.ballWeightCost(-3, false));
        int five = 0;
        int fiveLight = 0;
        for (int i = 0; i < 5; i++) {
            five += BallTubeLogic.ballWeightCost(6, false);
            fiveLight += BallTubeLogic.ballWeightCost(6, true);
        }
        assertEquals(30, five);
        assertEquals(15, fiveLight);

        // 空爆：单球消耗 ×20，仍吃【轻盈】
        assertEquals(120, BallTubeLogic.ballWeightCost(6, false, true, 20));
        assertEquals(60, BallTubeLogic.ballWeightCost(6, true, true, 20));
        assertEquals(6, BallTubeLogic.ballWeightCost(6, false, false, 20));

        int[] barrels = {1, 3, 5, 7, 9};
        int[] expectedAirCap = {4096, 12288, 20480, 28672, 36864};
        for (int i = 0; i < barrels.length; i++) {
            assertEquals(1024 * barrels[i],
                    BallTubeLogic.maxCharge(1024, barrels[i], false, 4));
            assertEquals(expectedAirCap[i],
                    BallTubeLogic.maxCharge(1024, barrels[i], true, 4));
        }
    }

    @Test
    @DisplayName("10°角度表：k=1/2/3/4/5/9，偶数多出的一颗在右侧；多重射击最外侧两颗不重叠")
    void shotSlots() {
        checkSlots(1, false, new double[]{0});
        checkSlots(2, false, new double[]{0, 10});
        checkSlots(3, false, new double[]{0, 10, -10});
        checkSlots(4, false, new double[]{0, 10, -10, 20});
        checkSlots(5, false, new double[]{0, 10, -10, 20, -20});
        checkSlots(9, false, new double[]{0, 10, -10, 20, -20, 30, -30, 40, -40});

        List<BallTubeLogic.ShotSlot> one = BallTubeLogic.shotSlots(1, true, SPREAD);
        assertEquals(3, one.size());
        assertEquals(10.0D, one.get(1).rightAngleDeg(), 1.0E-9D);
        assertEquals(-10.0D, one.get(2).rightAngleDeg(), 1.0E-9D);
        assertTrue(one.get(1).isMultishotSide());
        assertTrue(one.get(2).isMultishotSide());

        List<BallTubeLogic.ShotSlot> two = BallTubeLogic.shotSlots(2, true, SPREAD);
        assertEquals(4, two.size());
        assertEquals(20.0D, two.get(2).rightAngleDeg(), 1.0E-9D);
        assertEquals(-10.0D, two.get(3).rightAngleDeg(), 1.0E-9D);
        for (int i = 0; i < two.size(); i++) {
            for (int j = i + 1; j < two.size(); j++) {
                assertFalse(Math.abs(two.get(i).rightAngleDeg() - two.get(j).rightAngleDeg()) < 1.0E-9D);
            }
        }
        List<BallTubeLogic.ShotSlot> three = BallTubeLogic.shotSlots(3, true, SPREAD);
        assertEquals(5, three.size());
        assertEquals(20.0D, three.get(3).rightAngleDeg(), 1.0E-9D);
        assertEquals(-20.0D, three.get(4).rightAngleDeg(), 1.0E-9D);
        List<BallTubeLogic.ShotSlot> nine = BallTubeLogic.shotSlots(9, true, SPREAD);
        assertEquals(11, nine.size());
        assertEquals(50.0D, nine.get(9).rightAngleDeg(), 1.0E-9D);
        assertEquals(-50.0D, nine.get(10).rightAngleDeg(), 1.0E-9D);
    }

    private static void checkSlots(int k, boolean multi, double[] expected) {
        List<BallTubeLogic.ShotSlot> slots = BallTubeLogic.shotSlots(k, multi, SPREAD);
        assertEquals(expected.length, slots.size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], slots.get(i).rightAngleDeg(), 1.0E-9D, "k=" + k + " i=" + i);
            assertFalse(slots.get(i).isMultishotSide());
        }
    }

    @Test
    @DisplayName("Config默认偏转角10.0且不再存在ball_tube_11")
    void configAndRemovedEleven() throws Exception {
        String config = read("src/main/java/com/mcmodworkspace/rotationcraft/Config.java");
        assertTrue(config.contains(".defineInRange(\"spreadDegrees\", 10.0D, 1.0D, 45.0D);"));
        assertTrue(config.contains(".defineInRange(\"airburstFuseTicks\", 20, 1, 600);"));
        assertTrue(config.contains(".defineInRange(\"airburstChildVelocityMultiplier\", 1.0D, 0.1D, 20.0D);"));
        assertFalse(config.contains("ball_tube_11"));
        assertTrue(config.contains("AIRBURST_CHILD_VELOCITY_MULTIPLIER"));
        assertTrue(config.contains(".defineInRange(\"airburstChildVelocityMultiplier\", 1.0D, 0.1D, 20.0D);"));
        assertTrue(config.contains("public static double airburstChildVelocityMultiplier() { return AIRBURST_CHILD_VELOCITY_MULTIPLIER.get(); }"));
        String tubeItem = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTubeItem.java");
        assertTrue(tubeItem.contains("float baseSpeed = profile.physicalVelocity() * (float) Config.ballTubeVelocityMultiplier() * swiftnessMul;"));
        assertTrue(tubeItem.contains("Config.airburstChildVelocityMultiplier()"));
        assertTrue(tubeItem.contains("ball.armAirburst(ball.getToughness(), airburstChildSpeed);"));
        String items = read("src/main/java/com/mcmodworkspace/rotationcraft/ModItems.java");
        assertFalse(items.contains("ball_tube_11"));
        String creative = read("src/main/java/com/mcmodworkspace/rotationcraft/ModCreativeTabs.java");
        assertFalse(creative.contains("ball_tube_11"));
    }

    @Test
    @DisplayName("3D方向旋转：朝北+10°偏+X、-10°偏-X，任意俯仰夹角恒10°")
    void rotateShotDirection() {
        Vec3 forward = new Vec3(0.0D, 0.0D, -1.0D);
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = BallTubeLogic.rotateShotDirection(forward, up, 10.0D);
        Vec3 left = BallTubeLogic.rotateShotDirection(forward, up, -10.0D);
        assertTrue(right.x > 0.0D, "朝北 +10° 应偏向正东(+X)");
        assertTrue(left.x < 0.0D, "朝北 -10° 应偏向正西(-X)");
        assertEquals(10.0D, Math.toDegrees(Math.acos(clampDot(right.dot(forward)))), 1.0E-6D);
        assertEquals(10.0D, Math.toDegrees(Math.acos(clampDot(left.dot(forward)))), 1.0E-6D);

        Vec3 pitched = new Vec3(0.3D, 0.5D, -0.8D).normalize();
        Vec3 pitchedUp = new Vec3(-0.1D, 0.8D, 0.2D).normalize();
        for (double ang : new double[]{10.0D, -10.0D, 50.0D}) {
            Vec3 r = BallTubeLogic.rotateShotDirection(pitched, pitchedUp, ang);
            assertEquals(1.0D, r.length(), 1.0E-9D);
            double deg = Math.toDegrees(Math.acos(clampDot(r.dot(pitched))));
            assertEquals(Math.abs(ang), deg, 1.0E-5D, "angle=" + ang);
        }
    }

    private static double clampDot(double d) {
        return Math.max(-1.0D, Math.min(1.0D, d));
    }

    @Test
    @DisplayName("CD乘算：无附魔10、快装III 4、连弩III 5、双III 2、下限1")
    void cooldownTicks() {
        assertEquals(10, BallTubeLogic.cooldownTicks(10, 0, 0, 0.2F, 0.15F));
        assertEquals(4, BallTubeLogic.cooldownTicks(10, 3, 0, 0.2F, 0.15F));
        assertEquals(5, BallTubeLogic.cooldownTicks(10, 0, 3, 0.2F, 0.15F));
        assertEquals(2, BallTubeLogic.cooldownTicks(10, 3, 3, 0.2F, 0.15F));
        assertEquals(1, BallTubeLogic.cooldownTicks(10, 3, 3, 1.0F, 1.0F));
    }

    @Test
    @DisplayName("联装耐久加权平均：400*3+800*2 -> damage 240；全满 0；极低耐久保底")
    void weightedAverageDamage() {
        assertEquals(240, BallTubeLogic.weightedAverageDamage(800, 3, 400, 0, 0));
        assertEquals(0, BallTubeLogic.weightedAverageDamage(800, 3, 0, 0, 0));
        assertEquals(799, BallTubeLogic.weightedAverageDamage(800, 3, 800, 800, 800));
        assertTrue(BallTubeLogic.weightedAverageDamage(800, 1, 800, 800, 800) >= 1);
    }

    @Test
    @DisplayName("正二十面体20方向：单位长度、两两不重合、中心对称")
    void icosahedronDirections() {
        List<Vec3> dirs = BallTubeLogic.ICOSAHEDRON_FACE_DIRECTIONS;
        assertEquals(20, dirs.size());
        for (Vec3 v : dirs) {
            assertEquals(1.0D, v.length(), 1.0E-6D);
            boolean hasOpposite = false;
            for (Vec3 u : dirs) {
                if (u.distanceTo(v.scale(-1.0D)) < 1.0E-6D) {
                    hasOpposite = true;
                    break;
                }
            }
            assertTrue(hasOpposite, "缺少中心对称方向 " + v);
        }
        for (int i = 0; i < dirs.size(); i++) {
            for (int j = i + 1; j < dirs.size(); j++) {
                assertTrue(dirs.get(i).distanceTo(dirs.get(j)) > 1.0E-6D, "方向重复 " + i + "/" + j);
            }
        }
    }

    @Test
    @DisplayName("空爆计划：永久坚固/满耐久/恰好20/残耐久7/无耐久0；无放回方向")
    void airburstPlan() {
        BallTubeLogic.AirburstPlan forever = BallTubeLogic.computeAirburstPlan(-1, 20);
        assertEquals(20, forever.projectileCount());
        assertEquals(-1, forever.remainingParentToughness());
        assertFalse(forever.destroyParent());

        BallTubeLogic.AirburstPlan full = BallTubeLogic.computeAirburstPlan(99, 20);
        assertEquals(20, full.projectileCount());
        assertEquals(79, full.remainingParentToughness());
        assertFalse(full.destroyParent());

        BallTubeLogic.AirburstPlan exact = BallTubeLogic.computeAirburstPlan(20, 20);
        assertEquals(20, exact.projectileCount());
        assertEquals(0, exact.remainingParentToughness());
        assertTrue(exact.destroyParent());

        BallTubeLogic.AirburstPlan residual = BallTubeLogic.computeAirburstPlan(7, 20);
        assertEquals(7, residual.projectileCount());
        assertEquals(0, residual.remainingParentToughness());
        assertTrue(residual.destroyParent());
        List<Vec3> picked = BallTubeLogic.pickAirburstDirections(7, new java.util.Random(12345L));
        assertEquals(7, picked.size());
        for (int i = 0; i < picked.size(); i++) {
            for (int j = i + 1; j < picked.size(); j++) {
                assertTrue(picked.get(i).distanceTo(picked.get(j)) > 1.0E-6D);
            }
        }

        BallTubeLogic.AirburstPlan none = BallTubeLogic.computeAirburstPlan(0, 20);
        assertEquals(1, none.projectileCount());
        assertEquals(0, none.remainingParentToughness());
        assertTrue(none.destroyParent());
        assertEquals(20, BallTubeLogic.pickAirburstDirections(25, new java.util.Random(1L)).size());
    }

    @Test
    @DisplayName("资源完整性：普通5件+空爆5件=10贴图/20模型/10配方/sounds/标签/本地化；ball_tube_11已清除")
    void resourcesAndTags() throws Exception {
        String[] normal = {"ball_tube", "ball_tube_3", "ball_tube_5", "ball_tube_7", "ball_tube_9"};
        String[] airburst = {"airburst_ball_tube", "airburst_ball_tube_3", "airburst_ball_tube_5",
                "airburst_ball_tube_7", "airburst_ball_tube_9"};
        List<String> all = new ArrayList<>();
        for (String id : normal) {
            all.add(id);
        }
        for (String id : airburst) {
            all.add(id);
        }
        for (String id : all) {
            assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/textures/item/" + id + ".png")),
                    "缺贴图 " + id);
            String itemModel = read("src/main/resources/assets/rotation_craft/items/" + id + ".json");
            assertTrue(itemModel.contains("\"model\": \"rotation_craft:item/" + id + "\""));
            String model = read("src/main/resources/assets/rotation_craft/models/item/" + id + ".json");
            assertTrue(model.contains("\"parent\": \"minecraft:item/handheld\""));
            assertTrue(model.contains("\"layer0\": \"rotation_craft:item/" + id + "\""));
        }
        // ball_tube_11 全部清除
        assertFalse(Files.exists(Path.of("src/main/resources/assets/rotation_craft/textures/item/ball_tube_11.png")));
        assertFalse(Files.exists(Path.of("src/main/resources/assets/rotation_craft/items/ball_tube_11.json")));
        assertFalse(Files.exists(Path.of("src/main/resources/assets/rotation_craft/models/item/ball_tube_11.json")));
        assertFalse(Files.exists(Path.of("src/main/resources/data/rotation_craft/recipe/ball_tube_11.json")));
        String zh = read("src/main/resources/assets/rotation_craft/lang/zh_cn.json");
        String en = read("src/main/resources/assets/rotation_craft/lang/en_us.json");
        assertFalse(zh.contains("ball_tube_11"));
        assertFalse(en.contains("ball_tube_11"));

        String tubeRecipe = read("src/main/resources/data/rotation_craft/recipe/ball_tube.json");
        assertTrue(tubeRecipe.contains("minecraft:crafting_shaped"));
        assertTrue(tubeRecipe.contains("minecraft:leather"));
        assertTrue(tubeRecipe.contains("minecraft:iron_ingot"));
        String airRecipe = read("src/main/resources/data/rotation_craft/recipe/airburst_ball_tube.json");
        assertTrue(airRecipe.contains("minecraft:crafting_shaped"));
        assertTrue(airRecipe.contains("minecraft:iron_chain"));
        assertTrue(airRecipe.contains("minecraft:dispenser"));
        assertTrue(airRecipe.contains("rotation_craft:airburst_ball_tube"));

        String[][] normalUp = {
                {"ball_tube", "ball_tube_3", "ball_tube"},
                {"ball_tube_3", "ball_tube_5", "ball_tube"},
                {"ball_tube_5", "ball_tube_7", "ball_tube"},
                {"ball_tube_7", "ball_tube_9", "ball_tube"}
        };
        for (String[] up : normalUp) {
            String json = read("src/main/resources/data/rotation_craft/recipe/" + up[1] + ".json");
            assertTrue(json.contains("rotation_craft:ball_tube_upgrade"));
            assertTrue(json.contains("\"side\": \"rotation_craft:" + up[2] + "\""));
            assertTrue(json.contains("\"center\": \"rotation_craft:" + up[0] + "\""));
            assertTrue(json.contains("\"result\": \"rotation_craft:" + up[1] + "\""));
        }
        String[][] airUp = {
                {"airburst_ball_tube", "airburst_ball_tube_3"},
                {"airburst_ball_tube_3", "airburst_ball_tube_5"},
                {"airburst_ball_tube_5", "airburst_ball_tube_7"},
                {"airburst_ball_tube_7", "airburst_ball_tube_9"}
        };
        for (String[] up : airUp) {
            String json = read("src/main/resources/data/rotation_craft/recipe/" + up[1] + ".json");
            assertTrue(json.contains("rotation_craft:ball_tube_upgrade"));
            assertTrue(json.contains("\"side\": \"rotation_craft:airburst_ball_tube\""));
            assertTrue(json.contains("\"center\": \"rotation_craft:" + up[0] + "\""));
            assertTrue(json.contains("\"result\": \"rotation_craft:" + up[1] + "\""));
        }
        // 配方拴绳槽修复（ry==0 && rx==1 必须允许）
        String recipeJava = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTubeUpgradeRecipe.java");
        assertTrue(recipeJava.contains("rx == 0 || rx == 1 || rx == 2"));
        assertTrue(recipeJava.contains("left.getItem() != this.side.value()"));
        assertTrue(recipeJava.contains("Item.CODEC.fieldOf(\"side\")"));
        assertTrue(recipeJava.contains("Item.STREAM_CODEC, BallTubeUpgradeRecipe::side"));

        String sounds = read("src/main/resources/assets/rotation_craft/sounds.json");
        assertTrue(sounds.contains("\"ball_tube_fire\""));
        assertTrue(sounds.contains("\"ball_airburst\""));
        assertTrue(sounds.contains("subtitles.rotation_craft.ball_airburst"));
        int volCount = sounds.split("\\\"volume\\\": 0\\.2", -1).length - 1;
        assertTrue(volCount >= 8, "两组 explode 各 4 条音量 0.2，实际=" + volCount);

        String crossbowTag = read("src/main/resources/data/minecraft/tags/item/enchantable/crossbow.json");
        String durabilityTag = read("src/main/resources/data/minecraft/tags/item/enchantable/durability.json");
        String vanishingTag = read("src/main/resources/data/minecraft/tags/item/enchantable/vanishing.json");
        for (String id : all) {
            String expected = "\"rotation_craft:" + id + "\"";
            assertTrue(crossbowTag.contains(expected), "crossbow 缺 " + id);
            assertTrue(durabilityTag.contains(expected), "durability 缺 " + id);
            assertTrue(vanishingTag.contains(expected), "vanishing 缺 " + id);
        }
        assertFalse(crossbowTag.contains("ball_tube_11"));
        assertFalse(durabilityTag.contains("ball_tube_11"));
        assertFalse(vanishingTag.contains("ball_tube_11"));

        for (String id : all) {
            assertTrue(zh.contains("\"item.rotation_craft." + id + "\""));
            assertTrue(en.contains("\"item.rotation_craft." + id + "\""));
        }
        assertTrue(zh.contains("tooltip.rotation_craft.ball_tube.charge"));
        assertTrue(en.contains("tooltip.rotation_craft.ball_tube.charge"));
        assertTrue(zh.contains("subtitles.rotation_craft.ball_tube_fire"));
        assertTrue(en.contains("subtitles.rotation_craft.ball_tube_fire"));
        assertTrue(zh.contains("subtitles.rotation_craft.ball_airburst"));
        assertTrue(en.contains("subtitles.rotation_craft.ball_airburst"));
        assertTrue(zh.contains("\"空爆球筒\""));
        assertTrue(en.contains("\"Airburst Ball Tube\""));
    }
    @Test
    @DisplayName("2.0.0.28：分身不占票据/配额12/64/尖啸-空爆协同/粒子降载/退墙判定修复")
    void companionTicketAndAirburstShriekFixes() throws Exception {
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("this.returnToOwner && !this.multishotSide && this.level() instanceof ServerLevel ticketLevel"));
        assertTrue(core.contains("&& !this.homingBack && !this.shriekDone"));
        assertTrue(core.contains("this.triggerAirburst(shriekLevel);"));
        assertTrue(core.contains("this.shriekAllowed() && !this.airburstSilenced && this.traitFired(TRAIT_SHRIEK)"));
        assertTrue(core.contains("this.homingBack = false;"));
        assertTrue(core.contains("this.noPhysics = false;"));
        assertTrue(core.contains("this.setNoGravity(false);"));
        assertTrue(core.contains("if (this.level().noCollision(this, dims.makeBoundingBox(cand[0], cand[1], cand[2]))) {"));
        assertFalse(core.contains("if (!this.level().noCollision(this, dims.makeBoundingBox(cand[0], cand[1], cand[2]))) {"));

        String config = read("src/main/java/com/mcmodworkspace/rotationcraft/Config.java");
        assertTrue(config.contains(".defineInRange(\"maxForcedChunksPerPlayer\", 12, 0, 64);"));
        assertTrue(config.contains(".defineInRange(\"maxForcedChunksPerLevel\", 64, 0, 256);"));

        String extra = read("src/main/java/com/mcmodworkspace/rotationcraft/BallExtraTraits.java");
        assertTrue(extra.contains("level.isPositionEntityTicking(p)"));
        assertTrue(extra.contains("traveled > 16.0D || !level.isLoaded(p)"));
        assertTrue(extra.contains("ball.isMultishotSide()"));
        assertTrue(extra.contains("shriekBurst(ServerLevel level, Vec3 center, boolean lightweight)"));
        assertTrue(extra.contains("int points = lightweight ? 8 : 24;"));
        assertTrue(extra.contains("shriekBurst(level, end, ball.isMultishotSide())"));
    }
    @Test
    @DisplayName("2.0.0.38：正十二面体外接球半径与20顶点30条棱长2.0")
    void airburstDodecahedronGeometry() {
        double edge = 2.0D;
        double radius = BallTubeLogic.dodecahedronCircumradius(edge);
        assertEquals(edge * Math.sqrt(3.0D) * ((1.0D + Math.sqrt(5.0D)) / 2.0D) / 2.0D, radius, 1.0E-9D);
        List<Vec3> dirs = BallTubeLogic.ICOSAHEDRON_FACE_DIRECTIONS;
        assertEquals(20, dirs.size());
        List<Vec3> vertices = new ArrayList<>();
        for (Vec3 d : dirs) {
            vertices.add(d.scale(radius));
        }
        double min = Double.MAX_VALUE;
        int edgeCount = 0;
        for (int i = 0; i < vertices.size(); i++) {
            for (int j = i + 1; j < vertices.size(); j++) {
                double dist = vertices.get(i).distanceTo(vertices.get(j));
                if (dist < min) min = dist;
                if (Math.abs(dist - edge) <= 1.0E-6D) edgeCount++;
            }
        }
        assertEquals(edge, min, 1.0E-6D);
        assertEquals(30, edgeCount);
        assertEquals(0.0D, BallTubeLogic.dodecahedronCircumradius(0.0D), 1.0E-9D);
    }

    @Test
    @DisplayName("2.0.0.38：空爆子球三阶段 EXPANDING/PAUSING/RELEASE")
    void airburstStageStep() {
        Vec3 origin = new Vec3(1.0D, 2.0D, 3.0D);
        Vec3 dir = new Vec3(1.0D, 2.0D, 2.0D);
        double radius = BallTubeLogic.dodecahedronCircumradius(2.0D);
        int exp = 8;
        int pause = 6;
        Vec3 unit = dir.normalize();
        Vec3 vertex = origin.add(unit.scale(radius));
        Vec3 prev = origin;
        for (int step = 1; step <= exp; step++) {
            BallTubeLogic.AirburstStageStep s = BallTubeLogic.computeAirburstStageStep(
                    origin, dir, radius, step, exp, pause);
            assertEquals(BallTubeLogic.AirburstStagePhase.EXPANDING, s.phase(), "step=" + step);
            double stepLen = s.position().distanceTo(prev);
            if (step > 1) {
                assertEquals(radius / exp, stepLen, 1.0E-6D, "匀速 step=" + step);
            }
            prev = s.position();
            if (step == exp) {
                assertEquals(vertex, s.position());
                assertEquals(Vec3.ZERO, s.velocity());
            }
        }
        for (int step = exp + 1; step <= exp + pause; step++) {
            BallTubeLogic.AirburstStageStep s = BallTubeLogic.computeAirburstStageStep(
                    origin, dir, radius, step, exp, pause);
            assertEquals(BallTubeLogic.AirburstStagePhase.PAUSING, s.phase(), "step=" + step);
            assertEquals(vertex, s.position());
            assertEquals(Vec3.ZERO, s.velocity());
        }
        BallTubeLogic.AirburstStageStep release = BallTubeLogic.computeAirburstStageStep(
                origin, dir, radius, exp + pause + 1, exp, pause);
        assertEquals(BallTubeLogic.AirburstStagePhase.RELEASE, release.phase());
        assertEquals(vertex, release.position());
        assertEquals(Vec3.ZERO, release.velocity());
    }

    @Test
    @DisplayName("2.0.0.38：Config三项与Core三阶段源码契约")
    void airburstStagingSourceContracts() throws Exception {
        String config = read("src/main/java/com/mcmodworkspace/rotationcraft/Config.java");
        assertTrue(config.contains("airburstDodecahedronEdgeLength"));
        assertTrue(config.contains("airburstExpandTicks"));
        assertTrue(config.contains("airburstPauseTicks"));
        assertTrue(config.contains("public static double airburstDodecahedronEdgeLength()"));
        assertTrue(config.contains("public static int airburstExpandTicks()"));
        assertTrue(config.contains("public static int airburstPauseTicks()"));
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("DATA_AIRBURST_STAGING"));
        assertTrue(core.contains("startAirburstStaging"));
        assertTrue(core.contains("computeAirburstStageStep"));
        assertTrue(core.contains("this.isAirburstStaging()"));
    }
    @Test
    @DisplayName("2.0.0.39：clampedAirburstRadius 无墙/靠墙/极近保底与源码契约")
    void airburstRadiusClamp() throws Exception {
        assertEquals(2.80D, BallTubeLogic.clampedAirburstRadius(2.80D, false, 0.0D, 0.35D), 1.0E-9D);
        assertEquals(1.15D, BallTubeLogic.clampedAirburstRadius(2.80D, true, 1.50D, 0.35D), 1.0E-9D);
        assertEquals(0.25D, BallTubeLogic.clampedAirburstRadius(2.80D, true, 0.10D, 0.35D), 1.0E-9D);
        assertEquals(BallTubeLogic.AIRBURST_WALL_MARGIN, 0.35D, 1.0E-9D);
        assertEquals(BallTubeLogic.AIRBURST_MIN_EXPAND_RADIUS, 0.25D, 1.0E-9D);
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("clampedAirburstRadius"));
        assertTrue(core.contains("noCollision"));
    }
}