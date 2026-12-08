package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.entity.ShockArcEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4fc;

import java.util.Random;

/**
 * <b>【电击x】弹射闪电链的电弧渲染</b>（作者 2026-12-20）。
 *
 * <h2>画法：照原版 {@code LightningBoltRenderer}，但直径减半</h2>
 * <p>通道完全一致 —— {@code collector.submitCustomGeometry(poseStack, RenderTypes.lightning(), ...)}，
 * 所以在光照 / 混合 / 深度上和原版闪电一模一样。差别只有两处：</p>
 * <ul>
 *   <li><b>主轴沿「起点 → 终点」连线</b>（原版只能垂直下落）；</li>
 *   <li><b>半宽取原版的一半</b>：原版是 {@code 0.1F + layer * 0.2F}，这里
 *       {@code 0.05F + layer * 0.10F}，4 层仍然保留 —— 精确 0.5×。</li>
 * </ul>
 * <p>颜色沿用原版 {@code (0.45, 0.45, 0.5, 0.3)}。</p>
 *
 * <h2>为什么要自己建正交基</h2>
 * <p>原版闪电永远竖直，所以它可以把「宽度」直接画在世界 XZ 平面上。
 * 我们这条电弧<b>方向任意</b>，必须先在垂直于主轴的平面里取一对基向量
 * {@code (right, up)}，抖动和方柱的四个角都在这对基上算，否则电弧会随方向「压扁」。</p>
 *
 * <h2>锯齿怎么来的</h2>
 * <p>两端点<b>严格锁死</b>在真实位置（否则电弧会脱离目标），中间 {@code segments-1} 个节点
 * 按种子在 {@code (right, up)} 平面内偏移 ±0.16 格。种子每 2 刻换一次 ⇒ 看起来像原版那样跳动。</p>
 */
public class ShockArcRenderer extends EntityRenderer<ShockArcEntity, ShockArcRenderState> {

    /** 原版闪电的颜色 */
    private static final float BOLT_RED = 0.45F;
    private static final float BOLT_GREEN = 0.45F;
    private static final float BOLT_BLUE = 0.5F;
    private static final float BOLT_ALPHA = 0.3F;

    /** 层数 —— 与 原版一致 */
    private static final int LAYER_COUNT = 4;

    /** 中间节点在 (right, up) 平面内的最大偏移 */
    private static final float JITTER = 0.16F;

    public ShockArcRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ShockArcRenderState createRenderState() {
        return new ShockArcRenderState();
    }

    @Override
    public void extractRenderState(ShockArcEntity entity, ShockArcRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.endOffset = entity.endOffset();
        state.seed = entity.seed();
    }

    /**
     * 剔除盒必须<b>同时覆盖起点和终点</b>并外扩 1 格。
     *
     * <p>{@code EntityRenderState} 默认的盒子是按实体自己的 0.1×0.1 判定箱算的 ——
     * 电弧能拉出 3.5 格，用那个盒子会在很多角度看过去「整条电弧突然消失」。</p>
     */
    @Override
    protected AABB getBoundingBoxForCulling(ShockArcEntity entity, float partialTick) {
        Vec3 start = entity.position();
        Vec3 end = start.add(entity.endOffset());
        return new AABB(start, end).inflate(1.0D);
    }

    @Override
    public void submit(ShockArcRenderState state, PoseStack poseStack,
                       SubmitNodeCollector collector, CameraRenderState cameraState) {
        Vec3 delta = state.endOffset;
        double length = delta.length();
        if (length < 1.0E-4D) {
            return;
        }
        Vec3 dir = delta.normalize();
        // 主轴接近竖直时不能拿 Y 轴当参考（叉积会退化），换 X 轴
        Vec3 reference = Math.abs(dir.y) > 0.99D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = dir.cross(reference).normalize();
        Vec3 up = right.cross(dir).normalize();

        int segments = Mth.clamp((int) Math.ceil(length * 2.5D), 4, 12);

        // ⚠️ 用纯 JDK 的 Random（不依赖任何 MC 随机源 API），同一种子必得同一形状
        Random rnd = new Random(state.seed);
        float[] offRight = new float[segments + 1];
        float[] offUp = new float[segments + 1];
        for (int i = 1; i < segments; i++) {
            offRight[i] = (rnd.nextFloat() - 0.5F) * 2.0F * JITTER;
            offUp[i] = (rnd.nextFloat() - 0.5F) * 2.0F * JITTER;
        }
        // 两端严格锁死在真实位置（offRight/offUp 首尾都是 0）

        // 先把节点坐标算出来，避免在 lambda 里反复做 Vec3 运算
        Vec3[] nodes = new Vec3[segments + 1];
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            nodes[i] = delta.scale(t)
                    .add(right.scale(offRight[i]))
                    .add(up.scale(offUp[i]));
        }

        collector.submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, consumer) -> {
            Matrix4fc mat = pose.pose();
            for (int layer = 0; layer < LAYER_COUNT; layer++) {
                // 原版是 0.1F + layer * 0.2F，这里精确取一半
                float halfWidth = 0.05F + layer * 0.10F;
                for (int i = 0; i < segments; i++) {
                    drawFrustum(mat, consumer, nodes[i], nodes[i + 1], right, up, halfWidth);
                }
            }
        });
    }

    /**
     * 画一段「方柱」：4 个侧面，每个侧面一个 quad。
     *
     * <p>两端的截面各自用 {@code (right, up)} 基取 4 个角，
     * 侧面就是「这一端的第 i 个角 → 这一端的第 i+1 个角 → 那一端的第 i+1 个角 → 那一端的第 i 个角」。</p>
     */
    private static void drawFrustum(Matrix4fc mat, VertexConsumer vc,
                                    Vec3 a, Vec3 b, Vec3 right, Vec3 up, float halfWidth) {
        Vec3 r = right.scale(halfWidth);
        Vec3 u = up.scale(halfWidth);
        // 4 个角（顺序绕一圈，保证相邻角共享一条边）
        Vec3[] aCorner = {
                a.add(r).add(u),
                a.subtract(r).add(u),
                a.subtract(r).subtract(u),
                a.add(r).subtract(u)
        };
        Vec3[] bCorner = {
                b.add(r).add(u),
                b.subtract(r).add(u),
                b.subtract(r).subtract(u),
                b.add(r).subtract(u)
        };
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            vertex(mat, vc, aCorner[i]);
            vertex(mat, vc, aCorner[j]);
            vertex(mat, vc, bCorner[j]);
            vertex(mat, vc, bCorner[i]);
        }
    }

    private static void vertex(Matrix4fc mat, VertexConsumer vc, Vec3 p) {
        vc.addVertex(mat, (float) p.x, (float) p.y, (float) p.z);
        vc.setColor(BOLT_RED, BOLT_GREEN, BOLT_BLUE, BOLT_ALPHA);
    }
}
