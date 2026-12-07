package com.mcmodworkspace.rotationcraft.mixin.client;

import com.mcmodworkspace.rotationcraft.BallItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让<b>原版粘液球</b>（{@code minecraft:slime_ball}）在快捷栏 / 背包 / 箱子 / 收纳袋 / JEI
 * 里也能画出球的那条耐久条（作者 2026-12-05）。
 *
 * <h2>为什么粘液球需要它</h2>
 * <p>粘液球在 {@code BallBehavior} 里有完整的球属性（伤害 0 / 重量 3 / 坚固 10 /
 * 弹射 10 / 蓄力 6），碰撞之后会写入 {@code TOUGHNESS_LEFT} 组件 ——
 * 于是「已损坏的粘液球」和「满耐久的粘液球」组件不一致、堆不到一起，
 * 但因为它不是 {@code BallItem} 子类，物品栏里完全看不出区别。</p>
 *
 * <h2>为什么不用 {@code IItemDecorator}</h2>
 * <p>26.2 里 {@code IItemDecorator} <b>不覆盖快捷栏 HUD</b>，而且有 16×24 的 scissor
 * 越界隐患。原版所有界面（快捷栏 / 背包 / 箱子 / 收纳袋 / JEI）最终都是问
 * {@link ItemStack} 自己的三个钩子 —— 拦在这里一处覆盖全部，画法外观也白拿原版的。</p>
 *
 * <h2>为什么三个方法都判 {@code is(SLIME_BALL)}</h2>
 * <p>这三个钩子是<b>所有物品共用</b>的实例方法。不判物品类型的话，
 * 会给全世界每一个物品栈都去算一遍 {@code BallBehavior.profileFor} ——
 * 既浪费又可能把别的物品的耐久条顶掉。
 * 只对粘液球生效，其余物品的行为<b>一个字节都不变</b>。</p>
 *
 * <p>三个注入全部 {@code require = 0}：原版改签名时安静跳过，不会让游戏起不来。</p>
 */
@Mixin(ItemStack.class)
public abstract class ItemStackBarMixin {

    /** 这个栈是不是「带球属性的原版粘液球、且确实掉过耐久」 */
    private static boolean rotationCraft$needsBallBar(ItemStack self) {
        return self.is(Items.SLIME_BALL) && BallItem.isBallBarVisible(self);
    }

    @Inject(method = "isBarVisible", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$slimeBallBarVisible(CallbackInfoReturnable<Boolean> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$needsBallBar(self)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getBarWidth", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$slimeBallBarWidth(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$needsBallBar(self)) {
            cir.setReturnValue(BallItem.ballBarWidth(self));
        }
    }

    @Inject(method = "getBarColor", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$slimeBallBarColor(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$needsBallBar(self)) {
            cir.setReturnValue(BallItem.ballBarColor(self));
        }
    }

    // ===== 右键蓄力动画（作者 2026-12-06）=====
    //
    // 原版粘液球不是 BallItem，Item 的那两个钩子覆写不到它 —— 只能拦 ItemStack。
    //
    // 判据与 BallItem 一致：是球（{@code BallAmmo.isBall}）+ 可蓄力（chargeLevels > 0）
    // + 不是 BallItem 子类（那些已经被 Item 覆写接管，不必也不该重复处理）。
    //
    // javap 核实过签名：{@code public ItemUseAnimation getUseAnimation()}、
    // {@code public int getUseDuration(LivingEntity)} —— 都是<b>无 ItemStack 参数</b>的实例方法。

    /** 这个栈是不是「原版可蓄力球」（不是 BallItem，但属于球的物品标签且有蓄力等级） */
    private static boolean rotationCraft$needsBowAnimation(ItemStack self) {
        if (self.isEmpty() || self.getItem() instanceof BallItem) {
            return false;
        }
        return com.mcmodworkspace.rotationcraft.BallAmmo.isBall(self)
                && com.mcmodworkspace.rotationcraft.BallBehavior.profileFor(self).chargeLevels() > 0;
    }

    @Inject(method = "getUseAnimation", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$bowAnimation(CallbackInfoReturnable<net.minecraft.world.item.ItemUseAnimation> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$needsBowAnimation(self)) {
            cir.setReturnValue(net.minecraft.world.item.ItemUseAnimation.BOW);
        }
    }

    @Inject(method = "getUseDuration", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationCraft$bowDuration(net.minecraft.world.entity.LivingEntity entity,
                                           CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (rotationCraft$needsBowAnimation(self)) {
            cir.setReturnValue(com.mcmodworkspace.rotationcraft.BallCharge.USE_DURATION);
        }
    }
}
