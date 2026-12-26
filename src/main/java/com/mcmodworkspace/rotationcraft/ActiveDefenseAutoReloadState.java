package com.mcmodworkspace.rotationcraft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 主动防御球筒自动装弹组件：开始装弹时扣料暂存，计时满后写入对应槽位。 */
public record ActiveDefenseAutoReloadState(
        long startTick,
        int durationTicks,
        ItemStack pendingBall,
        boolean pendingPowder,
        List<ItemStack> recentBallTemplates) {

    public static final int MAX_RECENT_TEMPLATES = 2;
    public static final ActiveDefenseAutoReloadState EMPTY =
            new ActiveDefenseAutoReloadState(0L, 0, ItemStack.EMPTY, false, List.of());

    public ActiveDefenseAutoReloadState {
        pendingBall = pendingBall == null || pendingBall.isEmpty()
                ? ItemStack.EMPTY : pendingBall.copyWithCount(1);
        List<ItemStack> normalized = new ArrayList<>();
        if (recentBallTemplates != null) {
            for (ItemStack stack : recentBallTemplates) {
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                ItemStack template = WolfArmorLoadout.templateOf(stack);
                if (template.isEmpty()) {
                    continue;
                }
                boolean duplicate = false;
                for (ItemStack existing : normalized) {
                    if (WolfArmorLoadout.isSameTemplate(existing, template)) {
                        duplicate = true;
                        break;
                    }
                }
                if (!duplicate) {
                    normalized.add(template);
                }
                if (normalized.size() >= MAX_RECENT_TEMPLATES) {
                    break;
                }
            }
        }
        recentBallTemplates = List.copyOf(normalized);
    }

    public static final Codec<ActiveDefenseAutoReloadState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("start_tick").forGetter(ActiveDefenseAutoReloadState::startTick),
            Codec.INT.fieldOf("duration_ticks").forGetter(ActiveDefenseAutoReloadState::durationTicks),
            ItemStack.OPTIONAL_CODEC.fieldOf("pending_ball").forGetter(ActiveDefenseAutoReloadState::pendingBall),
            Codec.BOOL.fieldOf("pending_powder").forGetter(ActiveDefenseAutoReloadState::pendingPowder),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("recent_ball_templates")
                    .forGetter(ActiveDefenseAutoReloadState::recentBallTemplates)
    ).apply(instance, ActiveDefenseAutoReloadState::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActiveDefenseAutoReloadState> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_LONG, ActiveDefenseAutoReloadState::startTick,
                    ByteBufCodecs.VAR_INT, ActiveDefenseAutoReloadState::durationTicks,
                    ItemStack.OPTIONAL_STREAM_CODEC, ActiveDefenseAutoReloadState::pendingBall,
                    ByteBufCodecs.BOOL, ActiveDefenseAutoReloadState::pendingPowder,
                    ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()),
                    ActiveDefenseAutoReloadState::recentBallTemplates,
                    ActiveDefenseAutoReloadState::new);

    public boolean isReloading() {
        return this.durationTicks > 0 && (!this.pendingBall.isEmpty() || this.pendingPowder);
    }

    public float progressAt(long gameTime, float partialTick) {
        if (!this.isReloading() || this.durationTicks <= 0) {
            return 0.0F;
        }
        float raw = ((float) (gameTime - this.startTick) + partialTick) / (float) this.durationTicks;
        return Math.max(0.0F, Math.min(1.0F, raw));
    }

    public ActiveDefenseAutoReloadState withRecordedTemplate(ItemStack ball) {
        return new ActiveDefenseAutoReloadState(this.startTick, this.durationTicks,
                this.pendingBall, this.pendingPowder,
                pushRecentTemplate(this.recentBallTemplates, ball, MAX_RECENT_TEMPLATES));
    }

    public ActiveDefenseAutoReloadState clearedPending() {
        return new ActiveDefenseAutoReloadState(0L, 0, ItemStack.EMPTY, false, this.recentBallTemplates);
    }

    public static List<ItemStack> pushRecentTemplate(List<ItemStack> current, ItemStack ball, int maxSize) {
        int limit = Math.max(0, maxSize);
        List<ItemStack> out = new ArrayList<>();
        ItemStack template = WolfArmorLoadout.templateOf(ball);
        if (!template.isEmpty() && limit > 0) {
            out.add(template);
        }
        if (current != null) {
            for (ItemStack existing : current) {
                if (out.size() >= limit) {
                    break;
                }
                if (existing == null || existing.isEmpty()) {
                    continue;
                }
                ItemStack normalized = WolfArmorLoadout.templateOf(existing);
                if (normalized.isEmpty()) {
                    continue;
                }
                boolean same = false;
                for (ItemStack already : out) {
                    if (WolfArmorLoadout.isSameTemplate(already, normalized)) {
                        same = true;
                        break;
                    }
                }
                if (!same) {
                    out.add(normalized);
                }
            }
        }
        return List.copyOf(out);
    }

    private static boolean sameStack(ItemStack a, ItemStack b) {
        boolean ae = a == null || a.isEmpty();
        boolean be = b == null || b.isEmpty();
        if (ae || be) {
            return ae == be;
        }
        return ItemStack.isSameItemSameComponents(a, b) && a.getCount() == b.getCount();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ActiveDefenseAutoReloadState other)) {
            return false;
        }
        if (this.startTick != other.startTick || this.durationTicks != other.durationTicks
                || this.pendingPowder != other.pendingPowder
                || !sameStack(this.pendingBall, other.pendingBall)
                || this.recentBallTemplates.size() != other.recentBallTemplates.size()) {
            return false;
        }
        for (int i = 0; i < this.recentBallTemplates.size(); i++) {
            if (!sameStack(this.recentBallTemplates.get(i), other.recentBallTemplates.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = 31 * result + Long.hashCode(this.startTick);
        result = 31 * result + this.durationTicks;
        result = 31 * result + (this.pendingBall.isEmpty() ? 0
                : 31 * ItemStack.hashItemAndComponents(this.pendingBall) + this.pendingBall.getCount());
        result = 31 * result + Boolean.hashCode(this.pendingPowder);
        for (ItemStack stack : this.recentBallTemplates) {
            result = 31 * result + (stack.isEmpty() ? 0
                    : 31 * ItemStack.hashItemAndComponents(stack) + stack.getCount());
        }
        return 31 * result + this.recentBallTemplates.size();
    }
}
