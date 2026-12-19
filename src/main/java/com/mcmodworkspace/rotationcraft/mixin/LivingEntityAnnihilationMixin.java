package com.mcmodworkspace.rotationcraft.mixin;

import com.mcmodworkspace.rotationcraft.ModAttachments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 湮灭死亡：跳过白色烟雾与尸体倒下，服务端直接移除（不弹 60 号 POOF 实体事件）。 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityAnnihilationMixin {

    @Inject(method = "makePoofParticles", at = @At("HEAD"), cancellable = true, require = 0)
    private void rotationcraft$skipPoof(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.getData(ModAttachments.ANNIHILATED.get())) {
            ci.cancel();
        }
    }

    @Inject(method = "tickDeath", at = @At("HEAD"), cancellable = true, require = 0)
    private void rotationcraft$skipDeathAnimation(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.getData(ModAttachments.ANNIHILATED.get())) {
            self.deathTime = 20;
            if (!self.level().isClientSide() && !self.isRemoved()) {
                self.remove(Entity.RemovalReason.KILLED);
            }
            ci.cancel();
        }
    }
}
