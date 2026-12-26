package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mcmodworkspace.rotationcraft.entity.BallSnowballHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** 2.0.0.41 词条联动与 MC 26.3 damageCooldownTime 回归测试 */
class BallTraitSynergyRegressionTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    private static int count(String source, String needle) {
        int n = 0;
        int i = 0;
        while ((i = source.indexOf(needle, i)) >= 0) {
            n++;
            i += needle.length();
        }
        return n;
    }

    @Test
    @DisplayName("尖啸远古触发纯逻辑全分支")
    void ancientOnShriekHurtBranches() {
        assertTrue(BallExtraTraits.shouldTriggerAncientOnShriekHurt(true, 1.0F, true));
        assertFalse(BallExtraTraits.shouldTriggerAncientOnShriekHurt(false, 1.0F, true));
        assertFalse(BallExtraTraits.shouldTriggerAncientOnShriekHurt(true, 0.0F, true));
        assertFalse(BallExtraTraits.shouldTriggerAncientOnShriekHurt(true, -1.0F, true));
        assertFalse(BallExtraTraits.shouldTriggerAncientOnShriekHurt(true, 1.0F, false));
    }

    @Test
    @DisplayName("善良同阵营避友纯逻辑全分支")
    void kindnessSameSideBranches() {
        assertTrue(BallExtraTraits.shouldAvoidSameSideByKindness(true, true, true, true));
        assertFalse(BallExtraTraits.shouldAvoidSameSideByKindness(false, true, true, true));
        assertFalse(BallExtraTraits.shouldAvoidSameSideByKindness(true, false, true, true));
        assertFalse(BallExtraTraits.shouldAvoidSameSideByKindness(true, true, false, true));
        assertFalse(BallExtraTraits.shouldAvoidSameSideByKindness(true, true, true, false));
    }

    @Test
    @DisplayName("滚雪球：狱火/远古合并与纯词条不被跳过")
    void snowballMergeTraits() {
        assertEquals(8, BallSnowballHelper.mergeHellfire(3, 5));
        assertEquals(5, BallSnowballHelper.mergeHellfire(-1, 5));
        assertEquals(5, BallSnowballHelper.mergeHellfire(5, -2));
        assertEquals(50, BallSnowballHelper.mergeAncientThreshold(10, 50));
        assertEquals(5, BallSnowballHelper.mergeAncientThreshold(5, -1));

        assertTrue(BallSnowballHelper.hasMergeableSpecialTraits(profile(50, 0, 0, 0)), "纯狱火不应被跳过");
        assertTrue(BallSnowballHelper.hasMergeableSpecialTraits(profile(0, 50, 0, 0)), "纯远古不应被跳过");
        assertTrue(BallSnowballHelper.hasMergeableSpecialTraits(profile(0, 0, 50, 0)), "纯引雷不应被跳过");
        assertTrue(BallSnowballHelper.hasMergeableSpecialTraits(profile(0, 0, 0, 40)), "纯熔融不应被跳过");
    }

    private static BallBehavior.BallProfile profile(int hellfire, int ancient, int thunder, int molten) {
        return new BallBehavior.BallProfile(
                0.0F, 0, 0.0F, 0.0F, 0, 0, 0, 0, 0, null, java.util.List.of(),
                0, 0, molten, 0.0D, null, 1.0F, 0.0F, false, 0, false, false,
                thunder, 0, false, 0, 0, 0, false, false, false, 0, 0.0D, 0, 0.0D, hellfire, ancient, BallBehavior.DEFAULT_FLAIL_ROPE_LENGTH);
    }

    @Test
    @DisplayName("源码契约：尖啸联动/无敌帧/范围避友/粘附缺口")
    void sourceContracts() throws Exception {
        String extra = read("src/main/java/com/mcmodworkspace/rotationcraft/BallExtraTraits.java");
        assertTrue(extra.contains("shouldTriggerAncientOnShriekHurt"));
        assertTrue(extra.contains("shouldAvoidSameSideByKindness"));
        assertTrue(extra.contains("shriekHurtWithTraits"));
        assertTrue(extra.contains("isProtectedByKindness"));
        assertTrue(extra.contains("living.damageCooldownTime = 0;"));
        assertTrue(extra.contains("dragon.damageCooldownTime = 0;"));
        assertEquals(2, count(extra, "shriekHurt("),
                "除方法定义与 shriekHurtWithTraits 内部外不应再有裸调 shriekHurt(");

        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("tryTriggerHellfireOnce"));

        String shock = read("src/main/java/com/mcmodworkspace/rotationcraft/BallShockChain.java");
        assertTrue(shock.contains("damageCooldownTime = 0;"));
        String ancient = read("src/main/java/com/mcmodworkspace/rotationcraft/AncientExecutionTracker.java");
        assertTrue(ancient.contains("damageCooldownTime = 0;"));
        String mob = read("src/main/java/com/mcmodworkspace/rotationcraft/MobBallSpecials.java");
        assertTrue(mob.contains("isInInvulnerableFrame"));
        assertTrue(mob.contains("onAncientHit"));
        String thunder = read("src/main/java/com/mcmodworkspace/rotationcraft/BallThunder.java");
        assertTrue(thunder.contains("TRAIT_KINDNESS"));
        assertTrue(thunder.contains("isSameSide"));
        String heat = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallHeatHelper.java");
        assertTrue(heat.contains("TRAIT_KINDNESS"));
        assertTrue(heat.contains("isSameSide"));
        String stick = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallStickHelper.java");
        assertTrue(stick.contains("allowSealPlayers"));
        assertTrue(stick.contains("EnderDragonPart"));
    }
}
