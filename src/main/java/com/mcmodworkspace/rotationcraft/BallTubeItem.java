package com.mcmodworkspace.rotationcraft;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** 球筒（单管 / x 联装）：右键即射、火药装药、多重射击外侧分身球。 */
public class BallTubeItem extends Item {

    private final int barrels;
    private final boolean airburst;

    public BallTubeItem(Properties properties, int barrels) {
        this(properties, barrels, false);
    }

    public BallTubeItem(Properties properties, int barrels, boolean airburst) {
        super(properties);
        this.barrels = barrels;
        this.airburst = airburst;
    }

    public int barrels() {
        return this.barrels;
    }

    public boolean isAirburst() {
        return this.airburst;
    }

    public int maxCharge() {
        return BallTubeLogic.maxCharge(Config.ballTubeMaxChargePerBarrel(), this.barrels,
                this.airburst, Config.airburstChargeCapMultiplier());
    }

    public static int chargeOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        Integer value = stack.get(ModComponents.BALL_TUBE_CHARGE.get());
        return value == null ? 0 : value;
    }

    public static int maxChargeOf(ItemStack stack) {
        return stack.getItem() instanceof BallTubeItem tube ? tube.maxCharge() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.rotation_craft.ball_tube.charge",
                chargeOf(stack), maxCharge()).withStyle(ChatFormatting.GRAY));
    }

    // ===== 背包内火药一次灌满 =====

    private static boolean loadGunpowder(ItemStack tube, ItemStack gunpowder, Player player) {
        if (!(tube.getItem() instanceof BallTubeItem item)
                || gunpowder.isEmpty() || !gunpowder.is(net.minecraft.world.item.Items.GUNPOWDER)) {
            return false;
        }
        int current = chargeOf(tube);
        int max = item.maxCharge();
        BallTubeLogic.LoadResult result = BallTubeLogic.computeGunpowderLoad(
                current, max, gunpowder.getCount(), Config.ballTubeChargePerGunpowder());
        if (result.consumed() <= 0) {
            return current >= max;
        }
        gunpowder.shrink(result.consumed());
        tube.set(ModComponents.BALL_TUBE_CHARGE.get(), result.newCharge());
        if (!player.level().isClientSide()) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot,
                                            ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !other.is(net.minecraft.world.item.Items.GUNPOWDER)) {
            return false;
        }
        return loadGunpowder(stack, other, player);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || !slot.mayPickup(player)) {
            return false;
        }
        ItemStack target = slot.getItem();
        if (target.isEmpty() || !target.is(net.minecraft.world.item.Items.GUNPOWDER)) {
            return false;
        }
        int current = chargeOf(stack);
        if (!(stack.getItem() instanceof BallTubeItem item)) {
            return false;
        }
        int max = item.maxCharge();
        BallTubeLogic.LoadResult result = BallTubeLogic.computeGunpowderLoad(
                current, max, target.getCount(), Config.ballTubeChargePerGunpowder());
        if (result.consumed() <= 0) {
            return current >= max;
        }
        target.shrink(result.consumed());
        slot.setByPlayer(target.isEmpty() ? ItemStack.EMPTY : target);
        stack.set(ModComponents.BALL_TUBE_CHARGE.get(), result.newCharge());
        if (!player.level().isClientSide()) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return true;
    }

    // ===== 发射 =====

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof BallTubeItem)) {
            return InteractionResult.PASS;
        }
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        if (!fire(serverLevel, player, stack, hand)) {
            return InteractionResult.FAIL;
        }
        if (ModEnchantments.repeaterCrossbowLevel(level, stack) > 0) {
            player.startUsingItem(hand);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) {
            return;
        }
        if (!(stack.getItem() instanceof BallTubeItem)) {
            return;
        }
        if (player.getCooldowns().isOnCooldown(stack)) {
            return;
        }
        InteractionHand hand = player.getUsedItemHand();
        if (!ItemStack.isSameItemSameComponents(stack, player.getItemInHand(hand))) {
            player.stopUsingItem();
            return;
        }
        if (!fire(serverLevel, player, stack, hand)) {
            player.stopUsingItem();
        }
    }

    private static ItemStack sampleBall(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack ball = BallClusterItem.isCluster(stack) ? BallClusterItem.asBall(stack) : stack;
        if (ball.isEmpty() || !BallAmmo.isBall(ball)) {
            return ItemStack.EMPTY;
        }
        return ball.copyWithCount(1);
    }

    private static ItemStack peekPouchBall(ItemStack pouch, ItemStack wanted) {
        BallPouchContents contents = BallPouchItem.contents(pouch);
        for (List<ItemStack> segment : List.of(contents.transit(), contents.ammo())) {
            for (ItemStack slot : segment) {
                if (slot.isEmpty() || !BallPouchItem.sameKind(slot, wanted)) {
                    continue;
                }
                ItemStack ball = BallClusterItem.isCluster(slot) ? BallClusterItem.asBall(slot) : slot;
                if (!ball.isEmpty() && BallAmmo.isBall(ball)) {
                    return ball.copyWithCount(1);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private boolean fire(ServerLevel level, Player player, ItemStack tubeStack, InteractionHand hand) {
        boolean creative = player.hasInfiniteMaterials();
        boolean hasLightness = ModEnchantments.hasLightness(level, tubeStack);
        List<ItemStack> ammoList = new ArrayList<>();
        int remainingCharge = chargeOf(tubeStack);
        boolean usedPouch = false;

        if (creative) {
            InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack sample = sampleBall(player.getItemInHand(otherHand));
            if (sample.isEmpty()) {
                sample = sampleBall(BallAmmoSelection.selected(player));
            }
            if (sample.isEmpty()) {
                return false;
            }
            for (int i = 0; i < this.barrels; i++) {
                ammoList.add(sample.copyWithCount(1));
            }
        } else if (remainingCharge > 0) {
            InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (otherHand == InteractionHand.OFF_HAND && BallAmmo.isBall(player.getItemInHand(otherHand))) {
                BallAmmo.swapHeldAmmoForLowestDurability(player);
            }
            ItemStack other = player.getItemInHand(otherHand);
            if (BallAmmo.isBall(other)) {
                while (ammoList.size() < this.barrels && BallAmmo.isBall(other)) {
                    ItemStack probe = other.copyWithCount(1);
                    int cost = BallTubeLogic.ballWeightCost(
                            BallBehavior.profileFor(probe).weight(), hasLightness,
                            this.airburst, Config.airburstChargeCostMultiplier());
                    if (cost > remainingCharge) {
                        break;
                    }
                    ItemStack one = other.split(1);
                    ammoList.add(one);
                    remainingCharge -= cost;
                }
                player.setItemInHand(otherHand, other.isEmpty() ? ItemStack.EMPTY : other);
            } else if (BallClusterItem.isCluster(other)) {
                while (ammoList.size() < this.barrels && BallClusterItem.isCluster(other)) {
                    ItemStack probe = BallClusterItem.asBall(other);
                    if (probe.isEmpty() || !BallAmmo.isBall(probe)) {
                        break;
                    }
                    int cost = BallTubeLogic.ballWeightCost(
                            BallBehavior.profileFor(probe).weight(), hasLightness,
                            this.airburst, Config.airburstChargeCostMultiplier());
                    if (cost > remainingCharge) {
                        break;
                    }
                    ItemStack one = BallClusterItem.takeOne(other);
                    if (one.isEmpty()) {
                        break;
                    }
                    ammoList.add(one);
                    remainingCharge -= cost;
                }
                player.setItemInHand(otherHand, other.isEmpty() ? ItemStack.EMPTY : other);
            }

            while (ammoList.size() < this.barrels) {
                ItemStack wanted = BallAmmoSelection.selected(player);
                if (wanted.isEmpty()) {
                    break;
                }
                boolean took = false;
                for (ItemStack pouch : BallPouchHelper.equippedPouchStacks(player)) {
                    ItemStack probe = peekPouchBall(pouch, wanted);
                    if (probe.isEmpty()) {
                        continue;
                    }
                    int cost = BallTubeLogic.ballWeightCost(
                            BallBehavior.profileFor(probe).weight(), hasLightness,
                            this.airburst, Config.airburstChargeCostMultiplier());
                    if (cost > remainingCharge) {
                        break;
                    }
                    ItemStack taken = BallPouchItem.takeLowestDurability(pouch, wanted);
                    if (taken.isEmpty()) {
                        continue;
                    }
                    ammoList.add(taken);
                    remainingCharge -= cost;
                    usedPouch = true;
                    took = true;
                    break;
                }
                if (!took) {
                    break;
                }
            }
            if (usedPouch) {
                BallPouchHelper.syncPouchToClient(player);
            }
            if (ammoList.isEmpty()) {
                return false;
            }
            tubeStack.set(ModComponents.BALL_TUBE_CHARGE.get(), Math.max(0, remainingCharge));
        } else {
            return false;
        }

        boolean multishot = ModEnchantments.levelOf(level, tubeStack, Enchantments.MULTISHOT) > 0;
        List<BallTubeLogic.ShotSlot> slots = BallTubeLogic.shotSlots(
                ammoList.size(), multishot, Config.ballTubeSpreadDegrees());
        int swiftnessLv = ModEnchantments.swiftnessLevel(level, tubeStack);
        float swiftnessMul = ModEnchantments.swiftnessMultiplier(swiftnessLv);
        int boostLevel = ModEnchantments.levelOn(level, tubeStack);
        float strongMul = ModEnchantments.launchMultiplier(boostLevel);
        Vec3 forward = player.getViewVector(1.0F);
        Vec3 up = player.getUpVector(1.0F);
        Vec3 eye = player.getEyePosition();
        int trueIndex = 0;
        for (BallTubeLogic.ShotSlot slot : slots) {
            ItemStack ammo;
            if (slot.isMultishotSide()) {
                ammo = ammoList.get(0).copyWithCount(1);
            } else {
                if (trueIndex >= ammoList.size()) {
                    continue;
                }
                ammo = ammoList.get(trueIndex++);
            }
            Projectile projectile = BallAmmo.createProjectile(level, player, tubeStack, ammo, slot.isMultishotSide());
            if (projectile == null) {
                continue;
            }
            Vec3 dir = BallTubeLogic.rotateShotDirection(forward, up, slot.rightAngleDeg());
            projectile.setPos(eye.x + dir.x * 0.15D, eye.y + dir.y * 0.15D, eye.z + dir.z * 0.15D);
            BallBehavior.BallProfile profile = BallBehavior.profileFor(ammo);
            float baseSpeed = profile.physicalVelocity() * (float) Config.ballTubeVelocityMultiplier() * swiftnessMul;
            float speed = baseSpeed;
            if (!(projectile instanceof com.mcmodworkspace.rotationcraft.entity.BallProjectile)) {
                speed *= strongMul;
            }
            float airburstChildSpeed = profile.physicalVelocity()
                    * (float) Config.airburstChildVelocityMultiplier() * swiftnessMul;
            if (this.airburst && projectile instanceof com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore ball) {
                ball.armAirburst(ball.getToughness(), airburstChildSpeed);
            }
            projectile.shoot(dir.x, dir.y, dir.z, speed, 0.0F);
            level.addFreshEntity(projectile);
        }

        if (!creative) {
            tubeStack.hurtAndBreak(1, player, hand);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.BALL_TUBE_FIRE.get(), SoundSource.PLAYERS,
                1.0F, 0.95F + player.getRandom().nextFloat() * 0.1F);
        int quickLv = ModEnchantments.quickChargeLevel(level, tubeStack);
        int repeaterLv = ModEnchantments.repeaterCrossbowLevel(level, tubeStack);
        int cd = BallTubeLogic.cooldownTicks(Config.ballTubeCooldownTicks(), quickLv, repeaterLv,
                Config.enchQuickChargePerLevel(), Config.enchRepeaterChargePerLevel());
        player.getCooldowns().addCooldown(tubeStack, cd);
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }
}
