package com.mcmodworkspace.rotationcraft.mixin;

import com.mcmodworkspace.rotationcraft.BallHopperHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * <b>漏斗球堆原子合并</b>（作者 2026-12-18）——
 * 在 {@code HopperBlockEntity.addItem} 头部接管球堆 / 受损裸球的合并路径，
 * 并在 {@code isFullContainer} 返回 true 时放行「还有未满球堆」的容器。
 */
@Mixin(HopperBlockEntity.class)
public class HopperBlockEntityMixin {

    @Inject(method = "addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/Container;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), cancellable = true)
    private static void rotationcraft$mergeClusterTransfer(Container source, Container destination,
                                                           ItemStack stack, Direction direction,
                                                           CallbackInfoReturnable<ItemStack> cir) {
        ItemStack merged = BallHopperHelper.tryMergeHopperTransfer(source, destination, stack, direction);
        if (merged != null) {
            cir.setReturnValue(merged);
        }
    }

    @Inject(method = "isFullContainer(Lnet/minecraft/world/Container;Lnet/minecraft/core/Direction;)Z",
            at = @At("RETURN"), cancellable = true)
    private static void rotationcraft$allowNonFullCluster(Container container, Direction direction,
                                                          CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && BallHopperHelper.hasNonFullCluster(container, direction)) {
            cir.setReturnValue(false);
        }
    }
}