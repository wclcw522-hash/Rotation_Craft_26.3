package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** 主动防御球筒界面：上行球槽、下行火药槽，下方标准玩家背包。 */
public class ActiveDefenseTubeMenu extends AbstractContainerMenu {

    public static final int UPPER_Y = 18;
    public static final int LOWER_Y = 36;
    public static final int PLAYER_Y = 67;
    public static final int HOTBAR_Y = 125;

    public static int computeClusterInsertCount(int currentBallsInSlot, int maxPerSlot,
                                                int clusterSize, boolean singleRightClick) {
        int room = Math.max(0, maxPerSlot - Math.max(0, currentBallsInSlot));
        if (room <= 0 || clusterSize <= 0) {
            return 0;
        }
        int want = singleRightClick ? 1 : room;
        return Math.min(want, Math.min(room, clusterSize));
    }

    public static int slotLeftX(int barrels) {
        return 8 + (9 - Math.max(1, Math.min(9, barrels))) * 9;
    }

    private final Inventory playerInventory;
    private final ItemStack tubeStack;
    private final int barrels;
    private final int contentSlots;
    private final int lockedInventoryIndex;
    private final ActiveDefenseTubeContainer container;

    public ActiveDefenseTubeMenu(int windowId, Inventory playerInventory, InteractionHand hand, int barrels) {
        super(ModMenus.ACTIVE_DEFENSE_TUBE_MENU.get(), windowId);
        this.playerInventory = playerInventory;
        this.barrels = barrels;
        this.contentSlots = barrels * 2;
        ItemStack held = playerInventory.player.getItemInHand(hand);
        this.tubeStack = held;
        this.container = new ActiveDefenseTubeContainer(held, barrels, playerInventory);
        int locked = -1;
        if (hand == InteractionHand.MAIN_HAND) {
            for (int i = 0; i < 36; i++) {
                if (playerInventory.getItem(i) == held) {
                    locked = i;
                    break;
                }
            }
        }
        this.lockedInventoryIndex = locked;

        int left = slotLeftX(barrels);
        for (int i = 0; i < barrels; i++) {
            this.addSlot(new Slot(this.container, i, left + i * 18, UPPER_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    if (BallAmmo.isBall(stack)) {
                        return true;
                    }
                    if (BallClusterItem.isCluster(stack)) {
                        int size = BallClusterItem.contents(stack).size();
                        return size > 0 && size <= ActiveDefenseBallTubeItem.maxSlotStackOf(ActiveDefenseTubeMenu.this.tubeStack);
                    }
                    return false;
                }

                @Override
                public int getMaxStackSize() {
                    return ActiveDefenseBallTubeItem.maxSlotStackOf(ActiveDefenseTubeMenu.this.tubeStack);
                }
            });
        }
        for (int i = 0; i < barrels; i++) {
            this.addSlot(new Slot(this.container, barrels + i, left + i * 18, LOWER_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(Items.GUNPOWDER);
                }

                @Override
                public int getMaxStackSize() {
                    return ActiveDefenseBallTubeItem.maxSlotStackOf(ActiveDefenseTubeMenu.this.tubeStack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                final int invIndex = 9 + row * 9 + col;
                this.addSlot(new Slot(playerInventory, invIndex, 8 + col * 18, PLAYER_Y + row * 18) {
                    @Override
                    public boolean mayPickup(Player player) {
                        return invIndex != lockedInventoryIndex && super.mayPickup(player);
                    }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            final int invIndex = col;
            this.addSlot(new Slot(playerInventory, invIndex, 8 + col * 18, HOTBAR_Y) {
                @Override
                public boolean mayPickup(Player player) {
                    return invIndex != lockedInventoryIndex && super.mayPickup(player);
                }
            });
        }
    }

    public int barrels() {
        return this.barrels;
    }

    public int contentSlots() {
        return this.contentSlots;
    }

    public ItemStack tubeStack() {
        return this.tubeStack;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (index < this.contentSlots) {
            if (!this.moveItemStackTo(stack, this.contentSlots, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (BallAmmo.isBall(stack)) {
            if (!this.moveItemStackTo(stack, 0, this.barrels, false)) {
                return ItemStack.EMPTY;
            }
        } else if (BallClusterItem.isCluster(stack) && !BallClusterItem.contents(stack).isEmpty()) {
            int totalMoved = 0;
            for (int i = 0; i < this.barrels; i++) {
                if (BallClusterItem.contents(stack).isEmpty()) {
                    break;
                }
                totalMoved += this.tryInsertFromClusterIntoSlot(i, stack, false);
            }
            if (totalMoved <= 0) {
                return ItemStack.EMPTY;
            }
            if (BallClusterItem.contents(stack).isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            this.broadcastChanges();
            return ItemStack.EMPTY;
        } else if (stack.is(Items.GUNPOWDER)) {
            if (!this.moveItemStackTo(stack, this.barrels, this.contentSlots, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        slot.setChanged();
        return stack;
    }

    private int tryInsertFromClusterIntoSlot(int slotIndex, ItemStack clusterStack, boolean singleRightClick) {
        BallClusterContents src = BallClusterItem.contents(clusterStack);
        ItemStack existing = this.container.getItem(slotIndex);
        int maxPerSlot = ActiveDefenseBallTubeItem.maxSlotStackOf(this.tubeStack);
        int curBalls = ActiveDefenseTubeContents.ballCountInSlot(existing);
        int take = computeClusterInsertCount(curBalls, maxPerSlot, src.size(), singleRightClick);
        if (take <= 0) {
            return 0;
        }
        ItemStack nextSlotStack;
        if (existing.isEmpty()) {
            if (take == 1) {
                nextSlotStack = BallClusterItem.clusterize(src.lowest().copyWithCount(1));
            } else {
                BallClusterContents slice = src.slice(0, take);
                ItemStack shell = new ItemStack(ModItems.BALL_CLUSTER.get());
                BallClusterItem.setContents(shell, slice);
                nextSlotStack = shell;
            }
        } else if (BallClusterItem.isCluster(existing)) {
            BallClusterContents dst = BallClusterItem.contents(existing);
            if (!dst.matchesCluster(src)) {
                return 0;
            }
            BallClusterContents merged = dst.withMergedSlice(src, 0, take);
            ItemStack shell = new ItemStack(ModItems.BALL_CLUSTER.get());
            BallClusterItem.setContents(shell, merged);
            nextSlotStack = shell;
        } else {
            if (src.matches(existing)) {
                BallClusterContents merged = BallClusterContents.EMPTY.withAdded(existing.copyWithCount(1))
                        .withMergedSlice(src, 0, take);
                ItemStack shell = new ItemStack(ModItems.BALL_CLUSTER.get());
                BallClusterItem.setContents(shell, merged);
                nextSlotStack = shell;
            } else if (ItemStack.isSameItemSameComponents(existing, src.lowest())) {
                nextSlotStack = existing.copyWithCount(existing.getCount() + take);
            } else {
                return 0;
            }
        }
        BallClusterContents rest = src.withoutFirst(take);
        BallClusterItem.setContents(clusterStack, rest);
        this.container.setItem(slotIndex, nextSlotStack);
        return take;
    }

    @Override
    public void clicked(int slotId, int button,
                        net.minecraft.world.inventory.ContainerInput input, Player player) {
        if (input == net.minecraft.world.inventory.ContainerInput.PICKUP
                && (button == 0 || button == 1)
                && slotId >= 0 && slotId < this.barrels) {
            ItemStack carried = this.getCarried();
            if (BallClusterItem.isCluster(carried) && !BallClusterItem.contents(carried).isEmpty()) {
                int moved = this.tryInsertFromClusterIntoSlot(slotId, carried, button == 1);
                if (moved > 0) {
                    if (BallClusterItem.contents(carried).isEmpty()) {
                        this.setCarried(ItemStack.EMPTY);
                    }
                    this.broadcastChanges();
                    return;
                }
                if (BallClusterItem.contents(carried).size() > ActiveDefenseBallTubeItem.maxSlotStackOf(this.tubeStack)) {
                    return;
                }
            }
        }
        super.clicked(slotId, button, input, player);
    }

    @Override
    public boolean stillValid(Player player) {
        return !this.tubeStack.isEmpty() && this.tubeStack.getItem() instanceof ActiveDefenseBallTubeItem
                && this.container.stillValid(player);
    }

    /** 把组件内容包装成原版容器，并维护可即时写回的槽位镜像。 */
    private static final class ActiveDefenseTubeContainer implements Container {
        private final ItemStack tubeStack;
        private final int barrels;
        private final Inventory playerInventory;
        private final List<ItemStack> liveSlots;

        ActiveDefenseTubeContainer(ItemStack tubeStack, int barrels, Inventory playerInventory) {
            this.tubeStack = tubeStack;
            this.barrels = barrels;
            this.playerInventory = playerInventory;
            this.liveSlots = new ArrayList<>();
            List<ItemStack> initial = ActiveDefenseBallTubeItem.contents(tubeStack).slots();
            for (int i = 0; i < this.getContainerSize(); i++) {
                ItemStack stack = i < initial.size() ? initial.get(i) : ItemStack.EMPTY;
                this.liveSlots.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
            }
        }

        private void syncToStack() {
            ActiveDefenseBallTubeItem.setContents(this.tubeStack, new ActiveDefenseTubeContents(this.liveSlots));
            this.playerInventory.setChanged();
        }

        @Override
        public int getContainerSize() {
            return this.barrels * 2;
        }

        @Override
        public boolean isEmpty() {
            return this.liveSlots.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int index) {
            if (index < 0 || index >= this.liveSlots.size()) {
                return ItemStack.EMPTY;
            }
            return this.liveSlots.get(index);
        }

        @Override
        public ItemStack removeItem(int index, int amount) {
            if (index < 0 || index >= this.liveSlots.size() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack current = this.liveSlots.get(index);
            if (current.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = current.split(amount);
            this.syncToStack();
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            if (index < 0 || index >= this.liveSlots.size()) {
                return ItemStack.EMPTY;
            }
            ItemStack current = this.liveSlots.get(index);
            this.liveSlots.set(index, ItemStack.EMPTY);
            this.syncToStack();
            return current;
        }

        @Override
        public void setItem(int index, ItemStack stack) {
            if (index < 0 || index >= this.liveSlots.size()) {
                return;
            }
            ItemStack next = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
            this.liveSlots.set(index, next);
            if (index < this.barrels && !next.isEmpty()) {
                ActiveDefenseBallTubeItem.recordRecentBallTemplate(this.tubeStack, next);
            }
            this.syncToStack();
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < this.liveSlots.size(); i++) {
                this.liveSlots.set(i, ItemStack.EMPTY);
            }
            this.syncToStack();
        }

        @Override
        public void setChanged() {
            this.syncToStack();
        }

        @Override
        public boolean stillValid(Player player) {
            return !this.tubeStack.isEmpty() && this.tubeStack.getItem() instanceof ActiveDefenseBallTubeItem;
        }
    }
}
