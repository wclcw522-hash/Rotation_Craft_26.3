package com.mcmodworkspace.rotationcraft.network;

import com.mcmodworkspace.rotationcraft.RotationCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * <b>逆流状态同步（服务端 → 客户端）</b>：开启 / 关闭领域、领域球心与半径、
 * 哪一格正在蓝色 CD 以及剩余 / 总刻数（用于绘制浅蓝进度遮罩）。
 */
public record SyncInvertStatePayload(boolean active, double cx, double cy, double cz,
                                     double radius, int blueCdSlot, int blueCdTicks,
                                     int blueCdTotal)
        implements CustomPacketPayload {

    public static final Type<SyncInvertStatePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "sync_invert_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncInvertStatePayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeBoolean(p.active());
                        buf.writeDouble(p.cx());
                        buf.writeDouble(p.cy());
                        buf.writeDouble(p.cz());
                        buf.writeDouble(p.radius());
                        buf.writeVarInt(p.blueCdSlot());
                        buf.writeVarInt(p.blueCdTicks());
                        buf.writeVarInt(p.blueCdTotal());
                    },
                    buf -> new SyncInvertStatePayload(
                            buf.readBoolean(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncInvertStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.mcmodworkspace.rotationcraft.client.TimeInvertClient.applyState(payload));
    }
}
