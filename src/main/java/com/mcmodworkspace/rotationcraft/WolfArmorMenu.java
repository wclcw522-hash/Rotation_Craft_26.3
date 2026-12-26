package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** 狼铠 3 行挂载界面：球筒 / 主弹药 / 2 副弹药 / 3 火药，下方标准玩家背包。 */
public class WolfArmorMenu extends AbstractContainerMenu {

    public static final int GUI_HEIGHT = 114 + 3 * 18;
    public static final int PLAYER_Y = 85;
    public static final int HOTBAR_Y = 143;

    private final Inventory playerInventory;
    private final Wolf wolf;
    private final WolfArmorContainer container;

    public WolfArmorMenu(int windowId, Inventory playerInventory, int wolfEntityId) {
        super(ModMenus.WOLF_ARMOR_MENU.get(), windowId);
        this.playerInventory = playerInventory;
        var entity = playerInventory.player.level().getEntity(wolfEntityId);
        this.wolf = entity instanceof Wolf found ? found : null;
        this.container = new WolfArmorContainer(this.wolf);
        int[][] positions = {
                {80, 18}, {53, 36}, {89, 36}, {107, 36}, {62, 54}, {80, 54}, {98, 54}
        };
        for (int i = 0; i < WolfArmorLoadout.SLOT_COUNT; i++) {
            final int slotIndex = i;
            this.addSlot(new Slot(this.container, i, positions[i][0], positions[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    if (slotIndex == WolfArmorLoadout.SLOT_TUBE) {
                        return WolfArmorLoadout.isAnyTube(stack);
                    }
                    if (slotIndex == WolfArmorLoadout.SLOT_MAIN_AMMO
                            || slotIndex == WolfArmorLoadout.SLOT_SUB_AMMO_1
                            || slotIndex == WolfArmorLoadout.SLOT_SUB_AMMO_2) {
                        return WolfArmorLoadout.canManuallyPlaceBallInSlot(
                                slotIndex, WolfArmorMenu.this.isActiveDefenseTubeEquipped())
                                && isBallOrNonEmptyCluster(stack);
                    }
                    return stack.is(Items.GUNPOWDER);
                }

                @Override
                public int getMaxStackSize() {
                    return slotIndex == WolfArmorLoadout.SLOT_TUBE ? 1 : super.getMaxStackSize();
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, 9 + row * 9 + col,
                        8 + col * 18, PLAYER_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, HOTBAR_Y));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (index < WolfArmorLoadout.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, WolfArmorLoadout.SLOT_COUNT, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (WolfArmorLoadout.isAnyTube(stack)) {
            if (!this.moveItemStackTo(stack, WolfArmorLoadout.SLOT_TUBE,
                    WolfArmorLoadout.SLOT_TUBE + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (isBallOrNonEmptyCluster(stack)) {
            int end = this.isActiveDefenseTubeEquipped()
                    ? WolfArmorLoadout.SLOT_SUB_AMMO_2 + 1
                    : WolfArmorLoadout.SLOT_MAIN_AMMO + 1;
            if (!this.moveItemStackTo(stack, WolfArmorLoadout.SLOT_MAIN_AMMO, end, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(Items.GUNPOWDER)) {
            if (!this.moveItemStackTo(stack, WolfArmorLoadout.SLOT_GUNPOWDER_0,
                    WolfArmorLoadout.SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        slot.setChanged();
        return stack;
    }

    private boolean isActiveDefenseTubeEquipped() {
        return ActiveDefenseBallTubeItem.isTube(this.container.getItem(WolfArmorLoadout.SLOT_TUBE));
    }

    private static boolean isBallOrNonEmptyCluster(ItemStack stack) {
        return BallAmmo.isBall(stack)
                || (BallClusterItem.isCluster(stack) && !BallClusterItem.contents(stack).isEmpty());
    }
    @Override
    public boolean stillValid(Player player) {
        if (this.wolf == null || !this.wolf.isAlive() || !this.wolf.isTame()
                || this.wolf.getOwner() != player || !this.wolf.isWearingBodyArmor()) {
            return false;
        }
        return this.wolf.distanceToSqr(player) <= 64.0D;
    }

    private static final class WolfArmorContainer implements Container {
        private final Wolf wolf;
        private final List<ItemStack> liveSlots;

        WolfArmorContainer(Wolf wolf) {
            this.wolf = wolf;
            WolfArmorLoadout loadout = WolfArmorHandler.loadoutOf(wolf);
            this.liveSlots = new ArrayList<>();
            for (int i = 0; i < WolfArmorLoadout.SLOT_COUNT; i++) {
                ItemStack stack = loadout.get(i);
                this.liveSlots.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
            }
        }

        private void syncToArmor() {
            if (this.wolf == null) {
                return;
            }
            ItemStack armor = this.wolf.getBodyArmorItem();
            if (armor.isEmpty()) {
                return;
            }
            armor.set(ModComponents.WOLF_ARMOR_LOADOUT.get(), new WolfArmorLoadout(this.liveSlots));
            this.wolf.setItemSlot(EquipmentSlot.BODY, armor);
        }

        @Override
        public int getContainerSize() {
            return WolfArmorLoadout.SLOT_COUNT;
        }

        @Override
        public boolean isEmpty() {
            return this.liveSlots.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int index) {
            if (index < 0 || index >= WolfArmorLoadout.SLOT_COUNT) {
                return ItemStack.EMPTY;
            }
            return this.liveSlots.get(index);
        }

        @Override
        public ItemStack removeItem(int index, int amount) {
            if (index < 0 || index >= WolfArmorLoadout.SLOT_COUNT || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack current = this.liveSlots.get(index);
            if (current.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = current.split(amount);
            if (index == WolfArmorLoadout.SLOT_TUBE) {
                this.resetTubeTimers();
            }
            this.syncToArmor();
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            if (index < 0 || index >= WolfArmorLoadout.SLOT_COUNT) {
                return ItemStack.EMPTY;
            }
            ItemStack current = this.liveSlots.get(index);
            this.liveSlots.set(index, ItemStack.EMPTY);
            if (index == WolfArmorLoadout.SLOT_TUBE) {
                this.resetTubeTimers();
            }
            this.syncToArmor();
            return current;
        }

        @Override
        public void setItem(int index, ItemStack stack) {
            if (index < 0 || index >= WolfArmorLoadout.SLOT_COUNT) {
                return;
            }
            ItemStack old = this.liveSlots.get(index);
            ItemStack next = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
            this.liveSlots.set(index, next);
            if (index == WolfArmorLoadout.SLOT_TUBE
                    && !ItemStack.isSameItemSameComponents(old, next)) {
                this.resetTubeTimers();
            }
            this.syncToArmor();
        }

        private void resetTubeTimers() {
            if (this.wolf == null) {
                return;
            }
            if (this.wolf.getData(ModAttachments.DOG_AD_AUTO_SIT.get())) {
                this.wolf.setData(ModAttachments.DOG_AD_AUTO_SIT.get(), false);
                this.wolf.setOrderedToSit(false);
            }
            if (WolfArmorLoadout.shouldStandUpAfterReloadCancel(
                    this.wolf.getData(ModAttachments.DOG_RELOAD_FORCED_SIT.get()))) {
                this.wolf.setOrderedToSit(false);
                this.wolf.setData(ModAttachments.DOG_RELOAD_FORCED_SIT.get(), false);
            }
            this.wolf.setData(ModAttachments.DOG_RELOAD_END_TICK.get(), 0L);
            this.wolf.setData(ModAttachments.DOG_AD_RELOAD_PROGRESS.get(), 0);
            this.wolf.setData(ModAttachments.DOG_RELOAD_GAVE_UP.get(), false);
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < this.liveSlots.size(); i++) {
                this.liveSlots.set(i, ItemStack.EMPTY);
            }
            this.resetTubeTimers();
            this.syncToArmor();
        }

        @Override
        public void setChanged() {
            this.syncToArmor();
        }

        @Override
        public boolean stillValid(Player player) {
            return this.wolf != null && this.wolf.isAlive() && this.wolf.isWearingBodyArmor();
        }
    }
}
