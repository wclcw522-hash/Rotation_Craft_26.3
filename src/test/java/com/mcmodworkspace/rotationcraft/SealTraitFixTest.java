package com.mcmodworkspace.rotationcraft;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 2.0.1.10 【封印】压制修复 */
class SealTraitFixTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("2.0.1.10：封印纯判定")
    void sealPureRules() {
        assertTrue(BallExtraTraits.isSealedUntil(100L, 50L));
        assertFalse(BallExtraTraits.isSealedUntil(100L, 100L));
        assertFalse(BallExtraTraits.isSealedUntil(100L, 150L));
        assertFalse(BallExtraTraits.isSealedUntil(0L, 0L));
        assertTrue(BallExtraTraits.shouldBlockSealedTargetChange(true, true));
        assertFalse(BallExtraTraits.shouldBlockSealedTargetChange(true, false));
        assertFalse(BallExtraTraits.shouldBlockSealedTargetChange(false, true));
        assertTrue(BallExtraTraits.shouldCancelSealedDirectAttack(true, true));
        assertFalse(BallExtraTraits.shouldCancelSealedDirectAttack(true, false));
        assertFalse(BallExtraTraits.shouldCancelSealedDirectAttack(false, true));
    }

    @Test
    @DisplayName("2.0.1.10：封印拦截事件与清目标源码契约")
    void sealSourceContracts() throws Exception {
        String extra = read("src/main/java/com/mcmodworkspace/rotationcraft/BallExtraTraits.java");
        assertTrue(extra.contains("LivingChangeTargetEvent"));
        assertTrue(extra.contains("EntityTickEvent.Pre"));
        assertTrue(extra.contains("LivingIncomingDamageEvent"));
        assertTrue(extra.contains("setLastHurtByMob(null)"));
        assertTrue(extra.contains("stopBeingAngry()"));
        assertTrue(extra.contains("setSwellDir(-1)"));
        assertTrue(extra.contains("stopUsingItem()"));
        assertFalse(extra.contains("if (mob instanceof Enemy) {"));
        String blaze = read("src/main/java/com/mcmodworkspace/rotationcraft/mixin/BlazeAttackGoalMixin.java");
        assertTrue(blaze.contains("BallExtraTraits.isSealed(this.blaze)"));
        int smokeStart = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java")
                .indexOf("public static void onMobDamaged");
        String smoke = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        int smokeEnd = smoke.indexOf("markProvoked", smokeStart);
        assertTrue(smokeStart > 0 && smokeEnd > smokeStart
                && smoke.substring(smokeStart, smokeEnd).contains("BallExtraTraits.isSealed(mob)"));
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        int tf = core.indexOf("public boolean traitFired(int traitBit)");
        assertTrue(tf > 0 && core.substring(tf, tf + 260).contains("if (!this.traitsRolled && !this.level().isClientSide())"));
    }
}