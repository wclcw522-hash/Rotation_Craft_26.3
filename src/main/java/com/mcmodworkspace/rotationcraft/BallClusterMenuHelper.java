package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>容器取放与点击球堆自动合并</b>（作者 2026-12-18）。
 *
 * <p>纯逻辑规划方法（{@link #planCursorMerge} / {@link #planQuickMoveMerges}）零 MC 运行时依赖、供 JUnit 覆盖；
 * 两个 {@code handle*} 入口由 {@code AbstractContainerMenuMixin} 在两端同步调用，
 * 原则统一为「先合并已有球堆，余下放行原版」——绝不刷球、绝不吞球。</p>
 */
public final class BallClusterMenuHelper {

    private BallClusterMenuHelper() {
    }

    // ============================================================
    //  A. 纯逻辑规划（供单测）
    // ============================================================

    /** 光标合并计划：移动几颗 / 光标新颗数 / 目标新颗数 */
    public record CursorMergePlan(int moveCount, int newCarriedCount, int newTargetCount) {
    }

    public static CursorMergePlan planCursorMerge(int carriedSize, int targetSize, int maxSize, boolean rightClick) {
        if (carriedSize > 0 && targetSize > 0 && targetSize < maxSize) {
            int room = maxSize - targetSize;
            int want = rightClick ? 1 : carriedSize;
            int moveCount = Math.min(want, room);
            return new CursorMergePlan(moveCount, carriedSize - moveCount, targetSize + moveCount);
        }
        return new CursorMergePlan(0, carriedSize, targetSize);
    }

    /** 快速转移的一步：目标槽位下标（在传入数组里的下标） + 移动颗数 */
    public record QuickMoveStep(int targetSlotIndex, int moveCount) {
    }

    public record QuickMovePlan(List<QuickMoveStep> steps, int remainingSrcCount) {
    }

    public static QuickMovePlan planQuickMoveMerges(int srcSize, int[] targetSlotIndices, int[] targetRooms) {
        List<QuickMoveStep> steps = new ArrayList<>();
        int remaining = Math.max(0, srcSize);
        if (targetSlotIndices != null && targetRooms != null) {
            int n = Math.min(targetSlotIndices.length, targetRooms.length);
            for (int i = 0; i < n && remaining > 0; i++) {
                int room = targetRooms[i];
                if (room <= 0) {
                    continue;
                }
                int take = Math.min(remaining, room);
                steps.add(new QuickMoveStep(targetSlotIndices[i], take));
                remaining -= take;
            }
        }
        return new QuickMovePlan(steps, remaining);
    }

    // ============================================================
    //  B. MC 容器交互入口
    // ============================================================

    /**
     * Shift + 左键快速转移自动合并（由 Mixin 调用，两端同步执行）。
     *
     * @return true = 已把源槽全部处理完（Mixin 应 ci.cancel）；false = 放行原版 quickMoveStack
     */
    public static boolean handleQuickMoveCluster(AbstractContainerMenu menu, int slotId, Player player) {
        if (menu == null || player == null) {
            return false;
        }
        if (slotId < 0 || slotId >= menu.slots.size()) {
            return false;
        }
        Slot srcSlot = menu.getSlot(slotId);
        if (srcSlot instanceof ResultSlot || !srcSlot.mayPickup(player) || !srcSlot.allowModification(player)) {
            return false;
        }
        ItemStack srcStack = srcSlot.getItem();
        if (srcStack.isEmpty()) {
            return false;
        }
        boolean srcIsCluster = BallClusterItem.isCluster(srcStack) && !BallClusterItem.contents(srcStack).isEmpty();
        boolean srcIsLoose = !srcIsCluster && BallAmmo.isBall(srcStack)
                && BallClusterTier.of(srcStack).isClustered();
        if (!srcIsCluster && !srcIsLoose) {
            return false;
        }

        List<Slot> targets = collectQuickMoveTargets(menu, srcSlot, srcStack);
        if (targets.isEmpty()) {
            return false;
        }

        if (srcIsCluster) {
            // ===== 情况 1：源物品是球堆 =====
            BallClusterContents srcContents = BallClusterItem.contents(srcStack);
            List<Integer> slotIndices = new ArrayList<>();
            List<Integer> slotRooms = new ArrayList<>();
            for (int i = 0; i < targets.size(); i++) {
                Slot s = targets.get(i);
                ItemStack dst = s.getItem();
                if (dst.isEmpty() || !BallClusterItem.isCluster(dst)) {
                    continue;
                }
                BallClusterContents dc = BallClusterItem.contents(dst);
                if (!dc.hasRoom() || !dc.matchesCluster(srcContents)) {
                    continue;
                }
                if (!s.mayPlace(dst)) {
                    continue;
                }
                slotIndices.add(i);
                slotRooms.add(dc.remainingRoom());
            }
            if (slotIndices.isEmpty()) {
                return false;
            }
            int[] idxArr = new int[slotIndices.size()];
            int[] roomArr = new int[slotRooms.size()];
            for (int i = 0; i < idxArr.length; i++) {
                idxArr[i] = slotIndices.get(i);
                roomArr[i] = slotRooms.get(i);
            }
            QuickMovePlan plan = planQuickMoveMerges(srcContents.size(), idxArr, roomArr);
            int cursor = 0;
            for (QuickMoveStep step : plan.steps()) {
                Slot s = targets.get(step.targetSlotIndex());
                ItemStack dst = s.getItem();
                BallClusterContents after = BallClusterItem.contents(dst)
                        .withMergedSlice(srcContents, cursor, step.moveCount());
                ItemStack dstAfter = dst.copy();
                BallClusterItem.setContents(dstAfter, after);
                s.setByPlayer(dstAfter);
                s.setChanged();
                cursor += step.moveCount();
            }
            BallClusterContents rest = srcContents.withoutFirst(cursor);
            if (rest.isEmpty()) {
                srcSlot.setByPlayer(ItemStack.EMPTY);
                srcSlot.onTake(player, srcStack);
                menu.broadcastChanges();
                return true;
            }
            // 已有球堆全填满，仍有余数：写回源槽，放行原版把余数移进目标空槽
            ItemStack srcAfter = srcStack.copy();
            BallClusterItem.setContents(srcAfter, rest);
            srcSlot.setByPlayer(srcAfter);
            return false;
        }

        // ===== 情况 2：源物品是受损裸球 =====
        int remainingCount = srcStack.getCount();
        int moved = 0;
        for (Slot s : targets) {
            if (remainingCount <= 0) {
                break;
            }
            ItemStack dst = s.getItem();
            if (dst.isEmpty() || !BallClusterItem.isCluster(dst)) {
                continue;
            }
            BallClusterContents dc = BallClusterItem.contents(dst);
            if (!dc.hasRoom() || !dc.matches(srcStack) || !s.mayPlace(dst)) {
                continue;
            }
            int want = Math.min(remainingCount, dc.remainingRoom());
            if (want <= 0) {
                continue;
            }
            BallClusterContents after = dc.withAdded(srcStack.copyWithCount(want));
            int added = after.size() - dc.size();
            if (added <= 0) {
                continue;
            }
            ItemStack dstAfter = dst.copy();
            BallClusterItem.setContents(dstAfter, after);
            s.setByPlayer(dstAfter);
            s.setChanged();
            remainingCount -= added;
            moved += added;
        }
        if (moved <= 0) {
            return false;
        }
        srcStack.shrink(moved);
        if (srcStack.isEmpty()) {
            srcSlot.setByPlayer(ItemStack.EMPTY);
            srcSlot.onTake(player, srcStack);
            menu.broadcastChanges();
            return true;
        }
        srcSlot.setChanged();
        return false;
    }

    /**
     * 光标拿着球堆 + 左键/右键点击目标同档位未满球堆自动合并（由 Mixin 调用，两端同步执行）。
     *
     * @return true = 已处理（Mixin 应 ci.cancel）
     */
    public static boolean handleCursorClusterClick(AbstractContainerMenu menu, int slotId, int button,
                                                   ContainerInput input, Player player) {
        if (menu == null || player == null) {
            return false;
        }
        if (input != ContainerInput.PICKUP || (button != 0 && button != 1)) {
            return false;
        }
        if (slotId < 0 || slotId >= menu.slots.size()) {
            return false;
        }
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty() || !BallClusterItem.isCluster(carried)) {
            return false;
        }
        BallClusterContents carriedContents = BallClusterItem.contents(carried);
        if (carriedContents.isEmpty()) {
            return false;
        }
        Slot targetSlot = menu.slots.get(slotId);
        ItemStack targetStack = targetSlot.getItem();
        if (targetStack.isEmpty() || !BallClusterItem.isCluster(targetStack)) {
            return false;
        }
        if (!targetSlot.isActive() || !targetSlot.allowModification(player) || !targetSlot.mayPickup(player)) {
            return false;
        }
        BallClusterContents targetContents = BallClusterItem.contents(targetStack);
        if (!targetContents.hasRoom() || !targetContents.matchesCluster(carriedContents)) {
            return false;
        }
        CursorMergePlan plan = planCursorMerge(carriedContents.size(), targetContents.size(),
                BallClusterContents.MAX_BALLS, button == 1);
        if (plan.moveCount() <= 0) {
            return false;
        }
        BallClusterContents targetAfterContents = targetContents.withMergedSlice(carriedContents, 0, plan.moveCount());
        ItemStack targetAfter = targetStack.copy();
        BallClusterItem.setContents(targetAfter, targetAfterContents);
        if (!targetSlot.mayPlace(targetAfter)) {
            return false;
        }
        targetSlot.setByPlayer(targetAfter);
        targetSlot.setChanged();
        BallClusterContents rest = carriedContents.withoutFirst(plan.moveCount());
        if (rest.isEmpty()) {
            menu.setCarried(ItemStack.EMPTY);
        } else {
            ItemStack carriedAfter = carried.copy();
            BallClusterItem.setContents(carriedAfter, rest);
            menu.setCarried(carriedAfter);
        }
        menu.broadcastChanges();
        return true;
    }

    // ============================================================
    //  C. 目标槽位筛选
    // ============================================================

    private static List<Slot> collectQuickMoveTargets(AbstractContainerMenu menu, Slot srcSlot, ItemStack probe) {
        List<Slot> out = new ArrayList<>();
        boolean srcInInventory = srcSlot.container instanceof Inventory;
        if (!srcInInventory) {
            // 外部容器 → 玩家背包：主背包 9..35 优先，再快捷栏 0..8
            for (int pass = 0; pass < 2; pass++) {
                for (Slot s : menu.slots) {
                    if (!(s.container instanceof Inventory)) {
                        continue;
                    }
                    int idx = s.getContainerSlot();
                    if (idx < 0 || idx >= 36) {
                        continue;
                    }
                    boolean hotbar = idx < 9;
                    if (pass == 0 && hotbar) {
                        continue;
                    }
                    if (pass == 1 && !hotbar) {
                        continue;
                    }
                    if (!s.isActive() || s instanceof ResultSlot) {
                        continue;
                    }
                    if (!s.mayPlace(probe)) {
                        continue;
                    }
                    out.add(s);
                }
            }
            return out;
        }
        // 源在玩家背包：先看菜单里有没有可放置的外部存储槽
        List<Slot> external = new ArrayList<>();
        for (Slot s : menu.slots) {
            if (s.container instanceof Inventory) {
                continue;
            }
            if (s instanceof ResultSlot || !s.isActive()) {
                continue;
            }
            if (!s.mayPlace(probe)) {
                continue;
            }
            external.add(s);
        }
        if (!external.isEmpty()) {
            return external;
        }
        // 纯背包界面（InventoryMenu）：快捷栏 0..8 ↔ 主背包 9..35
        int srcIdx = srcSlot.getContainerSlot();
        boolean srcHotbar = srcIdx >= 0 && srcIdx < 9;
        for (Slot s : menu.slots) {
            if (!(s.container instanceof Inventory)) {
                continue;
            }
            int idx = s.getContainerSlot();
            if (idx < 0 || idx >= 36) {
                continue;
            }
            boolean hotbar = idx < 9;
            if (srcHotbar && hotbar) {
                continue;   // 快捷栏 → 只允许移向主背包
            }
            if (!srcHotbar && !hotbar) {
                continue;   // 主背包 → 只允许移向快捷栏
            }
            if (!s.isActive() || s instanceof ResultSlot) {
                continue;
            }
            if (!s.mayPlace(probe)) {
                continue;
            }
            out.add(s);
        }
        return out;
    }
}