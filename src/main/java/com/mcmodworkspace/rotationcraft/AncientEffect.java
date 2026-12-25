package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * 【远古】药水效果：持有期间最终伤害按等级每级 +1%（1 级 +1%，50 级 +50%）。
 * 效果本身绝不处决，处决只由【远古 N】词条触发。
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public class AncientEffect extends MobEffect {

    public static final String EFFECT_ID = "ancient";

    public AncientEffect() {
        super(MobEffectCategory.HARMFUL, 0x6E6A75);
    }

    /** 纯逻辑：伤害增幅（level 为 1 起的实际等级） */
    public static float amplify(float damage, int level) {
        return AncientExecutionTracker.amplify(damage, level);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        if (entity == null || entity.level().isClientSide()) {
            return;
        }
        MobEffectInstance inst = entity.getEffect(ModEffects.ANCIENT);
        if (inst == null) {
            return;
        }
        int level = inst.getAmplifier() + 1;
        event.setNewDamage(amplify(event.getNewDamage(), level));
    }
}
