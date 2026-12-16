package com.mcmodworkspace.rotationcraft.mixin;

import com.mcmodworkspace.rotationcraft.BlazeAccess;
import net.minecraft.world.entity.monster.Blaze;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 把原版 {@code Blaze.setCharged(boolean)}（private）暴露到 {@link BlazeAccess}（作者 2026-12-16）。
 *
 * <p>只开一个 {@code @Invoker}，不动原版类逻辑 —— 铁魔法（Iron's Spells 'n Spellbooks）等
 * 对 Blaze / SmallFireball 做改动的模组完全不受影响。</p>
 */
@Mixin(Blaze.class)
public abstract class BlazeMixin implements BlazeAccess {

    @Invoker("setCharged")
    public abstract void rotationcraft$setCharged(boolean value);
}