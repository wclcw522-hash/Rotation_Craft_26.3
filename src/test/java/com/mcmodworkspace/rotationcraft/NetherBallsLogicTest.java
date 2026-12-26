package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mcmodworkspace.rotationcraft.entity.BallHeatHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 2.0.0.3 下界篇章：狱火球合并、【狱火】命中爆发、粘附与碎片规则纯逻辑测试 */
class NetherBallsLogicTest {

    private static BallBehavior.BallProfile profile(int flags, int hellfire, int ancient) {
        return new BallBehavior.BallProfile(3.0F, 0, 10.0F, 1.0F, 4, 0, 6, 3, 100,
                null, List.of(), 0, 0, 0, 0.0D, null, 1.0F, 0.0F, false, 0,
                false, false, 0, 0, false, 0, flags, 0, false, false, false, 0,
                0.0D, 0, 0.0D, hellfire, ancient, BallBehavior.DEFAULT_FLAIL_ROPE_LENGTH);
    }

    private static String readSrc(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("【狱火】命中一次触发 + 数值类碎片切分/相加/取整")
    void hellfireNumericFragment() {
        assertFalse(BallHeatHelper.shouldTriggerHellfireOnHit(0, false));
        assertTrue(BallHeatHelper.shouldTriggerHellfireOnHit(50, false));
        assertFalse(BallHeatHelper.shouldTriggerHellfireOnHit(50, true));

        BallBehavior.BallProfile p = profile(0, 50, 0);
        assertTrue(p.hasHellfire());
        assertEquals(50, p.hellfireThreshold());
        assertFalse(profile(0, 0, 0).hasHellfire());

        BallFragments.Fragment half = BallFragments.of(p, false).scaled(0.5D);
        assertEquals(25.0D, half.hellfire(), 1.0E-9D);
        BallFragments.Fragment quarter = BallFragments.of(p, false).scaled(0.25D);
        assertEquals(12.5D, quarter.hellfire(), 1.0E-9D);
        BallFragments.Fragment pair = BallFragments.combinePair(half, half);
        assertEquals(50.0D, pair.hellfire(), 1.0E-9D);

        BallFragments.Fragment a = BallFragments.of(profile(0, 50, 0), false);
        BallFragments.Fragment b = BallFragments.of(profile(0, 80, 0), false);
        assertEquals(130.0D, BallFragments.combinePair(a, b).hellfire(), 1.0E-9D);
        BallFragments.Fragment quad = BallFragments.combineQuad(a, b, a, b);
        assertEquals(260.0D, quad.hellfire(), 1.0E-9D);

        // 不够份数（0 份）→ 0；四合一 ≥1 份 floor 相加
        BallFragments.Fragment zero = BallFragments.of(profile(0, 0, 0), false);
        BallFragments.Fragment tiny = new BallFragments.Fragment(0, 0, 0, 0, 0, 0, false, false, false,
                0, false, false, false, 0, 0, 0, 0, false, false, false, 0, 0, 0, 0, 1.5D, 0);
        assertEquals(3.0D, BallFragments.combineQuad(zero, zero, tiny, tiny).hellfire(), 1.0E-9D);
    }

    @Test
    @DisplayName("【引雷】满热边沿单次触发；【耐热】组合球必定生效且不进概率列表")
    void thunderEdgeAndHeatResistant() {
        assertTrue(BallHeatHelper.shouldTriggerThunder(50.0F, 50, false));
        assertFalse(BallHeatHelper.shouldTriggerThunder(50.0F, 50, true));
        assertFalse(BallHeatHelper.shouldTriggerThunder(49.0F, 50, false));
        assertFalse(BallHeatHelper.shouldTriggerThunder(50.0F, 0, false));

        BallFragments.Fragment frag = BallFragments.of(profile(BallBehavior.BallProfile.FLAG_HEAT_RESISTANT, 0, 0), false);
        assertTrue((BallFragments.combinePair(frag.scaled(0.5), frag.scaled(0.5)).flags()
                & BallBehavior.BallProfile.FLAG_HEAT_RESISTANT) != 0);
        assertTrue(BallChanceTrait.PER_THROW.stream().noneMatch(t -> t.id().equals("heat_resistant")));
        assertTrue(BallChanceTrait.PER_THROW.stream().noneMatch(t -> t.id().equals("high_heat")));
        assertTrue(BallChanceTrait.PER_THROW.stream().anyMatch(t -> t.id().equals("evocation")));
    }

    @Test
    @DisplayName("【唤魔】附魔书态判定纯逻辑")
    void evocationBookMode() {
        assertTrue(BallEvocation.isEnchantedBookMode(true, true));
        assertFalse(BallEvocation.isEnchantedBookMode(true, false));
        assertFalse(BallEvocation.isEnchantedBookMode(false, true));
        assertFalse(BallEvocation.isEnchantedBookMode(false, false));
    }

    @Test
    @DisplayName("【远古】伤害增幅 level%；每秒 10% 最大生命值流失至 <=1.0 触发斩杀")
    void ancientAmplifyAndDrain() {
        assertEquals(101.0F, AncientExecutionTracker.amplify(100.0F, 1), 1.0E-4F);
        assertEquals(150.0F, AncientExecutionTracker.amplify(100.0F, 50), 1.0E-4F);
        assertEquals(100.0F, AncientExecutionTracker.amplify(100.0F, 0), 1.0E-4F);

        double perTick = 100.0D * 0.10D / 20.0D;
        double accum = 0.0D;
        accum = AncientExecutionTracker.nextAccumulated(100.0D, accum, 0.10D);
        assertEquals(perTick, accum, 1.0E-6D);
        for (int i = 1; i < 20; i++) {
            accum = AncientExecutionTracker.nextAccumulated(100.0D, accum, 0.10D);
        }
        assertEquals(10.0D, accum, 1.0E-6D);
        assertFalse(AncientExecutionTracker.shouldExecute(100.0D, accum));
        double maxAccum = AncientExecutionTracker.nextAccumulated(100.0D, 99.0D, 0.10D);
        assertEquals(99.0D, maxAccum, 1.0E-6D);
        assertTrue(AncientExecutionTracker.shouldExecute(100.0D, maxAccum));
        assertFalse(AncientExecutionTracker.shouldExecute(100.0D, 98.5D));
    }

    @Test
    @DisplayName("2.0.0.3 资源与代码一致性：hellfire_ball 合并、旧球/高热清理、索引 21..23")
    void nether203Consistency() throws Exception {
        String modItems = readSrc("src/main/java/com/mcmodworkspace/rotationcraft/ModItems.java");
        assertTrue(modItems.contains("HELLFIRE_BALL"));
        assertTrue(modItems.contains("\"hellfire_ball\""));
        assertFalse(modItems.contains("NETHERRACK_BALL"));
        assertFalse(modItems.contains("MAGMA_BALL"));

        String behavior = readSrc("src/main/java/com/mcmodworkspace/rotationcraft/BallBehavior.java");
        assertTrue(behavior.contains("override(ModItems.HELLFIRE_BALL.get(), DEFAULT"));
        assertTrue(behavior.contains(".withToughness(20)"));
        assertTrue(behavior.contains(".withRarity(16)"));
        assertTrue(behavior.contains(".withHellfire(50)"));
        assertTrue(behavior.contains(".withSoundType(SoundType.STONE)"));
        assertFalse(behavior.contains("FLAG_HIGH_HEAT"));
        assertFalse(behavior.contains("hasHighHeat"));
        assertFalse(behavior.contains("NETHERRACK_BALL"));
        assertFalse(behavior.contains("MAGMA_BALL"));

        String cfg = readSrc("src/main/java/com/mcmodworkspace/rotationcraft/Config.java");
        assertFalse(cfg.contains("HIGH_HEAT_TRANSFER_AMOUNT"));
        assertFalse(cfg.contains("HELLFIRE_HEAT_TRANSFER_AMOUNT"));
        assertFalse(cfg.contains("hellfireHeatTransferAmount"));
        assertFalse(cfg.contains("highHeatTransferAmount"));
        assertFalse(cfg.contains("hellfireIgniteTicks"));
        assertTrue(cfg.contains("hellfireIgniteRadius\", 5.0D, 0.5D, 32.0D"));

        String heat = readSrc("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallHeatHelper.java");
        assertTrue(heat.contains("shouldTriggerHellfireOnHit"));
        assertTrue(heat.contains("triggerHellfireSplash"));
        assertFalse(heat.contains("canApplyHeatChange"));
        assertFalse(heat.contains("shouldTriggerHellfireIgnite"));
        assertFalse(heat.contains("igniteHellfire("));
        assertFalse(heat.contains("shouldApplyHighHeat"));

        String core = readSrc("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertFalse(core.contains("TRAIT_HIGH_HEAT"));
        assertFalse(core.contains("hasHighHeat"));
        assertFalse(core.contains("hasTouchedGround"));
        assertTrue(core.contains("hitResult.getLocation(), this.profile().hellfireThreshold()"));
        // tryClearHeat 不再拦截狱火
        int clearIdx = core.indexOf("public boolean tryClearHeat()");
        assertTrue(clearIdx > 0);
        String clearBody = core.substring(clearIdx, Math.min(core.length(), clearIdx + 260));
        assertFalse(clearBody.substring(0, clearBody.indexOf('}') + 1).contains("hasHellfire"));

        String stick = readSrc("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallStickHelper.java");
        assertFalse(stick.contains("hasHighHeat"));
        assertTrue(stick.contains("triggerHellfireSplash(level, ball, prof.hellfireThreshold())"));
        assertTrue(stick.contains("if (target == null || !target.isAlive() || target.isRemoved())"));

        // 资源
        assertTrue(Files.exists(Path.of("src/main/resources/data/rotation_craft/recipe/hellfire_ball.json")));
        assertFalse(Files.exists(Path.of("src/main/resources/data/rotation_craft/recipe/netherrack_ball.json")));
        assertFalse(Files.exists(Path.of("src/main/resources/data/rotation_craft/recipe/magma_ball.json")));
        String flail = readSrc("src/main/resources/assets/rotation_craft/items/flail.json");
        assertFalse(flail.contains("netherrack_ball"));
        assertFalse(flail.contains("magma_ball"));
        assertTrue(flail.contains("hellfire_ball"));
        String crossbow = readSrc("src/main/resources/assets/minecraft/items/crossbow.json");
        assertFalse(crossbow.contains("netherrack_ball"));
        assertFalse(crossbow.contains("magma_ball"));
        assertTrue(crossbow.contains("rotation_craft:hellfire_ball"));
        String lang = readSrc("src/main/resources/assets/rotation_craft/lang/zh_cn.json");
        assertFalse(lang.contains("item.rotation_craft.netherrack_ball"));
        assertFalse(lang.contains("item.rotation_craft.magma_ball"));
        assertFalse(lang.contains("short.netherrack"));
        assertFalse(lang.contains("short.magma"));
        assertFalse(lang.contains("entry.high_heat"));
        assertTrue(lang.contains("\"item.rotation_craft.hellfire_ball\": \"狱火球\""));
        assertTrue(lang.contains("\"ball.rotation_craft.short.hellfire\": \"狱火\""));
        assertTrue(lang.contains("\"tooltip.rotation_craft.entry.hellfire\": \"【狱火%1$s】命中后大范围加热\""));
        for (int idx = 21; idx <= 25; idx++) {
            assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/models/item/ball_half_" + idx + ".json")));
            assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/models/item/ball_quarter_" + idx + ".json")));
        }
        assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/models/item/ball_half_24.json")));
        assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/models/item/ball_half_25.json")));
        String combo = readSrc("src/main/resources/assets/rotation_craft/items/combo_ball.json");
        for (int idx = 21; idx <= 25; idx++) {
            assertEquals(8, combo.split("combo_piece_" + idx + "_", -1).length - 1);
        }

    }
}
