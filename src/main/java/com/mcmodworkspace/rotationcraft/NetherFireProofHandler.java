package com.mcmodworkspace.rotationcraft;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;

/** 【耐热】掉落物形态：含【耐热】的完整球 / 组合球 / 内嵌流星锤绝不被火焰/岩浆烧毁 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class NetherFireProofHandler {

    private NetherFireProofHandler() {
    }

    @SubscribeEvent
    public static void onInvulnerability(EntityInvulnerabilityCheckEvent event) {
        if (!(event.getEntity() instanceof ItemEntity item)) {
            return;
        }
        if (!event.getSource().is(DamageTypeTags.IS_FIRE)) {
            return;
        }
        ItemStack stack = item.getItem();
        if (stack.isEmpty()) {
            return;
        }
        boolean resistant;
        if (stack.getItem() instanceof FlailItem) {
            ItemStack inner = stack.get(ModComponents.FLAIL_BALL.get());
            resistant = inner != null && !inner.isEmpty() && BallBehavior.profileFor(inner).hasHeatResistant();
        } else {
            resistant = BallBehavior.profileFor(stack).hasHeatResistant();
        }
        if (resistant) {
            event.setInvulnerable(true);
        }
    }
}
