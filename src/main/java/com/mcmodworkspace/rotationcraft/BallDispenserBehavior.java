package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallProjectile;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * <b>发射器发射球</b>（作者 2026-12-17）——
 * 默认 1 级蓄力（受球自带最大蓄力等级限制）、无主人发射，且发射器来源的球【忠诚】失效。
 */
public final class BallDispenserBehavior extends DefaultDispenseItemBehavior {

    /**
     * 纯逻辑：发射器发射球的蓄力等级（作者 2026-12-17）——
     * 球没有蓄力等级时强制 0；否则取 {@code [0, maxChargeLevels]} 内的配置值。
     */
    public static int resolveChargeLevel(int maxChargeLevels, int configuredLevel) {
        if (maxChargeLevels <= 0) {
            return 0;
        }
        return Math.min(Math.max(0, configuredLevel), maxChargeLevels);
    }

    /** 纯逻辑：发射器来源的球一律屏蔽【忠诚】（作者 2026-12-17） */
    public static boolean loyaltyActive(boolean fromDispenser, boolean profileLoyalty) {
        return !fromDispenser && profileLoyalty;
    }

    @Override
    protected ItemStack execute(BlockSource source, ItemStack stack) {
        if (BallEvocation.isEnchantedBookMode(stack)) { return super.execute(source, stack); }
        if (!Config.dispenserEnabled()) {
            return super.execute(source, stack);
        }
        ServerLevel level = source.level();
        if (com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.isBallCapExceeded(level)) {
            return stack;   // 已达球上限：拒绝发射，不消耗物品
        }
        ItemStack ammo;
        ItemStack slotRemaining;
        if (BallClusterItem.isCluster(stack)) {
            BallClusterItem.TakeResult r = BallClusterItem.takeOneWithDecluster(stack);
            ammo = r.taken();
            slotRemaining = r.hasLeftover() ? r.leftover() : stack;
            if (ammo.isEmpty()) {
                return super.execute(source, stack);
            }
        } else {
            ammo = stack.copyWithCount(1);
            stack.shrink(1);
            slotRemaining = stack;
        }

        Position pos = DispenserBlock.getDispensePosition(source);
        Direction dir = source.state().getValue(DispenserBlock.FACING);
        BallBehavior.BallProfile profile = BallBehavior.profileFor(ammo);

        int chargeLevel = resolveChargeLevel(profile.chargeLevels(), Config.dispenserChargeLevel());
        float velocity = profile.physicalVelocity() * BallCharge.velocityMultiplier(chargeLevel);
        float inaccuracy = Math.max(0.0F, profile.inaccuracy() + (float) Config.dispenserInaccuracy());

        BallProjectile ball = new BallProjectile(level, pos.x(), pos.y(), pos.z(), ammo);
        ball.setDamage(profile.damage());
        ball.setWeight(profile.weight());
        ball.setToughness(BallItem.remainingToughness(ammo, profile.toughness()));
        ball.setBounce(profile.bounce());
        ball.setFromCrossbow(false);
        ball.setFromDispenser(true);

        ball.shoot(dir.getStepX(), dir.getStepY(), dir.getStepZ(), velocity, inaccuracy);
        level.addFreshEntity(ball);
        level.levelEvent(1002, source.pos(), 0);
        return slotRemaining;
    }

    /** 线程安全地注册所有球类物品的发射器行为（FMLCommonSetupEvent 里 enqueueWork 调用） */
    public static void register() {
        BallDispenserBehavior behavior = new BallDispenserBehavior();
        for (var entry : ModItems.ITEMS.getEntries()) {
            Item item = entry.get();
            if (item instanceof BallItem) {
                DispenserBlock.registerBehavior(item, behavior);
            }
        }
        // 原版粘液球 + 本模组受损球堆；Items.SNOWBALL / Items.ENDER_PEARL 保留原版行为
        DispenserBlock.registerBehavior(net.minecraft.world.item.Items.SLIME_BALL, behavior);
        DispenserBlock.registerBehavior(ModItems.BALL_CLUSTER.get(), behavior);
    }
}