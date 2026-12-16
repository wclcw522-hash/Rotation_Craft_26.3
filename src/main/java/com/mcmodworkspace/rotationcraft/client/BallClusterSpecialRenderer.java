package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.BallClusterContents;
import com.mcmodworkspace.rotationcraft.BallClusterItem;
import com.mcmodworkspace.rotationcraft.RotationCraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/**
 * <b>球堆的图标 = 里面那颗球的图标</b>（作者 2026-10-15 指定的效果）。
 *
 * <h2>为什么不能用 json 解决</h2>
 * <p>26.2 的物品模型是数据驱动的，但 {@code minecraft:item/generated} 只能挂<b>一张固定贴图</b>。
 * 球堆需要「打开它才知道画什么」—— 里面的球是 {@code BALL_CLUSTER} 组件的一部分，
 * 属于<b>运行期数据</b>，静态 json 读不到。所以走 {@code minecraft:special} + Java 渲染器。</p>
 *
 * <h2>★★ 画法：**完全照 {@code ComboChargeBallRenderer}**（作者指定的方向）</h2>
 *
 * <p>之前几版我都在用 {@code ItemStackRenderState}（想着「组合球的 composite 模型它自己能处理」），
 * 结果一路踩坑：display context 变换、extents 口径、居中位移……推了五六轮全错。
 * 作者一句话点中了要害：<b>「你当时做组合球咋渲染的现在学一下」</b>。</p>
 *
 * <p>上膛那颗球的渲染器（一直显示正常）的做法是：</p>
 * <ul>
 *   <li><b>不碰 {@code ItemStackRenderState}</b> —— 也就没有 display context 那一层未知数</li>
 *   <li>自己读贴图，然后 <b>{@code submitCustomGeometry} 手写顶点</b></li>
 *   <li>{@code submit} 里 {@code pushPose → scale(1/16) → 提交 0..16 的顶点 → popPose}</li>
 *   <li>{@code getExtents} 报 <b>0..1</b>（= 几何在 pose 空间里的实际范围）</li>
 * </ul>
 *
 * <p>本类现在与它<b>逐字对齐</b>（常量、顶点顺序、UV 约定、包围盒口径全部照抄），
 * **唯一的差别是「画哪张图」**：它画合成出来的弩上那颗球，我画壳里那颗球的贴图。</p>
 *
 * <h2>贴图怎么找</h2>
 * <p>约定：<b>{@code rotation_craft:textures/item/<物品路径>.png}</b>。
 * 查过 {@code models/item/*.json} —— 木球 / 铁球 / 圆石球 / 钻石球…… 全是
 * {@code item/generated} + {@code layer0: rotation_craft:item/<同名>}，一一对应。</p>
 *
 * <p>⚠️ <b>组合球（{@code combo_ball}）没有单一贴图</b> —— 它是 {@code composite} +
 * 四个 {@code select}（按 {@code combo_slot_N} 组件选 {@code combo_piece_<来源>_<象限>}）
 * 拼出来的，所以这里查不到时返回 {@code null}（不画）。球堆里出现组合球是少数情况；
 * 要支持它得把象限合成也搬过来，那部分在 {@code ComboChargeBallRenderer} 里已有现成实现。</p>
 */
public class BallClusterSpecialRenderer implements SpecialModelRenderer<BallClusterSpecialRenderer.RenderKey> {

    /**
     * <b>渲染参数</b>（不可变值语义 record —— 作者 2026-12-16）。
     *
     * <p>原来 {@code extractArgument} 返回 {@code ItemStack} 副本：{@code ItemStack} 没有重写
     * equals/hashCode，MC 26.3 的 {@code GuiItemAtlas} 物品图集缓存键靠它比较 → 命中率 0%，
     * 每帧对所有球堆重复离屏 3D 渲染并刷爆图集。换成这个 record 后同类球堆共享同一个缓存槽位。</p>
     *
     * @param texture     球堆图标用的贴图 id
     * @param chargeStep  蓄力进度量化档位 0..20（非蓄力恒 0，包括所有背包/GUI 槽位）
     */
    public record RenderKey(Identifier texture, int chargeStep) {
    }

    // ===== 与 ComboChargeBallRenderer 逐字一致的几何常量 =====

    /** 模型空间 1 单位 = 1/16 格；提交前统一乘它 */
    private static final float MODEL_SCALE = 1.0F / 16.0F;

