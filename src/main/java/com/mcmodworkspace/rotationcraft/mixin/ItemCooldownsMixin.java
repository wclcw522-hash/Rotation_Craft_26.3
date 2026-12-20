package com.mcmodworkspace.rotationcraft.mixin;

import com.mcmodworkspace.rotationcraft.CooldownGroups;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 逆流相关物品（带逆流词条的流星锤 / 组合球 / 球堆、蓝色 CD 槽物品）走独立冷却组 */
@Mixin(ItemCooldowns.class)
public class ItemCooldownsMixin {

    @Inject(method = "getCooldownGroup", at = @At("HEAD"), cancellable = true)
    private void rotationcraft$resolveCooldownGroup(ItemStack stack, CallbackInfoReturnable<Identifier> cir) {
        Identifier custom = CooldownGroups.resolveCooldownGroup(stack);
        if (custom != null) {
            cir.setReturnValue(custom);
        }
    }
}
