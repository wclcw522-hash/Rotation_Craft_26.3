package com.mcmodworkspace.rotationcraft;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * 逆流相关物品的独立冷却组解析（1.2.3.82）：
 * 所有流星锤共用 flail、组合球共用 combo_ball、球堆共用 ball_cluster，
 * 直接用原版冷却组会导致「进白色 CD 连坐禁用同 ID 的其它物品」以及
 * 蓝色 CD 槽物品被白色 CD 反锁。这里把逆流物品拆到独立组。
 */
public final class CooldownGroups {

    private CooldownGroups() {
    }

    public static final Identifier INVERT_ACTIVE =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "invert_active");
    public static final Identifier INVERT_FLAIL =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "invert_flail");
    public static final Identifier INVERT_COMBO =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "invert_combo_ball");
    public static final Identifier INVERT_CLUSTER =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "invert_cluster");

    /** 纯逻辑：按四个判定位得到独立冷却组；都不满足返回 null（走原版） */
    public static Identifier resolveGroup(boolean activeSlot, boolean invertFlail,
                                          boolean invertCombo, boolean invertCluster) {
        if (activeSlot) {
            return INVERT_ACTIVE;
        }
        if (invertFlail) {
            return INVERT_FLAIL;
        }
        if (invertCombo) {
            return INVERT_COMBO;
        }
        if (invertCluster) {
            return INVERT_CLUSTER;
        }
        return null;
    }

    /** 从物品栈解析冷却组；返回 null 表示不取消、走原版逻辑 */
    public static Identifier resolveCooldownGroup(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        boolean active = Boolean.TRUE.equals(stack.get(ModComponents.INVERT_ACTIVE_SLOT.get()));
        if (active) {
            return INVERT_ACTIVE;
        }
        try {
            if (FlailItem.isFlail(stack)
                    && FlailItem.profileOf(stack).hasFlag(BallBehavior.BallProfile.FLAG_INVERT)) {
                return INVERT_FLAIL;
            }
            if (stack.getItem() instanceof ComboBallItem
                    && BallBehavior.profileFor(stack).hasFlag(BallBehavior.BallProfile.FLAG_INVERT)) {
                return INVERT_COMBO;
            }
            if (BallClusterItem.isCluster(stack)) {
                ItemStack inner = BallClusterItem.asBall(stack);
                if (inner != null && !inner.isEmpty()
                        && BallBehavior.profileFor(inner).hasFlag(BallBehavior.BallProfile.FLAG_INVERT)) {
                    return INVERT_CLUSTER;
                }
            }
        } catch (RuntimeException ignored) {
            return null;
        }
        return null;
    }
}
