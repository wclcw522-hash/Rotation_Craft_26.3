package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import com.mcmodworkspace.rotationcraft.entity.BallProjectile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 主动防御拦截系统：解析预判弹道，刻内即时交汇或高初速连续扫掠拦截。 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class ActiveDefenseSystem {

    public static final long ATTEMPT_COOLDOWN_TICKS = 40L;
    private static final Map<UUID, Long> ATTEMPTED = new HashMap<>();

    private ActiveDefenseSystem() {
    }

    public record InterceptSolution(double timeTicks, Vec3 interceptPoint, Vec3 direction) {
    }

    /** 纯逻辑：解析求解 |r + v * t| = s * t 的最小非负根 t（tick）。 */
    public static InterceptSolution solveIntercept(Vec3 origin, Vec3 targetPos, Vec3 targetVel, double speed) {
        Vec3 r = targetPos.subtract(origin);
        double s = Math.max(0.1D, speed);
        double a = targetVel.lengthSqr() - s * s;
        double b = 2.0D * r.dot(targetVel);
        double c = r.lengthSqr();
        double t = -1.0D;
        if (Math.abs(a) < 1.0E-9D) {
            if (b < -1.0E-9D) {
                t = -c / b;
            }
        } else {
            double disc = b * b - 4.0D * a * c;
            if (disc >= 0.0D) {
                double sqrt = Math.sqrt(disc);
                double t1 = (-b - sqrt) / (2.0D * a);
                double t2 = (-b + sqrt) / (2.0D * a);
                if (t1 >= 0.0D && t2 >= 0.0D) {
                    t = Math.min(t1, t2);
                } else if (t1 >= 0.0D) {
                    t = t1;
                } else if (t2 >= 0.0D) {
                    t = t2;
                }
            }
        }
        if (t < 0.0D || t > 20.0D) {
            t = Math.sqrt(c) / s;
        }
        Vec3 point = targetPos.add(targetVel.scale(t));
        Vec3 diff = point.subtract(origin);
        if (diff.lengthSqr() < 1.0E-9D) {
            diff = r.lengthSqr() < 1.0E-9D ? new Vec3(0.0D, 0.0D, 1.0D) : r;
        }
        return new InterceptSolution(t, point, diff.normalize());
    }

    public static boolean segmentIntersectsSphere(Vec3 from, Vec3 to, Vec3 center, double radius) {
        Vec3 relFrom = from.subtract(center);
        Vec3 relMove = to.subtract(from);
        double lenSqr = relMove.lengthSqr();
        double t = lenSqr < 1.0E-9D ? 0.0D : Math.max(0.0D, Math.min(1.0D, -relFrom.dot(relMove) / lenSqr));
        Vec3 closest = relFrom.add(relMove.scale(t));
        return closest.lengthSqr() <= radius * radius;
    }

    public static boolean isApproaching(Vec3 projectilePos, Vec3 projectileVel, Vec3 protectedCenter) {
        return projectileVel.dot(protectedCenter.subtract(projectilePos)) > 0.0D;
    }

    public static boolean isApproaching(Vec3 projectilePos, Vec3 projectileVel, Vec3 protectedCenter, double radius) {
        Vec3 toCenter = protectedCenter.subtract(projectilePos);
        return toCenter.lengthSqr() <= radius * radius && projectileVel.dot(toCenter) > 0.0D;
    }

    public static boolean hasAttempted(Map<UUID, Long> attempted, UUID targetId, long gameTime) {
        return hasAttempted(attempted, targetId, gameTime, ATTEMPT_COOLDOWN_TICKS);
    }

    public static boolean hasAttempted(Map<UUID, Long> attempted, UUID targetId, long gameTime, long cooldown) {
        Long last = attempted.get(targetId);
        return last != null && gameTime - last < cooldown;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long gameTime = level.getGameTime();
        if (gameTime % 200L == 0L) {
            Iterator<Map.Entry<UUID, Long>> it = ATTEMPTED.entrySet().iterator();
            while (it.hasNext()) {
                if (gameTime - it.next().getValue() > 1200L) {
                    it.remove();
                }
            }
        }
        double radius = Config.activeDefenseRadius();
        Vec3 center = serverPlayer.getBoundingBox().getCenter();
        List<Projectile> incoming = new ArrayList<>(level.getEntitiesOfClass(
                Projectile.class, serverPlayer.getBoundingBox().inflate(radius), p -> {
                    if (p == null || !p.isAlive() || p.isRemoved()) {
                        return false;
                    }
                    if (p instanceof AbstractArrow && p.getDeltaMovement().lengthSqr() < 1.0E-4D) {
                        return false;
                    }
                    if (p instanceof BallPhysicsCore b
                            && (b.isSettled() || b.isAirburstStaging() || b.isActiveDefenseInterceptor())) {
                        return false;
                    }
                    if (p instanceof FishingHook || p instanceof ThrownExperienceBottle) {
                        return false;
                    }
                    if (p.getOwner() == serverPlayer) {
                        return false;
                    }
                    return !(p.getOwner() instanceof Player)
                            || ServerProtectionGuard.canHarmOrAffectLiving(level, p, serverPlayer, false);
                }));
        incoming.sort(Comparator.comparingDouble(p -> p.distanceToSqr(serverPlayer)));
        for (Projectile target : incoming) {
            if (ATTEMPTED.containsKey(target.getUUID())) {
                continue;
            }
            Vec3 to = target.position();
            Vec3 from = new Vec3(target.xo, target.yo, target.zo);
            if (!segmentIntersectsSphere(from, to, center, radius)) {
                continue;
            }
            if (!isApproaching(to, target.getDeltaMovement(), center, radius)) {
                continue;
            }
            ItemStack firedBall = consumeAmmo(level, serverPlayer);
            if (firedBall.isEmpty()) {
                continue;
            }
            Projectile created = BallAmmo.createProjectile(level, serverPlayer,
                    new ItemStack(ModItems.ACTIVE_DEFENSE_BALL_TUBE.get()), firedBall, false);
            BallPhysicsCore interceptor;
            if (created instanceof BallPhysicsCore core) {
                interceptor = core;
            } else {
                BallProjectile fallback = new BallProjectile(level, serverPlayer, firedBall);
                BallBehavior.BallProfile prof = BallBehavior.profileFor(firedBall);
                fallback.setDamage(prof.damage());
                fallback.setWeight(prof.weight());
                fallback.setToughness(BallItem.remainingToughness(firedBall, prof.toughness()));
                fallback.setBounce(prof.bounce());
                interceptor = fallback;
            }
            Vec3 start = serverPlayer.getEyePosition();
            double speed = Math.max(0.5D,
                    interceptor.profile().physicalVelocity() * Config.activeDefenseSpeedMultiplier());
            InterceptSolution sol = solveIntercept(start, to, target.getDeltaMovement(), speed);
            interceptor.setPos(start.x, start.y, start.z);
            interceptor.shoot(sol.direction().x, sol.direction().y, sol.direction().z, (float) speed, 0.0F);
            interceptor.configureActiveDefenseInterceptor(target.getUUID(), serverPlayer.getUUID());
            ATTEMPTED.put(target.getUUID(), gameTime);
            level.playSound(null, start.x, start.y, start.z,
                    ModSounds.BALL_TUBE_FIRE.get(), SoundSource.PLAYERS, 0.3F, 1.0F);
            if (sol.timeTicks() <= 1.25D) {
                Vec3 interceptPoint = sol.interceptPoint();
                Vec3 diff = interceptPoint.subtract(start);
                for (int i = 1; i <= 5; i++) {
                    Vec3 p = start.add(diff.scale(i / 5.0D));
                    level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
                interceptor.resolveImmediateActiveDefenseIntercept(level, target, interceptPoint, center);
                if (interceptor.isAlive() && !interceptor.isRemoved()) {
                    level.addFreshEntity(interceptor);
                }
            } else {
                level.addFreshEntity(interceptor);
            }
        }
    }

    private static ItemStack consumeAmmo(ServerLevel level, ServerPlayer player) {
        if (BallPouchCurios.isLoaded()) {
            ItemStack fired = ActiveDefenseCurioAccess.consumeOneAndDamage(level, player);
            if (!fired.isEmpty()) {
                return fired;
            }
        }
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!ActiveDefenseBallTubeItem.isTube(stack)) {
                continue;
            }
            ActiveDefenseTubeContents.ConsumeResult result =
                    ActiveDefenseBallTubeItem.contents(stack).consumeOnePair();
            if (result == null) {
                continue;
            }
            ActiveDefenseBallTubeItem.setContents(stack, result.updated());
            inventory.setItem(i, stack);
            stack.hurtAndBreak(1, level, player, broken -> {
            });
            return result.firedBall();
        }
        return ItemStack.EMPTY;
    }
}