    /** 贴片在模型空间的范围（原版 {@code item/generated} 就是 0..16） */
    private static final float MIN = 0.0F;
    private static final float MAX = 16.0F;

    /** 正 / 背面所在的 z（照原版 {@code ItemModelGenerator}：from z=7.5、to z=8.5） */
    private static final float PLANE_Z_FRONT = 8.5F;
    private static final float PLANE_Z_BACK = 7.5F;

    /**
     * 组合球合成结果的缓存 —— 象限组合 → 注册好的动态纹理 id。
     *
     * <p>封顶淘汰最久没用的那张：一张 16×16 的图只有 1 KB，真正要节制的是
     * 注册进纹理管理器的 {@code DynamicTexture} 条目数（与弩那边同一个理由）。</p>
     */
    private static final java.util.Map<net.minecraft.world.item.Item, java.util.Optional<Identifier>> ITEM_TEXTURES =
            new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * <b>贴图像素缓存</b>（作者 2026-12-06，为球堆的 1 像素厚度服务）。
     *
     * <p>{@link ComboChargeBallRenderer#drawSideFaces} 要逐像素判断「这一格不透明吗」，
     * 所以必须有 {@code NativeImage}。每帧重读贴图太浪费，这里缓存起来。</p>
     *
     * <p>⚠️ 自己 {@code readTexture} 出来的那份要负责 {@code close}（见 {@link #clearCache}）；
     * 组合球那一份是 {@code DynamicTexture} 共享持有的，<b>绝不能 close</b>。</p>
     */
    private static final java.util.Map<Identifier, com.mojang.blaze3d.platform.NativeImage> PIXELS =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** 组合球合成图的像素（与 COMBO_TEXTURES 同 key，由 {@link #composedComboTexture} 填入） */
    private static final java.util.Map<Identifier, com.mojang.blaze3d.platform.NativeImage> COMBO_PIXELS =
            new java.util.concurrent.ConcurrentHashMap<>();

    private static final java.util.Map<String, Identifier> COMBO_TEXTURES =
            java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(16, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<String, Identifier> eldest) {
                    if (size() > 64) {
                        releaseTexture(eldest.getValue());
                        // NativeImage 也要一并丢（作者 2026-12-07）——
                        // 只 release 纹理不同步清像素表的话，那张图会一直挂在 COMBO_PIXELS 里。
                        releasePixelsById(COMBO_PIXELS, eldest.getValue());
                        ComboChargeBallRenderer.invalidateSideFaceCache(eldest.getValue());   // 清侧壁缓存（作者 2026-12-16）
                        return true;
                    }
                    return false;
                }
            });

    private static void releaseTexture(Identifier id) {
        if (id == null) {
            return;
        }
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc != null) {
            mc.getTextureManager().release(id);
        }
    }

    public static void clearCache() {
        ITEM_TEXTURES.clear();
        synchronized (COMBO_TEXTURES) {
            for (Identifier id : COMBO_TEXTURES.values()) {
                releaseTexture(id);
            }
            COMBO_TEXTURES.clear();
        }
        // ⚠️ 这两张 NativeImage 表是**原生内存**（作者 2026-12-07 修）——
        //    Graphics 纹理 release 只是断开引用，NativeImage 自己得 close，
        //    否则每次资源重载都会漏掉几十 MB 的堆外内存，重载几次就 OOM。
        releasePixels(PIXELS);
        releasePixels(COMBO_PIXELS);
        ComboChargeBallRenderer.clearSideFaceCache();   // 侧壁网格缓存同清（作者 2026-12-16）
    }

    /** 逐个 close 后清空一张 NativeImage 表（clearCache 用） */
    private static void releasePixels(java.util.Map<Identifier, com.mojang.blaze3d.platform.NativeImage> map) {
        if (map == null || map.isEmpty()) {
            return;
        }
        synchronized (map) {
            for (com.mojang.blaze3d.platform.NativeImage image : map.values()) {
                if (image != null) {
                    try {
                        image.close();
                    } catch (Throwable ignored) {
                        // 已经被别的路径关掉了 —— 忽略即可，不能让它中断整轮清理
                    }
                }
            }
            map.clear();
        }
    }

