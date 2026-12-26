package com.mcmodworkspace.rotationcraft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** 狼铠上的 7 格挂载：球筒 / 主弹药 / 2 副弹药 / 3 火药。 */
public record WolfArmorLoadout(List<ItemStack> slots) {

    public static final int SLOT_COUNT = 7;
    public static final int SLOT_TUBE = 0;
    public static final int SLOT_MAIN_AMMO = 1;
    public static final int SLOT_SUB_AMMO_1 = 2;
    public static final int SLOT_SUB_AMMO_2 = 3;
    public static final int SLOT_GUNPOWDER_0 = 4;
    public static final int SLOT_GUNPOWDER_1 = 5;
    public static final int SLOT_GUNPOWDER_2 = 6;

    public WolfArmorLoadout {
        List<ItemStack> copy = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = slots != null && i < slots.size() ? slots.get(i) : ItemStack.EMPTY;
            copy.add(stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
        slots = List.copyOf(copy);
    }

    public static final Codec<WolfArmorLoadout> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("slots").forGetter(WolfArmorLoadout::slots)
    ).apply(instance, WolfArmorLoadout::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WolfArmorLoadout> STREAM_CODEC =
            StreamCodec.composite(
                    ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()),
                    WolfArmorLoadout::slots,
                    WolfArmorLoadout::new);

    public static final WolfArmorLoadout EMPTY = empty();

