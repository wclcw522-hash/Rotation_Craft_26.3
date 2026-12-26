package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import com.mcmodworkspace.rotationcraft.entity.BallProjectile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** 狗用狼铠挂载的球筒 / 空爆球筒轮射，以及主动防御球筒的绕行、装填与拦截。 */
public final class WolfTubeAI {

    private WolfTubeAI() {
    }

    public static boolean tickNormalOrAirburstTube(Wolf wolf, Player owner, long now) {
        if (!(wolf.level() instanceof ServerLevel level)) {
            return false;
        }
        WolfArmorLoadout loadout = WolfArmorHandler.loadoutOf(wolf);
        ItemStack tubeStack = loadout.get(WolfArmorLoadout.SLOT_TUBE);
        if (!(tubeStack.getItem() instanceof BallTubeItem tube)) {
            return false;
        }
        ItemStack next = loadout.peekNextBallForFire();
        int charge = BallTubeItem.chargeOf(tubeStack);
        int nextCost = 0;
        if (!next.isEmpty()) {
            BallBehavior.BallProfile prof = BallBehavior.profileFor(next);
            nextCost = BallTubeLogic.ballWeightCost(prof.weight(),
                    ModEnchantments.hasLightness(level, tubeStack),
                    tube.isAirburst(), Config.airburstChargeCostMultiplier());
        }
        boolean needReload = charge <= 0 || (!next.isEmpty() && charge < nextCost);
        boolean hasGunpowder = loadout.hasAnyGunpowder();
        long reloadEnd = wolf.getData(ModAttachments.DOG_RELOAD_END_TICK.get());
        if (reloadEnd > 0L) {
            if (!needReload || !hasGunpowder) {
                wolf.setData(ModAttachments.DOG_RELOAD_END_TICK.get(), 0L);
                if (wolf.getData(ModAttachments.DOG_RELOAD_FORCED_SIT.get())) {
                    wolf.setOrderedToSit(false);
                    wolf.setData(ModAttachments.DOG_RELOAD_FORCED_SIT.get(), false);
                }
            } else if (now < reloadEnd) {
                wolf.setOrderedToSit(true);
                wolf.getNavigation().stop();
                if (now % 20L == 0L) {
                    level.sendParticles(ParticleTypes.SMOKE, wolf.getX(), wolf.getY() + 1.0D, wolf.getZ(),
                            3, 0.25D, 0.15D, 0.25D, 0.01D);
                }
                return true;
            } else {
                wolf.setData(ModAttachments.DOG_RELOAD_END_TICK.get(), 0L);
                if (wolf.getData(ModAttachments.DOG_RELOAD_FORCED_SIT.get())) {
                    wolf.setOrderedToSit(false);
                    wolf.setData(ModAttachments.DOG_RELOAD_FORCED_SIT.get(), false);
                }
                WolfArmorLoadout.ReloadResult rr = loadout.consumeGunpowderForTube(tube, tubeStack);
                if (rr.gunpowderConsumed() > 0) {
                    WolfArmorHandler.saveLoadout(wolf, rr.updated());
                    level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(),
                            SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 1.0F);
                    wolf.setData(ModAttachments.DOG_RELOAD_GAVE_UP.get(),
                            !rr.updated().hasAnyGunpowder());
                } else {
                    wolf.setData(ModAttachments.DOG_RELOAD_GAVE_UP.get(), true);
                }
                loadout = WolfArmorHandler.loadoutOf(wolf);
                tubeStack = loadout.get(WolfArmorLoadout.SLOT_TUBE);
                next = loadout.peekNextBallForFire();
                charge = BallTubeItem.chargeOf(tubeStack);
                nextCost = 0;
                if (!next.isEmpty()) {
                    BallBehavior.BallProfile prof = BallBehavior.profileFor(next);
                    nextCost = BallTubeLogic.ballWeightCost(prof.weight(),
                            ModEnchantments.hasLightness(level, tubeStack),
                            tube.isAirburst(), Config.airburstChargeCostMultiplier());
                }
                needReload = charge <= 0 || (!next.isEmpty() && charge < nextCost);
                hasGunpowder = loadout.hasAnyGunpowder();
            }
        }

