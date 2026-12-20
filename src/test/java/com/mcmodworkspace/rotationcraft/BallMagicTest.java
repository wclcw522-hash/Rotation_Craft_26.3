package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 【魔法】命中判定：青金石球反弹回发射者时不施加负面效果。 */
class BallMagicTest {

    @Test
    @DisplayName("空目标不施加（shouldApplyVictimEffect 直接返回 false）")
    void nullTargetRejected() {
        assertFalse(BallMagic.shouldApplyVictimEffect(null, null));
    }

    @Test
    @DisplayName("决策表：目标存在才允许；发射者存在且是同一实体或同 UUID 时拒绝；owner 为空允许")
    void decisionTable() {
        // 发射者 = 自己（同一实体或同 UUID）→ false
        assertFalse(BallMagic.shouldApplyVictimEffect(true, true, true));
        // 其他实体（发射者存在但不同）→ true
        assertTrue(BallMagic.shouldApplyVictimEffect(true, true, false));
        // owner 为 null → true
        assertTrue(BallMagic.shouldApplyVictimEffect(true, false, false));
        // 目标为空 → false
        assertFalse(BallMagic.shouldApplyVictimEffect(false, false, false));
    }
}
