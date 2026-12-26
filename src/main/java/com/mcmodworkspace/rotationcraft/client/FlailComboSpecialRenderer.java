package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.BallFragments;
import com.mcmodworkspace.rotationcraft.FlailItem;
import com.mcmodworkspace.rotationcraft.ModComponents;
import com.mcmodworkspace.rotationcraft.ModItems;
import com.mcmodworkspace.rotationcraft.RotationCraft;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** 组合球流星锤物品栏/手持图标：合成象限贴图后把 12×12 球头缩到 10×10，再叠铁链层。 */
public class FlailComboSpecialRenderer implements SpecialModelRenderer<FlailComboSpecialRenderer.RenderKey> {

    public record RenderKey(Identifier texture) {
    }

    private static final float MODEL_SCALE = 1.0F / 16.0F;
    private static final float MIN = 0.0F;
    private static final float MAX = 16.0F;
    private static final float PLANE_Z_FRONT = 8.5F;
    private static final float PLANE_Z_BACK = 7.5F;

    private static final Map<String, Identifier> CACHE = java.util.Collections.synchronizedMap(
            new java.util.LinkedHashMap<>(32, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Identifier> eldest) {
                    if (size() > 128) {
                        releaseTexture(eldest.getValue());
                        releasePixelsById(eldest.getValue());
                        return true;
                    }
                    return false;
                }
            });
    private static final Map<Identifier, NativeImage> PIXELS = new ConcurrentHashMap<>();

    private static void releaseTexture(Identifier id) {
        if (id == null) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc != null) {
            mc.getTextureManager().release(id);
        }
        ComboChargeBallRenderer.invalidateSideFaceCache(id);
    }

    private static void releasePixelsById(Identifier id) {
        NativeImage image = PIXELS.remove(id);
        if (image != null) {
            try {
                image.close();
            } catch (Throwable ignored) {
            }
        }
    }

    public static void clearCache() {
        synchronized (CACHE) {
            for (Identifier id : CACHE.values()) {
                releaseTexture(id);
            }
            CACHE.clear();
        }
        for (NativeImage image : PIXELS.values()) {
            if (image != null) {
                try {
                    image.close();
                } catch (Throwable ignored) {
                }
            }
        }
        PIXELS.clear();
    }

    /** 目标图标像素 (1..10)² 映射到 16×16 原球区域 (2..13)²；越界返回 {-1,-1}。 */
    public static int[] mapFlailHeadPixel(int dstX, int dstY) {
        if (dstX < 1 || dstX > 10 || dstY < 1 || dstY > 10) {
            return new int[]{-1, -1};
        }
        int sx = 2 + (int) Math.ceil((dstX - 1) * 12.0D / 10.0D);
        int sy = 2 + (int) Math.ceil((dstY - 1) * 12.0D / 10.0D);
        return new int[]{sx, sy};
    }

    private static int[] readSlots(ItemStack inner) {
        List<Integer> fallback = BallFragments.parseIndexes(
                inner.getOrDefault(ModComponents.COMBO_SOURCES.get(), ""));
        int[] slots = new int[4];
        boolean any = false;
        for (int q = 0; q < 4; q++) {
            Integer value = inner.get(ModComponents.COMBO_SLOTS.get(q).get());
            if (value == null) {
                value = BallFragments.slotValue(fallback, q);
            }
            slots[q] = value == null ? -1 : value;
            if (slots[q] >= 0) {
                any = true;
            }
        }
        return any ? slots : null;
    }

    private static Identifier composedFlailTexture(int[] slots, boolean bare) {
        String cacheKey = slots[0] + "_" + slots[1] + "_" + slots[2] + "_" + slots[3]
                + (bare ? "_bare" : "_rope");
        Identifier cached = CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        NativeImage combo = new NativeImage(NativeImage.Format.RGBA, 16, 16, true);
        List<net.minecraft.world.item.Item> sources = BallFragments.sources();
        for (int q = 0; q < 4; q++) {
            int src = slots[q];
            if (src < 0 || src >= sources.size()) {
                continue;
            }
            Identifier sourceId = BuiltInRegistries.ITEM.getKey(sources.get(src));
            Identifier pieceId = Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID,
                    "textures/item/" + sourceId.getPath() + "_quarter_" + (q + 1) + ".png");
            NativeImage piece = ComboChargeBallRenderer.readTexture(pieceId);
            if (piece != null) {
                ComboChargeBallRenderer.overlay(combo, piece);
                piece.close();
            }
        }
        NativeImage out = new NativeImage(NativeImage.Format.RGBA, 16, 16, true);
        for (int y = 1; y <= 10; y++) {
            for (int x = 1; x <= 10; x++) {
                int[] src = mapFlailHeadPixel(x, y);
                if (src[0] >= 0) {
                    out.setPixel(x, y, combo.getPixel(src[0], src[1]));
                }
            }
        }
        combo.close();
        if (!bare) {
            NativeImage rope = ComboChargeBallRenderer.readTexture(Identifier.fromNamespaceAndPath(
                    RotationCraft.MOD_ID, "textures/item/flail_rope_layer.png"));
            if (rope != null) {
                ComboChargeBallRenderer.overlay(out, rope);
                rope.close();
            }
        }
        Identifier id = Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "flail_combo/" + cacheKey);
        net.minecraft.client.Minecraft.getInstance().getTextureManager().register(id,
                new DynamicTexture(() -> "rotation_craft flail combo " + cacheKey, out));
        CACHE.put(cacheKey, id);
        PIXELS.put(id, out);
        return id;
    }

    @Override
    public RenderKey extractArgument(ItemStack flailStack) {
        if (flailStack == null || flailStack.isEmpty()) {
            return null;
        }
        ItemStack inner = FlailItem.ballOfReadOnly(flailStack);
        if (inner.isEmpty() || !inner.is(ModItems.COMBO_BALL.get())) {
            return null;
        }
        int[] slots = readSlots(inner);
        if (slots == null) {
            return null;
        }
        boolean bare = Boolean.TRUE.equals(flailStack.get(ModComponents.FLAIL_BARE.get()));
        Identifier texture = composedFlailTexture(slots, bare);
        return texture == null ? null : new RenderKey(texture);
    }

    @Override
    public void submit(RenderKey key, PoseStack poseStack, SubmitNodeCollector collector,
                       int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor) {
        if (key == null || key.texture() == null) {
            return;
        }
        poseStack.pushPose();
        try {
            poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
            drawQuad(poseStack, collector, key.texture(), lightCoords, overlayCoords);
        } finally {
            poseStack.popPose();
        }
    }

    private static void drawQuad(PoseStack poseStack, SubmitNodeCollector collector,
                                 Identifier texture, int light, int overlay) {
        RenderType type = RenderTypes.itemCutout(texture);
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            vertex(buffer, pose, MIN, MAX, 0.0F, 0.0F, PLANE_Z_FRONT, 1.0F, light, overlay);
            vertex(buffer, pose, MIN, MIN, 0.0F, 1.0F, PLANE_Z_FRONT, 1.0F, light, overlay);
            vertex(buffer, pose, MAX, MIN, 1.0F, 1.0F, PLANE_Z_FRONT, 1.0F, light, overlay);
            vertex(buffer, pose, MAX, MAX, 1.0F, 0.0F, PLANE_Z_FRONT, 1.0F, light, overlay);
            vertex(buffer, pose, MAX, MAX, 1.0F, 0.0F, PLANE_Z_BACK, -1.0F, light, overlay);
            vertex(buffer, pose, MAX, MIN, 1.0F, 1.0F, PLANE_Z_BACK, -1.0F, light, overlay);
            vertex(buffer, pose, MIN, MIN, 0.0F, 1.0F, PLANE_Z_BACK, -1.0F, light, overlay);
            vertex(buffer, pose, MIN, MAX, 0.0F, 0.0F, PLANE_Z_BACK, -1.0F, light, overlay);
        });
        NativeImage pixels = PIXELS.get(texture);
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

    @Override
    public void getExtents(Consumer<Vector3fc> out) {
        out.accept(new Vector3f(MIN * MODEL_SCALE, MIN * MODEL_SCALE, MIN * MODEL_SCALE));
        out.accept(new Vector3f(MAX * MODEL_SCALE, MAX * MODEL_SCALE, MAX * MODEL_SCALE));
    }

    public static class Unbaked implements SpecialModelRenderer.Unbaked<FlailComboSpecialRenderer.RenderKey> {
        public static final Identifier ID =
                Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "flail_combo");
        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(Unbaked::new);

        @Override
        public SpecialModelRenderer<FlailComboSpecialRenderer.RenderKey> bake(BakingContext context) {
            return new FlailComboSpecialRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<FlailComboSpecialRenderer.RenderKey>> type() {
            return MAP_CODEC;
        }
    }
}
