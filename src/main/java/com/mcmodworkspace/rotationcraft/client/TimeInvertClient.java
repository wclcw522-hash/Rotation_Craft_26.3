package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.RotationCraft;
import com.mcmodworkspace.rotationcraft.TimeInvertLogic;
import com.mcmodworkspace.rotationcraft.mixin.client.ClientInputAccessor;
import com.mcmodworkspace.rotationcraft.network.RecallInvertPayload;
import com.mcmodworkspace.rotationcraft.network.SyncInvertStatePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.GuiLayer;
import org.joml.Matrix4fc;

/**
 * <b>【逆流】客户端</b>：WASD 反转、浅蓝视野滤镜、蓝色 CD 进度遮罩、淡黄棋盘方块拼接球壳。
 *
 * <p>所有球壳几何只走 {@link RenderTypes#lightning()}（纯 POSITION_COLOR，只需
 * addVertex + setColor），绝不再碰要求 Normal/LineWidth 元素的 {@code linesTranslucent()}。</p>
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID, value = Dist.CLIENT)
public final class TimeInvertClient {

    private static final Identifier LAYER_ID =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "time_invert_hud");

    private static volatile boolean active = false;
    private static volatile Vec3 center = Vec3.ZERO;
    private static volatile double radius = 0.0D;
    private static volatile int blueCdSlot = -1;
    private static volatile long blueCdUntil = 0L;
    private static volatile long blueCdStart = 0L;
    private static volatile int blueCdTotal = 0;
    private static long clientTicks = 0L;
    /** 迷失断连哨兵：收到 blueCdSlot == -2 后 5 秒内有效；reset 不清它 */
    private static volatile long pendingLostUntilMs = 0L;

    private TimeInvertClient() {
    }

    public static void applyState(SyncInvertStatePayload p) {
        if (!p.active() && p.blueCdSlot() == -2) {
            reset();
            pendingLostUntilMs = System.currentTimeMillis() + 5000L;
            return;
        }
        active = p.active();
        center = new Vec3(p.cx(), p.cy(), p.cz());
        radius = p.radius();
        blueCdSlot = p.blueCdSlot();
        int total = p.blueCdTotal();
        blueCdTotal = total;
        blueCdUntil = clientTicks + p.blueCdTicks();
        blueCdStart = clientTicks;
    }

    /** 当前手中是否正握着蓝色 CD 槽（等待右键退出逆流的那一件） */
    public static boolean isBlueCdHand(net.minecraft.world.entity.player.Player player,
                                       net.minecraft.world.InteractionHand hand) {
        if (player == null || hand == null) {
            return false;
        }
        net.minecraft.world.item.ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty()
                && Boolean.TRUE.equals(held.get(com.mcmodworkspace.rotationcraft.ModComponents.INVERT_ACTIVE_SLOT.get()))) {
            return true;
        }
        if (!active) {
            return false;
        }
        if (hand == net.minecraft.world.InteractionHand.MAIN_HAND) {
            return blueCdSlot >= 0 && player.getInventory().getSelectedSlot() == blueCdSlot;
        }
        return hand == net.minecraft.world.InteractionHand.OFF_HAND && blueCdSlot == 40;
    }

    public static void applyRecall(RecallInvertPayload p) {
    }

    public static void reset() {
        active = false;
        center = Vec3.ZERO;
        radius = 0.0D;
        blueCdSlot = -1;
        blueCdUntil = 0L;
        blueCdStart = 0L;
        blueCdTotal = 0;
    }

    @SubscribeEvent
    public static void onClientLogout(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    public static boolean consumePendingLost() {
        if (pendingLostUntilMs > 0L) {
            boolean valid = System.currentTimeMillis() <= pendingLostUntilMs;
            pendingLostUntilMs = 0L;
            return valid;
        }
        return false;
    }

    @SubscribeEvent
    public static void onClientLogin(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) {
        reset();
        pendingLostUntilMs = 0L;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        clientTicks++;
        if (active && (Minecraft.getInstance().player == null || Minecraft.getInstance().level == null)) {
            reset();
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!active) {
            return;
        }
        if (!(event.getEntity() instanceof LocalPlayer)) {
            return;
        }
        ClientInput in = event.getInput();
        Input kp = in.keyPresses;
        in.keyPresses = new Input(
                kp.backward(), kp.forward(),
                kp.right(), kp.left(),
                kp.jump(), kp.shift(), kp.sprint());
        Vec2 mv = in.getMoveVector();
        ((ClientInputAccessor) in).rotationcraft$setMoveVector(new Vec2(-mv.x, -mv.y));
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, new InvertHud());
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        if (!active || radius <= 0.0D) {
            return;
        }
        CameraRenderState cam = event.getLevelRenderState().cameraRenderState;
        if (cam == null) {
            return;
        }
        Vec3 camPos = cam.pos;
        PoseStack ps = event.getPoseStack();
        Vec3 c = center;
        double r = radius;
        final float ox = (float) (c.x - camPos.x);
        final float oy = (float) (c.y - camPos.y);
        final float oz = (float) (c.z - camPos.z);

        final int lonSteps = 36;
        final int latSteps = 18;

        // 棋盘格淡黄方片 + 极窄亮黄拼缝 —— 全部走 lightning()（POSITION_COLOR 双面渲染）
        event.getSubmitNodeCollector().submitCustomGeometry(ps, RenderTypes.lightning(),
                (pose, vc) -> {
                    Matrix4fc mat = pose.pose();
                    // ① 棋盘格方片
                    for (int la = 0; la < latSteps; la++) {
                        double a0 = Math.PI * (la - 0.5D * latSteps) / latSteps;
                        double a1 = Math.PI * (la + 1 - 0.5D * latSteps) / latSteps;
                        double y0 = r * Math.sin(a0);
                        double y1 = r * Math.sin(a1);
                        double r0 = r * Math.cos(a0);
                        double r1 = r * Math.cos(a1);
                        for (int lo = 0; lo < lonSteps; lo++) {
                            double b0 = Math.PI * 2 * lo / lonSteps;
                            double b1 = Math.PI * 2 * (lo + 1) / lonSteps;
                            boolean even = ((la + lo) & 1) == 0;
                            float cr = 1.0F;
                            float cg = even ? 0.92F : 0.85F;
                            float cb = even ? 0.48F : 0.34F;
                            float ca = even ? 0.14F : 0.22F;
                            quad(vc, mat,
                                    ox + (float) (r0 * Math.cos(b0)), oy + (float) y0, oz + (float) (r0 * Math.sin(b0)),
                                    ox + (float) (r0 * Math.cos(b1)), oy + (float) y0, oz + (float) (r0 * Math.sin(b1)),
                                    ox + (float) (r1 * Math.cos(b1)), oy + (float) y1, oz + (float) (r1 * Math.sin(b1)),
                                    ox + (float) (r1 * Math.cos(b0)), oy + (float) y1, oz + (float) (r1 * Math.sin(b0)),
                                    cr, cg, cb, ca);
                        }
                    }
                    // ② 纬向拼缝：极窄四边形细条（宽 0.10F）
                    final double hw = 0.05D;   // 半宽 → 总宽 0.10
                    float sr = 1.0F;
                    float sg = 0.96F;
                    float sb = 0.68F;
                    float sa = 0.40F;
                    for (int la = 0; la <= latSteps; la++) {
                        double a = Math.PI * (la - 0.5D * latSteps) / latSteps;
                        double y = r * Math.sin(a);
                        double rr = r * Math.cos(a);
                        if (rr < 1.0E-4D) {
                            continue;
                        }
                        for (int lo = 0; lo < lonSteps; lo++) {
                            double b0 = Math.PI * 2 * lo / lonSteps;
                            double b1 = Math.PI * 2 * (lo + 1) / lonSteps;
                            double rIn = Math.max(0.0D, rr - hw);
                            double rOut = rr + hw;
                            quad(vc, mat,
                                    ox + (float) (rIn * Math.cos(b0)), oy + (float) y, oz + (float) (rIn * Math.sin(b0)),
                                    ox + (float) (rIn * Math.cos(b1)), oy + (float) y, oz + (float) (rIn * Math.sin(b1)),
                                    ox + (float) (rOut * Math.cos(b1)), oy + (float) y, oz + (float) (rOut * Math.sin(b1)),
                                    ox + (float) (rOut * Math.cos(b0)), oy + (float) y, oz + (float) (rOut * Math.sin(b0)),
                                    sr, sg, sb, sa);
                        }
                    }
                    // ③ 经向拼缝：沿经线两侧各偏 0.05 的细长四边形
                    for (int lo = 0; lo <= lonSteps; lo += 2) {
                        double b = Math.PI * 2 * lo / lonSteps;
                        double tx = -Math.sin(b);
                        double tz = Math.cos(b);
                        for (int la = 0; la < latSteps; la++) {
                            double a0 = Math.PI * (la - 0.5D * latSteps) / latSteps;
                            double a1 = Math.PI * (la + 1 - 0.5D * latSteps) / latSteps;
                            double y0 = r * Math.sin(a0);
                            double y1 = r * Math.sin(a1);
                            double rr0 = r * Math.cos(a0);
                            double rr1 = r * Math.cos(a1);
                            float px0 = (float) (rr0 * Math.cos(b));
                            float pz0 = (float) (rr0 * Math.sin(b));
                            float px1 = (float) (rr1 * Math.cos(b));
                            float pz1 = (float) (rr1 * Math.sin(b));
                            float dx = (float) (tx * hw);
                            float dz = (float) (tz * hw);
                            quad(vc, mat,
                                    ox + px0 + dx, oy + (float) y0, oz + pz0 + dz,
                                    ox + px0 - dx, oy + (float) y0, oz + pz0 - dz,
                                    ox + px1 - dx, oy + (float) y1, oz + pz1 - dz,
                                    ox + px1 + dx, oy + (float) y1, oz + pz1 + dz,
                                    sr, sg, sb, sa);
                        }
                    }
                });
    }

    private static void quad(VertexConsumer vc, Matrix4fc mat,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        vertex(mat, vc, x0, y0, z0, r, g, b, a);
        vertex(mat, vc, x1, y1, z1, r, g, b, a);
        vertex(mat, vc, x2, y2, z2, r, g, b, a);
        vertex(mat, vc, x3, y3, z3, r, g, b, a);
    }

    private static void vertex(Matrix4fc mat, VertexConsumer vc,
                               float x, float y, float z, float r, float g, float b, float a) {
        vc.addVertex(mat, x, y, z);
        vc.setColor(r, g, b, a);
    }

    /** 浅蓝滤镜 + 蓝色 CD 进度遮罩（16×16 内框，快捷栏 / 副手 40 按主手自动左右） */
    private static final class InvertHud implements GuiLayer {
        @Override
        public void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
            Minecraft mc = Minecraft.getInstance();
            if (!active || mc.player == null || mc.gui.hud.isHidden()) {
                return;
            }
            int w = mc.getWindow().getGuiScaledWidth();
            int h = mc.getWindow().getGuiScaledHeight();
            graphics.fill(0, 0, w, h, 0x3311BBFF);
            if ((blueCdSlot == 40 || (blueCdSlot >= 0 && blueCdSlot <= 8)) && clientTicks < blueCdUntil) {
                int remaining = (int) Math.max(0L, blueCdUntil - clientTicks);
                double frac = TimeInvertLogic.blueCdHeightFraction(remaining, blueCdTotal);
                if (frac > 0.0D) {
                    int x;
                    if (blueCdSlot == 40) {
                        if (mc.player.getMainArm() == HumanoidArm.RIGHT) {
                            x = w / 2 - 91 - 29 + 3;
                        } else {
                            x = w / 2 + 91 + 3;
                        }
                    } else {
                        x = w / 2 - 88 + blueCdSlot * 20;
                    }
                    int y = h - 19;
                    int filled = Math.max(1, (int) Math.round(16 * frac));
                    int top = y + 16 - filled;
                    graphics.fill(x, top, x + 16, y + 16, 0x9938B6FF);
                }
            }
        }
    }
}
