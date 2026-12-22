package com.mcmodworkspace.rotationcraft.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 暴露 {@code LivingEntity} 的 protected {@code lastHurt} 字段（作者 2026-12-17）——
 * 史莱姆【穿甲】/【电击N】重发伤害前的「无敌帧内且打不穿就放行」检查要用。
 */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessorMixin {

    @Accessor("lastHurt")
    float rotationcraft$getLastHurt();
    @Accessor("lastHurt")
    void rotationcraft$setLastHurt(float value);
}