package com.mcmodworkspace.rotationcraft;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 2.0.0.49 每趟投掷保底扣 1 点耐久测试。 */
class BallThrowDurabilityCostTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("shouldApplyMinimumThrowCost 全分支")
    void minimumThrowCostBranches() {
        assertTrue(ProjectileDamageLogic.shouldApplyMinimumThrowCost(20, false, false, false, false));
        assertFalse(ProjectileDamageLogic.shouldApplyMinimumThrowCost(19, true, false, false, false));
        assertFalse(ProjectileDamageLogic.shouldApplyMinimumThrowCost(-1, false, false, false, false));
        assertFalse(ProjectileDamageLogic.shouldApplyMinimumThrowCost(0, false, false, false, false));
        assertFalse(ProjectileDamageLogic.shouldApplyMinimumThrowCost(20, false, true, false, false));
        assertFalse(ProjectileDamageLogic.shouldApplyMinimumThrowCost(20, false, false, true, false));
        assertFalse(ProjectileDamageLogic.shouldApplyMinimumThrowCost(20, false, false, false, true));
    }

    @Test
    @DisplayName("2.0.0.49 保底扣耐久源码契约")
    void durabilitySourceContracts() throws Exception {
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("durabilityConsumedThisThrow"));
        assertTrue(core.contains("rc_durability_consumed"));
        assertTrue(core.contains("ensureMinimumThrowDurabilityCost"));
        assertTrue(core.contains("this.consumeDurability(\"尖啸\");"));
        assertTrue(core.contains("this.consumeDurability(\"反弹\");"));
        String helper = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallReturnHelper.java");
        assertTrue(helper.contains("ball.ensureMinimumThrowDurabilityCost()"));
        String system = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseSystem.java");
        assertTrue(system.contains("BallItem.remainingToughness(firedBall"));
        assertTrue(system.contains("fallback.setWeight(prof.weight())"));
        assertTrue(system.contains("fallback.setBounce(prof.bounce())"));
    }
}
