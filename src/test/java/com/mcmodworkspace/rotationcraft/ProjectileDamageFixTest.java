package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 投射物丢伤害根因 + 怪物投球全链路 Bug 专项修复 —— 纯逻辑单测（作者 2026-12-16）。
 */
class ProjectileDamageFixTest {

    @Test
    @DisplayName("damageFromOwner 伤害类型档位：玩家 / 怪物 / 电击 / 穿甲 / 无主")
    void damageTypeSlot() {
        assertEquals(2, ProjectileDamageLogic.damageTypeSlot(false, false, true, true), "玩家");
        assertEquals(3, ProjectileDamageLogic.damageTypeSlot(false, false, false, true), "怪物");
        assertEquals(1, ProjectileDamageLogic.damageTypeSlot(false, true, true, true), "电击优先于玩家/怪物");
        assertEquals(0, ProjectileDamageLogic.damageTypeSlot(true, true, true, true), "穿甲最优先");
        assertEquals(4, ProjectileDamageLogic.damageTypeSlot(false, false, false, false), "无主");
    }

    @Test
    @DisplayName("SPAWN_GRACE 只豁免发射者本人，不豁免其他目标")
    void spawnGraceOnlyOwner() {
        assertTrue(ProjectileDamageLogic.spawnGraceBlocksHit(0, true));
        assertTrue(ProjectileDamageLogic.spawnGraceBlocksHit(1, true));
        assertFalse(ProjectileDamageLogic.spawnGraceBlocksHit(2, true));
        assertFalse(ProjectileDamageLogic.spawnGraceBlocksHit(0, false));
        assertFalse(ProjectileDamageLogic.spawnGraceBlocksHit(1, false));
    }

    @Test
    @DisplayName("穿透耗尽：不坚固球 → 先结算伤害再碎裂；坚固球 → 反弹")
    void pierceExhaustedBranch() {
        assertFalse(ProjectileDamageLogic.pierceExhaustedRebounds(false), "不坚固球不进反弹分支（先伤害再碎裂）");
        assertTrue(ProjectileDamageLogic.pierceExhaustedRebounds(true), "坚固球反弹");
    }

    @Test
    @DisplayName("粘附直接伤害不归零：吸附瞬间速度 > 0 就用它")
    void stickSpeedNeverZero() {
        assertEquals(2.5D, ProjectileDamageLogic.stickSpeedFor(2.5D, 1.0D), 1.0E-9D);
        assertEquals(1.5D, ProjectileDamageLogic.stickSpeedFor(0.0D, 1.5D), 1.0E-9D);
        assertTrue(ProjectileDamageLogic.stickSpeedFor(0.0D, 1.5D) > 0.0D);
        assertTrue(ProjectileDamageLogic.stickSpeedFor(1.0E-5D, 1.5D) > 1.0E-4D);
    }

    @Test
    @DisplayName("玩家手扔：初始伤害恒为 profile.damage()（速度比只由 impactDamage 结算一次）")
    void thrownBaseDamageNotPremove() {
        assertEquals(4.0F, BallThrowHandler.thrownBaseDamage(4.0F), 1.0E-6F);
        assertTrue(BallCharge.velocityMultiplier(3) > 1.0F, "速度比仍然存在于弹道速度上");
    }

    @Test
    @DisplayName("苦力怕：拒收原版末影珍珠，但（带珍珠组件的）组合球不受影响")
    void creeperRejectsOnlyVanillaEnderPearl() {
        assertTrue(BallMobAI.creeperRejectsBall(true, true));
        assertFalse(BallMobAI.creeperRejectsBall(true, false), "组合球不是原版末影珍珠 → 正常接收");
        assertFalse(BallMobAI.creeperRejectsBall(false, true));
    }

    @Test
    @DisplayName("MobSeekBallGoal：空节点 Path 不抛 NPE")
    void seekGoalNullEndNodeSafe() {
        assertFalse(MobSeekBallGoal.isPathUsable(true, null, BlockPos.ZERO));
        assertFalse(MobSeekBallGoal.isPathUsable(false, null, BlockPos.ZERO));
        Node far = new Node(10, 0, 10);
        assertTrue(MobSeekBallGoal.isPathUsable(true, far, BlockPos.ZERO));
        assertFalse(MobSeekBallGoal.isPathUsable(false, far, BlockPos.ZERO));
        Node near = new Node(1, 0, 1);
        assertTrue(MobSeekBallGoal.isPathUsable(false, near, BlockPos.ZERO));
    }
}