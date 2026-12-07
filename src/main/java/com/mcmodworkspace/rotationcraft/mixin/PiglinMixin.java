package com.mcmodworkspace.rotationcraft.mixin;

import com.mcmodworkspace.rotationcraft.ModComponents;
import com.mcmodworkspace.rotationcraft.PiglinLure;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * <b>让带 {@code rotation_craft:piglin_ignored} 标记的物品对猪灵「不存在」</b>（作者 2026-12-07）。
 *
 * <h2>为什么拦 {@code wantsToPickUp}</h2>
 * <p>26.3 原版的 {@code NearestItemSensor.doTick}（「附近有想捡的东西」）与
 * {@code Mob.aiStep} 的实际拾取，<b>都</b>会先问一次
 * {@link Piglin#wantsToPickUp(ServerLevel, ItemStack)} ——
 * 所以拦这一个点就同时挡住了「被吸引过去」和「真的捡走」两件事，
 * 不用再分别去改传感器。</p>
 *
 * <h2>为什么要这个标记</h2>
 * <p>金球砸中/未砸中猪灵都会给特殊交易，里面会有金苹果与附魔金苹果。
 * 这些东西在猪灵眼里属于 {@code #minecraft:piglin_loved}，
 * 不打标记的话刚丢出来就被旁边的猪灵抢走了 —— 玩家一分钱捞不着。</p>
 *
 * <h2>标记怎么摘</h2>
 * <p>玩家真的把它装进背包时由 {@code PiglinLure} 的 {@code ItemEntityPickupEvent.Pre}
 * 摘掉，之后它就是一叠普通的金苹果，能正常堆叠。</p>
 */
@Mixin(Piglin.class)
public abstract class PiglinMixin {

    /**
     * 带「猪灵不理」标记的物品 —— 直接回答「不想捡」。
     *
     * <p>{@code require = 0}：万一以后原版把 {@code wantsToPickUp} 改名或改签名，
     * 这里静默失效即可（退化成「猪灵会抢金苹果」，不是崩溃）。</p>
     */
    @Inject(method = "wantsToPickUp", at = @At("HEAD"), cancellable = true, require = 0)
    private void rotationcraft$ignoreSpecialBarterGoldApples(
            ServerLevel level, ItemStack itemStack, CallbackInfoReturnable<Boolean> cir) {
        // ① 带标记的物品：一律拒捡
        if (itemStack != null && Boolean.TRUE.equals(itemStack.get(ModComponents.PIGLIN_IGNORED.get()))) {
            cir.setReturnValue(false);
            return;
        }
        // ② 刚交易完的 3 秒内，什么都别弯腰去捡（作者 2026-12-07）——
        //    否则它自己刚吐出来的战利品一转手就又被拾回来了。
        net.minecraft.world.entity.Entity self = (net.minecraft.world.entity.Entity) (Object) this;
        if (PiglinLure.recentlyTraded(self.getUUID(), self.level().getGameTime())) {
            cir.setReturnValue(false);
        }
    }
}