    public static WolfArmorLoadout empty() {
        List<ItemStack> slots = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots.add(ItemStack.EMPTY);
        }
        return new WolfArmorLoadout(slots);
    }

    public boolean isEmpty() {
        return this.slots.stream().allMatch(ItemStack::isEmpty);
    }

    public ItemStack get(int index) {
        if (index < 0 || index >= SLOT_COUNT) {
            return ItemStack.EMPTY;
        }
        return this.slots.get(index);
    }

    public WolfArmorLoadout withSlot(int index, ItemStack stack) {
        if (index < 0 || index >= SLOT_COUNT) {
            return this;
        }
        List<ItemStack> copy = new ArrayList<>(this.slots);
        copy.set(index, stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        return new WolfArmorLoadout(copy);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof WolfArmorLoadout other)) {
            return false;
        }
        if (this.slots.size() != other.slots.size()) {
            return false;
        }
        for (int i = 0; i < this.slots.size(); i++) {
            ItemStack a = this.slots.get(i);
            ItemStack b = other.slots.get(i);
            boolean ae = a.isEmpty();
            boolean be = b.isEmpty();
            if (ae != be) {
                return false;
            }
            if (!ae && (!ItemStack.isSameItemSameComponents(a, b) || a.getCount() != b.getCount())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        int result = 1;
        for (ItemStack stack : this.slots) {
            int h = stack.isEmpty() ? 0 : 31 * ItemStack.hashItemAndComponents(stack) + stack.getCount();
            result = 31 * result + h;
        }
        return 31 * result + this.slots.size();
    }

    public static boolean isAnyTube(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (stack.getItem() instanceof BallTubeItem || stack.getItem() instanceof ActiveDefenseBallTubeItem);
    }

    public static ItemStack templateOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (BallClusterItem.isCluster(stack)) {
            return BallClusterItem.contents(stack).icon();
        }
        return BallClusterContents.normalizeTemplate(stack);
    }

    public static boolean isSameTemplate(ItemStack a, ItemStack b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty()) {
            return false;
        }
        return ItemStack.isSameItemSameComponents(templateOf(a), templateOf(b));
    }

    public static int ballCount(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        if (BallClusterItem.isCluster(stack)) {
            return BallClusterItem.contents(stack).size();
        }
        return stack.getCount();
    }

    public boolean hasAnyGunpowder() {
        for (int slot : new int[]{SLOT_GUNPOWDER_0, SLOT_GUNPOWDER_1, SLOT_GUNPOWDER_2}) {
            ItemStack stack = get(slot);
            if (!stack.isEmpty() && stack.is(Items.GUNPOWDER)) {
                return true;
            }
        }
        return false;
    }

    public static boolean shouldStartTubeReload(boolean needReload, boolean hasGunpowder, boolean gaveUp) {
        return needReload && hasGunpowder && !gaveUp;
    }

    public static boolean shouldStandUpAfterReloadCancel(boolean forcedSit) {
        return forcedSit;
    }

    public static boolean canManuallyPlaceBallInSlot(int slotIndex, boolean activeDefenseTube) {
        if (slotIndex == SLOT_MAIN_AMMO) {
            return true;
        }
        if (slotIndex == SLOT_SUB_AMMO_1 || slotIndex == SLOT_SUB_AMMO_2) {
            return activeDefenseTube;
        }
        return false;
    }
    public boolean hasAnyAmmo() {
        return ballCount(get(SLOT_MAIN_AMMO)) > 0
                || ballCount(get(SLOT_SUB_AMMO_1)) > 0
                || ballCount(get(SLOT_SUB_AMMO_2)) > 0;
    }

    public static boolean canAcceptIntoSubSlot(boolean mainSlotNonEmpty, boolean templateMatchesMain) {
        return mainSlotNonEmpty && templateMatchesMain;
    }

    public static int dogTubeCooldownTicks(int playerCdTicks, double multiplier, int barrels) {
        return Math.max(1, (int) Math.round(
                Math.max(1, playerCdTicks) * Math.max(0.1D, multiplier) / Math.max(1, barrels)));
    }

    private static ItemStack mergeOneBall(ItemStack existing, ItemStack pickedBall) {
        if (existing.isEmpty()) {
            if (BallClusterTier.of(pickedBall).isClustered()) {
                return BallClusterItem.clusterize(pickedBall.copyWithCount(1));
            }
            return pickedBall.copyWithCount(1);
        }
        if (BallClusterItem.isCluster(existing)) {
            BallClusterContents contents = BallClusterItem.contents(existing);
            if (contents.matches(pickedBall) && contents.size() < BallClusterContents.MAX_BALLS) {
                ItemStack shell = new ItemStack(ModItems.BALL_CLUSTER.get());
                BallClusterItem.setContents(shell, contents.withAdded(pickedBall.copyWithCount(1)));
                return shell;
            }
            return null;
        }
        if (ItemStack.isSameItemSameComponents(existing, pickedBall)
                && existing.getCount() < existing.getMaxStackSize()) {
            return existing.copyWithCount(existing.getCount() + 1);
        }
        if (BallClusterTier.of(existing).isClustered()
                && BallClusterTier.of(existing) == BallClusterTier.of(pickedBall)
                && isSameTemplate(existing, pickedBall)) {
            BallClusterContents contents = BallClusterContents.EMPTY
                    .withAdded(existing.copyWithCount(1))
                    .withAdded(pickedBall.copyWithCount(1));
            ItemStack shell = new ItemStack(ModItems.BALL_CLUSTER.get());
            BallClusterItem.setContents(shell, contents);
            return shell;
        }
        return null;
    }

    public WolfArmorLoadout tryInsertPickedBall(ItemStack pickedBall, ItemStack lastFiredTemplate) {
        if (pickedBall == null || pickedBall.isEmpty() || !BallAmmo.isBall(pickedBall)
                || lastFiredTemplate == null || lastFiredTemplate.isEmpty()
                || !isSameTemplate(pickedBall, lastFiredTemplate)) {
            return null;
        }
        ItemStack main = get(SLOT_MAIN_AMMO);
        ItemStack mergedMain = mergeOneBall(main, pickedBall);
        if (mergedMain != null) {
            return this.withSlot(SLOT_MAIN_AMMO, mergedMain);
        }
        boolean mainNonEmpty = !main.isEmpty();
        boolean templateMatches = mainNonEmpty && isSameTemplate(pickedBall, main);
        if (!canAcceptIntoSubSlot(mainNonEmpty, templateMatches)) {
            return null;
        }
        for (int slot : new int[]{SLOT_SUB_AMMO_1, SLOT_SUB_AMMO_2}) {
            ItemStack existing = get(slot);
            if (!existing.isEmpty()) {
                ItemStack merged = mergeOneBall(existing, pickedBall);
                if (merged != null) {
                    return this.withSlot(slot, merged);
                }
            }
        }
        for (int slot : new int[]{SLOT_SUB_AMMO_1, SLOT_SUB_AMMO_2}) {
            if (get(slot).isEmpty()) {
                ItemStack stack = BallClusterTier.of(pickedBall).isClustered()
                        ? BallClusterItem.clusterize(pickedBall.copyWithCount(1))
                        : pickedBall.copyWithCount(1);
                return this.withSlot(slot, stack);
            }
        }
        return null;
    }

    public record FireTakeResult(ItemStack firedBall, WolfArmorLoadout updated) {
    }

    private FireTakeResult takeFromSlot(int slot) {
        ItemStack existing = get(slot);
        if (existing.isEmpty()) {
            return null;
        }
        if (BallClusterItem.isCluster(existing)) {
            BallClusterContents contents = BallClusterItem.contents(existing);
            if (contents.isEmpty()) {
                return null;
            }
            ItemStack fired = contents.lowest().copyWithCount(1);
            BallClusterContents rest = contents.withoutLowest();
            ItemStack remaining;
            if (rest.isEmpty()) {
                remaining = ItemStack.EMPTY;
            } else {
                remaining = new ItemStack(ModItems.BALL_CLUSTER.get());
                BallClusterItem.setContents(remaining, rest);
            }
            return new FireTakeResult(fired, this.withSlot(slot, remaining));
        }
        ItemStack fired = existing.copyWithCount(1);
        ItemStack remaining = existing.getCount() <= 1
                ? ItemStack.EMPTY
                : existing.copyWithCount(existing.getCount() - 1);
        return new FireTakeResult(fired, this.withSlot(slot, remaining));
    }

    public FireTakeResult takeOneBallForFire() {
        for (int slot : new int[]{SLOT_SUB_AMMO_1, SLOT_SUB_AMMO_2, SLOT_MAIN_AMMO}) {
            FireTakeResult result = takeFromSlot(slot);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    public ItemStack peekNextBallForFire() {
        for (int slot : new int[]{SLOT_SUB_AMMO_1, SLOT_SUB_AMMO_2, SLOT_MAIN_AMMO}) {
            ItemStack existing = get(slot);
            if (existing.isEmpty()) {
                continue;
            }
            if (BallClusterItem.isCluster(existing)) {
                BallClusterContents contents = BallClusterItem.contents(existing);
                if (!contents.isEmpty()) {
                    return contents.lowest().copyWithCount(1);
                }
            } else {
                return existing.copyWithCount(1);
            }
        }
        return ItemStack.EMPTY;
    }

    public record ReloadResult(int gunpowderConsumed, WolfArmorLoadout updated) {
    }

    public ReloadResult consumeGunpowderForTube(BallTubeItem tube, ItemStack tubeStack) {
        int current = BallTubeItem.chargeOf(tubeStack);
        int max = tube.maxCharge();
        if (current >= max) {
            return new ReloadResult(0, this);
        }
        List<ItemStack> slots = new ArrayList<>(this.slots);
        int consumed = 0;
        for (int slot : new int[]{SLOT_GUNPOWDER_0, SLOT_GUNPOWDER_1, SLOT_GUNPOWDER_2}) {
            ItemStack stack = slots.get(slot);
            if (stack.isEmpty() || current >= max) {
                continue;
            }
            BallTubeLogic.LoadResult result = BallTubeLogic.computeGunpowderLoad(
                    current, max, stack.getCount(), Config.ballTubeChargePerGunpowder());
            if (result.consumed() > 0) {
                stack.shrink(result.consumed());
                if (stack.isEmpty()) {
                    slots.set(slot, ItemStack.EMPTY);
                }
                consumed += result.consumed();
                current = result.newCharge();
            }
        }
        if (consumed > 0) {
            tubeStack.set(ModComponents.BALL_TUBE_CHARGE.get(), current);
            slots.set(SLOT_TUBE, tubeStack.copy());
            return new ReloadResult(consumed, new WolfArmorLoadout(slots));
        }
        return new ReloadResult(0, this);
    }

    public record AdReloadResult(boolean loaded, WolfArmorLoadout updated) {
    }

    private FireTakeResult takeFromSlotForReload(int slot, WolfArmorLoadout loadout) {
        return loadout.takeFromSlot(slot);
    }

    public AdReloadResult tryReloadOneActiveDefensePair(ActiveDefenseBallTubeItem tube, ItemStack tubeStack) {
        int cap = ActiveDefenseBallTubeItem.maxSlotStackOf(tubeStack);
        int barrels = tube.barrels();
        ActiveDefenseTubeContents ad = ActiveDefenseBallTubeItem.contents(tubeStack);
        WolfArmorLoadout work = this;
        boolean anyChange = false;
        List<ItemStack> tubeSlots = new ArrayList<>(ad.slots());
        boolean loadedOne = false;
        for (int i = 0; i < barrels; i++) {
            int curBalls = ActiveDefenseTubeContents.ballCountInSlot(tubeSlots.get(i));
            int curPowder = tubeSlots.get(barrels + i).getCount();
            if (curBalls >= cap && curPowder >= cap) {
                continue;
            }
            boolean columnChanged = false;
            if (curBalls < cap) {
                for (int src : new int[]{SLOT_MAIN_AMMO, SLOT_SUB_AMMO_1, SLOT_SUB_AMMO_2}) {
                    ItemStack existingSrc = work.get(src);
                    ItemStack candidate = existingSrc.isEmpty() ? ItemStack.EMPTY : existingSrc.copyWithCount(1);
                    if (candidate.isEmpty()) {
                        continue;
                    }
                    if (BallClusterItem.isCluster(existingSrc)) {
                        BallClusterContents c = BallClusterItem.contents(existingSrc);
                        if (c.isEmpty()) {
                            continue;
                        }
                        candidate = c.lowest().copyWithCount(1);
                    }
                    ItemStack merged = mergeOneBall(tubeSlots.get(i), candidate);
                    if (merged != null) {
                        FireTakeResult taken = takeFromSlotForReload(src, work);
                        if (taken != null) {
                            work = taken.updated();
                            tubeSlots.set(i, merged);
                            columnChanged = true;
                            anyChange = true;
                            break;
                        }
                    }
                }
            }
            if (curPowder < cap) {
                for (int src : new int[]{SLOT_GUNPOWDER_0, SLOT_GUNPOWDER_1, SLOT_GUNPOWDER_2}) {
                    ItemStack powder = work.get(src);
                    if (powder.isEmpty()) {
                        continue;
                    }
                    ItemStack currentPowder = tubeSlots.get(barrels + i);
                    int newCount = currentPowder.getCount() + 1;
                    tubeSlots.set(barrels + i, new ItemStack(Items.GUNPOWDER, newCount));
                    work = work.withSlot(src, powder.getCount() <= 1 ? ItemStack.EMPTY : powder.copyWithCount(powder.getCount() - 1));
                    columnChanged = true;
                    anyChange = true;
                    break;
                }
            }
            if (columnChanged) {
                loadedOne = true;
                break;
            }
        }
        if (!loadedOne || !anyChange) {
            return new AdReloadResult(false, this);
        }
        ItemStack newTube = tubeStack.copy();
        ActiveDefenseBallTubeItem.setContents(newTube, new ActiveDefenseTubeContents(tubeSlots));
        work = work.withSlot(SLOT_TUBE, newTube);
        return new AdReloadResult(true, work);
    }

    public static int activeDefenseQuickChargeIntervalTicks(int quickChargeLevel, int baseTicks, int perLevelReductionTicks) {
        int base = Math.max(20, baseTicks);
        if (quickChargeLevel <= 0) {
            return base;
        }
        int reduced = base - Math.max(0, quickChargeLevel - 1) * Math.max(0, perLevelReductionTicks);
        return Math.max(20, reduced);
    }

    public static int dogActiveDefenseProgressStep(boolean hasQuickCharge, boolean isSitting) {
        int step = 1;
        if (hasQuickCharge) {
            step *= 2;
        }
        if (isSitting) {
            step *= 2;
        }
        return step;
    }

    public static int activeDefenseMaxPairs(int barrels, int maxSlotStack) {
        return Math.max(0, barrels) * Math.max(0, maxSlotStack);
    }

    public static int dogActiveDefenseResumeThreshold(int maxPairs, double ratio, int minPairs) {
        if (maxPairs <= 0) {
            return 0;
        }
        int pct = (int) Math.ceil(maxPairs * Math.max(0.01D, ratio));
        return Math.min(maxPairs, Math.max(Math.max(1, minPairs), pct));
    }
    public static boolean isActiveDefenseTubeFull(ItemStack tubeStack) {
        if (!ActiveDefenseBallTubeItem.isTube(tubeStack)
                || !(tubeStack.getItem() instanceof ActiveDefenseBallTubeItem tube)) {
            return false;
        }
        int cap = ActiveDefenseBallTubeItem.maxSlotStackOf(tubeStack);
        int barrels = tube.barrels();
        ActiveDefenseTubeContents ad = ActiveDefenseBallTubeItem.contents(tubeStack);
        for (int i = 0; i < barrels; i++) {
            if (ActiveDefenseTubeContents.ballCountInSlot(ad.slots().get(i)) < cap
                    || ad.slots().get(barrels + i).getCount() < cap) {
                return false;
            }
        }
        return true;
    }
}
