package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.BasaltSmokeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 【头皮屑】浓烟幕双层复合粒子（2.0.0.12）：
 * - 100% 放大原版火山灰粒子（generic_0，0.16~0.28 格，银灰白雪系）
 * - 两阶段动力学 + 贴地防吞粒子 + 推开旧粒子联动
 */
@OnlyIn(Dist.CLIENT)
public class BasaltAshParticle extends SingleQuadParticle {

    private static SpriteSet spriteSet;
    private static final Set<BasaltAshParticle> ACTIVE_PARTICLES = new LinkedHashSet<>();
    private static ClientLevel activeLevel;
    public static final int MAX_ACTIVE_PARTICLES = 6000;
    public static final int MAX_SPAWN_PER_CLIENT_TICK = 360;
    private static long lastPruneTick = Long.MIN_VALUE;
    private static long lastSpawnClientTick = Long.MIN_VALUE;
    private static int spawnedThisClientTick = 0;

    private static final double DRAG = 0.84D;
    private final float baseQuadSize;
    private final float baseAlpha;
    private final double swayPhase;
    private boolean spraying = true;
    private int sprayTicks;
    private final long spawnClientTick;
    private long lastTickClientTick;
    private boolean tickedOnce;

    public BasaltAshParticle(ClientLevel level, double x, double y, double z,
                             double dx, double dy, double dz, double targetDist,
                             TextureAtlasSprite sprite, int rgb, float baseAlpha) {
        super(level, x, y, z, sprite);
        this.spawnClientTick = level.getGameTime();
        this.lastTickClientTick = this.spawnClientTick;
        this.tickedOnce = false;
        this.lifetime = 2400;
        this.quadSize = 0.28F + this.random.nextFloat() * 0.16F;
        this.baseQuadSize = this.quadSize;
        this.baseAlpha = baseAlpha;
        this.setColor(ARGB.red(rgb) / 255.0F, ARGB.green(rgb) / 255.0F, ARGB.blue(rgb) / 255.0F);
        this.setAlpha(baseAlpha);
        this.hasPhysics = true;
        this.gravity = 0.0F;
        double v0 = BasaltSmokeManager.sprayInitialSpeed(targetDist, DRAG);
        this.xd = dx * v0;
        this.yd = dy * v0;
        this.zd = dz * v0;
        this.swayPhase = this.random.nextDouble() * Math.PI * 2.0D;
        this.roll = this.oRoll = this.random.nextFloat() * ((float) Math.PI * 2.0F);
        ACTIVE_PARTICLES.add(this);
    }

    /** 原版玄武岩三角洲银灰白雪系：80% 0xB8B0C0~0xDCD7E2，20% 0x8A8490~0xA29BA8 */
    public static int pickColor(RandomSource random) {
        int lo;
        int hi;
        if (random.nextFloat() < 0.8F) {
            lo = 0xB8B0C0;
            hi = 0xDCD7E2;
        } else {
            lo = 0x8A8490;
            hi = 0xA29BA8;
        }
        float t = random.nextFloat();
        int r = Math.round(ARGB.red(lo) + (ARGB.red(hi) - ARGB.red(lo)) * t);
        int g = Math.round(ARGB.green(lo) + (ARGB.green(hi) - ARGB.green(lo)) * t);
        int b = Math.round(ARGB.blue(lo) + (ARGB.blue(hi) - ARGB.blue(lo)) * t);
        return ARGB.color(255, r, g, b);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    public void remove() {
        ACTIVE_PARTICLES.remove(this);
        super.remove();
    }

    @Override
    public void tick() {
        this.tickedOnce = true;
        this.lastTickClientTick = this.level.getGameTime();
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        if (this.spraying) {
            this.sprayTicks++;
            this.xd *= DRAG;
            this.yd *= DRAG;
            this.zd *= DRAG;
            double x0 = this.x;
            double y0 = this.y;
            double z0 = this.z;
            double vx = this.xd;
            double vy = this.yd;
            double vz = this.zd;
            this.move(this.xd, this.yd, this.zd);
            // 撞到地面或实心方块立即终止喷射（不再贴地水平滑行堆积），随后进入阶段二
            boolean hit = this.onGround
                    || (Math.abs(vx) > 1.0E-4D && Math.abs(this.x - x0) < Math.abs(vx) * 0.5D)
                    || (Math.abs(vy) > 1.0E-4D && Math.abs(this.y - y0) < Math.abs(vy) * 0.5D)
                    || (Math.abs(vz) > 1.0E-4D && Math.abs(this.z - z0) < Math.abs(vz) * 0.5D);
            double sq = this.xd * this.xd + this.yd * this.yd + this.zd * this.zd;
            if (hit || this.sprayTicks >= 18 || sq < 0.015D * 0.015D) {
                this.spraying = false;
                this.xd = 0.0D;
                this.yd = 0.0D;
                this.zd = 0.0D;
            }
            return;
        }
        // 虚空防泄漏清理
        if (this.y < this.level.getMinY() - 8) {
            this.remove();
            return;
        }
        // 阶段二：3 秒/格灰雪缓降 + 轻柔摇曳
        this.yd = -1.0D / 30.0D;
        this.xd = Math.sin(this.age * 0.12D + this.swayPhase) * 0.008D;
        this.zd = Math.cos(this.age * 0.10D + this.swayPhase * 1.3D) * 0.008D;
        double y0 = this.y;
        this.move(this.xd, this.yd, this.zd);
        if (this.onGround || Math.abs(this.y - y0) < 1.0D / 60.0D) {
            this.remove();
            return;
        }
        if (this.age > this.lifetime - 20) {
            float remaining = Math.max(0.0F, Math.min(1.0F,
                    (this.lifetime - this.age) / 20.0F));
            this.setAlpha(this.baseAlpha * remaining);
        }
    }

    /** Provider：缓存 SpriteSet（服务端由 S2C 包驱动 spawnBurst） */
    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        spriteSet = sprites;
        return (options, level, x, y, z, xAux, yAux, zAux, random) ->
                new BasaltAshParticle(level, x, y, z, 0.0D, 1.0D, 0.0D, 1.0D,
                        sprites.get(random.nextInt(4), 3), pickColor(random),
                        0.88F + random.nextFloat() * 0.12F);
    }