    /** 按纹理 id 释放单张 NativeImage（LRU 淘汰用） */
    private static void releasePixelsById(
            java.util.Map<Identifier, com.mojang.blaze3d.platform.NativeImage> map, Identifier id) {
        if (map == null || id == null) {
            return;
        }
        com.mojang.blaze3d.platform.NativeImage image;
        synchronized (map) {
            image = map.remove(id);
        }
        if (image != null) {
            try {
                image.close();
            } catch (Throwable ignored) {
                // 已关闭 —— 忽略
            }
        }
    }

    @Override
    public @org.jspecify.annotations.Nullable RenderKey extractArgument(ItemStack shell) {
        BallClusterContents contents = BallClusterItem.contents(shell);
        if (contents.isEmpty()) {
            return null;
        }
        // icon 从 1.1.0.0 起就存着「壳里那颗球」—— 它就是本渲染器的全部输入。
        // 只做只读查询，不 copy（ItemStack 无值语义 equals — 见 RenderKey 的说明）。
        ItemStack inner = contents.icon().isEmpty() ? contents.lowest() : contents.icon();
        if (inner.isEmpty()) {
            return null;
        }
        Identifier texture = textureFor(inner);
        if (texture == null) {
            return null;   // 既不是普通球、也合成不出组合球 → 不画
        }
        float charge = chargeProgress(inner);
        int chargeStep = (charge <= 0.0F) ? 0 : Math.max(1, Math.min(20, Math.round(charge * 20.0F)));
        return new RenderKey(texture, chargeStep);
    }

