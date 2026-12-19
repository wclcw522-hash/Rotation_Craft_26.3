package com.mcmodworkspace.rotationcraft.network;

import com.mcmodworkspace.rotationcraft.BallPouchMenu;
import com.mcmodworkspace.rotationcraft.ModAttachments;
import com.mcmodworkspace.rotationcraft.RotationCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 收纳袋界面内的「拾取入袋」拨动开关 —— 客户端请求服务端切换开关并同步持久化。
 */
public record TogglePouchPickupPayload(boolean enabled) implements CustomPacketPayload {

    public static final Type<TogglePouchPickupPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "toggle_pouch_pickup"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TogglePouchPickupPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL,
                    TogglePouchPickupPayload::enabled,
                    TogglePouchPickupPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TogglePouchPickupPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)
                || !player.isAlive()
                || player.isSpectator()
                || !(player.containerMenu instanceof BallPouchMenu)) {
            return;
        }
        if (!com.mcmodworkspace.rotationcraft.ServerProtectionGuard.allowC2s(player, "toggle_pouch_pickup", 2)) {
            return;
        }
        player.setData(ModAttachments.POUCH_PICKUP_PRIORITY.get(), payload.enabled());
    }
}
