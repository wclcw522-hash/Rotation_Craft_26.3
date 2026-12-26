package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import com.mcmodworkspace.rotationcraft.entity.BallProjectile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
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
import java.util.function.Supplier;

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

    /** 绘制主防拦截白色轨迹（每 0.35 格一颗 CLOUD，最少 8 颗、最多 28 颗，强制可见）。 */
    public static void spawnInterceptTrail(ServerLevel level, Vec3 from, Vec3 to) {
        if (level == null || from == null || to == null) {
            return;
        }
        Vec3 diff = to.subtract(from);
        double dist = diff.length();
        if (dist < 1.0E-4D) {
            return;
        }
        int count = Math.max(8, Math.min(28, (int) Math.ceil(dist / 0.35D)));
        for (int i = 1; i <= count; i++) {
            Vec3 pt = from.add(diff.scale((double) i / count));
            level.sendParticles(ParticleTypes.CLOUD, true, false,
                    pt.x, pt.y, pt.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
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
        tickPlayerAutoReload(level, serverPlayer, gameTime);
        Vec3 center = serverPlayer.getBoundingBox().getCenter();
        tickActiveDefenseForEntity(level, serverPlayer, serverPlayer, center, serverPlayer.getEyePosition(),
                () -> consumeAmmo(level, serverPlayer));
    }

    /** 共享实体拦截入口：玩家与装备主动防御球筒的狗都走这一条。 */
    public static void tickActiveDefenseForEntity(
            ServerLevel level,
            LivingEntity carrier,
            Player owner,
            Vec3 center,
            Vec3 eyePos,
            Supplier<ItemStack> ammoConsumer) {
        if (level == null || carrier == null || !carrier.isAlive() || carrier.isRemoved()) {
            return;
        }
        long gameTime = level.getGameTime();
        double radius = Config.activeDefenseRadius();
        LivingEntity shooter = owner != null ? owner : carrier;
        Vec3 ownerCenter = (owner != null && owner != carrier) ? owner.getBoundingBox().getCenter() : null;
        List<Projectile> incoming = new ArrayList<>(level.getEntitiesOfClass(
                Projectile.class, carrier.getBoundingBox().inflate(radius), p -> {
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
                    if (p.getOwner() == carrier) {
                        return false;
                    }
                    if (owner != null && owner != carrier && p.getOwner() == owner) {
                        return false;
                    }
                    if (p.getOwner() instanceof Player && owner != null) {
                        return ServerProtectionGuard.canHarmOrAffectLiving(level, p, owner, false);
                    }
                    return true;
                }));
        incoming.sort(Comparator.comparingDouble(p -> p.distanceToSqr(center)));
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
            ItemStack firedBall = ammoConsumer == null ? ItemStack.EMPTY : ammoConsumer.get();
            if (firedBall.isEmpty()) {
                continue;
            }
            Projectile created = BallAmmo.createProjectile(level, shooter,
                    new ItemStack(ModItems.ACTIVE_DEFENSE_BALL_TUBE.get()), firedBall, false);
            BallPhysicsCore interceptor;
            if (created instanceof BallPhysicsCore core) {
                interceptor = core;
            } else {
                BallProjectile fallback = new BallProjectile(level, shooter, firedBall);
                BallBehavior.BallProfile prof = BallBehavior.profileFor(firedBall);
                fallback.setDamage(prof.damage());
                fallback.setWeight(prof.weight());
                fallback.setToughness(BallItem.remainingToughness(firedBall, prof.toughness()));
                fallback.setBounce(prof.bounce());
                interceptor = fallback;
            }
            double speed = Math.max(0.5D,
                    interceptor.profile().physicalVelocity() * Config.activeDefenseSpeedMultiplier());
            InterceptSolution sol = solveIntercept(eyePos, to, target.getDeltaMovement(), speed);
            interceptor.setPos(eyePos.x, eyePos.y, eyePos.z);
            interceptor.shoot(sol.direction().x, sol.direction().y, sol.direction().z, (float) speed, 0.0F);
            interceptor.configureActiveDefenseInterceptor(target.getUUID(), carrier.getUUID(), shooter.getUUID());
            ATTEMPTED.put(target.getUUID(), gameTime);
            level.playSound(null, eyePos.x, eyePos.y, eyePos.z,
                    ModSounds.BALL_TUBE_FIRE.get(), SoundSource.PLAYERS, 0.3F, 1.0F);
            if (sol.timeTicks() <= 1.25D) {
                Vec3 interceptPoint = sol.interceptPoint();
                spawnInterceptTrail(level, eyePos, interceptPoint);
                interceptor.resolveImmediateActiveDefenseIntercept(level, target, interceptPoint, center, ownerCenter);
                if (interceptor.isAlive() && !interceptor.isRemoved()) {
                    level.addFreshEntity(interceptor);
                }
            } else {
                spawnInterceptTrail(level, eyePos,
                        eyePos.add(sol.direction().scale(Math.min(2.0D, eyePos.distanceTo(to)))));
                level.addFreshEntity(interceptor);
            }
        }
    }
    public static void tickPlayerAutoReload(ServerLevel level, ServerPlayer player, long gameTime) {
        if (BallPouchCurios.isLoaded()) {
            ActiveDefenseCurioAccess.tickAutoReload(level, player, gameTime);
        }
        var inventory = player.getInventory();
        for (int i = 0; i < BallPouchHelper.INVENTORY_SIZE; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!ActiveDefenseBallTubeItem.isTube(stack)) {
                continue;
            }
            if (tickSingleTubeAutoReload(level, player, stack, gameTime)) {
                inventory.setItem(i, stack);
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (ActiveDefenseBallTubeItem.isTube(offhand)
                && tickSingleTubeAutoReload(level, player, offhand, gameTime)) {
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, offhand);
        }
        inventory.setChanged();
    }

    public static boolean tickSingleTubeAutoReload(ServerLevel level, ServerPlayer player,
                                                   ItemStack tubeStack, long gameTime) {
        if (!ActiveDefenseBallTubeItem.isTube(tubeStack)) {
            return false;
        }
        ActiveDefenseAutoReloadState state = ActiveDefenseBallTubeItem.autoReloadState(tubeStack);
        ActiveDefenseTubeContents contents = ActiveDefenseBallTubeItem.contents(tubeStack);
        int cap = ActiveDefenseBallTubeItem.maxSlotStackOf(tubeStack);
        if (state.isReloading()) {
            if (gameTime < state.startTick() + state.durationTicks()) {
                return false;
            }
            ActiveDefenseTubeContents.InsertResult result = contents.tryInsertPending(
                    state.pendingBall(), state.pendingPowder(), cap);
            ActiveDefenseBallTubeItem.setContents(tubeStack, result.updated());
            if (!result.ballInserted() && !state.pendingBall().isEmpty()) {
                refundItem(player, state.pendingBall().copy());
            }
            if (!result.powderInserted() && state.pendingPowder()) {
                refundItem(player, new ItemStack(net.minecraft.world.item.Items.GUNPOWDER));
            }
            ActiveDefenseBallTubeItem.setAutoReloadState(tubeStack, state.clearedPending());
            if (result.ballInserted() || result.powderInserted()) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.35F, 1.1F);
            }
            return true;
        }
        if (player.containerMenu instanceof ActiveDefenseTubeMenu) {
            return false;
        }
        int quickLv = ActiveDefenseBallTubeItem.quickChargeLevel(tubeStack);
        if (quickLv <= 0 || WolfArmorLoadout.isActiveDefenseTubeFull(tubeStack)) {
            return false;
        }
        List<ItemStack> allowed = new ArrayList<>();
        for (ItemStack template : contents.distinctBallTemplates()) {
            addTemplateUnique(allowed, template);
        }
        for (ItemStack template : state.recentBallTemplates()) {
            addTemplateUnique(allowed, template);
        }
        boolean wantBall = false;
        for (ItemStack template : allowed) {
            if (contents.canAcceptBall(template, cap) && hasBallTemplate(player, template)) {
                wantBall = true;
                break;
            }
        }
        boolean wantPowder = contents.canAcceptPowder(cap) && hasGunpowderInInventory(player);
        if (!wantBall && !wantPowder) {
            return false;
        }
        ItemStack takenBall = ItemStack.EMPTY;
        boolean takenPowder = false;
        if (wantBall) {
            takenBall = takeOneBallForTemplate(player, allowed);
        }
        if (wantPowder) {
            takenPowder = takeOneGunpowder(player);
        }
        if (takenBall.isEmpty() && !takenPowder) {
            return false;
        }
        List<ItemStack> recent = state.recentBallTemplates();
        if (!takenBall.isEmpty()) {
            recent = ActiveDefenseAutoReloadState.pushRecentTemplate(recent, takenBall,
                    ActiveDefenseAutoReloadState.MAX_RECENT_TEMPLATES);
        }
        int duration = WolfArmorLoadout.activeDefenseQuickChargeIntervalTicks(quickLv,
                Config.activeDefenseQuickChargeBaseTicks(),
                Config.activeDefenseQuickChargePerLevelTicks());
        ActiveDefenseBallTubeItem.setAutoReloadState(tubeStack,
                new ActiveDefenseAutoReloadState(gameTime, duration, takenBall, takenPowder, recent));
        return true;
    }

    private static void addTemplateUnique(List<ItemStack> list, ItemStack template) {
        if (template == null || template.isEmpty()) {
            return;
        }
        for (ItemStack existing : list) {
            if (WolfArmorLoadout.isSameTemplate(existing, template)) {
                return;
            }
        }
        list.add(template);
    }

    private static boolean hasGunpowderInInventory(ServerPlayer player) {
        var inv = player.getInventory();
        for (int i = 0; i < BallPouchHelper.INVENTORY_SIZE; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(net.minecraft.world.item.Items.GUNPOWDER)) {
                return true;
            }
        }
        ItemStack offhand = player.getOffhandItem();
        return !offhand.isEmpty() && offhand.is(net.minecraft.world.item.Items.GUNPOWDER);
    }

    private static boolean takeOneGunpowder(ServerPlayer player) {
        var inv = player.getInventory();
        for (int i = 0; i < BallPouchHelper.INVENTORY_SIZE; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(net.minecraft.world.item.Items.GUNPOWDER)) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    inv.setItem(i, ItemStack.EMPTY);
                }
                return true;
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty() && offhand.is(net.minecraft.world.item.Items.GUNPOWDER)) {
            offhand.shrink(1);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, offhand);
            return true;
        }
        return false;
    }

    private static boolean hasBallTemplate(ServerPlayer player, ItemStack template) {
        for (ItemStack pouch : BallPouchHelper.allPouchStacks(player)) {
            for (ItemStack candidate : pouchItems(pouch)) {
                if (WolfArmorLoadout.isSameTemplate(candidate, template)) {
                    return true;
                }
            }
        }
        var inv = player.getInventory();
        for (int i = 0; i < BallPouchHelper.INVENTORY_SIZE; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && WolfArmorLoadout.isSameTemplate(stack, template)) {
                return true;
            }
        }
        ItemStack offhand = player.getOffhandItem();
        return !offhand.isEmpty() && WolfArmorLoadout.isSameTemplate(offhand, template);
    }

    private static List<ItemStack> pouchItems(ItemStack pouch) {
        List<ItemStack> items = new ArrayList<>();
        if (pouch == null || pouch.isEmpty()) {
            return items;
        }
        BallPouchContents contents = BallPouchItem.contents(pouch);
        items.addAll(contents.transit());
        items.addAll(contents.ammo());
        return items;
    }

    private static ItemStack takeOneBallForTemplate(ServerPlayer player, List<ItemStack> templates) {
        boolean pouchUsed = false;
        for (int pass = 0; pass < 2; pass++) {
            for (ItemStack template : templates) {
                for (ItemStack pouch : BallPouchHelper.allPouchStacks(player)) {
                    ItemStack taken = pass == 0
                            ? BallPouchItem.takeSameKindFromTransit(pouch, template)
                            : BallPouchItem.takeSameKindFromAmmo(pouch, template);
                    if (!taken.isEmpty()) {
                        pouchUsed = true;
                        break;
                    }
                }
                if (pouchUsed) {
                    break;
                }
                if (pass == 0) {
                    var inv = player.getInventory();
                    for (int i = 0; i < BallPouchHelper.INVENTORY_SIZE + 1; i++) {
                        ItemStack stack;
                        boolean offhand = i == BallPouchHelper.INVENTORY_SIZE;
                        if (offhand) {
                            stack = player.getOffhandItem();
                        } else {
                            stack = inv.getItem(i);
                        }
                        if (stack.isEmpty() || !WolfArmorLoadout.isSameTemplate(stack, template)) {
                            continue;
                        }
                        ItemStack taken;
                        if (BallClusterItem.isCluster(stack)) {
                            taken = BallClusterItem.takeOne(stack);
                        } else if (stack.getCount() > 1) {
                            taken = stack.split(1);
                        } else {
                            taken = stack.copyWithCount(1);
                            stack.setCount(0);
                        }
                        if (offhand) {
                            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, stack);
                        } else {
                            inv.setItem(i, stack);
                        }
                        return taken;
                    }
                }
            }
        }
        if (pouchUsed) {
            BallPouchHelper.syncPouchToClient(player);
        }
        return ItemStack.EMPTY;
    }

    private static void refundItem(ServerPlayer player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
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
            ActiveDefenseBallTubeItem.recordRecentBallTemplate(stack, result.firedBall());
            inventory.setItem(i, stack);
            stack.hurtAndBreak(1, level, player, broken -> {
            });
            return result.firedBall();
        }
        return ItemStack.EMPTY;
    }
}
