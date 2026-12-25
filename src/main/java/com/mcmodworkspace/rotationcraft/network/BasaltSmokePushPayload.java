package com.mcmodworkspace.rotationcraft.network;

import com.mcmodworkspace.rotationcraft.RotationCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 【头皮屑】新烟推开旧烟（S2C）：推动旧烟幕范围内活火山灰粒子向外扩散 */
public record BasaltSmokePushPayload(double oldX, double oldY, double oldZ,
                                     double pushX, double pushY, double pushZ,
                                     float affectRadius) implements CustomPacketPayload {

    public static final Type<BasaltSmokePushPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "basalt_smoke_push"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BasaltSmokePushPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeDouble(p.oldX());
                        buf.writeDouble(p.oldY());
                        buf.writeDouble(p.oldZ());
                        buf.writeDouble(p.pushX());
                        buf.writeDouble(p.pushY());
                        buf.writeDouble(p.pushZ());
                        buf.writeFloat(p.affectRadius());
                    },
                    buf -> new BasaltSmokePushPayload(
                            buf.readDouble(), buf.readDouble(), buf.readDouble(),
                            buf.readDouble(), buf.readDouble(), buf.readDouble(),
                            buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BasaltSmokePushPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.mcmodworkspace.rotationcraft.client.BasaltSmokeClientBridge.pushParticles(payload));
    }
}
