package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.UUID;

/**
 * 【远古 N】命中赋予/升级与永久最大生命值流失处决。
 * 处决持续到目标死亡，不随【远古】15 秒到期而停止。
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class AncientExecutionTracker {

    public static final Identifier DRAIN_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "ancient_execution_drain");

    private AncientExecutionTracker() {
    }

    /** 纯逻辑：每刻累加的扣减值，封顶到 baseMax - 1.0 */
    /** 纯逻辑：【远古】最终伤害增幅（level 为 1 起的实际等级，1 级 +1%，50 级 +50%） */
    public static float amplify(float damage, int level) {
        return damage * (1.0F + Math.max(0, level) * 0.01F);
    }

    public static double nextAccumulated(double baseMax, double accum, double drainPercentPerSec) {
        double maxReduction = Math.max(0.0D, baseMax - 1.0D);
        double next = accum + Math.max(0.0D, baseMax) * Math.max(0.0D, drainPercentPerSec) / 20.0D;
        return Math.min(maxReduction, Math.min(next, maxReduction));
    }

    /** 纯逻辑：是否到达最后一滴血斩杀条件 */
    public static boolean shouldExecute(double baseMax, double accum) {
        if (baseMax <= 0.0D) {
            return false;
        }
        return Math.max(0.0D, baseMax - accum) <= 1.0D + 1.0E-6D
                && accum >= Math.max(0.0D, baseMax - 1.0D) - 1.0E-6D;
    }

    /** 命中时赋予/重置并升级【远古】，达到阈值立即开始处决 */
    public static void onAncientHit(ServerLevel level, BallPhysicsCore ball, LivingEntity victim) {
        onAncientHit(level, ball.profile().ancientThreshold(), ball.getOwner(), victim);
    }

    public static void onAncientHit(ServerLevel level, int ancientThreshold,
                                    @org.jetbrains.annotations.Nullable Entity killer, LivingEntity victim) {
        int duration = Config.ancientDurationTicks();
        MobEffectInstance cur = victim.getEffect(ModEffects.ANCIENT);
        int newLevel;
        if (cur == null) {
            victim.addEffect(new MobEffectInstance(ModEffects.ANCIENT, duration, 0));
            newLevel = 1;
        } else {
            int newAmp = cur.getAmplifier() + 1;
            victim.removeEffect(ModEffects.ANCIENT);
            victim.addEffect(new MobEffectInstance(ModEffects.ANCIENT, duration, newAmp));
            newLevel = newAmp + 1;
        }
        if (newLevel >= Math.max(1, ancientThreshold)) {
            startExecution(level, victim, killer);
        }
    }
    public static void startExecution(ServerLevel level, LivingEntity victim, Entity killer) {
        if (level == null || victim == null || !victim.isAlive()) {
            return;
        }
        boolean already = Boolean.TRUE.equals(victim.getData(ModAttachments.ANCIENT_EXECUTING.get()));
        if (already) {
            return;
        }
        // 先清掉旧修饰符再取原始最大生命值
        AttributeInstance attr = victim.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null) {
            attr.removeModifier(DRAIN_MODIFIER_ID);
        }
        double baseMax = victim.getMaxHealth();
        victim.setData(ModAttachments.ANCIENT_EXEC_BASE_MAX.get(), baseMax);
        victim.setData(ModAttachments.ANCIENT_EXEC_ACCUM.get(), 0.0D);
        victim.setData(ModAttachments.ANCIENT_EXEC_KILLER.get(),
                killer != null ? killer.getUUID().toString() : "");
        victim.setData(ModAttachments.ANCIENT_EXECUTING.get(), true);
    }

    public static void removeExecution(LivingEntity victim) {
        if (victim == null) {
            return;
        }
        AttributeInstance attr = victim.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null) {
            attr.removeModifier(DRAIN_MODIFIER_ID);
        }
        victim.setData(ModAttachments.ANCIENT_EXECUTING.get(), false);
        victim.setData(ModAttachments.ANCIENT_EXEC_BASE_MAX.get(), 0.0D);
        victim.setData(ModAttachments.ANCIENT_EXEC_ACCUM.get(), 0.0D);
        victim.setData(ModAttachments.ANCIENT_EXEC_KILLER.get(), "");
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        if (living.level().isClientSide() || !(living.level() instanceof ServerLevel level)) {
            return;
        }
        if (!Boolean.TRUE.equals(living.getData(ModAttachments.ANCIENT_EXECUTING.get()))) {
            return;
        }
        if (!living.isAlive()) {
            removeExecution(living);
            return;
        }
        double baseMax = living.getData(ModAttachments.ANCIENT_EXEC_BASE_MAX.get());
        double accum = living.getData(ModAttachments.ANCIENT_EXEC_ACCUM.get());
        accum = nextAccumulated(baseMax, accum, Config.ancientDrainPercentPerSec());
        living.setData(ModAttachments.ANCIENT_EXEC_ACCUM.get(), accum);

        AttributeInstance attr = living.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null) {
            attr.removeModifier(DRAIN_MODIFIER_ID);
            attr.addTransientModifier(new AttributeModifier(DRAIN_MODIFIER_ID, -accum,
                    AttributeModifier.Operation.ADD_VALUE));
        }
        if (living.getHealth() > living.getMaxHealth()) {
            living.setHealth(living.getMaxHealth());
        }
        if (shouldExecute(baseMax, accum) || living.getMaxHealth() <= 1.0F) {
            ServerPlayer killer = resolveKiller(level, living);
            DamageSource src = BallDamageTypes.ancientExecution(level, killer);
            living.damageCooldownTime = 0;
            living.setInvulnerableTime(0);
            living.hurtServer(level, src, 1.0F);
            if (living.isAlive()) {
                if (killer != null) {
                    living.setLastHurtByPlayer(killer, 100);
                }
                living.setHealth(0.0F);
                living.die(src);
            }
            removeExecution(living);
        }
    }

    private static ServerPlayer resolveKiller(ServerLevel level, LivingEntity victim) {
        String raw = victim.getData(ModAttachments.ANCIENT_EXEC_KILLER.get());
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            net.minecraft.world.entity.player.Player p = level.getPlayerByUUID(UUID.fromString(raw));
            return p instanceof ServerPlayer sp ? sp : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        removeExecution(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        removeExecution(event.getOriginal());
        removeExecution(event.getEntity());
    }
}