    private static void ensureLevel(ClientLevel level) {
        if (activeLevel != level) {
            ACTIVE_PARTICLES.clear();
            activeLevel = level;
            lastPruneTick = Long.MIN_VALUE;
            lastSpawnClientTick = Long.MIN_VALUE;
            spawnedThisClientTick = 0;
        }
    }

    private static void pruneStaleParticles(ClientLevel level) {
        long now = level.getGameTime();
        if (now == lastPruneTick) {
            return;
        }
        lastPruneTick = now;
        Iterator<BasaltAshParticle> it = ACTIVE_PARTICLES.iterator();
        while (it.hasNext()) {
            BasaltAshParticle p = it.next();
            if (BasaltSmokeManager.isStaleClientParticle(p.removed, p.tickedOnce,
                    p.spawnClientTick, p.lastTickClientTick, now)) {
                p.removed = true;
                it.remove();
            }
        }
    }

    /** S2C 喷射入口：球心 0.2 格微球内生成；Y 极轴等面积球面均匀喷洒 */
    public static void spawnBurst(ClientLevel level, double x, double y, double z, float radius, int count) {
        SpriteSet sprites = spriteSet;
        if (level == null || sprites == null || count <= 0) {
            return;
        }
        ensureLevel(level);
        pruneStaleParticles(level);
        long now = level.getGameTime();
        if (now != lastSpawnClientTick) {
            lastSpawnClientTick = now;
            spawnedThisClientTick = 0;
        }
        int allowed = Math.min(count, Math.max(0, MAX_SPAWN_PER_CLIENT_TICK - spawnedThisClientTick));
        if (allowed <= 0) {
            return;
        }
        RandomSource random = RandomSource.create();
        Minecraft engine = Minecraft.getInstance();
        for (int i = 0; i < allowed; i++) {
            while (ACTIVE_PARTICLES.size() >= MAX_ACTIVE_PARTICLES) {
                BasaltAshParticle oldest = ACTIVE_PARTICLES.iterator().next();
                oldest.remove();
            }
            // Y 为极轴的标准三维等面积球面采样
            double dy = random.nextDouble() * 2.0D - 1.0D;
            double theta = random.nextDouble() * Math.PI * 2.0D;
            double horiz = Math.sqrt(Math.max(0.0D, 1.0D - dy * dy));
            double dx = horiz * Math.cos(theta);
            double dz = horiz * Math.sin(theta);

            TextureAtlasSprite sprite = sprites.get(random.nextInt(4), 3);
            int rgb = pickColor(random);
            float baseAlpha = 0.88F + random.nextFloat() * 0.12F;
            double targetDist = Math.max(0.0D, radius) * Math.pow(random.nextDouble(), 0.42D);
            double spawnR = 0.2D * Math.cbrt(random.nextDouble());
            double px = x + dx * spawnR;
            double py = y + dy * spawnR;
            double pz = z + dz * spawnR;
            engine.particleEngine.add(new BasaltAshParticle(
                    level, px, py, pz, dx, dy, dz, targetDist, sprite, rgb, baseAlpha));
            spawnedThisClientTick++;
        }
    }

    /** S2C 推开联动：以新球风源中心为原点，跳过幼龄粒子（<6 刻），放射状向外推力约 3~5.5 格 */
    public static void pushParticles(double srcX, double srcY, double srcZ,
                                     double pushX, double pushY, double pushZ, float affectRadius) {
        if (ACTIVE_PARTICLES.isEmpty()) {
            return;
        }
        Vec3 center = new Vec3(srcX, srcY, srcZ);
        double affectSqr = affectRadius * affectRadius;
        for (BasaltAshParticle p : ACTIVE_PARTICLES.toArray(new BasaltAshParticle[0])) {
            if (p.removed || p.age < 6) {
                continue;
            }
            Vec3 pos = new Vec3(p.x, p.y, p.z);
            if (pos.distanceToSqr(center) > affectSqr) {
                continue;
            }
            double dist = Math.sqrt(pos.distanceToSqr(center));
            double shift = BasaltSmokeManager.softPushShift(dist, affectRadius, p.random.nextDouble());
            if (shift <= 0.0D) {
                continue;
            }
            Vec3 dir = pos.subtract(center);
            if (dir.lengthSqr() < 1.0E-4D) {
                dir = new Vec3(0.0D, 1.0D, 0.0D);
            } else {
                dir = dir.normalize();
            }
            // 三维随机湍流扰动（每分量 ±0.28）后重新归一化
            Vec3 mixed = dir.add(
                    (p.random.nextDouble() - 0.5D) * 0.56D,
                    (p.random.nextDouble() - 0.5D) * 0.56D,
                    (p.random.nextDouble() - 0.5D) * 0.56D);
            if (mixed.lengthSqr() < 1.0E-6D) {
                mixed = dir;
            } else {
                mixed = mixed.normalize();
            }
            double v0 = BasaltSmokeManager.sprayInitialSpeed(shift, DRAG);
            p.xd = mixed.x * v0;
            p.yd = mixed.y * v0;
            p.zd = mixed.z * v0;
            p.spraying = true;
            p.sprayTicks = 0;
        }
    }
}
