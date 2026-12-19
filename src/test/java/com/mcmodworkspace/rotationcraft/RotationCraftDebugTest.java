package com.mcmodworkspace.rotationcraft;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RotationCraftDebugTest {

    @Test
    @DisplayName("effectiveTraitChance：未携带/未激活保持 0，已携带生效词条在 debug 下变为 1.0")
    void effectiveTraitChanceTest() {
        assertEquals(0.0D, RotationCraftDebug.effectiveTraitChance(0.0D, false), 1.0E-9D);
        assertEquals(0.0D, RotationCraftDebug.effectiveTraitChance(0.0D, true), 1.0E-9D);
        assertEquals(0.25D, RotationCraftDebug.effectiveTraitChance(0.25D, false), 1.0E-9D);
        assertEquals(1.0D, RotationCraftDebug.effectiveTraitChance(0.25D, true), 1.0E-9D);
        assertEquals(0.5D, RotationCraftDebug.effectiveTraitChance(0.5D, false), 1.0E-9D);
        assertEquals(1.0D, RotationCraftDebug.effectiveTraitChance(0.5D, true), 1.0E-9D);
        assertEquals(1.0D, RotationCraftDebug.effectiveTraitChance(1.0D, false), 1.0E-9D);
        assertEquals(1.0D, RotationCraftDebug.effectiveTraitChance(1.0D, true), 1.0E-9D);
        assertEquals(0.0D, RotationCraftDebug.effectiveTraitChance(-0.5D, true), 1.0E-9D);
    }

    @Test
    @DisplayName("debugMode 默认 false，setDebugMode 与 reset 正常切换")
    void debugModeToggleTest() {
        RotationCraftDebug.reset();
        assertFalse(RotationCraftDebug.isDebugMode());
        RotationCraftDebug.setDebugMode(true);
        assertTrue(RotationCraftDebug.isDebugMode());
        RotationCraftDebug.reset();
        assertFalse(RotationCraftDebug.isDebugMode());
        RotationCraftDebug.setDebugMode(true);
        RotationCraftDebug.setDebugMode(false);
        assertFalse(RotationCraftDebug.isDebugMode());
    }
}
