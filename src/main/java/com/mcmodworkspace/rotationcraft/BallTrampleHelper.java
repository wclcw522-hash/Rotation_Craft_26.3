package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 【践踏】滞空初始蓄力、落地范围伤害/击飞，以及【沉重】牵引免摔伤保护。 */
@net.neoforged.fml.common.EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallTrampleHelper {

    private static final AtomicLong HEAVY_LAND_SEQ = new AtomicLong(0L);
    private static final Map<UUID, HeavyPullRequest> PENDING_HEAVY_PULLS = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> ACTIVE_HEAVY_WINNER = new ConcurrentHashMap<>();

    public static final int PRIORITY_FLAIL_MANUAL = 0;
    public static final int PRIORITY_BALL = 1;

    public record HeavyPullRequest(LivingEntity owner, UUID ballId, Vec3 targetPos,
                                   double pullSpeed, long landOrder, int priority) {}

    private static final Map<UUID, Integer> CLIENT_INITIAL_CHARGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> SERVER_INITIAL_CHARGE = new ConcurrentHashMap<>();

    private BallTrampleHelper() {
    }

    private static Map<UUID, Integer> initialChargeMap(Player player) {
        return player.level().isClientSide() ? CLIENT_INITIAL_CHARGE : SERVER_INITIAL_CHARGE;
    }
    public static long nextHeavyLandOrder() {
        return HEAVY_LAND_SEQ.incrementAndGet();
    }

    public static void syncHeavyLandOrderFloor(long savedOrder) {
        HEAVY_LAND_SEQ.accumulateAndGet(savedOrder, Math::max);
    }

    public static boolean isHigherHeavyPullPriority(int priorityA, long landOrderA, UUID ballIdA,
                                                    int priorityB, long landOrderB, UUID ballIdB) {
        if (priorityA != priorityB) {
            return priorityA < priorityB;
        }
        long orderA = landOrderA > 0L ? landOrderA : Long.MAX_VALUE;
        long orderB = landOrderB > 0L ? landOrderB : Long.MAX_VALUE;
        if (orderA != orderB) {
            return orderA < orderB;
        }
        String idA = ballIdA == null ? "" : ballIdA.toString();
        String idB = ballIdB == null ? "" : ballIdB.toString();
        return idA.compareTo(idB) < 0;
    }

    public static void submitHeavyPullRequest(LivingEntity owner, UUID ballId, Vec3 targetPos,
                                              double pullSpeed, long landOrder, int priority) {
        if (owner == null || ballId == null || targetPos == null || owner.level().isClientSide()) {
            return;
        }
        HeavyPullRequest request = new HeavyPullRequest(owner, ballId, targetPos, pullSpeed, landOrder, priority);
        PENDING_HEAVY_PULLS.merge(owner.getUUID(), request, (oldReq, newReq) ->
                isHigherHeavyPullPriority(newReq.priority(), newReq.landOrder(), newReq.ballId(),
                        oldReq.priority(), oldReq.landOrder(), oldReq.ballId()) ? newReq : oldReq);
    }

    public static boolean isActiveOrUnclaimedHeavyWinner(UUID ownerId, UUID ballId) {
        UUID active = ACTIVE_HEAVY_WINNER.get(ownerId);
        return active == null || active.equals(ballId);
    }

    public static void releaseHeavyPullWinner(UUID ownerId, UUID ballId) {
        if (ownerId != null && ballId != null) {
            ACTIVE_HEAVY_WINNER.remove(ownerId, ballId);
        }
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (PENDING_HEAVY_PULLS.isEmpty()) {
            ACTIVE_HEAVY_WINNER.clear();
            return;
        }
        List<HeavyPullRequest> requests = new ArrayList<>(PENDING_HEAVY_PULLS.values());
        PENDING_HEAVY_PULLS.clear();
        java.util.Set<UUID> owners = new java.util.HashSet<>();
        for (HeavyPullRequest req : requests) {
            UUID ownerId = req.owner().getUUID();
            owners.add(ownerId);
            ACTIVE_HEAVY_WINNER.put(ownerId, req.ballId());
            LivingEntity owner = req.owner();
            if (owner != null && owner.isAlive() && !owner.level().isClientSide()
                    && owner.level() instanceof ServerLevel) {
                pullEntityTowardHeavyTarget(owner, req.targetPos(), req.pullSpeed());
            }
        }
        ACTIVE_HEAVY_WINNER.entrySet().removeIf(entry -> !owners.contains(entry.getKey()));
    }
    public static int initialChargeFromAir(int airBlocks, int maxInitial, int chargeLevels, int blocksPerLevel) {
        int per = Math.max(1, blocksPerLevel);
        int cap = Math.min(Math.max(0, maxInitial), Math.max(0, chargeLevels));
        return Math.min(cap, Math.max(0, airBlocks) / per);
    }

    public static double trampleRadius(int launchChargeLevel, double baseRadius, double radiusPerLevel) {
        return Math.max(0.0D, baseRadius + Math.max(0, launchChargeLevel) * radiusPerLevel);
    }

    public static void captureInitialCharge(Player player, BallBehavior.BallProfile profile) {
        if (player == null || profile == null) {
            return;
        }
        if (!profile.hasTrample() || profile.chargeLevels() <= 0) {
            initialChargeMap(player).remove(player.getUUID());
            return;
        }
        int per = Math.max(1, Config.trampleAirBlocksPerLevel());
        int cap = Math.min(Config.trampleMaxInitialCharge(), profile.chargeLevels());
        int maxScan = cap * per + 1;
        int air = 0;
        BlockPos pos = BlockPos.containing(net.minecraft.util.Mth.floor(player.getX()),
                net.minecraft.util.Mth.floor(player.getY()) - 1,
                net.minecraft.util.Mth.floor(player.getZ()));
        while (air < maxScan && pos.getY() >= player.level().getMinY()
                && player.level().getBlockState(pos).getCollisionShape(player.level(), pos).isEmpty()) {
            air++;
            pos = pos.below();
        }
        initialChargeMap(player).put(player.getUUID(),
                initialChargeFromAir(air, cap, profile.chargeLevels(), per));
    }

    public static int initialCharge(Player player) {
        if (player == null) {
            return 0;
        }
        Integer value = initialChargeMap(player).get(player.getUUID());
        return value == null ? 0 : value;
    }

    public static int effectiveUsedTicks(Player player) {
        return BallCharge.ticksForLevel(initialCharge(player)) + BallCharge.usedTicks(player);
    }

    public static void clearInitialCharge(Player player) {
        if (player != null) {
            initialChargeMap(player).remove(player.getUUID());
        }
    }

    public static void clearAll() {
        CLIENT_INITIAL_CHARGE.clear();
        SERVER_INITIAL_CHARGE.clear();
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onPlayerLoggedOut(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof Player player) {
            CLIENT_INITIAL_CHARGE.remove(player.getUUID());
            SERVER_INITIAL_CHARGE.remove(player.getUUID());
            PENDING_HEAVY_PULLS.remove(player.getUUID());
            ACTIVE_HEAVY_WINNER.remove(player.getUUID());
        }
    }
    public static Vec3 computeHeavyDragStep(Vec3 fromPos, Vec3 targetPos, double pullSpeed, double maxSpeed) {
        if (fromPos == null || targetPos == null) {
            return Vec3.ZERO;
        }
        Vec3 dir = targetPos.subtract(fromPos);
        double len = dir.length();
        if (len <= 1.0E-4D) {
            return Vec3.ZERO;
        }
        double speed = Math.min(maxSpeed, Math.max(0.05D, pullSpeed));
        double step = Math.min(len, speed);
        return dir.scale(step / len);
    }

    /** 【沉重】反向回收：服务端逐 tick 强制步进拖拽，允许穿墙但正常结算伤害。 */
    public static void pullEntityTowardHeavyTarget(LivingEntity living, Vec3 targetPos, double pullSpeed) {
        if (living == null || targetPos == null || living.level().isClientSide() || !living.isAlive()) {
            return;
        }
        double boostedSpeed = pullSpeed * Config.heavyPullSpeedMultiplier();
        Vec3 step = computeHeavyDragStep(living.position(), targetPos, boostedSpeed, Config.heavyPullMaxSpeed());
        if (step.lengthSqr() <= 1.0E-8D) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel) living.level();
        Vec3 oldPos = living.position();
        Vec3 nextPos = oldPos.add(step);
        double minY = serverLevel.getMinY() - 64.0D;
        if (nextPos.y < minY) {
            nextPos = new Vec3(nextPos.x, minY, nextPos.z);
        }
        net.minecraft.world.level.border.WorldBorder border = serverLevel.getWorldBorder();
        double minX = border.getMinX() + 0.1D, maxX = border.getMaxX() - 0.1D;
        double minZ = border.getMinZ() + 0.1D, maxZ = border.getMaxZ() - 0.1D;
        nextPos = new Vec3(Math.max(minX, Math.min(maxX, nextPos.x)), nextPos.y,
                Math.max(minZ, Math.min(maxZ, nextPos.z)));
        step = nextPos.subtract(oldPos);
        if (step.lengthSqr() <= 1.0E-8D) {
            return;
        }
        if (living.isPassenger()) {
            living.stopRiding();
        }
        if (living instanceof net.minecraft.server.level.ServerPlayer sp) {
            sp.connection.teleport(new net.minecraft.world.entity.PositionMoveRotation(nextPos, step, 0.0F, 0.0F),
                    net.minecraft.world.entity.Relative.ROTATION);
        } else {
            living.setPos(nextPos.x, nextPos.y, nextPos.z);
            living.setDeltaMovement(step);
            living.syncVelocity = true;
            living.needsSync = true;
        }
        if (nextPos.y < oldPos.y) {
            living.fallDistance += (float) (oldPos.y - nextPos.y);
        }
        living.applyEffectsFromBlocks(oldPos, nextPos);
        Vec3 delta = nextPos.subtract(oldPos);
        int samples = Math.max(2, (int) Math.ceil(delta.length() / 0.5D));
        for (int i = 1; i <= samples; i++) {
            double f = i / (double) samples;
            Vec3 sample = oldPos.add(delta.scale(f)).add(0.0D, living.getEyeHeight(), 0.0D);
            BlockPos bp = BlockPos.containing(sample);
            var state = serverLevel.getBlockState(bp);
            if (state.isSuffocating(serverLevel, bp)) {
                living.hurtServer(serverLevel, serverLevel.damageSources().inWall(), 1.0F);
                break;
            }
        }
    }
    public static double computeEffectiveTrampleFallDistance(double peakY, double hitY,
                                                               double ownerFall, boolean fallFlying) {
        double ballFall = Double.isFinite(peakY) ? Math.max(0.0D, peakY - hitY) : 0.0D;
        double owner = fallFlying ? 0.0D : Math.max(0.0D, ownerFall);
        return Math.max(ballFall, owner);
    }
    public static float maceHalfFallBonusDamage(double fallDistance, double ratio) {
        if (!(fallDistance > 1.5D)) {
            return 0.0F;
        }
        double d = fallDistance;
        double base;
        if (d <= 3.0D) {
            base = 4.0D * d;
        } else if (d <= 8.0D) {
            base = 12.0D + 2.0D * (d - 3.0D);
        } else {
            base = 22.0D + (d - 8.0D);
        }
        return (float) (base * ratio);
    }

    public static float maceHalfFallBonusDamage(double fallDistance) {
        return maceHalfFallBonusDamage(fallDistance, Config.trampleMaceDamageRatio());
    }

    /** 锤头砸地：按原版重锤的机制给主人一次摔落减伤。 */
    public static void applyMaceLikeFallMitigation(LivingEntity owner) {
        if (owner == null) {
            return;
        }
        owner.setDeltaMovement(owner.getDeltaMovement().with(net.minecraft.core.Direction.Axis.Y, 0.01D));
        Vec3 impactPos = (owner.isIgnoringFallDamageFromCurrentImpulse()
                && owner.currentImpulseImpactPos != null
                && owner.currentImpulseImpactPos.y <= owner.position().y)
                ? owner.currentImpulseImpactPos
                : owner.position();
        owner.setIgnoreFallDamageFromCurrentImpulse(true, impactPos);
        owner.syncVelocity = true;
        owner.needsSync = true;
        if (owner instanceof net.minecraft.server.level.ServerPlayer sp) {
            sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(sp));
            sp.setSpawnExtraParticlesOnFall(true);
        }
        owner.resetFallDistance();
    }
    /** 落地触发一次【践踏】：范围伤害、击飞、地表粒子与重砸音效。 */
    public static void triggerTrample(BallPhysicsCore ball, ServerLevel level, Vec3 center, float impactDamage) {
        if (ball == null || level == null || ball.profile() == null || !ball.profile().hasTrample()) {
            return;
        }
        int charge = ball.getLaunchChargeLevel();
        double radius = trampleRadius(charge, Config.trampleBaseRadius(), Config.trampleRadiusPerLevel());
        double effectiveFall = ball.effectiveTrampleFallDistance(center.y);
        float damage = Math.max(0.0F, impactDamage + maceHalfFallBonusDamage(effectiveFall));
        LivingEntity owner = ball.getOwner() instanceof LivingEntity living ? living : null;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius))) {
            if (target == owner || target.isSpectator() || target.isInvulnerable()
                    || !target.isAlive() || target instanceof Bee) {
                continue;
            }
            if (ball.profile().kindness() && owner != null && target.isAlliedTo(owner)) {
                continue;
            }
            if (!ServerProtectionGuard.canHarmOrAffectLiving(level, ball, target, false)) {
                continue;
            }
            net.minecraft.world.damagesource.DamageSource source = ball.piercesArmor()
                    ? BallDamageTypes.truePhysical(level, ball, owner)
                    : (owner instanceof Player
                    ? level.damageSources().playerAttack((Player) owner)
                    : level.damageSources().generic());
            if (damage > 0.0F) {
                target.hurtServer(level, source, damage);
            }
            Vec3 horizontal = target.position().subtract(center);
            horizontal = new Vec3(horizontal.x, 0.0D, horizontal.z);
            if (horizontal.lengthSqr() < 1.0E-6D) {
                double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
                horizontal = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            } else {
                horizontal = horizontal.normalize();
            }
            double resistance = Math.max(0.0D, 1.0D - target.getAttributeValue(
                    net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE));
            double strength = 0.6D * resistance;
            target.setDeltaMovement(target.getDeltaMovement()
                    .add(horizontal.x * strength * 0.7071D, strength * 0.7071D, horizontal.z * strength * 0.7071D));
            target.syncVelocity = true;
            target.needsSync = true;
        }
        int samples = 72;
        for (int i = 0; i < samples; i++) {
            double angle = Math.PI * 2.0D * i / samples;
            double rr = radius * Math.sqrt((i + 1.0D) / samples);
            double px = center.x + Math.cos(angle) * rr;
            double pz = center.z + Math.sin(angle) * rr;
            BlockPos groundPos = BlockPos.containing(px, center.y - 0.5D, pz);
            var state = level.getBlockState(groundPos);
            if (!state.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                        px, groundPos.getY() + 1.02D, pz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        level.playSound(null, center.x, center.y, center.z,
                charge >= Config.trampleHeavySoundCharge() || effectiveFall > 5.0D
                        ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        if (ball instanceof com.mcmodworkspace.rotationcraft.entity.FlailHeadEntity
                && owner != null && owner.fallDistance > 1.5D && !owner.isFallFlying()) {
            applyMaceLikeFallMitigation(owner);
        }
    }
}
