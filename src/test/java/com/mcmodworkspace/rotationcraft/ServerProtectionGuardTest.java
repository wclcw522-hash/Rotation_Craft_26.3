package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** ServerProtectionGuard 纯逻辑决策与 BallPouchContainer 越界保护单测（1.2.3.79） */
class ServerProtectionGuardTest {

    @Test
    @DisplayName("方块破坏策略：未加载/发射器禁止/保护关闭/玩家出生点与交互/领地取消/mobGriefing")
    void blockPolicy() {
        // !loaded → false
        assertFalse(ServerProtectionGuard.decideBlockPolicy(false, false, false, true, 0, false, true, false, true, true, true));
        // dispenser 未允许 → false（即使保护关闭）
        assertFalse(ServerProtectionGuard.decideBlockPolicy(true, true, false, false, 2, false, false, false, true, false, true));
        // 保护关闭 → true
        assertTrue(ServerProtectionGuard.decideBlockPolicy(true, false, false, false, 0, true, false, true, true, false, false));
        // 玩家：出生点保护 / 交互权限 / 事件取消
        assertFalse(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 0, true, true, false, true, false, true));
        assertFalse(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 0, false, false, false, true, false, true));
        assertFalse(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 0, false, true, true, true, false, true));
        assertTrue(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 0, false, true, false, true, false, true));
        // 有主实体：mobGriefing 保护 + canEntityGrief + mayInteract
        assertFalse(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 1, false, true, false, true, false, true));
        assertTrue(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 1, false, true, false, true, true, false));
        assertTrue(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 1, false, true, false, false, false, false));
        assertFalse(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 1, false, false, false, true, true, true));
        // 无主：mobGriefing 游戏规则
        assertFalse(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 2, false, false, false, true, false, false));
        assertTrue(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 2, false, false, false, true, false, true));
        assertTrue(ServerProtectionGuard.decideBlockPolicy(true, false, false, true, 2, false, false, false, false, false, false));
        // 发射器允许：保护关闭 → true
        assertTrue(ServerProtectionGuard.decideBlockPolicy(true, true, true, false, 2, false, false, false, true, false, false));
    }

    @Test
    @DisplayName("方块放置/篡改策略：玩家/实体/无主（含发射器）与 onBlockPlace 取消")
    void placePolicy() {
        assertFalse(ServerProtectionGuard.decidePlacePolicy(false, false, false, true, 0, false, true, false, true, true, true));
        assertFalse(ServerProtectionGuard.decidePlacePolicy(true, true, false, false, 2, false, false, false, true, false, true));
        assertTrue(ServerProtectionGuard.decidePlacePolicy(true, false, false, false, 2, false, false, true, true, false, false));
        assertFalse(ServerProtectionGuard.decidePlacePolicy(true, false, false, true, 0, true, true, false, true, false, true));
        assertFalse(ServerProtectionGuard.decidePlacePolicy(true, false, false, true, 0, false, false, false, true, false, true));
        assertFalse(ServerProtectionGuard.decidePlacePolicy(true, false, false, true, 0, false, true, true, true, false, true));
        assertTrue(ServerProtectionGuard.decidePlacePolicy(true, false, false, true, 0, false, true, false, true, false, true));
        assertFalse(ServerProtectionGuard.decidePlacePolicy(true, false, false, true, 1, false, true, false, true, false, true));
        assertTrue(ServerProtectionGuard.decidePlacePolicy(true, false, false, true, 1, false, true, false, true, true, false));
        assertFalse(ServerProtectionGuard.decidePlacePolicy(true, false, false, true, 1, false, true, true, true, true, true));
        assertFalse(ServerProtectionGuard.decidePlacePolicy(true, false, false, true, 2, false, false, false, true, false, false));
        assertTrue(ServerProtectionGuard.decidePlacePolicy(true, false, false, true, 2, false, false, false, true, false, true));
        assertFalse(ServerProtectionGuard.decidePlacePolicy(true, false, false, true, 2, false, false, true, false, false, false));
    }

    @Test
    @DisplayName("PVP 策略：创造/旁观受限、发射器默认禁 PVP、关闭保护放行、玩家攻击需可伤害、离线 ownerUuid 受 pvp 规则限制")
    void pvpPolicy() {
        // 受限玩家（创造/旁观）
        assertFalse(ServerProtectionGuard.decidePvpPolicy(true, false, false, false, true, false, true, true, false, false));
        // 发射器未允许 → false
        assertFalse(ServerProtectionGuard.decidePvpPolicy(false, true, false, false, false, false, true, true, true, false));
        // respectPvpProtection=false → true
        assertFalse(ServerProtectionGuard.decidePvpPolicy(false, true, false, false, true, false, false, false, true, true));
        assertTrue(ServerProtectionGuard.decidePvpPolicy(false, false, false, false, true, false, false, false, true, true));
        // 玩家攻击另一玩家
        assertFalse(ServerProtectionGuard.decidePvpPolicy(false, false, false, true, true, false, false, true, false, false));
        assertFalse(ServerProtectionGuard.decidePvpPolicy(false, false, false, true, true, false, true, false, false, false));
        assertTrue(ServerProtectionGuard.decidePvpPolicy(false, false, false, true, true, false, true, true, false, false));
        // 自己打自己始终放行（不受 pvp 开关限制）
        assertTrue(ServerProtectionGuard.decidePvpPolicy(false, false, false, true, true, true, false, false, false, false));
        // 离线 ownerUuid：解析为空且 pvp 关闭 → false
        assertFalse(ServerProtectionGuard.decidePvpPolicy(false, false, false, true, false, false, false, true, true, true));
        assertTrue(ServerProtectionGuard.decidePvpPolicy(false, false, false, true, false, false, true, true, true, true));
        // 发射器且 pvp 关闭 → false
        assertFalse(ServerProtectionGuard.decidePvpPolicy(false, true, true, true, false, false, false, true, true, false));
    }

    @Test
    @DisplayName("BallPouchContainer 索引越界保护：弹药段/转运段/of上限范围")
    void pouchIndexBounds() {
        assertTrue(BallPouchContainer.isAmmoSlotIndex(0));
        assertTrue(BallPouchContainer.isAmmoSlotIndex(BallPouchContainer.AMMO_SLOTS - 1));
        assertFalse(BallPouchContainer.isAmmoSlotIndex(BallPouchContainer.AMMO_SLOTS));
        assertFalse(BallPouchContainer.isAmmoSlotIndex(-1));
        assertTrue(BallPouchContainer.isValidIndex(0));
        assertTrue(BallPouchContainer.isValidIndex(BallPouchContainer.TOTAL_SLOTS - 1));
        assertFalse(BallPouchContainer.isValidIndex(BallPouchContainer.TOTAL_SLOTS));
        assertFalse(BallPouchContainer.isValidIndex(-1));
        assertFalse(BallPouchContainer.isValidIndex(Integer.MIN_VALUE));
        assertFalse(BallPouchContainer.isValidIndex(Integer.MAX_VALUE));
    }
}
