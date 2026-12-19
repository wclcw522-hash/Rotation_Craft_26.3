package com.mcmodworkspace.rotationcraft.network;

import com.mcmodworkspace.rotationcraft.RotationCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** <b>逆流回收通知（服务端 → 客户端）</b>：球沿原轨迹倒卷回手的刻数 */
public record RecallInvertPayload(int durationTicks) implements CustomPacketPayload {

    public static final Type<RecallInvertPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "recall_invert"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RecallInvertPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeVarInt(p.durationTicks()),
                    buf -> new RecallInvertPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RecallInvertPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.mcmodworkspace.rotationcraft.client.TimeInvertClient.applyRecall(payload));
    }
}
