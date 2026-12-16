package com.mcmodworkspace.rotationcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * <b>3D 锁链连接渲染器</b>（作者 2026-12-16 指定）——
 * 模拟原版拴绳（连接两个物体）的形态，用原版铁链贴图
 * （{@code minecraft:textures/block/iron_chain.png}）画出「一环扣一环」的
 * 3D 十字交叉立体锁链。
 *
 * <h2>怎么用</h2>
 * <pre>
 * ChainLinkRenderer.submit(poseStack, collector, leashState);
 * </pre>
 * <p>直接收原版 {@link EntityRenderState.LeashState} —— 与 {@code collector.submitLeash}
 * 完全互换的入口，流星锤（{@link FlailHeadRenderer}）与任何后续需要「锁链连接两物体」的
 * 场景都可一键复用。</p>
 *
 * <h2>几何口径（照原版 {@code template_chain.json}）</h2>
 * <ul>
 *   <li>总宽 3 像素 = 0.1875 格（半宽 {@link #HALF_WIDTH}）；</li>
 *   <li>两个平面成 90° 十字交叉：平面 A 沿 uAxis 展开（u ∈ [0, 3/16]），
 *       平面 B 沿 vAxis 展开（u ∈ [3/16, 6/16]）；</li>
 *   <li>沿曲线用平行标架传输（uAxis 减去在切向上的投影再归一化），
 *       整条锁链平滑衔接、不会在垂直或大幅甩动时突然翻转 180°；</li>
 *   <li>V 坐标按弧长走：每 1.0 格弧长走完铁链贴图一个完整的 16 像素纵向周期，
 *       跨过 1.0 自动拆段 —— 任何长度下锁链环的比例都不拉伸；</li>
 *   <li>光照沿 t 在两端采样之间插值（与原版 {@code LeashFeatureRenderer} 完全一致）。</li>
 * </ul>
 */
public final class ChainLinkRenderer {

    /** 原版铁链贴图 */
    public static final Identifier IRON_CHAIN_TEXTURE =
            Identifier.withDefaultNamespace("textures/block/iron_chain.png");

    /** 半宽 = 1.5 / 16（总宽 3 像素 = 0.1875 格，与原版 template_chain.json 一致） */
    private static final float HALF_WIDTH = 1.5F / 16.0F;

    /** 平面 A 的 u 区间 [0, 3/16]；平面 B 的 u 区间 [3/16, 6/16]（十字交叉） */
    private static final float U_A_MIN = 0.0F;
    private static final float U_A_MAX = 3.0F / 16.0F;
    private static final float U_B_MIN = 3.0F / 16.0F;
    private static final float U_B_MAX = 6.0F / 16.0F;

    /** 长度/归一化下限：低于它就不画/退化处理 */
    private static final float EPS = 1.0E-4F;

    /** 每线程复用的采样点缓冲（steps ≤ 48 → 49 个点；px/py/pz 三段）—— 每帧 0 数组分配（作者 2026-12-16） */
    private static final ThreadLocal<float[][]> POINT_BUFFERS =
            ThreadLocal.withInitial(() -> new float[][] {
                    new float[49], new float[49], new float[49]
            });

    /** 每线程复用的正交基向量（uAxis / vAxis）—— 每帧 0 Vector3f 分配（作者 2026-12-16） */
    private static final ThreadLocal<Vector3f[]> AXIS_BUFFERS =
            ThreadLocal.withInitial(() -> new Vector3f[] {
                    new Vector3f(), new Vector3f()
            });

    private ChainLinkRenderer() {
    }

    /**
     * 提交一段锁链连接。
     *
     * @param poseStack 当前实体的 pose（原点是实体渲染位置）
     * @param collector 提交收集器
     * @param state     原版 LeashState（start/end 世界坐标 + offset + 两端光照 + slack）
     */
    public static void submit(PoseStack poseStack, SubmitNodeCollector collector,
                              EntityRenderState.LeashState state) {
        if (state == null || state.start == null || state.end == null) {
            return;
        }
        final float dx = (float) (state.end.x - state.start.x);
        final float dy = (float) (state.end.y - state.start.y);
        final float dz = (float) (state.end.z - state.start.z);
        final float ox = (state.offset != null) ? (float) state.offset.x : 0.0F;
        final float oy = (state.offset != null) ? (float) state.offset.y : 0.0F;
        final float oz = (state.offset != null) ? (float) state.offset.z : 0.0F;
        final float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < EPS) {
            return;
        }

        // 分段数自适应：长距离更平滑、短距离不过度细分
        final int steps = Mth.clamp((int) Math.ceil(len * 4.0F), 16, 48);

        // ===== 采样点 P[i]（含 t=i/steps 与两端光照）=====
        final float[][] pointBuffers = POINT_BUFFERS.get();
        final float[] px = pointBuffers[0];
        final float[] py = pointBuffers[1];
        final float[] pz = pointBuffers[2];

        // 松弛时的自然悬垂下沉：|dy| 小时原版公式退化成直线，补一点克制的重力弧
        final float extraSagScale = Math.min(0.25F, len * 0.04F) * 4.0F;

        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            px[i] = ox + dx * t;
            pz[i] = oz + dz * t;
            if (!state.slack) {
                py[i] = oy + dy * t;
            } else {
                float baseY = (dy > 0.0F)
                        ? (dy * t * t)
                        : (dy - dy * (1.0F - t) * (1.0F - t));
                float extraSag = extraSagScale * t * (1.0F - t);
                py[i] = oy + baseY - extraSag;
            }
        }

        final RenderType type = RenderTypes.entityCutout(IRON_CHAIN_TEXTURE);
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            // ===== 平行标架传输：uAxis / vAxis 沿曲线平滑衔接，无突然翻转 =====
            final Vector3f[] axes = AXIS_BUFFERS.get();
            final Vector3f uAxis = axes[0];
            final Vector3f vAxis = axes[1];
            boolean hasAxis = false;

            float accum = 0.0F;

            for (int k = 0; k < steps; k++) {
                float tx = px[k + 1] - px[k];
                float ty = py[k + 1] - py[k];
                float tz = pz[k + 1] - pz[k];
                float segLen = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
                if (segLen < EPS) {
                    continue;
                }
                // 切向归一化
                tx /= segLen;
                ty /= segLen;
                tz /= segLen;

                if (!hasAxis) {
                    // 第 0 段：参考轴（切向不接近竖直就用 +Y，否则用 +X）
                    float rx = 0.0F, ry = 1.0F, rz = 0.0F;
                    if (Math.abs(ty) >= 0.99F) {
                        rx = 1.0F;
                        ry = 0.0F;
                        rz = 0.0F;
                    }
                    // uAxis = normalize(T × ref)
                    float ux = ty * rz - tz * ry;
                    float uy = tz * rx - tx * rz;
                    float uz = tx * ry - ty * rx;
                    float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
                    if (ul < EPS) {
                        ux = 1.0F;
                        uy = 0.0F;
                        uz = 0.0F;
                        ul = 1.0F;
                    }
                    uAxis.set(ux / ul, uy / ul, uz / ul);
                    hasAxis = true;
                } else {
                    // 平行标架传输：uAxis 减去在 T 上的投影再归一化
                    float dot = uAxis.x * tx + uAxis.y * ty + uAxis.z * tz;
                    float ux = uAxis.x - dot * tx;
                    float uy = uAxis.y - dot * ty;
                    float uz = uAxis.z - dot * tz;
                    float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
                    if (ul < EPS) {
                        // 退化：回退参考轴重新叉乘
                        float rx = 0.0F, ry = 1.0F, rz = 0.0F;
                        if (Math.abs(ty) >= 0.99F) {
                            rx = 1.0F;
                            ry = 0.0F;
                            rz = 0.0F;
                        }
                        ux = ty * rz - tz * ry;
                        uy = tz * rx - tx * rz;
                        uz = tx * ry - ty * rx;
                        ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
                        if (ul < EPS) {
                            ux = 1.0F;
                            uy = 0.0F;
                            uz = 0.0F;
                            ul = 1.0F;
                        }
                    }
                    uAxis.set(ux / ul, uy / ul, uz / ul);
                }

                // vAxis = normalize(T × uAxis)
                float vx = ty * uAxis.z - tz * uAxis.y;
                float vy = tz * uAxis.x - tx * uAxis.z;
                float vz = tx * uAxis.y - ty * uAxis.x;
                float vl = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
                if (vl < EPS) {
                    continue;
                }
                vAxis.set(vx / vl, vy / vl, vz / vl);

                // ===== 弧长比例 V —— 跨 1.0 自动拆段（彻底杜绝锁链拉伸） =====
                float vStart = accum - (float) Math.floor(accum);
                float remaining = segLen;
                float consumed = 0.0F;

                while (remaining > 1.0E-5F) {
                    float take = Math.min(remaining, 1.0F - vStart);
                    if (take <= 1.0E-6F) {
                        vStart = 0.0F;
                        continue;
                    }
                    float f0 = consumed / segLen;
                    float f1 = (consumed + take) / segLen;

                    float q0x = px[k] + (px[k + 1] - px[k]) * f0;
                    float q0y = py[k] + (py[k + 1] - py[k]) * f0;
                    float q0z = pz[k] + (pz[k + 1] - pz[k]) * f0;
                    float q1x = px[k] + (px[k + 1] - px[k]) * f1;
                    float q1y = py[k] + (py[k + 1] - py[k]) * f1;
                    float q1z = pz[k] + (pz[k + 1] - pz[k]) * f1;

                    // 光照沿全局 t 插值（与原版 LeashFeatureRenderer 一致）
                    float tg0 = (k + f0) / (float) steps;
                    float tg1 = (k + f1) / (float) steps;
                    int l0 = LightCoordsUtil.pack(
                            (int) Mth.lerp(tg0, state.startBlockLight, state.endBlockLight),
                            (int) Mth.lerp(tg0, state.startSkyLight, state.endSkyLight));
                    int l1 = LightCoordsUtil.pack(
                            (int) Mth.lerp(tg1, state.startBlockLight, state.endBlockLight),
                            (int) Mth.lerp(tg1, state.startSkyLight, state.endSkyLight));

                    float v0 = vStart;
                    float v1 = vStart + take;

                    // 平面 A（沿 uAxis 展开，u∈[0,3/16]，法线 ±vAxis）
                    submitQuad(buffer, pose, q0x, q0y, q0z, q1x, q1y, q1z,
                            uAxis, vAxis, U_A_MIN, U_A_MAX, v0, v1, l0, l1);
                    // 平面 B（沿 vAxis 展开，u∈[3/16,6/16]，法线 ±uAxis）
                    submitQuad(buffer, pose, q0x, q0y, q0z, q1x, q1y, q1z,
                            vAxis, uAxis, U_B_MIN, U_B_MAX, v0, v1, l0, l1);

                    accum += take;
                    remaining -= take;
                    consumed += take;
                    vStart += take;
                    if (vStart >= 1.0F) {
                        vStart -= 1.0F;
                    }
                }
            }
        });
    }

    /**
     * 提交一个截面四边形（正反双面各 4 顶点 —— 任意手性/视角下两面都可见）。
     *
     * @param spreadAxis 该平面沿之展开的轴（宽度方向，±HALF_WIDTH）
     * @param normalAxis 该平面的面法线轴（与 spreadAxis、切向都垂直）
     */
    private static void submitQuad(VertexConsumer buffer, PoseStack.Pose pose,
                                   float q0x, float q0y, float q0z,
                                   float q1x, float q1y, float q1z,
                                   Vector3f spreadAxis, Vector3f normalAxis,
                                   float uMin, float uMax, float v0, float v1,
                                   int light0, int light1) {
        float sx = spreadAxis.x * HALF_WIDTH;
        float sy = spreadAxis.y * HALF_WIDTH;
        float sz = spreadAxis.z * HALF_WIDTH;

        float ox = q0x - sx, oy = q0y - sy, oz = q0z - sz;
        float px = q0x + sx, py = q0y + sy, pz = q0z + sz;
        float qx = q1x + sx, qy = q1y + sy, qz = q1z + sz;
        float rx = q1x - sx, ry = q1y - sy, rz = q1z - sz;

        // 正面
        vertex(buffer, pose, ox, oy, oz, uMin, v0, normalAxis, light0, false);
        vertex(buffer, pose, px, py, pz, uMax, v0, normalAxis, light0, false);
        vertex(buffer, pose, qx, qy, qz, uMax, v1, normalAxis, light1, false);
        vertex(buffer, pose, rx, ry, rz, uMin, v1, normalAxis, light1, false);
        // 背面（顶点倒序 + 法线反向）
        vertex(buffer, pose, rx, ry, rz, uMin, v1, normalAxis, light1, true);
        vertex(buffer, pose, qx, qy, qz, uMax, v1, normalAxis, light1, true);
        vertex(buffer, pose, px, py, pz, uMax, v0, normalAxis, light0, true);
        vertex(buffer, pose, ox, oy, oz, uMin, v0, normalAxis, light0, true);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose,
                               float x, float y, float z, float u, float v,
                               Vector3f normal, int light, boolean flip) {
        float nx = flip ? -normal.x : normal.x;
        float ny = flip ? -normal.y : normal.y;
        float nz = flip ? -normal.z : normal.z;
        buffer.addVertex(pose, x, y, z)
                .setColor(0xFFFFFFFF)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}