package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.waypoints.WaypointStyleAssets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 幻翼定位栏逻辑单测（作者 2026-12-16）——
 * 只测纯逻辑：样式识别与视野外角度钳位（不启动 Minecraft）。
 */
class PhantomLocatorTest {

    @Test
    @DisplayName("isPhantomStyle 只认本模组两个幻翼样式")
    void isPhantomStyleOnlyOwn() {
        assertTrue(PhantomLocator.isPhantomStyle(PhantomLocator.STYLE_NORMAL));
        assertTrue(PhantomLocator.isPhantomStyle(PhantomLocator.STYLE_DIVING));
        assertFalse(PhantomLocator.isPhantomStyle(WaypointStyleAssets.DEFAULT));
        assertFalse(PhantomLocator.isPhantomStyle(WaypointStyleAssets.BOWTIE));
        assertFalse(PhantomLocator.isPhantomStyle(null));
    }

    @Test
    @DisplayName("视野外钳位：-170→-60、-60→-60、+120→+60、NaN 跳过")
    void clampOffscreenAngle() {
        assertEquals(-60.0D, PhantomLocator.clampOffscreenAngle(-170.0D), 1.0E-9D, "-170 -> -60");
        assertEquals(-60.0D, PhantomLocator.clampOffscreenAngle(-60.0D), 1.0E-9D, "-60 -> -60");
        assertEquals(60.0D, PhantomLocator.clampOffscreenAngle(120.0D), 1.0E-9D, "+120 -> +60");
        assertTrue(Double.isNaN(PhantomLocator.clampOffscreenAngle(Double.NaN)), "NaN 跳过");
        // 视野内（-60 < angle <= 60）交给原版画，这里返回 NaN 跳过
        assertTrue(Double.isNaN(PhantomLocator.clampOffscreenAngle(0.0D)));
        assertTrue(Double.isNaN(PhantomLocator.clampOffscreenAngle(60.0D)));
        assertTrue(Double.isNaN(PhantomLocator.clampOffscreenAngle(-59.9D)));
        assertEquals(-60.0D, PhantomLocator.clampOffscreenAngle(-60.0001D), 1.0E-9D);
    }
}