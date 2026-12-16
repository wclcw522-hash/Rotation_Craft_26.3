package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.entity.monster.Blaze;

/**
 * {@link Blaze} 的 Mixin 访问器 —— 暴露原版私有的 {@code setCharged(boolean)}
 * 给 {@code BlazeAttackGoalMixin} 与状态机使用（作者 2026-12-16）。
 */
public interface BlazeAccess {

    /** 等价于原版 {@code Blaze.setCharged(boolean)} */
    void rotationcraft$setCharged(boolean value);
}