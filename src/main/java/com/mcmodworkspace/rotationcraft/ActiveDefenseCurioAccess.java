package com.mcmodworkspace.rotationcraft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 仅在 Curios 已加载时调用的主动防御饰品访问层。 */
final class ActiveDefenseCurioAccess {

    private static final List<String> ALLOWED_SLOTS = List.of("belt", "back", "charm");

    private ActiveDefenseCurioAccess() {
    }

    static int totalAmmoPairs(ServerPlayer player) {
        Optional<ICuriosItemHandler> handlerOpt = CuriosApi.getCuriosInventory(player);
        if (handlerOpt.isEmpty()) {
            return 0;
        }
        int pairs = 0;
        Map<String, ICurioStacksHandler> curios = handlerOpt.get().getCurios();
        for (String slotId : ALLOWED_SLOTS) {
            ICurioStacksHandler handler = curios.get(slotId);
            if (handler == null) {
                continue;
            }
            IDynamicStackHandler inv = handler.getStacks();
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (ActiveDefenseBallTubeItem.isTube(stack)) {
                    pairs += ActiveDefenseBallTubeItem.ammoPairsOf(stack);
                }
            }
        }
        return pairs;
    }

    /** 从腰带/背饰/护符中第一只可用的主动防御球筒消耗 1 组弹药并扣 1 点耐久。 */
    static ItemStack consumeOneAndDamage(ServerLevel level, ServerPlayer player) {
        Optional<ICuriosItemHandler> handlerOpt = CuriosApi.getCuriosInventory(player);
        if (handlerOpt.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Map<String, ICurioStacksHandler> curios = handlerOpt.get().getCurios();
        for (String slotId : ALLOWED_SLOTS) {
            ICurioStacksHandler stacksHandler = curios.get(slotId);
            if (stacksHandler == null) {
                continue;
            }
            IDynamicStackHandler inv = stacksHandler.getStacks();
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (!ActiveDefenseBallTubeItem.isTube(stack)) {
                    continue;
                }
                ActiveDefenseTubeContents contents = ActiveDefenseBallTubeItem.contents(stack);
                ActiveDefenseTubeContents.ConsumeResult consumed = contents.consumeOnePair();
                if (consumed == null) {
                    continue;
                }
                ActiveDefenseBallTubeItem.setContents(stack, consumed.updated());
                inv.setStackInSlot(i, stack);
                final String brokenSlotId = slotId;
                final int brokenIndex = i;
                stack.hurtAndBreak(1, level, player, broken -> {
                    inv.setStackInSlot(brokenIndex, ItemStack.EMPTY);
                    CuriosApi.broadcastCurioBreakEvent(
                            new SlotContext(brokenSlotId, player, brokenIndex, false, true));
                });
                if (!stack.isEmpty()) {
                    inv.setStackInSlot(i, stack);
                }
                return consumed.firedBall();
            }
        }
        return ItemStack.EMPTY;
    }

    static void tickAutoReload(ServerLevel level, ServerPlayer player, long gameTime) {
        Optional<ICuriosItemHandler> handlerOpt = CuriosApi.getCuriosInventory(player);
        if (handlerOpt.isEmpty()) {
            return;
        }
        Map<String, ICurioStacksHandler> curios = handlerOpt.get().getCurios();
        for (String slotId : ALLOWED_SLOTS) {
            ICurioStacksHandler handler = curios.get(slotId);
            if (handler == null) {
                continue;
            }
            IDynamicStackHandler inv = handler.getStacks();
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (!ActiveDefenseBallTubeItem.isTube(stack)) {
                    continue;
                }
                if (ActiveDefenseSystem.tickSingleTubeAutoReload(level, player, stack, gameTime)) {
                    inv.setStackInSlot(i, stack);
                }
            }
        }
    }
}
