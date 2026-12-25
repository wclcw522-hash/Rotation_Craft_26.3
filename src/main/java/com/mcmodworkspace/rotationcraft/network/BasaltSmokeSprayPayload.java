package com.mcmodworkspace.rotationcraft.network;

import com.mcmodworkspace.rotationcraft.RotationCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 【头皮屑】烟幕喷射包（S2C）：客户端从球心真实喷射火山灰粒子 */
public record BasaltSmokeSprayPayload(double x, double y, double z, float radius, int count)
        implements CustomPacketPayload {

    public static final Type<BasaltSmokeSprayPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "basalt_smoke_spray"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BasaltSmokeSprayPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeDouble(p.x());
                        buf.writeDouble(p.y());
                        buf.writeDouble(p.z());
                        buf.writeFloat(p.radius());
                        buf.writeVarInt(p.count());
                    },
                    buf -> new BasaltSmokeSprayPayload(
                            buf.readDouble(), buf.readDouble(), buf.readDouble(),
                            buf.readFloat(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** 客户端处理：通过 Dist.CLIENT 桥接隔离，专用服务端不加载客户端粒子类 */
    public static void handle(BasaltSmokeSprayPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.mcmodworkspace.rotationcraft.client.BasaltSmokeClientBridge.spawnBurst(payload));
    }
}
