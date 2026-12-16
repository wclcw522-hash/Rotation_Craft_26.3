package com.mcmodworkspace.rotationcraft.mixin;

import com.mcmodworkspace.rotationcraft.BallAmmo;
import com.mcmodworkspace.rotationcraft.BallBehavior;
import com.mcmodworkspace.rotationcraft.BallCharge;
import com.mcmodworkspace.rotationcraft.BallClusterItem;
import com.mcmodworkspace.rotationcraft.BallItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * <b>双端 ItemStack 耐久桥接</b>（作者 2026-12-16）——
 * 把球（含组合球）、原版粘液球、球堆接到原版 / NeoForge 标准 {@code ItemStack} 耐久接口上。
 *
 * <h2>为什么不写 MAX_DAMAGE / DAMAGE</h2>
 * <p>BallItem / ComboBallItem 是 64 堆叠，MC 26.3 硬校验禁止可堆叠物品带最大耐久；
 * 底层仍用 {@code ModComponents.TOUGHNESS_LEFT}。这里只桥接「可不可损 / 读 / 写」，</p>
 *
 * <h2>各物品走哪条路</h2>
 * <ul>
 *   <li>{@code BallItem}（含 ComboBallItem）：它自己覆写了 NeoForge 的
 *       {@code Item.getMaxDamage/getDamage/setDamage/isDamaged}，本混入只管
 *       {@code ItemStack.isDamageableItem()} 这一个没走 Item 钩子的方法；</li>
 *   <li>原版粘液球（{@code Items.SLIME_BALL}）：不是 BallItem，四个耐久读/写方法全部由本混入桥接；</li>
 *   <li>球堆（{@code BallClusterItem}）：它自己覆写四个 Item 钩子（读堆内最低那颗球），本混入只管
 *       {@code isDamageableItem}。</li>
 * </ul>
 *
 * <p>全部注入 {@code require = 0} —— 原版改签名时安静跳过，不会让游戏起不来。</p>
 */
@Mixin(ItemStack.class)
public abstract class ItemStackDurabilityMixin {

    /** 这个栈是不是原版粘液球 */
    private static boolean rotationCraft$isSlimeBall(ItemStack self) {
        return self.is(Items.SLIME_BALL);
    }

    // ===== ① isDamageableItem：让球 / 粘液球 / 球堆对标准 API 报「可损」 =====

    @Inject(method = "isDamageableItem", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$bridgeIsDamageable(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            return;
        }
        ItemStack self = (ItemStack) (Object) this;
        if (self.isEmpty()) {
            return;
        }
        if (self.getItem() instanceof BallItem && BallItem.isBallDamageable(self)) {
            cir.setReturnValue(true);
            return;
        }
        if (self.is(Items.SLIME_BALL) && BallItem.isBallDamageable(self)) {
            cir.setReturnValue(true);
            return;
        }
        if (self.getItem() instanceof BallClusterItem) {
            ItemStack lowest = BallClusterItem.contents(self).lowest();
            if (!lowest.isEmpty() && lowest.isDamageableItem()) {
                cir.setReturnValue(true);
            }
        }
    }

    // ===== ② 原版粘液球的标准耐久读写（仅 SLIME_BALL 生效，其它物品零开销） =====

    @Inject(method = "getMaxDamage", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$slimeBallMaxDamage(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$isSlimeBall(self)) {
            cir.setReturnValue(BallItem.ballMaxDamage(self));
        }
    }

    @Inject(method = "getDamageValue", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$slimeBallDamageValue(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$isSlimeBall(self)) {
            cir.setReturnValue(BallItem.ballDamageValue(self));
        }
    }

    @Inject(method = "isDamaged", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$slimeBallIsDamaged(CallbackInfoReturnable<Boolean> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$isSlimeBall(self)) {
            cir.setReturnValue(BallItem.isBallDamageable(self) && BallItem.ballDamageValue(self) > 0);
        }
    }

    @Inject(method = "setDamageValue", at = @At("HEAD"), cancellable = true, require = 0)
    private void rotationCraft$slimeBallSetDamage(int damage, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$isSlimeBall(self)) {
            BallItem.setBallDamageValue(self, damage);
            ci.cancel();   // 防止原版代码往粘液球写入 DataComponents.DAMAGE
        }
    }

    // ===== ③ 右键蓄力动画（原 ItemStackBarMixin 的 getUseAnimation / getUseDuration，双端保留）=====
    //
    // 原版粘液球不是 BallItem，Item 的那两个钩子覆写不到它 —— 只能拦 ItemStack。
    // 判据与 BallItem 一致：是球（BallAmmo.isBall）+ 可蓄力（chargeLevels > 0）
    // + 不是 BallItem 子类（那些已经被 Item 覆写接管，不必也不该重复处理）。

    private static boolean rotationCraft$needsBowAnimation(ItemStack self) {
        if (self.isEmpty() || self.getItem() instanceof BallItem) {
            return false;
        }
        return BallAmmo.isBall(self)
                && BallBehavior.profileFor(self).chargeLevels() > 0;
    }

    @Inject(method = "getUseAnimation", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$bowAnimation(CallbackInfoReturnable<ItemUseAnimation> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$needsBowAnimation(self)) {
            cir.setReturnValue(ItemUseAnimation.BOW);
        }
    }

    @Inject(method = "getUseDuration", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$bowDuration(LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$needsBowAnimation(self)) {
            cir.setReturnValue(BallCharge.USE_DURATION);
        }
    }
}