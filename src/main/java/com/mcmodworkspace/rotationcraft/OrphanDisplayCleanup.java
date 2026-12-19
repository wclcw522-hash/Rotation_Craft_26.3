package com.mcmodworkspace.rotationcraft;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** 展示实体 LRU 淘汰后的延迟回收队列（1.2.3.80） */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class OrphanDisplayCleanup {

    private OrphanDisplayCleanup() {
    }

    private record Orphan(int entityId, ResourceKey<Level> dimension) {
    }

    private static final Queue<Orphan> QUEUE = new ConcurrentLinkedQueue<>();

    public static void schedule(ResourceKey<Level> dimension, int entityId) {
        if (dimension != null) {
            QUEUE.add(new Orphan(entityId, dimension));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (QUEUE.isEmpty()) {
            return;
        }
        int budget = 64;
        Orphan orphan;
        while (budget-- > 0 && (orphan = QUEUE.poll()) != null) {
            ServerLevel level = event.getServer().getLevel(orphan.dimension());
            if (level == null) {
                continue;
            }
            Entity e = level.getEntity(orphan.entityId());
            if (e != null && e.isAlive()) {
                e.discard();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        QUEUE.clear();
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Mob mob) {
            MobBallDisplay.clear(mob);
        }
    }
}