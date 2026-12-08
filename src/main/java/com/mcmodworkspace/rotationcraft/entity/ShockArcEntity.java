package com.mcmodworkspace.rotationcraft.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * <b>【电击x】弹射闪电链的可视化电弧</b>（作者 2026-12-20）。
 *
 * <h2>为什么不用原版 {@code LightningBolt}</h2>
 * <p>原版那玩意儿：<b>只能垂直下落</b>（没法指定方向）、<b>直径固定</b>（改不了一半）、
 * 而且会<b>放火 / 把苦力怕变成高压 / 烧掉掉落物</b> —— 拿来当连锁电击的视觉完全是灾难。
 * 所以这里做一个<b>纯视觉</b>实体：不动方块、不伤任何人、不写盘。</p>
 *
 * <h2>几何怎么存</h2>
 * <p>实体自身位置 = 电弧<b>起点</b>（目标 1 的碰撞箱中心）；
 * 相对终点偏移 {@code (END_DX, END_DY, END_DZ)} 走同步数据发给客户端。
 * 客户端拿着这两个点自己画 —— 所以渲染完全不用改服务端逻辑。</p>
 *
 * <h2>寿命与闪烁</h2>
 * <p>总寿命 {@value #LIFETIME_TICKS} 刻（0.3 秒，够看清但不拖沓）；
 * 每 2 刻换一次随机种子，让它像原版闪电那样抖动闪烁，而不是一根死板的直线。</p>
 */
public class ShockArcEntity extends Entity {

    /** 总寿命（刻）—— 6 刻 = 0.3 秒 */
    public static final int LIFETIME_TICKS = 6;

    /** 换一次随机种子的间隔（刻）—— 制造原版闪电那种抖动感 */
    private static final int RESEED_INTERVAL = 2;

    /** 终点相对偏移（起点 = 实体位置） */
    private static final EntityDataAccessor<Float> END_DX =
            SynchedEntityData.defineId(ShockArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_DY =
            SynchedEntityData.defineId(ShockArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_DZ =
            SynchedEntityData.defineId(ShockArcEntity.class, EntityDataSerializers.FLOAT);

    /** 锯齿形状的随机种子 —— 每 2 刻换一次 */
    private static final EntityDataAccessor<Integer> SEED =
            SynchedEntityData.defineId(ShockArcEntity.class, EntityDataSerializers.INT);

    public ShockArcEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;   // 纯视觉：不参与任何碰撞
    }

    /**
     * 设定起点与终点。
     *
     * @param start 起点（服务端算好的目标 1 中心）
     * @param end   终点（目标 2 中心）
     */
    public void setArc(Vec3 start, Vec3 end) {
        this.setPos(start.x, start.y, start.z);
        this.entityData.set(END_DX, (float) (end.x - start.x));
        this.entityData.set(END_DY, (float) (end.y - start.y));
        this.entityData.set(END_DZ, (float) (end.z - start.z));
        this.entityData.set(SEED, this.random.nextInt());
    }

    public Vec3 endOffset() {
        return new Vec3(this.entityData.get(END_DX), this.entityData.get(END_DY), this.entityData.get(END_DZ));
    }

    public int seed() {
        return this.entityData.get(SEED);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(END_DX, 0.0F);
        builder.define(END_DY, 0.0F);
        builder.define(END_DZ, 0.0F);
        builder.define(SEED, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;   // 客户端只管画，寿命与播种由服务端同步
        }
        if (this.tickCount >= LIFETIME_TICKS) {
            this.discard();
            return;
        }
        if (this.tickCount % RESEED_INTERVAL == 0) {
            this.entityData.set(SEED, this.random.nextInt());
        }
    }

    // ===== 纯视觉：不受伤、不可选、不存档 =====

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return distanceSqr < 96.0D * 96.0D;
    }

    /** 实体类型声明了 {@code .noSave()}，所以这里什么都不用读 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    /** 实体类型声明了 {@code .noSave()}，所以这里什么都不用写 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
