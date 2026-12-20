package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 1.2.3.82/83：逆流冷却组隔离与出手自捡宽限纯逻辑测试 */
class CooldownGroupsTest {

    @Test
    @DisplayName("逆流冷却组互相独立：active / flail / combo_ball / cluster")
    void groupsDistinct() {
        assertNotEquals(CooldownGroups.INVERT_ACTIVE, CooldownGroups.INVERT_FLAIL);
        assertNotEquals(CooldownGroups.INVERT_FLAIL, CooldownGroups.INVERT_COMBO);
        assertNotEquals(CooldownGroups.INVERT_COMBO, CooldownGroups.INVERT_CLUSTER);
        assertNotEquals(CooldownGroups.INVERT_FLAIL,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("rotation_craft", "flail"));
        assertNotEquals(CooldownGroups.INVERT_COMBO,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("rotation_craft", "combo_ball"));
        assertNotEquals(CooldownGroups.INVERT_CLUSTER,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("rotation_craft", "ball_cluster"));
    }

    @Test
    @DisplayName("resolveGroup：蓝色 CD 槽优先，其次逆流流星锤 / 逆流组合球 / 逆流球堆，普通物品返回 null")
    void resolveGroupTable() {
        assertEquals(CooldownGroups.INVERT_ACTIVE,
                CooldownGroups.resolveGroup(true, true, true, true));
        assertEquals(CooldownGroups.INVERT_FLAIL,
                CooldownGroups.resolveGroup(false, true, false, false));
        assertEquals(CooldownGroups.INVERT_COMBO,
                CooldownGroups.resolveGroup(false, false, true, false));
        assertEquals(CooldownGroups.INVERT_CLUSTER,
                CooldownGroups.resolveGroup(false, false, false, true));
        assertNull(CooldownGroups.resolveGroup(false, false, false, false));
    }

    @Test
    @DisplayName("出手自捡宽限：按出手后刻数判定（普通 ≥4 刻、流星锤 ≥10 刻），与实体 tickCount 无关")
    void selfPickupGrace() {
        assertFalse(TimeInvertLogic.canSelfPickup(0L, false));
        assertFalse(TimeInvertLogic.canSelfPickup(3L, false));
        assertTrue(TimeInvertLogic.canSelfPickup(4L, false));
        assertTrue(TimeInvertLogic.canSelfPickup(100L, false));
        assertFalse(TimeInvertLogic.canSelfPickup(0L, true));
        assertFalse(TimeInvertLogic.canSelfPickup(9L, true));
        assertTrue(TimeInvertLogic.canSelfPickup(10L, true));
        assertTrue(TimeInvertLogic.canSelfPickup(50L, true));
    }
}