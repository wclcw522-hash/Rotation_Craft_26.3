package com.mcmodworkspace.rotationcraft.mixin.client;

import com.mcmodworkspace.rotationcraft.client.ComboAdvancementIcon;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 为成就弹窗提供「每 0.2 秒轮播一次」图标的客户端 Mixin。
 *
 * <p>目前服务两个成就（作者 2026-12-05 增加了第二个）：</p>
 * <ul>
 *   <li>【排列组合】{@code combo_ball} —— 轮播随机组合球；</li>
 *   <li>【远程还是近战？】{@code flail_craft} —— 轮播随机材质的流星锤。</li>
 * </ul>
 *
 * <p>判断与帧生成都收在 {@link ComboAdvancementIcon} 里，这里只负责替换
 * {@code iconItem}，不做业务判断 —— 以后加第三个轮播成就时那边加一行就够。</p>
 */
@Mixin(AdvancementToast.class)
public abstract class AdvancementToastMixin {

    @Shadow
    @Final
    @Mutable
    private ItemStack iconItem;

    @Unique
    private List<ItemStack> rotationCraft$comboFrames;

    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void rotationCraft$initComboFrames(AdvancementHolder advancement, CallbackInfo ci) {
        if (advancement == null || !ComboAdvancementIcon.isRotatingAdvancement(advancement.id())) {
            return;
        }
        List<ItemStack> frames = ComboAdvancementIcon.generateFramesFor(advancement.id());
        if (!frames.isEmpty()) {
            this.rotationCraft$comboFrames = frames;
            this.iconItem = frames.get(0);
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), require = 0)
    private void rotationCraft$updateComboIcon(GuiGraphicsExtractor graphics, Font font,
                                               long timeSinceLastVisible, CallbackInfo ci) {
        if (this.rotationCraft$comboFrames == null || this.rotationCraft$comboFrames.isEmpty()) {
            return;
        }
        ItemStack frame = ComboAdvancementIcon.frameAt(this.rotationCraft$comboFrames, timeSinceLastVisible);
        if (!frame.isEmpty()) {
            this.iconItem = frame;
        }
    }
}