        if (WolfArmorLoadout.shouldStartTubeReload(needReload, hasGunpowder,
                wolf.getData(ModAttachments.DOG_RELOAD_GAVE_UP.get()))) {
            boolean wasSitting = wolf.isOrderedToSit();
            wolf.setData(ModAttachments.DOG_RELOAD_FORCED_SIT.get(), !wasSitting);
            wolf.setOrderedToSit(true);
            wolf.getNavigation().stop();
            wolf.setData(ModAttachments.DOG_RELOAD_END_TICK.get(), now + Config.dogTubeReloadTicks());
            return true;
        }
        long fireReadyAt = wolf.getData(ModAttachments.DOG_TUBE_FIRE_READY_AT.get());
        if (wolf.isOrderedToSit() || now < fireReadyAt || !loadout.hasAnyAmmo()
                || next.isEmpty() || charge < nextCost) {
            return false;
        }
        double range = Config.dogTubeRange();
        LivingEntity target = findTarget(wolf, owner, range);
        if (target == null) {
            return false;
        }
        WolfArmorLoadout.FireTakeResult take = loadout.takeOneBallForFire();
        if (take == null) {
            return false;
        }
        ItemStack fired = take.firedBall();
        loadout = take.updated();
        BallBehavior.BallProfile prof = BallBehavior.profileFor(fired);
        int cost = BallTubeLogic.ballWeightCost(prof.weight(),
                ModEnchantments.hasLightness(level, tubeStack),
                tube.isAirburst(), Config.airburstChargeCostMultiplier());
        int newCharge = Math.max(0, charge - cost);
        tubeStack.set(ModComponents.BALL_TUBE_CHARGE.get(), newCharge);

        int swiftLv = ModEnchantments.swiftnessLevel(level, tubeStack);
        float swiftMul = ModEnchantments.swiftnessMultiplier(swiftLv);
        int boost = ModEnchantments.levelOn(level, tubeStack);
        float strongMul = ModEnchantments.launchMultiplier(boost);
        float speed = prof.physicalVelocity() * (float) Config.ballTubeVelocityMultiplier()
                * swiftMul * strongMul;
        float airburstChildSpeed = prof.physicalVelocity()
                * (float) Config.airburstChildVelocityMultiplier() * swiftMul;
        Vec3 startVec = wolf.getEyePosition();
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        Vec3 rawVel = target.getDeltaMovement();
        Vec3 targetVel = (target.onGround() && rawVel.y < 0.0D)
                ? new Vec3(rawVel.x, 0.0D, rawVel.z) : rawVel;
        double gravity = BallWeight.gravityFor(prof.weight(), false);
        double drag = wolf.isInWater() ? 0.8D : 0.99D;
        Vec3 dir = BallTubeLogic.solveBallisticAimDirection(
                startVec, targetCenter, targetVel, speed, gravity, drag);
        if (dir == null || dir.lengthSqr() < 1.0E-8D) {
            Vec3 fallback = targetCenter.subtract(startVec);
            dir = fallback.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : fallback.normalize();
        }
        spawnBall(level, owner, tubeStack, fired, dir, speed, airburstChildSpeed, false,
                tube.isAirburst(), prof, startVec);
        boolean multishot = ActiveDefenseBallTubeItem.hasMultishot(tubeStack);
        if (multishot) {
            double spread = Config.ballTubeSpreadDegrees();
            spawnBall(level, owner, tubeStack, fired, rotateY(dir, spread), speed,
                    airburstChildSpeed, true, tube.isAirburst(), prof, startVec);
            spawnBall(level, owner, tubeStack, fired, rotateY(dir, -spread), speed,
                    airburstChildSpeed, true, tube.isAirburst(), prof, startVec);
        }

