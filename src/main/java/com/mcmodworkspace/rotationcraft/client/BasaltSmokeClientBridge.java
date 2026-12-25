package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.network.BasaltSmokePushPayload;
import com.mcmodworkspace.rotationcraft.network.BasaltSmokeSprayPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 【头皮屑】S2C 客户端桥接（仅客户端加载；专用服务端零引用解析） */
@OnlyIn(Dist.CLIENT)
public final class BasaltSmokeClientBridge {

    private BasaltSmokeClientBridge() {
    }

    public static void spawnBurst(BasaltSmokeSprayPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        BasaltAshParticle.spawnBurst(level, payload.x(), payload.y(), payload.z(),
                payload.radius(), payload.count());
    }

    public static void pushParticles(BasaltSmokePushPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        BasaltAshParticle.pushParticles(payload.oldX(), payload.oldY(), payload.oldZ(),
                payload.pushX(), payload.pushY(), payload.pushZ(), payload.affectRadius());
    }
}