    @Override
    public void submit(RenderKey key, PoseStack poseStack, SubmitNodeCollector collector,
                       int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor) {
        if (key == null || key.texture() == null) {
            return;
        }
        float charge = key.chargeStep() / 20.0F;

        poseStack.pushPose();
        try {
            // ★ 与 ComboChargeBallRenderer 完全同一个手法：先在**模型空间**里摆顶点（0..16），
            //   提交前统一乘 1/16 —— 于是屏幕上几何正好 0..1（= 1 格），不需要任何离心位移。
            poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);

            // 蓄力表现：球随蓄力变大（作者 2026-10-15：「按住右键还是不显示蓄力」）
            if (charge > 0.0F) {
                float s = 1.0F + 0.35F * charge;
                // ⚠️ 必须绕模型中心 (8,8,8) 缩放 —— 直接 scale 是以原点为心的，
                //    放大时球会整体往右下漂（作者 2026-12-06 要求以中心缩放）。
                poseStack.translate(8.0F, 8.0F, 8.0F);
                poseStack.scale(s, s, s);
                poseStack.translate(-8.0F, -8.0F, -8.0F);
            }

            drawQuad(poseStack, collector, key.texture(), lightCoords, overlayCoords);
        } finally {
            poseStack.popPose();
        }
    }

    /**
     * 把「壳里那颗球」的贴图 id 找出来。
     *
     * <p>两条路：</p>
     * <ul>
     *   <li><b>普通球</b> —— 按<b>物品自身的命名空间</b>拼
     *       {@code <namespace>:textures/item/<path>.png}，再查一次资源是否存在：
     *       本模组的球走 {@code rotation_craft:...}；<b>原版球</b>
     *       （{@code minecraft:slime_ball} / {@code minecraft:ender_pearl} /
     *       {@code minecraft:snowball}）走 {@code minecraft:...}；
     *       别的模组的球走它们自己的命名空间 —— 都不需要额外登记。</li>
     *   <li><b>组合球</b> —— 没有单一贴图，见 {@link #composedComboTexture}</li>
     * </ul>
     *
     * <h2>为什么不再限定 {@code rotation_craft} 命名空间（作者 2026-12-05）</h2>
     * <p>原来这里有一句「不是本模组命名空间就直接返回 empty」——
     * 后果是<b>粘液球的球堆在物品栏里什么图标都不画</b>，因为它叫
     * {@code minecraft:slime_ball}，被那句挡在门外。</p>
     *
     * <p>改成「按物品自己的命名空间拼，再问资源管理器有没有」之后，
     * 命名空间这一层筛选换成了「资源存在性」这一层筛选 ——
     * 原版球、其它模组的球只要有标准 {@code textures/item/<path>.png} 就能显示；
     * 确实没有贴图的（例如某些用自定义模型渲染的物品）仍然安静地不画，不会崩。</p>
     *
     * @return 找不到时返回 {@code null}（调用方不画）
     */
    private static Identifier textureFor(ItemStack ball) {
        if (ball.is(com.mcmodworkspace.rotationcraft.ModItems.COMBO_BALL.get())) {
            return composedComboTexture(ball);
        }
        return ITEM_TEXTURES.computeIfAbsent(ball.getItem(), item -> {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            // 按物品**自己的**命名空间拼 —— minecraft 的球（粘液球/末影珍珠/雪球）也走这条，不再被拦
            Identifier texture = Identifier.fromNamespaceAndPath(id.getNamespace(),
                    "textures/item/" + id.getPath() + ".png");
            if (net.minecraft.client.Minecraft.getInstance().getResourceManager()
                    .getResource(texture).isEmpty()) {
                return java.util.Optional.empty();
            }
            return java.util.Optional.of(texture);
        }).orElse(null);
    }

    /**
     * <b>组合球的图标</b> —— 四个象限各取一张贴图叠起来。
     *
     * <h2>为什么不能按普通球那样找一张图</h2>
     * <p>组合球没有单一贴图：它的物品模型是 {@code composite} + 四个 {@code select}
     * （按 {@code combo_slot_1..4} 组件选 {@code combo_piece_<来源>_<象限>} 模型），
     * 而那些 {@code combo_piece} 模型指向的是 <b>{@code <球名>_quarter_<1..4>.png}</b>
     * —— 查过 {@code models/item/combo_piece_*.json} 确认的
     * （例如 {@code combo_piece_0_1.json} 的 layer0 是 {@code rotation_craft:item/wooden_ball_quarter_1}）。</p>
     *
     * <p>{@code combo_slot_N} 里存的下标正好是 {@link BallFragments#sources()} 里的位置，
     * 所以「象限 → 来源球 → 那张 quadrant 贴图」是一条直线。</p>
     *
     * <h2>缓存</h2>
     * <p>按象限组合缓存（与弩那边同一个思路）：一张 16×16 只有 1 KB，
     * 真正要节制的是注册进纹理管理器的 {@code DynamicTexture} 条目数，所以封顶。</p>
     */
    private static Identifier composedComboTexture(ItemStack ball) {
        int[] slots = new int[4];
        boolean any = false;
        for (int q = 0; q < 4; q++) {
            Integer value = ball.get(
                    com.mcmodworkspace.rotationcraft.ModComponents.COMBO_SLOTS.get(q).get());
            slots[q] = (value == null) ? -1 : value;
            if (slots[q] >= 0) {
                any = true;
            }
        }
        if (!any) {
            return null;
        }

        String cacheKey = slots[0] + "_" + slots[1] + "_" + slots[2] + "_" + slots[3];
        Identifier cached = COMBO_TEXTURES.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        java.util.List<net.minecraft.world.item.Item> sources =
                com.mcmodworkspace.rotationcraft.BallFragments.sources();
        // ⚠️⚠️ 第三参必须是 **true**（= calloc 清零）。
        //    这里原来写的是 false —— 那是「不初始化」：拿到的是**没清零的内存**，
        //    里面残留着显存/堆上的旧像素数据（作者 2026-10-16 截图反馈的
        //    「球堆贴图后面混进去了什么东西」就是它，一团红紫蓝绿的杂色）。
        //    下面 overlay() 只覆盖**非透明**像素，所以那些垃圾像素会原样留在底上。
        com.mojang.blaze3d.platform.NativeImage canvas =
                new com.mojang.blaze3d.platform.NativeImage(
                        com.mojang.blaze3d.platform.NativeImage.Format.RGBA, 16, 16, true);
        for (int q = 0; q < 4; q++) {
            int index = slots[q];
            if (index < 0 || index >= sources.size()) {
                continue;
            }
            Identifier sourceId = BuiltInRegistries.ITEM.getKey(sources.get(index));
            // ⚠️⚠️ **namespace 必须固定用 rotation_craft，不能用 sourceId.getNamespace()**
            //     （作者 2026-10-17 报的「球堆里右下角史莱姆球不渲染」就是它）。
            //
            //     **史莱姆球与末影珍珠是原版物品**，物品 id 是 `minecraft:slime_ball` /
            //     `minecraft:ender_pearl` —— 拿它们的 namespace 拼出来就是
            //     `minecraft:textures/item/slime_ball_quarter_4.png`，
            //     **那个文件根本不存在**（碎片贴图都在本模组的 rotation_craft 下）。
            //     readTexture 返回 null ⇒ 那一格被跳过 ⇒ 球堆上缺一块。
            //
            //     所以这里只取物品的 **path**（slime_ball / ender_pearl / wooden_ball …），
            //     namespace 一律 rotation_craft —— 与生成碎片贴图时的做法一致。
            Identifier pieceId = Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID,
                    "textures/item/" + sourceId.getPath() + "_quarter_" + (q + 1) + ".png");
            com.mojang.blaze3d.platform.NativeImage piece =
                    ComboChargeBallRenderer.readTexture(pieceId);
            if (piece != null) {
                // 复用弩那边的 source-over：透明像素不盖掉下面已画好的象限
                ComboChargeBallRenderer.overlay(canvas, piece);
                piece.close();
            }
        }

        Identifier id = Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID,
                "ball_cluster_combo/" + slots[0] + "_" + slots[1] + "_" + slots[2] + "_" + slots[3]);
        net.minecraft.client.Minecraft.getInstance().getTextureManager().register(id,
                new net.minecraft.client.renderer.texture.DynamicTexture(
                        () -> "rotation_craft ball cluster " + cacheKey, canvas));
        COMBO_TEXTURES.put(cacheKey, id);
        // 记下像素给 1 像素厚度用（canvas 归 DynamicTexture 持有，这里只存引用，绝不 close）
        COMBO_PIXELS.put(id, canvas);
        return id;
    }

    /**
     * 提交一个双面贴片 —— <b>照抄 {@code ComboChargeBallRenderer.drawQuad}</b>。
     *
     * <p>顶点顺序、UV 映射、背面为什么要「顶点倒序但 UV 与正面一致」，
     * 那边的注释里都论证过了（作者 2026-10-09 报的「掉落物转 180° 有种转了又没转的诡异感」）。
     * 这里不重新发明，直接用同一套。</p>
     */
    /**
     * 取这张贴图的像素（球堆的 1 像素厚度要用）。
     *
     * @return 拿不到时返回 {@code null}（调用方退回「只有正/背两面」的老画法）
     */
    private static com.mojang.blaze3d.platform.NativeImage pixelsFor(Identifier texture) {
        com.mojang.blaze3d.platform.NativeImage combo = COMBO_PIXELS.get(texture);
        if (combo != null) {
            return combo;
        }
        return PIXELS.computeIfAbsent(texture, ComboChargeBallRenderer::readTexture);
    }

    private static void drawQuad(PoseStack poseStack, SubmitNodeCollector collector,
                                 Identifier texture, int light, int overlay) {
        // 物品要走物品管线（原版 ItemFeatureRenderer 走的也是 ITEM_CUTOUT）
        RenderType type = RenderTypes.itemCutout(texture);
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            // ---- 正面（+Z）----
            vertex(buffer, pose, MIN, MAX, 0.0F, 0.0F, PLANE_Z_FRONT, 1.0F, light, overlay);
            vertex(buffer, pose, MIN, MIN, 0.0F, 1.0F, PLANE_Z_FRONT, 1.0F, light, overlay);
            vertex(buffer, pose, MAX, MIN, 1.0F, 1.0F, PLANE_Z_FRONT, 1.0F, light, overlay);
            vertex(buffer, pose, MAX, MAX, 1.0F, 0.0F, PLANE_Z_FRONT, 1.0F, light, overlay);

            // ---- 背面（-Z）：顶点倒序，UV 与正面完全一致 ----
            vertex(buffer, pose, MAX, MAX, 1.0F, 0.0F, PLANE_Z_BACK, -1.0F, light, overlay);
            vertex(buffer, pose, MAX, MIN, 1.0F, 1.0F, PLANE_Z_BACK, -1.0F, light, overlay);
            vertex(buffer, pose, MIN, MIN, 0.0F, 1.0F, PLANE_Z_BACK, -1.0F, light, overlay);
            vertex(buffer, pose, MIN, MAX, 0.0F, 0.0F, PLANE_Z_BACK, -1.0F, light, overlay);

        });

        // ===== 1 像素厚度（作者 2026-12-06）=====
        //
        // 上面那两片只是「纸」—— 侧看就是空心的。这里补上厚度：
        // 直接复用弩那边已经调通的 {@link ComboChargeBallRenderer#drawSideFaces}
        // （每个不透明像素一个小立方体，六面齐全，侧面/底面都不会缺）。
        //
        // ⚠️ **不重写原版的 bakeSideFaces**：弩那边试过六七版都对不上
        //    （minecraft:special 的提交管线与 item/generated 的烘焙流程不同），
        //    最后作者拍板用「像素立方体」，那份已经验证过，这里同一套。
        com.mojang.blaze3d.platform.NativeImage pixels = pixelsFor(texture);
        if (pixels != null) {
            ComboChargeBallRenderer.drawSideFaces(poseStack, collector, texture, pixels, light, overlay);
        }
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose,
                               float x, float y, float u, float v,
                               float z, float normalZ, int light, int overlay) {
        buffer.addVertex(pose, x, y, z)
                .setColor(0xFFFFFFFF)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, 0.0F, 0.0F, normalZ);
    }

    /**
     * 当前蓄力进度 0..1；没在蓄力就是 0。
     *
     * <p>只认「玩家正在使用手上这件物品」。时长由 {@code BallClusterItem.getUseDuration}
     * 给出 —— 那里只有「壳里那颗球本身可蓄力」时才返回大于 0 的值，
     * 所以不可蓄力的球不会走到蓄力分支。</p>
     */
    private static float chargeProgress(ItemStack renderedInner) {
        try {
            net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
            net.minecraft.client.player.LocalPlayer player = minecraft.player;
            if (player == null || !player.isUsingItem()) {
                return 0.0F;
            }
            ItemStack using = player.getUseItem();
            if (using.isEmpty() || !BallClusterItem.isCluster(using)) {
                return 0.0F;
            }
            ItemStack usingInner = BallClusterItem.contents(using).icon();
            if (usingInner.isEmpty() || !ItemStack.isSameItemSameComponents(usingInner, renderedInner)) {
                return 0.0F;
            }
            int total = using.getUseDuration(player);
            if (total <= 0) {
                return 0.0F;
            }
            float p = 1.0F - (float) player.getUseItemRemainingTicks() / (float) total;
            return Math.max(0.0F, Math.min(1.0F, p));
        } catch (Throwable ignored) {
            return 0.0F;
        }
    }

    /**
     * 包围盒 —— <b>必须与 {@link #submit} 里实际提交的几何处在同一空间</b>。
     *
     * <p>{@code submit} 会给 {@code PoseStack} 乘 {@link #MODEL_SCALE}（1/16），
     * 所以屏幕上的几何实际是 0..1。这里就报 0..1，与 {@code ComboChargeBallRenderer} 一致。</p>
     *
     * <p>（我原来报过 0..16 —— 那是「模型单位」口径，比真实外观大 16 倍；
     * 也报过 ±0.5 / ±0.6，那是「原点居中」口径。两个都错，错在**单位**。）</p>
     */
    @Override
    public void getExtents(Consumer<Vector3fc> out) {
        out.accept(new Vector3f(MIN * MODEL_SCALE, MIN * MODEL_SCALE, MIN * MODEL_SCALE));
        out.accept(new Vector3f(MAX * MODEL_SCALE, MAX * MODEL_SCALE, MAX * MODEL_SCALE));
    }

    /**
     * 模型 json 的反序列化入口。
     *
     * <p>原版每个 special 渲染器都配一个这个（潜影盒、箱子、旗帜都有）。
     * 本渲染器<b>不需要任何 json 参数</b> —— 画什么完全由物品栈上的组件决定，
     * 所以这里是个空壳，只负责把 {@code type()} 报出去让模型加载器认出来。</p>
     */
    public static class Unbaked implements SpecialModelRenderer.Unbaked<BallClusterSpecialRenderer.RenderKey> {

        public static final Identifier ID =
                Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "ball_cluster");

        public static final MapCodec<Unbaked> CODEC =
                MapCodec.unit(Unbaked::new);

        @Override
        public SpecialModelRenderer<BallClusterSpecialRenderer.RenderKey> bake(BakingContext context) {
            return new BallClusterSpecialRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<BallClusterSpecialRenderer.RenderKey>> type() {
            return CODEC;
        }
    }
}