        tubeStack.hurtAndBreak(1, level, owner, broken -> {
        });
        loadout = loadout.withSlot(WolfArmorLoadout.SLOT_TUBE,
                tubeStack.isEmpty() ? ItemStack.EMPTY : tubeStack);
        WolfArmorHandler.saveLoadout(wolf, loadout);
        wolf.setData(ModAttachments.DOG_LAST_FIRED_TEMPLATE.get(), WolfArmorLoadout.templateOf(fired.copyWithCount(1)));
        level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(),
                ModSounds.BALL_TUBE_FIRE.get(), SoundSource.PLAYERS, 0.8F, 1.0F);

        int quickLv = ModEnchantments.levelOf(level, tubeStack, Enchantments.QUICK_CHARGE);
        int repeaterLv = ModEnchantments.repeaterCrossbowLevel(level, tubeStack);
        int playerCd = BallTubeLogic.cooldownTicks(
                Config.ballTubeCooldownTicks(), quickLv, repeaterLv,
                Config.enchQuickChargePerLevel(), Config.enchRepeaterChargePerLevel());
        int dogCd = WolfArmorLoadout.dogTubeCooldownTicks(
                playerCd, Config.dogTubeCdMultiplier(), tube.barrels());
        wolf.setData(ModAttachments.DOG_TUBE_FIRE_READY_AT.get(), now + dogCd);
        return false;
    }

    private static void spawnBall(ServerLevel level, Player owner, ItemStack tubeStack, ItemStack fired,
                                  Vec3 dir, float speed, float airburstChildSpeed, boolean side,
                                  boolean airburst, BallBehavior.BallProfile prof, Vec3 start) {
        Projectile projectile = BallAmmo.createProjectile(level, owner, tubeStack,
                fired.copyWithCount(1), side);
        if (projectile instanceof BallPhysicsCore ball) {
            ball.setDamage(prof.damage());
            ball.setWeight(prof.weight());
            ball.setToughness(BallItem.remainingToughness(fired, prof.toughness()));
            ball.setBounce(prof.bounce());
            ball.setMultishotSide(side);
            if (airburst) {
                ball.armAirburst(ball.getToughness(), airburstChildSpeed);
            }
            ball.setPos(start.x, start.y, start.z);
            ball.shoot(dir.x, dir.y, dir.z, speed, 0.0F);
            level.addFreshEntity(ball);
        } else if (projectile != null) {
            projectile.setPos(start.x, start.y, start.z);
            projectile.shoot(dir.x, dir.y, dir.z, speed, 0.0F);
            level.addFreshEntity(projectile);
        }
    }

    private static Vec3 rotateY(Vec3 v, double degrees) {
        double rad = Math.toRadians(degrees);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        return new Vec3(v.x * cos + v.z * sin, v.y, -v.x * sin + v.z * cos).normalize();
    }

    private static boolean isValidTarget(Wolf wolf, Player owner, LivingEntity target, double range) {
        if (target == null || !target.isAlive() || target == wolf || target == owner) {
            return false;
        }
        if (target instanceof OwnableEntity ownable && ownable.getOwner() == owner) {
            return false;
        }
        if (target instanceof Player p && (p.isCreative() || p.isSpectator())) {
            return false;
        }
        if (target.distanceToSqr(wolf) > range * range) {
            return false;
        }
        if (!wolf.hasLineOfSight(target)) {
            return false;
        }
        return !(wolf.level() instanceof ServerLevel level)
                || ServerProtectionGuard.canHarmOrAffectLiving(level, owner, target, false);
    }

    private static LivingEntity findTarget(Wolf wolf, Player owner, double range) {
        LivingEntity last = owner.getLastHurtMob();
        if (isValidTarget(wolf, owner, last, range)) {
            return last;
        }
        LivingEntity byOwner = owner.getLastHurtByMob();
        if (isValidTarget(wolf, owner, byOwner, range)) {
            return byOwner;
        }
        LivingEntity byWolf = wolf.getLastHurtByMob();
        if (isValidTarget(wolf, owner, byWolf, range)) {
            return byWolf;
        }
        if (!(wolf.level() instanceof ServerLevel level)) {
            return null;
        }
        AABB box = wolf.getBoundingBox().inflate(range);
        List<Mob> candidates = level.getEntitiesOfClass(Mob.class, box,
                mob -> mob.isAlive() && mob.getTarget() != null
                        && (mob.getTarget() == owner || mob.getTarget() == wolf)
                        && isValidTarget(wolf, owner, mob, range));
        return candidates.stream()
                .min(Comparator.comparingDouble(m -> m.distanceToSqr(wolf)))
                .orElse(null);
    }

    public static void tickActiveDefenseTube(Wolf wolf, Player owner, long now) {
        if (!(wolf.level() instanceof ServerLevel level)) {
            return;
        }
        if (wolf.getData(ModAttachments.DOG_AD_AUTO_SIT.get()) && !wolf.isOrderedToSit()) {
            wolf.setData(ModAttachments.DOG_AD_AUTO_SIT.get(), false);
        }
        WolfArmorLoadout loadout = WolfArmorHandler.loadoutOf(wolf);
        ItemStack tubeStack = loadout.get(WolfArmorLoadout.SLOT_TUBE);
        if (!(tubeStack.getItem() instanceof ActiveDefenseBallTubeItem adTube)) {
            return;
        }
        boolean full = WolfArmorLoadout.isActiveDefenseTubeFull(tubeStack);
        if (!full && !wolf.getData(ModAttachments.DOG_RELOAD_GAVE_UP.get())) {
            int quickLv = ActiveDefenseBallTubeItem.quickChargeLevel(tubeStack);
            int targetTicks = WolfArmorLoadout.activeDefenseQuickChargeIntervalTicks(
                    quickLv, Config.dogActiveDefenseReloadTicks(),
                    Config.activeDefenseQuickChargePerLevelTicks());
            int step = WolfArmorLoadout.dogActiveDefenseProgressStep(quickLv > 0, wolf.isOrderedToSit());
            int prog = wolf.getData(ModAttachments.DOG_AD_RELOAD_PROGRESS.get()) + step;
            if (prog >= targetTicks) {
                prog = 0;
                WolfArmorLoadout.AdReloadResult result = loadout.tryReloadOneActiveDefensePair(adTube, tubeStack);
                if (result.loaded()) {
                    WolfArmorHandler.saveLoadout(wolf, result.updated());
                    level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(),
                            SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.6F, 1.0F);
                    wolf.setData(ModAttachments.DOG_RELOAD_GAVE_UP.get(), false);
                    loadout = WolfArmorHandler.loadoutOf(wolf);
                    tubeStack = loadout.get(WolfArmorLoadout.SLOT_TUBE);
                } else {
                    wolf.setData(ModAttachments.DOG_RELOAD_GAVE_UP.get(), true);
                }
            }
            wolf.setData(ModAttachments.DOG_AD_RELOAD_PROGRESS.get(), prog);
        } else if (full) {
            wolf.setData(ModAttachments.DOG_AD_RELOAD_PROGRESS.get(), 0);
        }
        if (wolf.getData(ModAttachments.DOG_AD_AUTO_SIT.get()) && wolf.isOrderedToSit()) {
            int maxPairs = WolfArmorLoadout.activeDefenseMaxPairs(adTube.barrels(),
                    ActiveDefenseBallTubeItem.maxSlotStackOf(tubeStack));
            int threshold = WolfArmorLoadout.dogActiveDefenseResumeThreshold(maxPairs,
                    Config.dogActiveDefenseResumeRatio(), Config.dogActiveDefenseResumeMinPairs());
            if (threshold > 0 && ActiveDefenseBallTubeItem.ammoPairsOf(tubeStack) >= threshold) {
                wolf.setData(ModAttachments.DOG_AD_AUTO_SIT.get(), false);
                wolf.setOrderedToSit(false);
                wolf.getNavigation().stop();
                if (wolf.level() == owner.level()) {
                    teleportNearOwner(level, wolf, owner);
                }
            }
        }
        if (!wolf.isOrderedToSit() && (now % 4L == 0L || wolf.getNavigation().isDone())) {
            double angle = (now * 0.08D + (wolf.getId() & 31)) % (Math.PI * 2.0D);
            Vec3 orbit = owner.position().add(Math.cos(angle) * 2.5D, 0.0D, Math.sin(angle) * 2.5D);
            double speed = wolf.distanceToSqr(owner) > 25.0D ? 1.25D : 1.05D;
            wolf.getNavigation().moveTo(orbit.x, orbit.y, orbit.z, speed);
        }
        ActiveDefenseSystem.tickActiveDefenseForEntity(level, wolf, owner,
                wolf.getBoundingBox().getCenter(), wolf.getEyePosition(),
                () -> consumeDogActiveDefenseAmmo(level, wolf));
    }

    private static void teleportNearOwner(ServerLevel level, Wolf wolf, Player owner) {
        net.minecraft.core.BlockPos center = owner.blockPosition();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    net.minecraft.core.BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.above()).isEmpty()) {
                        continue;
                    }
                    if (!level.getBlockState(pos.below()).isSolid()) {
                        continue;
                    }
                    if (!level.noCollision(wolf, new AABB(pos.getX(), pos.getY(), pos.getZ(),
                            pos.getX() + 0.9D, pos.getY() + 1.8D, pos.getZ() + 0.9D))) {
                        continue;
                    }
                    double tx = pos.getX() + 0.5D;
                    double ty = pos.getY();
                    double tz = pos.getZ() + 0.5D;
                    wolf.teleportTo(tx, ty, tz);
                    wolf.setDeltaMovement(Vec3.ZERO);
                    return;
                }
            }
        }
        wolf.teleportTo(owner.getX(), owner.getY(), owner.getZ());
        wolf.setDeltaMovement(Vec3.ZERO);
    }
    public static ItemStack consumeDogActiveDefenseAmmo(ServerLevel level, Wolf wolf) {
        WolfArmorLoadout loadout = WolfArmorHandler.loadoutOf(wolf);
        ItemStack tubeStack = loadout.get(WolfArmorLoadout.SLOT_TUBE);
        if (!ActiveDefenseBallTubeItem.isTube(tubeStack)) {
            return ItemStack.EMPTY;
        }
        ActiveDefenseTubeContents.ConsumeResult result =
                ActiveDefenseBallTubeItem.contents(tubeStack).consumeOnePair();
        if (result == null) {
            return ItemStack.EMPTY;
        }
        ActiveDefenseBallTubeItem.setContents(tubeStack, result.updated());
        ActiveDefenseBallTubeItem.recordRecentBallTemplate(tubeStack, result.firedBall());
        Player owner = wolf.getOwner() instanceof Player p ? p : null;
        tubeStack.hurtAndBreak(1, level, owner != null ? owner : wolf, broken -> {
        });
        loadout = loadout.withSlot(WolfArmorLoadout.SLOT_TUBE,
                tubeStack.isEmpty() ? ItemStack.EMPTY : tubeStack);
        WolfArmorHandler.saveLoadout(wolf, loadout);
        if (!tubeStack.isEmpty() && ActiveDefenseBallTubeItem.ammoPairsOf(tubeStack) <= 0) {
            wolf.setOrderedToSit(true);
            wolf.getNavigation().stop();
            wolf.setData(ModAttachments.DOG_AD_AUTO_SIT.get(), true);
        }
        return result.firedBall();
    }
}
