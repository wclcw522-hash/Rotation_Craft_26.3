package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.ModAttachments;
import com.mcmodworkspace.rotationcraft.RotationCraft;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 【远古】处决中的客户端消散粒子：真实提取生物贴图颜色，生成 1~2 像素锐利彩色小方块，
 * 持续高密度向上飘散，死亡/移除瞬间额外爆发 60~90 个。
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID, value = Dist.CLIENT)
public final class AncientExecutionClientFx {

    private static final Map<Identifier, int[]> PALETTE_CACHE = new HashMap<>();
    private static final int[] FALLBACK = {0xD0D0D0, 0xA8A8A8, 0xF0E8E0, 0x8C8C94};
    private static final Map<Integer, Tracked> LAST_EXECUTING = new HashMap<>();

    private record Tracked(AABB box, int[] palette) {
    }

    private AncientExecutionClientFx() {
    }

    /** 资源包重载时清空贴图色板缓存 */
    public static void clearPaletteCache() {
        PALETTE_CACHE.clear();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            LAST_EXECUTING.clear();
            return;
        }
        Random random = new Random();
        Map<Integer, Boolean> seen = new HashMap<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                continue;
            }
            if (!Boolean.TRUE.equals(living.getData(ModAttachments.ANCIENT_EXECUTING.get()))) {
                continue;
            }
            int[] palette = paletteFor(mc, living);
            AABB box = living.getBoundingBox();
            int count = Mth.clamp((int) Math.round(10.0D + box.getYsize() * 2.0D), 10, 28);
            for (int i = 0; i < count; i++) {
                spawnRandom(level, random, box, palette, false);
            }
            LAST_EXECUTING.put(living.getId(), new Tracked(box, palette));
            seen.put(living.getId(), true);
        }
        // 上一刻在处决、这一刻消失的实体：若已死亡/被移除则爆发 60~90 个
        Iterator<Map.Entry<Integer, Tracked>> it = LAST_EXECUTING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Tracked> en = it.next();
            if (seen.containsKey(en.getKey())) {
                continue;
            }
            Entity entity = level.getEntity(en.getKey());
            if (entity == null || !entity.isAlive()) {
                Tracked tracked = en.getValue();
                int burst = 60 + random.nextInt(31);
                for (int i = 0; i < burst; i++) {
                    spawnRandom(level, random, tracked.box(), tracked.palette(), true);
                }
            }
            it.remove();
        }
    }

    private static void spawnRandom(ClientLevel level, Random random, AABB box, int[] palette, boolean burst) {
        double px = Mth.lerp(random.nextDouble(), box.minX, box.maxX);
        double py = Mth.lerp(random.nextDouble(), box.minY, box.maxY);
        double pz = Mth.lerp(random.nextDouble(), box.minZ, box.maxZ);
        int rgb = palette[random.nextInt(palette.length)];
        float quadSize = random.nextBoolean() ? 0.032F : 0.058F;
        double vx = (random.nextDouble() - 0.5D) * 0.08D;
        double vz = (random.nextDouble() - 0.5D) * 0.08D;
        double vy = burst ? 0.18D + random.nextDouble() * 0.24D
                : 0.14D + random.nextDouble() * 0.14D;
        int lifetime = 14 + random.nextInt(13);
        AncientPixelParticle.spawn(level, px, py, pz, vx, vy, vz, rgb, quadSize, lifetime);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static int[] paletteFor(Minecraft mc, LivingEntity living) {
        Identifier texture = null;
        try {
            EntityRenderer raw = mc.getEntityRenderDispatcher().getRenderer(living);
            if (raw != null) {
                Object state = raw.createRenderState();
                raw.extractRenderState(living, (net.minecraft.client.renderer.entity.state.EntityRenderState) state, 1.0F);
                if (raw instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer ler) {
                    texture = ler.getTextureLocation(
                            (net.minecraft.client.renderer.entity.state.LivingEntityRenderState) state);
                }
            }
        } catch (Throwable ignored) {
        }
        if (texture == null) {
            return FALLBACK;
        }
        int[] cached = PALETTE_CACHE.get(texture);
        if (cached != null) {
            return cached;
        }
        int[] palette = sampleTexture(mc, texture);
        PALETTE_CACHE.put(texture, palette);
        return palette;
    }

    private static int[] sampleTexture(Minecraft mc, Identifier texture) {
        NativeImage image = null;
        boolean closeImage = false;
        try {
            var resource = mc.getResourceManager().getResource(texture);
            if (resource.isPresent()) {
                try (var in = resource.get().open()) {
                    image = NativeImage.read(in);
                    closeImage = true;
                }
            } else {
                var tex = mc.getTextureManager().getTexture(texture);
                if (tex instanceof DynamicTexture dynamic) {
                    image = dynamic.getPixels();
                }
            }
            if (image == null) {
                return FALLBACK;
            }
            List<Integer> colors = new ArrayList<>();
            int w = image.getWidth();
            int h = image.getHeight();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int pixel = image.getPixel(x, y);
                    if (ARGB.alpha(pixel) <= 128) {
                        continue;
                    }
                    colors.add(ARGB.color(255, ARGB.red(pixel), ARGB.green(pixel), ARGB.blue(pixel)));
                }
            }
            if (colors.isEmpty()) {
                return FALLBACK;
            }
            int[] out = new int[colors.size()];
            for (int i = 0; i < out.length; i++) {
                out[i] = colors.get(i);
            }
            return out;
        } catch (Throwable ignored) {
            return FALLBACK;
        } finally {
            if (closeImage && image != null) {
                image.close();
            }
        }
    }
}
