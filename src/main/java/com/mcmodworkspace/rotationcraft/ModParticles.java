package com.mcmodworkspace.rotationcraft;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 【远古】斩杀消散粒子类型注册（双端安全，客户端 provider 在 Dist.CLIENT 侧注册） */
public final class ModParticles {

    private ModParticles() {
    }

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, RotationCraft.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ANCIENT_PIXEL =
            PARTICLE_TYPES.register("ancient_pixel", () -> new SimpleParticleType(false));

    /** 【头皮屑】火山灰烟幕粒子 */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BASALT_ASH =
            PARTICLE_TYPES.register("basalt_ash", () -> new SimpleParticleType(false));

    public static void register(IEventBus bus) {
        PARTICLE_TYPES.register(bus);
    }
}
