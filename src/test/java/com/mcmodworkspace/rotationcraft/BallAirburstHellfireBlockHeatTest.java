package com.mcmodworkspace.rotationcraft;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 2.0.0.44 狱火空爆热量、尖啸 PVP 门控与伏击龄测试。 */
class BallAirburstHellfireBlockHeatTest {

    @BeforeAll
    static void bootstrap() {
        TestConfigBootstrap.ensureLoaded();
    }

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("effectiveVolleyAge：空爆释放后重新计时，普通球按 tickCount")
    void effectiveVolleyAge() {
        assertEquals(7, ProjectileDamageLogic.effectiveVolleyAge(7, -1));
        assertEquals(3, ProjectileDamageLogic.effectiveVolleyAge(10, 7));
        assertEquals(0, ProjectileDamageLogic.effectiveVolleyAge(3, 9));
        assertEquals(0, ProjectileDamageLogic.effectiveVolleyAge(-5, -1));
    }

    @Test
    @DisplayName("尖啸 PVP 纯判定")
    void shriekPvpGate() {
        assertTrue(BallExtraTraits.shouldSkipShriekTargetByPvp(true, false));
        assertFalse(BallExtraTraits.shouldSkipShriekTargetByPvp(true, true));
        assertFalse(BallExtraTraits.shouldSkipShriekTargetByPvp(false, false));
        assertFalse(BallExtraTraits.shouldSkipShriekTargetByPvp(false, true));
    }

    @Test
    @DisplayName("狱火热量条目上限扩容与 addHeatRaw 不逐次成对写盘")
    void heatRawBatch() {
        assertEquals(16384, ProspectingHeatData.MAX_ENTRIES);
        ProspectingHeatData data = new ProspectingHeatData();
        data.addHeatRaw(BlockPos.ZERO, 3.0F, 10L, "heater");
        assertEquals(1, data.entryCount());
        data.addHeat(BlockPos.ZERO, 2.0F, 11L, "heater");
        assertEquals(1, data.entryCount());
    }

    @Test
    @DisplayName("2.0.0.44 板块一二源码契约")
    void sourceContracts() throws Exception {
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("rc_airburst_release_tick"));
        assertTrue(core.contains("rc_airburst_volley_id"));
        assertTrue(core.contains("child.airburstVolleyId = this.getId()"));
        assertTrue(core.contains("this.airburstReleaseTick = this.tickCount"));
        assertTrue(core.contains("effectiveVolleyAge"));
        assertTrue(core.contains("sameAirburstBatch"));
        assertTrue(core.contains("hitResult.getLocation(), this.profile().hellfireThreshold()"));
        String heat = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallHeatHelper.java");
        assertTrue(heat.contains("Vec3 hitCenter"));
        assertTrue(heat.contains("canPlaceOrModifyBlock(level, centerPos"));
        assertTrue(heat.contains("addHeatRaw"));
        assertTrue(heat.contains("markDirty()"));
        String traits = read("src/main/java/com/mcmodworkspace/rotationcraft/BallExtraTraits.java");
        assertTrue(traits.contains("shouldSkipShriekTargetByPvp"));
        assertEquals(3, count(traits, "shouldSkipShriekTargetByPvp(living instanceof Player"));
    }

    private static int count(String text, String needle) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(needle, idx)) >= 0) {
            count++;
            idx += needle.length();
        }
        return count;
    }
}
