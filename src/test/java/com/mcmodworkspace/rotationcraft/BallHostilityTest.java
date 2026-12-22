package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 1.2.3.88：damage_tester 假人敌对 ID 判定纯逻辑测试 */
class BallHostilityTest {

    @Test
    @DisplayName("damage_tester 四种假人变种 ID 全部识别为敌对")
    void dummyIdsHostile() {
        assertTrue(BallHostility.isDummyHostileId(
                Identifier.fromNamespaceAndPath("damage_tester", "damage_tester")));
        assertTrue(BallHostility.isDummyHostileId(
                Identifier.fromNamespaceAndPath("damage_tester", "small_damage_tester")));
        assertTrue(BallHostility.isDummyHostileId(
                Identifier.fromNamespaceAndPath("damage_tester", "hanging_damage_tester")));
        assertTrue(BallHostility.isDummyHostileId(
                Identifier.fromNamespaceAndPath("damage_tester", "minecart_damage_tester")));
        assertTrue(BallHostility.isDummyHostileId(
                Identifier.fromNamespaceAndPath("damage_tester", "custom_damage_tester")));
    }

    @Test
    @DisplayName("其它命名空间 / 普通生物 / 非假人 path / null 一律 false")
    void nonDummyRejected() {
        assertFalse(BallHostility.isDummyHostileId(null));
        assertFalse(BallHostility.isDummyHostileId(
                Identifier.fromNamespaceAndPath("minecraft", "zombie")));
        assertFalse(BallHostility.isDummyHostileId(
                Identifier.fromNamespaceAndPath("rotation_craft", "damage_tester")));
        assertFalse(BallHostility.isDummyHostileId(
                Identifier.fromNamespaceAndPath("damage_tester", "tester")));
        assertFalse(BallHostility.isHostile(null));
    }
}