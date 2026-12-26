package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import com.mcmodworkspace.rotationcraft.network.BasaltSmokePushPayload;
import com.mcmodworkspace.rotationcraft.network.BasaltSmokeSprayPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 【头皮屑】火山灰烟幕：服务端云团状态、粒子喷射、视线/仇恨阻断。
 * 纯几何判定 {@link #isBlockedByCloud(Vec3, Vec3, Vec3, double, double)} 可单测。
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BasaltSmokeManager {

    private BasaltSmokeManager() {
    }

    public static final double MAX_CLOUD_RADIUS = 32.0D;
    public static final double STICK_RADIUS_STEP = 2.5D;
    public static final double STICK_INTENSITY_STEP = 0.30D;
    public static final double MAX_INTENSITY_SCALE = 2.5D;
    public static final int MAX_BURST_PARTICLES_PER_TICK = 240;
    public static final int MIN_BURST_PARTICLES_PER_CLOUD = 12;
    private static final int MAX_CLOUDS_PER_LEVEL = 32;
    public static final double FALL_PER_TICK = 1.0D / 30.0D;
    private static final Map<ResourceKey<Level>, List<SmokeCloud>> CLOUDS = new HashMap<>();
    private static final Random RNG = new Random();

    /** 烟幕内被主动攻击后的仇恨豁免时长（刻）：400 刻 = 20 秒 */
    public static final long PROVOKED_EXEMPT_TICKS = 400L;
    private static final Map<UUID, Map<UUID, Long>> PROVOKED_TARGETS = new ConcurrentHashMap<>();

    /** 纯判定：仅当视线被烟幕阻断且未被目标主动激怒时，才阻止索敌 */
    public static boolean shouldBlockTargetChange(boolean lineBlocked, boolean provokedByTarget) {
        return lineBlocked && !provokedByTarget;
    }

    private static void markProvoked(UUID mobId, UUID attackerId, long now) {
        PROVOKED_TARGETS.computeIfAbsent(mobId, k -> new ConcurrentHashMap<>())
                .put(attackerId, now + PROVOKED_EXEMPT_TICKS);
    }

    private static boolean isProvokedBy(UUID mobId, UUID attackerId, long now) {
        Map<UUID, Long> attackers = PROVOKED_TARGETS.get(mobId);
        if (attackers == null) {
            return false;
        }
        Long until = attackers.get(attackerId);
        if (until == null) {
            return false;
        }
        if (now > until) {
            attackers.remove(attackerId);
            if (attackers.isEmpty()) {
                PROVOKED_TARGETS.remove(mobId);
            }
            return false;
        }
        return true;
    }

    private static void clearProvoked(UUID mobId) {
        PROVOKED_TARGETS.remove(mobId);
    }

    /** 单团烟幕状态 */
    public static final class SmokeCloud {
        /** 固定不变的球喷射原点（绝不被新球移动/重置/打断） */
        public Vec3 emitterPos;
        /** 烟幕遮挡云团中心（视线/仇恨阻断判定用） */
        public Vec3 cloudCenter;
        public double intensityScale = 1.0D;
        public double radius;
        public long sprayEndTick;
        public long sprayStartTick;
        public double topY;
        public double initialTopY;
        public long lastTick;
        public long expireTick;
        public int sourceBallId;

        SmokeCloud(Vec3 center, double radius, long sprayEndTick, long sprayStartTick, int sourceBallId) {
            this.emitterPos = center;
            this.cloudCenter = center;
            this.radius = radius;
            this.sprayEndTick = sprayEndTick;
            this.sprayStartTick = sprayStartTick;
            this.topY = center.y + radius;
            this.initialTopY = this.topY;
            this.lastTick = sprayStartTick;
            this.expireTick = sprayEndTick + tailTicksForRadius(radius);
            this.sourceBallId = sourceBallId;
        }
    }

    /** 纯逻辑：每波喷射粒子数（基础半径7~11 → 52~82；粘附增幅后最多 120） */
    public static int sprayCountForBurst(double radius, double intensityScale) {
        return Mth.clamp((int) Math.round(Math.max(0.0D, radius) * 5.0D * Math.max(0.0D, intensityScale)), 32, 120);
    }

    /** 纯逻辑：多团并发时按单刻总预算公平分配每团喷射数（每团保底有烟，总量受控） */
    public static int[] scaleBurstCounts(int[] demands, int tickBudget, int minPerCloud) {
        if (demands == null || demands.length == 0) {
            return new int[0];
        }
        int[] out = new int[demands.length];
        long total = 0L;
        int activeCount = 0;
        for (int i = 0; i < demands.length; i++) {
            int d = Math.max(0, demands[i]);
            out[i] = d;
            if (d > 0) {
                total += d;
                activeCount++;
            }
        }
        if (activeCount == 0 || tickBudget <= 0 || total <= tickBudget) {
            return out;
        }
        int floor = Math.max(1, Math.min(Math.max(1, minPerCloud), Math.max(1, tickBudget / activeCount)));
        double scale = (double) tickBudget / (double) total;
        for (int i = 0; i < out.length; i++) {
            int d = out[i];
            if (d <= 0) {
                continue;
            }
            int scaled = (int) Math.round(d * scale);
            out[i] = Mth.clamp(scaled, Math.min(d, floor), d);
        }
        return out;
    }

    /** 纯逻辑：客户端心跳判幽灵粒子（暂停时 nowTick 不增，不误杀） */
    public static boolean isStaleClientParticle(boolean removed, boolean tickedOnce,
                                                long spawnTick, long lastTick, long nowTick) {
        if (removed) {
            return true;
        }
        if (!tickedOnce) {
            return nowTick - spawnTick >= 2L;
        }
        return nowTick - lastTick >= 3L;
    }

    /** 纯逻辑：烟幕遮挡尾时长（随半径延长，陪伴最上方粒子一路落地） */
    public static int tailTicksForRadius(double radius) {
        return Math.min(2400, Math.max(400,
                (int) Math.ceil((Math.max(0.0D, radius) * 2.0D) / FALL_PER_TICK) + 60));
    }

    /** 纯逻辑：柔和推开距离（近处推得多、远处推得少，避免把粒子堆到同一层形成球壳） */
    public static double softPushShift(double dist, double affectRadius, double baseRand01) {
        if (affectRadius <= 0.0D || dist >= affectRadius) {
            return 0.0D;
        }
        double falloff = Math.max(0.15D, 1.0D - dist / affectRadius);
        return (1.5D + Math.max(0.0D, Math.min(1.0D, baseRand01)) * 2.2D) * falloff;
    }

/** 【粘附】增幅：首次与后续粘附都叠加半径/强度，并跟随粘附球位置更新发射原点 */
    public static void applyStickBoost(SmokeCloud cloud, Vec3 ballPos, long now, int sprayTicks) {
        cloud.radius = Math.min(MAX_CLOUD_RADIUS, cloud.radius + STICK_RADIUS_STEP);
        cloud.intensityScale = Math.min(MAX_INTENSITY_SCALE, cloud.intensityScale + STICK_INTENSITY_STEP);
        cloud.emitterPos = ballPos;
        cloud.cloudCenter = ballPos;
        cloud.sprayEndTick = Math.max(cloud.sprayEndTick, now + sprayTicks);
        cloud.topY = Math.max(cloud.topY, cloud.cloudCenter.y + cloud.radius);
        cloud.initialTopY = Math.max(cloud.initialTopY, cloud.topY);
        cloud.expireTick = cloud.sprayEndTick + tailTicksForRadius(cloud.radius);
        cloud.lastTick = now;
    }

    /** 纯逻辑：新烟只推开旧烟遮挡中心并扩半径；绝不改 emitterPos/sprayEndTick/topY */
    public static boolean deflectCloud(SmokeCloud old, Vec3 freshPos, double freshRadius) {
        double dist = old.cloudCenter.distanceTo(freshPos);
        double sum = old.radius + freshRadius;
        if (dist >= sum) {
            return false;
        }
        Vec3 dir = old.cloudCenter.subtract(freshPos);
        if (dir.lengthSqr() < 1.0E-4D) {
            dir = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            dir = dir.normalize();
        }
        double push = (sum - dist) * 0.35D;
        old.cloudCenter = old.cloudCenter.add(dir.scale(push));
        double beforeRadius = old.radius;
        old.radius = Math.min(MAX_CLOUD_RADIUS, old.radius + 0.5D);
        if (old.radius > beforeRadius) {
            old.expireTick = old.sprayEndTick + tailTicksForRadius(old.radius);
        }
        return true;
    }

    /** 纯逻辑：喷射初速（等比级数总行程 = targetDist） */
    public static double sprayInitialSpeed(double targetDist, double drag) {
        return Math.max(0.0D, targetDist) * (1.0D - drag);
    }

    /** 【头皮屑】喷射状态机输出：保持喷射 / 喷完进入静止 / 喷完执行破碎 */
    public enum SprayAction {
        NONE, HOLD, SETTLE, BURST
    }

    /** 纯逻辑：喷射期间保持；到期后按 pendingBurst 决定静止或破碎 */
    public static SprayAction sprayAction(boolean spraying, boolean pendingBurst, long gameTime, long endTick) {
        if (!spraying) {
            return SprayAction.NONE;
        }
        if (gameTime < endTick) {
            return SprayAction.HOLD;
        }
        return pendingBurst ? SprayAction.BURST : SprayAction.SETTLE;
    }

    /** 纯逻辑：单趟仅触发一次烟幕拦截 */
    public static boolean shouldStartDandruffSpray(boolean alreadyTriggered, boolean hasFlag, boolean traitFired) {
        return shouldStartDandruffSpray(alreadyTriggered, hasFlag, traitFired, false);
    }

    /** 纯逻辑：单趟仅触发一次烟幕拦截（4 参：沉默后不得复活触发普通头皮屑） */
    public static boolean shouldStartDandruffSpray(boolean alreadyTriggered, boolean hasFlag,
            boolean traitFired, boolean stickSilenced) {
        return !alreadyTriggered && !stickSilenced && hasFlag && traitFired;
    }

/** 纯逻辑：super.tick() 返回后是否必须跳过 ballTickPost（粘附/喷烟/已移除均不得误判落定） */
    public static boolean shouldSkipPostTick(boolean stickActive, boolean dandruffSpraying, boolean removed) {
        return stickActive || dandruffSpraying || removed;
    }

    /** 纯逻辑：粘附攒层结束后是否启动两段式增强烟幕锚定喷射 */
    public static boolean shouldLaunchStickSmoke(int stickStacks, boolean alreadySpraying, boolean phantomReplay) {
        return stickStacks > 0 && !alreadySpraying && !phantomReplay;
    }

    /** 两段式粘附烟幕：粘附阶段攒完层后，一次性按总层数从当前位置完整喷满 5 秒 */
    public static SmokeCloud startStickSpray(ServerLevel level, Vec3 anchorPos, Entity owner, int sourceBallId, int stacks) {
        long now = level.getGameTime();
        double minR = Config.basaltSmokeMinRadius();
        double maxR = Math.max(minR, Config.basaltSmokeMaxRadius());
        double radius = minR + RNG.nextDouble() * (maxR - minR);
        int sprayTicks = Config.basaltSmokeSprayTicks();
        SmokeCloud fresh = new SmokeCloud(anchorPos, radius, now + sprayTicks, now, sourceBallId);
        int n = Math.max(1, stacks);
        for (int i = 0; i < n; i++) {
            applyStickBoost(fresh, anchorPos, now, sprayTicks);
        }
        level.playSound(null, anchorPos.x, anchorPos.y, anchorPos.z,
                SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.12F, 1.6F);
        List<SmokeCloud> list = cloudsOf(level);
        if (list.size() >= MAX_CLOUDS_PER_LEVEL) {
            int oldest = 0;
            for (int i = 1; i < list.size(); i++) {
                if (list.get(i).expireTick < list.get(oldest).expireTick) {
                    oldest = i;
                }
            }
            list.remove(oldest);
        }
        for (SmokeCloud old : list) {
            if (deflectCloud(old, anchorPos, fresh.radius)) {
                PacketDistributor.sendToPlayersNear(level, null,
                        anchorPos.x, anchorPos.y, anchorPos.z, 64.0D,
                        new BasaltSmokePushPayload(anchorPos.x, anchorPos.y, anchorPos.z,
                                0.0D, 0.0D, 0.0D, (float) (fresh.radius + 4.0D)));
            }
        }
        list.add(fresh);
        clearInitialAggroForCloud(level, fresh);
        return fresh;
    }

    

    /** 纯逻辑：喷射结束非破碎时，粘附沉默球应轻弹重力落地而非原地悬空静止 */
    public static boolean shouldDetachAfterSpray(boolean pendingBurst, boolean stickSilenced) {
        return !pendingBurst && stickSilenced;
    }

    /** 纯几何：点是否在烟幕球内且位于顶部遮挡面以下 */
    public static boolean pointInCloud(Vec3 p, Vec3 center, double radius, double topY) {
        return radius > 0.0D && p.distanceToSqr(center) <= radius * radius && p.y <= topY;
    }

    /** 纯几何：线段 a→b 是否与（球体 ∩ {y <= topY}）相交 */
    public static boolean isBlockedByCloud(Vec3 a, Vec3 b, Vec3 center, double radius, double topY) {
        if (radius <= 0.0D) {
            return false;
        }
        if (pointInCloud(a, center, radius, topY) || pointInCloud(b, center, radius, topY)) {
            return true;
        }
        Vec3 d = b.subtract(a);
        double aa = d.lengthSqr();
        if (aa < 1.0E-9D) {
            return false;
        }
        Vec3 f = a.subtract(center);
        double bb = 2.0D * f.dot(d);
        double cc = f.lengthSqr() - radius * radius;
        double disc = bb * bb - 4.0D * aa * cc;
        if (disc < 0.0D) {
            return false;
        }
        double sq = Math.sqrt(disc);
        double t0 = (-bb - sq) / (2.0D * aa);
        double t1 = (-bb + sq) / (2.0D * aa);
        double lo = Math.max(0.0D, Math.min(t0, t1));
        double hi = Math.min(1.0D, Math.max(t0, t1));
        if (lo > hi) {
            return false;
        }
        double y0 = a.y + d.y * lo;
        double y1 = a.y + d.y * hi;
        return Math.min(y0, y1) <= topY;
    }

    private static List<SmokeCloud> cloudsOf(ServerLevel level) {
        return CLOUDS.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
    }

    /** 新建一团独立喷射（破碎 / 静止进入时用） */
    public static SmokeCloud startSpray(ServerLevel level, Vec3 center, Entity owner, int sourceBallId) {
        long now = level.getGameTime();
        double minR = Config.basaltSmokeMinRadius();
        double maxR = Math.max(minR, Config.basaltSmokeMaxRadius());
        double radius = minR + RNG.nextDouble() * (maxR - minR);
        SmokeCloud fresh = new SmokeCloud(center, radius,
                now + Config.basaltSmokeSprayTicks(), now, sourceBallId);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.12F, 1.6F);
        List<SmokeCloud> list = cloudsOf(level);
        if (list.size() >= MAX_CLOUDS_PER_LEVEL) {
            int oldest = 0;
            for (int i = 1; i < list.size(); i++) {
                if (list.get(i).expireTick < list.get(oldest).expireTick) {
                    oldest = i;
                }
            }
            list.remove(oldest);
        }
        for (SmokeCloud old : list) {
                if (deflectCloud(old, center, fresh.radius)) {
                    PacketDistributor.sendToPlayersNear(level, null,
                            center.x, center.y, center.z, 64.0D,
                            new BasaltSmokePushPayload(center.x, center.y, center.z,
                                    0.0D, 0.0D, 0.0D, (float) (fresh.radius + 4.0D)));
                }
            }
            list.add(fresh);
        clearInitialAggroForCloud(level, fresh);
        return fresh;
    }

    

    

    private static boolean lineBlocked(ServerLevel level, Entity from, Vec3 targetPos) {
        List<SmokeCloud> list = CLOUDS.get(level.dimension());
        if (list == null || list.isEmpty()) {
            return false;
        }
        Vec3 a = from.getEyePosition();
        for (SmokeCloud c : list) {
            if (isBlockedByCloud(a, targetPos, c.cloudCenter, c.radius, c.topY)) {
                return true;
            }
        }
        return false;
    }

    /** 仅在烟幕生成那一刻触发一次掉仇恨 */
    private static void clearInitialAggroForCloud(ServerLevel level, SmokeCloud cloud) {
        double pad = cloud.radius + 16.0D;
        AABB area = new AABB(
                cloud.cloudCenter.x - pad,
                cloud.cloudCenter.y - pad,
                cloud.cloudCenter.z - pad,
                cloud.cloudCenter.x + pad,
                cloud.cloudCenter.y + pad,
                cloud.cloudCenter.z + pad);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area)) {
            if (!mob.isAlive() || mob.isRemoved()) {
                continue;
            }
            Vec3 center = mob.getBoundingBox().getCenter();
            boolean inside = pointInCloud(center, cloud.cloudCenter, cloud.radius, cloud.topY)
                    || pointInCloud(mob.getEyePosition(), cloud.cloudCenter, cloud.radius, cloud.topY);
            boolean blocked = false;
            LivingEntity current = mob.getTarget();
            if (current != null && current.isAlive()) {
                blocked = isBlockedByCloud(mob.getEyePosition(), current.getEyePosition(),
                        cloud.cloudCenter, cloud.radius, cloud.topY);
            }
            if (!blocked && mob.getBrain() != null
                    && mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
                var mem = mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET);
                if (mem.isPresent() && mem.get().isAlive()) {
                    blocked = isBlockedByCloud(mob.getEyePosition(), mem.get().getEyePosition(),
                            cloud.cloudCenter, cloud.radius, cloud.topY);
                }
            }
            if (!blocked && mob instanceof NeutralMob neutral) {
                EntityReference<LivingEntity> ref = neutral.getPersistentAngerTarget();
                LivingEntity angry = EntityReference.getLivingEntity(ref, level);
                if (angry != null && angry.isAlive()) {
                    blocked = isBlockedByCloud(mob.getEyePosition(), angry.getEyePosition(),
                            cloud.cloudCenter, cloud.radius, cloud.topY);
                }
            }
            if (inside || blocked) {
                clearProvoked(mob.getUUID());
                clearAggro(mob);
            }
        }
    }
    private static void clearAggro(Mob mob) {
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        var brain = mob.getBrain();
        if (brain != null) {
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
        if (mob instanceof NeutralMob neutral) {
            neutral.stopBeingAngry();
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null) {
            return;
        }
        boolean blocked = lineBlocked(level, mob, target.getEyePosition());
        boolean provoked = isProvokedBy(mob.getUUID(), target.getUUID(), level.getGameTime());
        if (shouldBlockTargetChange(blocked, provoked)) {
            event.setCanceled(true);
        }
    }

    /** 烟幕存续期间被主动攻击时，重新激活怪物对该攻击者的仇恨 */
    @SubscribeEvent
    public static void onMobDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob)
                || !(mob.level() instanceof ServerLevel level)
                || !mob.isAlive() || mob.isRemoved()) {
            return;
        }
        if (event.getInflictedDamage() <= 0.0F) {
            return;
        }
        if (BallExtraTraits.isSealed(mob)) {
            return;
        }
        List<SmokeCloud> list = CLOUDS.get(level.dimension());
        if (list == null || list.isEmpty()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)
                || attacker == mob || !attacker.isAlive()) {
            return;
        }
        if (attacker instanceof net.minecraft.world.entity.player.Player p
                && (p.isCreative() || p.isSpectator())) {
            return;
        }
        long now = level.getGameTime();
        markProvoked(mob.getUUID(), attacker.getUUID(), now);
        mob.setLastHurtByMob(attacker);
        mob.setTarget(attacker);
        var brain = mob.getBrain();
        if (brain != null && brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
            brain.setMemory(MemoryModuleType.ATTACK_TARGET, attacker);
        }
        if (mob instanceof NeutralMob neutral) {
            neutral.setPersistentAngerTarget(EntityReference.of(attacker));
            neutral.startPersistentAngerTimer();
        }
    }
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            List<SmokeCloud> list = CLOUDS.get(level.dimension());
            if (list == null || list.isEmpty()) {
                continue;
            }
            long now = level.getGameTime();
            List<SmokeCloud> burstClouds = new ArrayList<>();
            List<Integer> burstDemands = new ArrayList<>();
            Iterator<SmokeCloud> it = list.iterator();
            while (it.hasNext()) {
                SmokeCloud cloud = it.next();
                cloud.lastTick = now;
                if (now <= cloud.sprayEndTick) {
                    if ((now - cloud.sprayStartTick) % 2L == 0L) {
                        int demand = sprayCountForBurst(cloud.radius, cloud.intensityScale);
                        if (demand > 0) {
                            burstClouds.add(cloud);
                            burstDemands.add(demand);
                        }
                    }
                    cloud.topY = cloud.cloudCenter.y + cloud.radius;
                } else {
                    cloud.topY -= FALL_PER_TICK;
                }
                if (now >= cloud.expireTick || cloud.topY <= cloud.cloudCenter.y - cloud.radius) {
                    it.remove();
                    continue;
                }
            }
            if (!burstClouds.isEmpty()) {
                int[] demands = new int[burstDemands.size()];
                for (int i = 0; i < demands.length; i++) {
                    demands[i] = burstDemands.get(i);
                }
                int[] scaled = scaleBurstCounts(demands, MAX_BURST_PARTICLES_PER_TICK, MIN_BURST_PARTICLES_PER_CLOUD);
                for (int i = 0; i < burstClouds.size(); i++) {
                    if (scaled[i] <= 0) {
                        continue;
                    }
                    SmokeCloud cloud = burstClouds.get(i);
                    PacketDistributor.sendToPlayersNear(level, null,
                            cloud.emitterPos.x, cloud.emitterPos.y, cloud.emitterPos.z, 64.0D,
                            new BasaltSmokeSprayPayload(cloud.emitterPos.x, cloud.emitterPos.y, cloud.emitterPos.z,
                                    (float) cloud.radius, scaled[i]));
                }
            }
        }
    }
}