package com.mcmodworkspace.rotationcraft.mixin.client;

import com.mcmodworkspace.rotationcraft.PhantomLocator;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.gui.contextualbar.LocatorBar;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.WaypointStyle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.waypoints.PartialTickSupplier;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.Waypoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * <b>幻翼定位栏方位指示 —— 视野外贴边显示</b>（作者 2026-12-16）。
 *
 * <h2>做什么</h2>
 * <p>原版 {@code LocatorBar.extractRenderState} 只画视野内（{@code -60 < angle <= 60}）的方位点，
 * 视野外的点直接跳过。本混入在 {@code TAIL} 再扫一遍：<b>只对</b>
 * {@link PhantomLocator#isPhantomStyle} 的幻翼头像（持球爬升 / 俯冲投弹）把视野外的点
 * 钳到 {@code ±60} 贴在最左 / 最右端，并复用原版仰角箭头逻辑。</p>
 *
 * <p>原版玩家 / 其它模组的路径点一律不碰（非幻翼样式直接 return）。</p>
 */
@Mixin(LocatorBar.class)
public abstract class LocatorBarMixin {

    @Shadow
    private Minecraft minecraft;

    private static final Identifier RC_ARROW_UP =
            Identifier.withDefaultNamespace("hud/locator_bar_arrow_up");
    private static final Identifier RC_ARROW_DOWN =
            Identifier.withDefaultNamespace("hud/locator_bar_arrow_down");

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void rotationcraft$phantomOutOfViewIcons(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker,
                                                      CallbackInfo ci) {
        Minecraft mc = this.minecraft;
        Entity cameraEntity = mc.getCameraEntity();
        if (cameraEntity == null || mc.player == null) {
            return;
        }
        int top = ((ContextualBar) (Object) this).top(mc.getWindow());
        Level level = cameraEntity.level();
        TickRateManager tickRateManager = level.tickRateManager();
        PartialTickSupplier partialTickSupplier = entity ->
                deltaTracker.getGameTimeDeltaPartialTick(!tickRateManager.isEntityFrozen(entity));

        UUID selfId = cameraEntity.getUUID();
        mc.player.connection.getWaypointManager().forEachWaypoint(cameraEntity, waypoint -> {
            if (waypoint.id().left().map(selfId::equals).orElse(false)) {
                return;   // 跳过自己
            }
            Waypoint.Icon icon = waypoint.icon();
            if (!PhantomLocator.isPhantomStyle(icon.style)) {
                return;   // 只处理本模组幻翼样式
            }
            double angle = waypoint.yawAngleToCamera(level, mc.gameRenderer.mainCamera(), partialTickSupplier);
            double clampedAngle = PhantomLocator.clampOffscreenAngle(angle);
            if (Double.isNaN(clampedAngle)) {
                return;   // 视野内（原版已画）或角度未知
            }

            int screenMiddle = Mth.ceil((graphics.guiWidth() - 9) / 2.0F);
            int dotPosition = Mth.floor(clampedAngle * 173.0D / 2.0D / 60.0D);
            WaypointStyle style = mc.gui.hud.getWaypointStyles().get(icon.style);
            float distance = Mth.sqrt((float) waypoint.distanceSquared(cameraEntity));
            Identifier sprite = style.sprite(distance);
            int color = icon.color.orElse(0xFFFFFFFF);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite,
                    screenMiddle + dotPosition, top - 2, 9, 9, color);

            // 复用原版仰角箭头逻辑
            TrackedWaypoint.PitchDirection pitch =
                    waypoint.pitchDirectionToCamera(level, mc.gameRenderer, partialTickSupplier);
            if (pitch == TrackedWaypoint.PitchDirection.NONE) {
                return;
            }
            int yOffset;
            Identifier arrow;
            if (pitch == TrackedWaypoint.PitchDirection.DOWN) {
                yOffset = 6;
                arrow = RC_ARROW_DOWN;
            } else {
                yOffset = -6;
                arrow = RC_ARROW_UP;
            }
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, arrow,
                    screenMiddle + dotPosition + 1, top + yOffset, 7, 5);
        });
    }
}