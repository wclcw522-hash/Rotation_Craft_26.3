package com.mcmodworkspace.rotationcraft.mixin.client;

import com.mcmodworkspace.rotationcraft.ModAttachments;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * <b>让【照明】的发光描边真的能分蓝 / 黄 / 红三色</b>（作者 2026-12-08）。
 *
 * <h2>为什么必须动这里</h2>
 * <p>原版的 {@code GLOWING} 效果<b>只有一种描边颜色</b> —— 那是「队伍颜色」，
 * 没有队伍就是白色。想让发光分阵营着色，只有两个位置可选：</p>
 * <ol>
 *   <li>给实体加计分板队伍并染色 —— <b>侵入性太强</b>：会改存档里的计分板数据、
 *       和其它用队伍的模组打架，而且玩家自己加队伍就失效了；</li>
 *   <li>在客户端「取描边色」的那一刻把颜色换掉 —— <b>只改渲染，不碰任何存档数据</b>。</li>
 * </ol>
 * <p>本 Mixin 走的是第 2 条。</p>
 *
 * <h2>注入点为什么是 {@code getTeamColor()}</h2>
 * <p>已用 {@code javap -c} 核对过 {@code 26.3.0.119} 的真实字节码：</p>
 * <pre>
 * EntityRenderer.extractRenderState(...)
 *   774: invokevirtual  Minecraft.shouldEntityAppearGlowing(Entity)Z
 *   786: invokevirtual  Entity.getTeamColor()I          ← 就在这里取色
 *   796: putfield       EntityRenderState.outlineColor:I
 * </pre>
 * <p>所以只要在 {@code getTeamColor()} 返回时改掉返回值，
 * 写进 {@code outlineColor} 的就是我们的阵营色 —— 不用碰 {@code EntityRenderer}，
 * 也不用碰 {@code EntityRenderState}。</p>
 *
 * <p>⚠️ {@code require = 0}：原版哪天不再用 {@code getTeamColor} 取名，
 * 这里就<b>安静地不生效</b>（退回白色描边），而不是让整个游戏起不来。</p>
 */
@Mixin(Entity.class)
public abstract class EntityGlowingColorMixin {

    @Inject(method = "getTeamColor()I", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotationcraft$illuminateOutlineColor(CallbackInfoReturnable<Integer> cir) {
        if (!((Object) this instanceof LivingEntity living)) {
            return;
        }
        // 没在发光就别掺和 —— 原版这条路径同样服务于「队伍色名牌」等其它用途
        if (!living.isCurrentlyGlowing()) {
            return;
        }
        int color = living.getData(ModAttachments.ILLUMINATE_COLOR.get());
        if (color != 0) {
            // 只要 RGB 二十四位；高位（alpha）由原版的 ARGB.opaque(...) 自己补
            cir.setReturnValue(color & 0xFFFFFF);
        }
    }
}
