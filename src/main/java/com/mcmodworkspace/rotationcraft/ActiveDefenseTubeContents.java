package com.mcmodworkspace.rotationcraft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 主动防御球筒内容：前 barrels 格为球槽，后 barrels 格为火药槽。 */
public record ActiveDefenseTubeContents(List<ItemStack> slots) {

    public ActiveDefenseTubeContents {
        List<ItemStack> copy = new ArrayList<>();
        if (slots != null) {
            for (ItemStack stack : slots) {
                copy.add(stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
            }
        }
        slots = List.copyOf(copy);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ActiveDefenseTubeContents other)) {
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
    public static final Codec<ActiveDefenseTubeContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("slots").forGetter(ActiveDefenseTubeContents::slots)
    ).apply(instance, ActiveDefenseTubeContents::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActiveDefenseTubeContents> STREAM_CODEC =
            StreamCodec.composite(
                    ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()),
                    ActiveDefenseTubeContents::slots,
                    ActiveDefenseTubeContents::new);

    public static ActiveDefenseTubeContents empty(int barrels) {
        int count = Math.max(0, barrels) * 2;
        List<ItemStack> slots = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            slots.add(ItemStack.EMPTY);
        }
        return new ActiveDefenseTubeContents(slots);
    }

    public int barrels() {
        return this.slots.size() / 2;
    }

    public static int ballCountInSlot(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        if (BallClusterItem.isCluster(stack)) {
            return BallClusterItem.contents(stack).size();
        }
        return stack.getCount();
    }

    public int ammoPairs() {
        int barrels = this.barrels();
        int pairs = 0;
        for (int i = 0; i < barrels; i++) {
            pairs += Math.min(ballCountInSlot(this.slots.get(i)), this.slots.get(barrels + i).getCount());
        }
        return pairs;
    }

    public record ConsumeResult(ItemStack firedBall, ActiveDefenseTubeContents updated) {
    }

    public ConsumeResult consumeOnePair() {
        int barrels = this.barrels();
        List<ItemStack> copy = new ArrayList<>(this.slots);
        for (int i = 0; i < barrels; i++) {
            ItemStack ball = copy.get(i);
            ItemStack powder = copy.get(barrels + i);
            if (powder.isEmpty() || ballCountInSlot(ball) <= 0) {
                continue;
            }
            ItemStack fired;
            ItemStack ballLeft;
            if (BallClusterItem.isCluster(ball)) {
                BallClusterContents cc = BallClusterItem.contents(ball);
                fired = cc.lowest().copyWithCount(1);
                BallClusterContents rest = cc.withoutLowest();
                if (rest.isEmpty()) {
                    ballLeft = ItemStack.EMPTY;
                } else {
                    ballLeft = new ItemStack(ModItems.BALL_CLUSTER.get());
                    BallClusterItem.setContents(ballLeft, rest);
                }
            } else {
                fired = ball.copyWithCount(1);
                ballLeft = ball.getCount() <= 1 ? ItemStack.EMPTY : ball.copyWithCount(ball.getCount() - 1);
            }
            ItemStack powderLeft = powder.getCount() <= 1 ? ItemStack.EMPTY : powder.copyWithCount(powder.getCount() - 1);
            copy.set(i, ballLeft);
            copy.set(barrels + i, powderLeft);
            return new ConsumeResult(fired, new ActiveDefenseTubeContents(copy));
        }
        return null;
    }

    public static ActiveDefenseTubeContents mergeForUpgrade(
            ActiveDefenseTubeContents left,
            ActiveDefenseTubeContents center,
            ActiveDefenseTubeContents right,
            int targetBarrels) {
        int target = Math.max(1, targetBarrels);
        List<ItemStack> merged = new ArrayList<>(target * 2);
        for (int i = 0; i < target * 2; i++) {
            merged.add(ItemStack.EMPTY);
        }
        ActiveDefenseTubeContents[] sources = {left, center, right};
        int ballPos = 0;
        for (ActiveDefenseTubeContents source : sources) {
            if (source == null) {
                continue;
            }
            int b = source.barrels();
            for (int i = 0; i < b && ballPos < target; i++) {
                merged.set(ballPos++, source.slots.get(i));
            }
        }
        int powderPos = target;
        for (ActiveDefenseTubeContents source : sources) {
            if (source == null) {
                continue;
            }
            int b = source.barrels();
            for (int i = 0; i < b && powderPos < target * 2; i++) {
                merged.set(powderPos++, source.slots.get(b + i));
            }
        }
        return new ActiveDefenseTubeContents(merged);
    }

    public List<ItemStack> distinctBallTemplates() {
        List<ItemStack> out = new ArrayList<>();
        int barrels = this.barrels();
        for (int i = 0; i < barrels; i++) {
            ItemStack stack = this.slots.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack template = WolfArmorLoadout.templateOf(stack);
            if (template.isEmpty()) {
                continue;
            }
            boolean duplicate = false;
            for (ItemStack existing : out) {
                if (WolfArmorLoadout.isSameTemplate(existing, template)) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                out.add(template);
            }
        }
        return List.copyOf(out);
    }

    private static ItemStack mergePendingBall(ItemStack existing, ItemStack ball, int cap) {
        if (ball == null || ball.isEmpty() || cap <= 0) {
            return null;
        }
        int currentCount = ballCountInSlot(existing);
        if (currentCount >= cap) {
            return null;
        }
        if (existing.isEmpty()) {
            return BallClusterTier.of(ball).isClustered()
                    ? BallClusterItem.clusterize(ball.copyWithCount(1))
                    : ball.copyWithCount(1);
        }
        if (BallClusterItem.isCluster(existing)) {
            BallClusterContents cc = BallClusterItem.contents(existing);
            if (cc.matches(ball) && cc.size() < Math.min(cap, BallClusterContents.MAX_BALLS)) {
                ItemStack shell = new ItemStack(ModItems.BALL_CLUSTER.get());
                BallClusterItem.setContents(shell, cc.withAdded(ball.copyWithCount(1)));
                return shell;
            }
            return null;
        }
        if (ItemStack.isSameItemSameComponents(existing, ball)
                && existing.getCount() < Math.min(cap, existing.getMaxStackSize())) {
            return existing.copyWithCount(existing.getCount() + 1);
        }
        if (BallClusterTier.of(existing).isClustered()
                && BallClusterTier.of(existing) == BallClusterTier.of(ball)
                && WolfArmorLoadout.isSameTemplate(existing, ball)) {
            BallClusterContents cc = BallClusterContents.EMPTY
                    .withAdded(existing.copyWithCount(1))
                    .withAdded(ball.copyWithCount(1));
            ItemStack shell = new ItemStack(ModItems.BALL_CLUSTER.get());
            BallClusterItem.setContents(shell, cc);
            return shell;
        }
        return null;
    }

    public boolean canAcceptBall(ItemStack ball, int cap) {
        int barrels = this.barrels();
        for (int i = 0; i < barrels; i++) {
            if (mergePendingBall(this.slots.get(i), ball, cap) != null) {
                return true;
            }
        }
        return false;
    }

    public boolean canAcceptPowder(int cap) {
        int barrels = this.barrels();
        for (int i = 0; i < barrels; i++) {
            if (this.slots.get(barrels + i).getCount() < cap) {
                return true;
            }
        }
        return false;
    }

    public boolean canAcceptAnyBallFromTemplates(List<ItemStack> templates, int cap) {
        if (templates == null) {
            return false;
        }
        for (ItemStack template : templates) {
            if (template != null && !template.isEmpty() && this.canAcceptBall(template, cap)) {
                return true;
            }
        }
        return false;
    }

    public record InsertResult(ActiveDefenseTubeContents updated, boolean ballInserted, boolean powderInserted) {
    }

    public InsertResult tryInsertPending(ItemStack pendingBall, boolean pendingPowder, int cap) {
        List<ItemStack> slots = new ArrayList<>(this.slots);
        int barrels = this.barrels();
        boolean ballInserted = false;
        boolean powderInserted = false;
        boolean hasBall = pendingBall != null && !pendingBall.isEmpty();
        if (hasBall && pendingPowder) {
            for (int i = 0; i < barrels; i++) {
                ItemStack merged = mergePendingBall(slots.get(i), pendingBall, cap);
                if (merged != null && slots.get(barrels + i).getCount() < cap) {
                    slots.set(i, merged);
                    ItemStack powder = slots.get(barrels + i);
                    slots.set(barrels + i, powder.isEmpty()
                            ? new ItemStack(net.minecraft.world.item.Items.GUNPOWDER, 1)
                            : powder.copyWithCount(powder.getCount() + 1));
                    ballInserted = true;
                    powderInserted = true;
                    break;
                }
            }
        }
        if (hasBall && !ballInserted) {
            for (int i = 0; i < barrels; i++) {
                ItemStack merged = mergePendingBall(slots.get(i), pendingBall, cap);
                if (merged != null) {
                    slots.set(i, merged);
                    ballInserted = true;
                    break;
                }
            }
        }
        if (pendingPowder && !powderInserted) {
            for (int i = 0; i < barrels; i++) {
                ItemStack powder = slots.get(barrels + i);
                if (powder.getCount() < cap) {
                    slots.set(barrels + i, powder.isEmpty()
                            ? new ItemStack(net.minecraft.world.item.Items.GUNPOWDER, 1)
                            : powder.copyWithCount(powder.getCount() + 1));
                    powderInserted = true;
                    break;
                }
            }
        }
        return new InsertResult(new ActiveDefenseTubeContents(slots), ballInserted, powderInserted);
    }
}
