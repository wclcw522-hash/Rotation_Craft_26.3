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

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 【践踏】滞空初始蓄力、落地范围伤害/击飞，以及【沉重】牵引免摔伤保护。 */
@net.neoforged.fml.common.EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallTrampleHelper {

    private static final Map<UUID, Integer> CLIENT_INITIAL_CHARGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> SERVER_INITIAL_CHARGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> HEAVY_FALL_PROTECT = new ConcurrentHashMap<>();
    public static final long HEAVY_FALL_PROTECT_TICKS = 100L;

    private BallTrampleHelper() {
    }

    private static Map<UUID, Integer> initialChargeMap(Player player) {
        return player.level().isClientSide() ? CLIENT_INITIAL_CHARGE : SERVER_INITIAL_CHARGE;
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
        HEAVY_FALL_PROTECT.clear();
    }

    public static void markHeavyFallProtection(Player player) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        HEAVY_FALL_PROTECT.put(player.getUUID(), player.level().getGameTime() + HEAVY_FALL_PROTECT_TICKS);
    }

    public static boolean consumeHeavyFallProtection(Player player, long now) {
        if (player == null) {
            return false;
        }
        Long until = HEAVY_FALL_PROTECT.get(player.getUUID());
        if (until == null) {
            return false;
        }
        HEAVY_FALL_PROTECT.remove(player.getUUID());
        return now <= until;
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onPlayerLoggedOut(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof Player player) {
            CLIENT_INITIAL_CHARGE.remove(player.getUUID());
            SERVER_INITIAL_CHARGE.remove(player.getUUID());
        }
    }
    @net.neoforged.bus.api.SubscribeEvent
    public static void onLivingFall(net.neoforged.neoforge.event.entity.living.LivingFallEvent event) {
        if (event.getEntity() instanceof Player player
                && consumeHeavyFallProtection(player, player.level().getGameTime())) {
            event.setCanceled(true);
        }
    }

    public static Vec3 computeHeavyPullVelocity(Vec3 fromPos, Vec3 targetPos, double pullSpeed,
                                                 double maxSpeed, boolean onGround, boolean horizontalCollision) {
        if (fromPos == null || targetPos == null) {
            return Vec3.ZERO;
        }
        Vec3 dir = targetPos.subtract(fromPos);
        double len = dir.length();
        if (len <= 1.0E-4D) {
            return Vec3.ZERO;
        }
        double speed = Math.min(maxSpeed, Math.max(0.05D, pullSpeed));
        Vec3 vel = dir.scale(speed / len);
        if (targetPos.y >= fromPos.y - 0.5D && (onGround || horizontalCollision)) {
            vel = new Vec3(vel.x,
                    Math.max(vel.y, Math.min(0.32D, Math.max(0.18D, speed * 0.25D))),
                    vel.z);
        }
        return vel;
    }

    /** 【沉重】统一牵引：方向从实体脚底指向目标，并把速度同步给玩家本人。 */
    public static void pullEntityTowardHeavyTarget(LivingEntity living, Vec3 targetPos, double pullSpeed) {
        if (living == null || targetPos == null) {
            return;
        }
        double boostedSpeed = pullSpeed * Config.heavyPullSpeedMultiplier();
        Vec3 vel = computeHeavyPullVelocity(living.position(), targetPos, boostedSpeed,
                Config.heavyPullMaxSpeed(), living.onGround(), living.horizontalCollision);
        if (vel.lengthSqr() <= 1.0E-8D) {
            return;
        }
        living.setDeltaMovement(vel);
        living.syncVelocity = true;
        living.needsSync = true;
        living.resetFallDistance();
        if (living instanceof Player player) {
            markHeavyFallProtection(player);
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
