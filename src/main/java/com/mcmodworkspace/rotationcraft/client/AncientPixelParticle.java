package com.mcmodworkspace.rotationcraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.ARGB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 【远古】斩杀/消散用的 1~2 像素锐利彩色小方块粒子。
 * 真实取色 + 快速向上飘散 + 前 60% 不透明、后 40% 淡出缩小。
 */
@OnlyIn(Dist.CLIENT)
public class AncientPixelParticle extends SingleQuadParticle {

    private static SpriteSet spriteSet;

    private final float baseQuadSize;

    public AncientPixelParticle(ClientLevel level, double x, double y, double z,
                                double vx, double vy, double vz, int rgb,
                                float quadSize, int lifetime, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.quadSize = quadSize;
        this.baseQuadSize = quadSize;
        this.setColor(ARGB.red(rgb) / 255.0F, ARGB.green(rgb) / 255.0F, ARGB.blue(rgb) / 255.0F);
        this.lifetime = Math.max(1, lifetime);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        // 快速向上飘：每刻加速、水平轻阻尼 + 微弱飘动
        this.yd = Math.min(0.42D, this.yd + 0.014D);
        this.xd *= 0.96D;
        this.zd *= 0.96D;
        this.xd += (this.random.nextDouble() - 0.5D) * 0.006D;
        this.zd += (this.random.nextDouble() - 0.5D) * 0.006D;
        this.move(this.xd, this.yd, this.zd);
        float progress = (float) this.age / (float) this.lifetime;
        if (progress > 0.6F) {
            float fade = 1.0F - Math.min(1.0F, (progress - 0.6F) / 0.4F);
            this.alpha = fade;
            this.quadSize = this.baseQuadSize * (0.5F + 0.5F * fade);
        } else {
            this.alpha = 1.0F;
            this.quadSize = this.baseQuadSize;
        }
    }

    @Override
    protected int getLightCoords(float partialTick) {
        int base = super.getLightCoords(partialTick);
        int sky = Math.max(8, (base >> 20) & 0xF);
        int block = Math.max(8, (base >> 4) & 0xF);
        return (sky << 20) | (block << 4);
    }

    /** Provider：缓存 SpriteSet 供静态 spawn 使用（/particle 命令走 createParticle） */
    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        spriteSet = sprites;
        return (options, level, x, y, z, xAux, yAux, zAux, random) -> null;
    }

    /** 静态生成入口：直接送入客户端粒子引擎 */
    public static void spawn(ClientLevel level, double x, double y, double z,
                             double vx, double vy, double vz, int rgb,
                             float quadSize, int lifetime) {
        SpriteSet sprites = spriteSet;
        if (level == null || sprites == null) {
            return;
        }
        TextureAtlasSprite sprite = sprites.first();
        Minecraft.getInstance().particleEngine.add(new AncientPixelParticle(
                level, x, y, z, vx, vy, vz, rgb, quadSize, lifetime, sprite));
    }
}
