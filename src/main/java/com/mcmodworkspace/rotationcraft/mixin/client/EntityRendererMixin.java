package com.mcmodworkspace.rotationcraft.mixin.client;

import com.mcmodworkspace.rotationcraft.ModAttachments;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 湮灭死亡的实体第 0 帧立刻完全不渲染（尸体、装备、阴影都不画）。 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void rotationcraft$hideAnnihilated(Entity entity, Frustum frustum,
                                               double camX, double camY, double camZ, float partialTick,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof LivingEntity living
                && (living.isDeadOrDying() || living.deathTime > 0)
                && living.getData(ModAttachments.ANNIHILATED.get())) {
            cir.setReturnValue(false);
        }
    }
}
