package com.mcmodworkspace.rotationcraft.entity;
import com.mcmodworkspace.rotationcraft.ActiveDefenseSystem;
import com.mcmodworkspace.rotationcraft.BallTraitMapping;
import com.mcmodworkspace.rotationcraft.BallTubeLogic;
import com.mcmodworkspace.rotationcraft.ModSounds;
import com.mcmodworkspace.rotationcraft.BasaltSmokeManager;
import com.mcmodworkspace.rotationcraft.BallLightManager;

import com.mcmodworkspace.rotationcraft.BallEvocation;
import com.mcmodworkspace.rotationcraft.ServerProtectionGuard;
import com.mcmodworkspace.rotationcraft.AncientExecutionTracker;
import com.mcmodworkspace.rotationcraft.BallHostility;

import com.mcmodworkspace.rotationcraft.TimeRecordBuffer;
import java.util.UUID;

import com.mcmodworkspace.rotationcraft.BallDispenserBehavior;
import com.mcmodworkspace.rotationcraft.BallGroundLogic;
import com.mcmodworkspace.rotationcraft.ProjectileDamageLogic;
import com.mcmodworkspace.rotationcraft.BallShockChain;
import com.mcmodworkspace.rotationcraft.ShriekState;
import com.mcmodworkspace.rotationcraft.BallShatterDrops;
import com.mcmodworkspace.rotationcraft.BallChanceTrait;
import com.mcmodworkspace.rotationcraft.BallTraitPity;
import com.mcmodworkspace.rotationcraft.Config;

import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.monster.Enemy;
import com.mcmodworkspace.rotationcraft.BallBehavior;
import com.mcmodworkspace.rotationcraft.BallBreakerTier;
import com.mcmodworkspace.rotationcraft.BallDamageTypes;
import com.mcmodworkspace.rotationcraft.BallExtraTraits;
import com.mcmodworkspace.rotationcraft.BallIlluminate;
import com.mcmodworkspace.rotationcraft.BallMagic;
import com.mcmodworkspace.rotationcraft.BallLens;
import com.mcmodworkspace.rotationcraft.RedstonePulse;
import com.mcmodworkspace.rotationcraft.BallFragments;
import com.mcmodworkspace.rotationcraft.BallPouchHelper;
import com.mcmodworkspace.rotationcraft.MoltenBurnEffect;
import com.mcmodworkspace.rotationcraft.BallItem;
import com.mcmodworkspace.rotationcraft.BallProspecting;
import com.mcmodworkspace.rotationcraft.BallRoll;
import com.mcmodworkspace.rotationcraft.BallWeight;
import com.mcmodworkspace.rotationcraft.BallMobAI;
import com.mcmodworkspace.rotationcraft.BallMorph;
import com.mcmodworkspace.rotationcraft.MobBallSpecials;
import com.mcmodworkspace.rotationcraft.BallThunder;
import com.mcmodworkspace.rotationcraft.BallTransmute;
import com.mcmodworkspace.rotationcraft.PiglinLure;
import com.mcmodworkspace.rotationcraft.ModAttachments;
import com.mcmodworkspace.rotationcraft.ModComponents;
import com.mcmodworkspace.rotationcraft.ModAdvancements;
import com.mcmodworkspace.rotationcraft.ModEnchantments;
import com.mcmodworkspace.rotationcraft.ModTags;
import com.mcmodworkspace.rotationcraft.ModEntities;
import com.mcmodworkspace.rotationcraft.ModItems;
import com.mcmodworkspace.rotationcraft.ProspectingHeatData;
import com.mcmodworkspace.rotationcraft.RotationCraft;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 「球」的通用投射物 —— 右键投掷与弩发射共用同一个实体。
 *
 * <p>在物理链路继承原版雪球的基础上，叠加本模组的概念：
 * 伤害 / 重量 / 穿透 / 坚固 / 弹射 / 滚动 / 静止拾取 / 球间弹性碰撞。</p>
 */
public class BallPhysicsCore extends ThrowableItemProjectile {

    /** 虚影复刻产生的弹射物（作者 2026-12-18）：半透明 / 不可拾取 / 无掉落。 */
    private boolean phantomOwned;
    /** 逆虚影射出的弹射物：背刺无视正面盾牌格挡。 */
    private boolean phantomBackstab;

    public boolean isPhantomOwned() {
        return this.phantomOwned;
    }

    public void setPhantomOwned(boolean phantomOwned) {
        this.phantomOwned = phantomOwned;
    }

    public boolean isPhantomBackstab() {
        return this.phantomBackstab;
    }

    public void setPhantomBackstab(boolean phantomBackstab) {
        this.phantomBackstab = phantomBackstab;
    }

    /** 虚影弹射物「精确轨迹回放」驱动模式（1.2.3.58）：位置完全由所属虚影每刻推送 */
    private boolean phantomReplay;
    private final it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap phantomHitCooldowns =
            new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap();

    private final java.util.List<Vec3> shriekPathPoints = new java.util.ArrayList<>();
    private final it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap phantomShriekPathCooldowns =
            new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap();
    private int lastPhantomImpactBurstTick = -100;
    private Vec3 lastPhantomStepDir = null;
    private int phantomHitsUsed = 0;
    private int phantomMaxHits = 1;

    /** 虚影回放统一合法目标过滤：与真实球 canHitEntity 的口径保持一致 */
    public static boolean isValidPhantomTarget(Entity entity, Entity owner) {
        if (!(entity instanceof LivingEntity le)) {
            return false;
        }
        if (!le.isAlive() || le.isRemoved() || le.isSpectator() || !le.isAttackable()) {
            return false;
        }
        if (owner != null && le.getUUID().equals(owner.getUUID())) {
            return false;
        }
        if (BallExtraTraits.isSummonedBee(le)) {
            return false;
        }
        if (entity instanceof com.mcmodworkspace.rotationcraft.entity.TimePhantomEntity) {
            return false;
        }
        if (entity.entityTags().contains("rc_phantom_proj")) {
            return false;
        }
        return true;
    }

    /** 按录制到的命中数设置本趟虚影回放的最大实体命中上限 */
    public void setPhantomRecordedHitCount(int count) {
        this.phantomMaxHits = com.mcmodworkspace.rotationcraft.TimeInvertLogic.phantomMaxEntityHits(
                this.isTough(), this.getPierceLevel(), count);
    }

    public void recordShriekPathPoint(Vec3 p) {
        if (p == null) {
            return;
        }
        if (shriekPathPoints.size() >= 64) {
            return;
        }
        shriekPathPoints.add(p);
    }

    public java.util.List<Vec3> consumeShriekPathPoints() {
        if (shriekPathPoints.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        java.util.List<Vec3> out = new java.util.ArrayList<>(shriekPathPoints);
        shriekPathPoints.clear();
        return out;
    }

    public int getFiredTraitsBits() {
        if (!this.traitsRolled) {
            this.rollTraitsOnce();
        }
        return this.entityData.get(FIRED_TRAITS);
    }

    public void copyFiredTraitsFrom(int bits) {
        this.traitsRolled = true;
        this.entityData.set(FIRED_TRAITS, bits);
    }

    public float getHeatValue() {
        return this.heat;
    }

    /** 球的热量上限：狱火球锁死 hellfireThreshold，其他球与实体上限一致 */
    public float maxHeat() {
        BallBehavior.BallProfile p = this.profile();
        return BallHeatHelper.ballMaxHeat(p.hasHellfire(), p.hellfireThreshold(), p.meltThreshold(), Config.heatLivingMax());
    }

    public void setHeatValue(float heat) {
        this.heat = Math.max(0.0F, Math.min(heat, this.maxHeat()));
        if (this.heat < this.profile().thunderThreshold()) {
            this.thunderTriggeredAtFull = false;
        }
    }

    public void addHeat(float amount) {
        if (amount <= 0.0F) {
            return;
        }
        this.heat = Math.min(this.maxHeat(), this.heat + amount);
        this.lastHeatedTick = this.tickCount;
    }

    /** 传导/爆发注入：仅增加热量并刷新时间戳，满足 0 热量才开启散热 */
    public void addConductedHeat(float amount) {
        if (amount <= 0.0F) {
            return;
        }
        this.heat = Math.min(this.maxHeat(), this.heat + amount);
    }

    public boolean tryClearHeat() {
        this.heat = 0.0F;
        this.thunderTriggeredAtFull = false;
        return true;
    }

    @Override
    public void remove(RemovalReason reason) {
        BallLightManager.clearForEntity(this);
        super.remove(reason);
    }

    public void resetThrowTraitFlags() {
        this.dandruffTriggered = false;
        this.setDandruffSpraying(false);
        this.dandruffSprayEndTick = 0L;
        this.dandruffPendingBurst = false;
        this.dandruffAnchorPos = null;
        this.dandruffStickStacks = 0;
        this.thunderTriggeredAtFull = false;
        this.hellfireIgnited = false;
        this.clearWisdomOrbitState();
        this.heat = Math.min(this.maxHeat(), BallHeatHelper.hellfireInitialHeat(
                this.profile().hasHellfire(), this.profile().hellfireThreshold(), this.heat));
    }

    private void clearWisdomOrbitState() {
        this.wisdomOrbitTargetId = null;
        this.wisdomOrbitSpeed = 0.0D;
        this.wisdomOrbitAxis = null;
        this.wisdomOrbitTicks = 0;
        this.wisdomOrbitFreeReattack = false;
        this.pendingWisdomOrbitTarget = null;
        this.pendingWisdomOrbitFreeReattack = false;
        this.setWisdomOrbitTargetEntityId(-1);
        this.wisdomOverlapTicks = 0;
    }

    public void setTidalSurge(boolean on) {
        this.entityData.set(TIDAL_SURGE, on);
    }

    public void resetPhantomReplayState() {
        this.phantomHitsUsed = 0;
        this.phantomHitCooldowns.clear();
        this.phantomShriekPathCooldowns.clear();
        this.lastPhantomImpactBurstTick = -100;
        this.lastPhantomStepDir = null;
        if (this.profile().wisdom() > 0) {
            this.wisdomUsesLeft = this.profile().wisdom();
        }
    }

    private void tickPhantomPathEffects(ServerLevel level, Vec3 prevPos, Vec3 nextPos) {
        if (this.profile().hasFlag(BallBehavior.BallProfile.FLAG_ILLUMINATE)
                && this.traitFired(TRAIT_ILLUMINATE)) {
            BallIlluminate.tick(level, nextPos, this.getOwner());
            this.redstoneTrailTick();
        }
        if (this.profile().hasFlag(BallBehavior.BallProfile.FLAG_LENS)
                && this.traitFired(TRAIT_LENS)) {
            BallLens.tick(level, nextPos);
        }
        if (this.profile().hasSense()) {
            BallHeatHelper.prospectingTick(this);
        }
        if (this.profile().hasMolten()) {
            this.moltenParticlesTick();
        }
        if (this.profile().hasMagnet() && this.traitFired(TRAIT_MAGNET)) {
            BallHeatHelper.magnetItemsTick(this, level, prevPos);
            if (this.tickCount % 5 == 0) {
                BallHeatHelper.magnetEntitiesTick(this, level);
            }
        }
        if (this.traitFired(TRAIT_SHRIEK) && prevPos.distanceToSqr(nextPos) > 1.0E-4D) {
            BallExtraTraits.shriekPathOnly(this, level, this.traitFired(TRAIT_PIERCE),
                    prevPos, nextPos, this.phantomShriekPathCooldowns, this.tickCount);
        }
        if (this.profile().tidalSurge() && this.traitFired(TRAIT_TIDAL)) {
            this.setTidalSurge(this.isInWater());
        }
    }

    private void triggerPhantomImpactEffects(ServerLevel level, Vec3 hitPos, Vec3 moveDelta, boolean isEntityHit) {
        if (BallBehavior.isGoldShiny(this.getItem())) {
            this.refreshGoldLureWindow();
        }
        if (this.profile().hasFlag(BallBehavior.BallProfile.FLAG_PULSE) && this.traitFired(TRAIT_PULSE)) {
            RedstonePulse.detonate(level, hitPos);
        }
        if (!isEntityHit && this.traitFired(TRAIT_SPIKE)) {
            BallExtraTraits.shootSpikes(level, hitPos, moveDelta, this.getOwner(), this.piercesArmor());
        }
        if (this.traitFired(TRAIT_SHRIEK) && this.tickCount - this.lastPhantomImpactBurstTick >= 4) {
            this.lastPhantomImpactBurstTick = this.tickCount;
            BallExtraTraits.shriekImpactOnly(this, level, hitPos, this.traitFired(TRAIT_PIERCE), null);
        }
    }

    public void setPhantomReplay(boolean v) {
        this.phantomReplay = v;
        this.entityData.set(PHANTOM_REPLAY, v);
    }

    public boolean isPhantomReplay() {
        return this.phantomReplay || this.entityData.get(PHANTOM_REPLAY);
    }

    /** 虚影回放的回落速度（步进速度过小时用） */
    private double phantomFallbackSpeed;

    public void setPhantomFallbackSpeed(double v) {
        this.phantomFallbackSpeed = v;
    }

    /**
     * 虚影弹射物逐刻推进：由所属虚影按录制的真实轨迹推送下一位置，并沿线段扫掠命中
     * （冷却 10 刻防止一帧多次命中；绝不碎裂、绝不掉物、绝不可拾取）。
     */
    public void stepPhantomReplay(ServerLevel level, Vec3 nextPos, boolean backstab) {
        this.stepPhantomReplay(level, nextPos, backstab, false, null, null, false);
    }

    public void stepPhantomReplay(ServerLevel level, Vec3 nextPos, boolean backstab, boolean allowZeroStepHit) {
        this.stepPhantomReplay(level, nextPos, backstab, allowZeroStepHit, null, null, false);
    }

    public void stepPhantomReplay(ServerLevel level, Vec3 nextPos, boolean backstab,
                                  boolean allowZeroStepHit,
                                  java.util.List<TimeRecordBuffer.RecordedProjectile.RecordedHit> tickHits,
                                  java.util.List<TimeRecordBuffer.RecordedProjectile.RecordedImpact> tickImpacts,
                                  boolean isEndpointTick) {
        Vec3 prevPos = this.position();
        Vec3 delta = nextPos.subtract(prevPos);
        double stepSpeed = delta.length();
        this.setDeltaMovement(delta);
        this.setPos(nextPos.x, nextPos.y, nextPos.z);
        this.setPhantomBackstab(backstab);
        this.rollTraitsOnce();
        if (this.wisdomUsesLeft < 0 && this.profile().wisdom() > 0) {
            this.wisdomUsesLeft = this.profile().wisdom();
        }
        boolean hasHits = tickHits != null && !tickHits.isEmpty();
        boolean hasImpacts = tickImpacts != null && !tickImpacts.isEmpty();
        if (!com.mcmodworkspace.rotationcraft.TimeInvertLogic.phantomShouldSweep(stepSpeed, allowZeroStepHit)
                && !hasHits && !hasImpacts) {
            return;
        }
        // 1) 路径段
        if (stepSpeed > 1.0E-4D || allowZeroStepHit || hasHits || hasImpacts) {
            this.tickPhantomPathEffects(level, prevPos, nextPos);
        }
        // 2) 撞击 / 拐点 / 终点段
        boolean blockImpactHandled = false;
        if (tickImpacts != null) {
            for (TimeRecordBuffer.RecordedProjectile.RecordedImpact im : tickImpacts) {
                if (im == null || im.entityHit) {
                    continue;
                }
                Vec3 ip = new Vec3(im.x, im.y, im.z);
                this.triggerPhantomImpactEffects(level, ip, delta, false);
                blockImpactHandled = true;
            }
        }
        boolean corner = this.lastPhantomStepDir != null
                && com.mcmodworkspace.rotationcraft.TimeInvertLogic.isTrajectoryCorner(
                        this.lastPhantomStepDir.x, this.lastPhantomStepDir.y, this.lastPhantomStepDir.z,
                        delta.x, delta.y, delta.z);
        if (!blockImpactHandled && (allowZeroStepHit || corner || isEndpointTick)) {
            Vec3 ip = (corner && !isEndpointTick) ? prevPos : nextPos;
            this.triggerPhantomImpactEffects(level, ip, delta, false);
        }
        if (stepSpeed >= 0.02D) {
            this.lastPhantomStepDir = delta;
        }
        // 3) 实体命中双保险 + 穿透额度上限
        int maxHits = Math.max(this.phantomMaxHits,
                com.mcmodworkspace.rotationcraft.TimeInvertLogic.phantomMaxEntityHits(
                        this.isTough(), this.getPierceLevel(),
                        tickHits != null ? tickHits.size() : 0));
        java.util.Set<UUID> hitTargetsThisStep = new java.util.HashSet<>();
        double hitRadius = Math.max(0.45D, this.getBbWidth() * 0.5D + 0.25D);
        AABB sweep = new AABB(prevPos, nextPos).inflate(hitRadius + 0.5D);
        Entity owner = this.getOwner();
        java.util.List<LivingEntity> sweepHits = new java.util.ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, sweep,
                e -> isValidPhantomTarget(e, owner))) {
            AABB expanded = target.getBoundingBox().inflate(hitRadius);
            boolean hit = expanded.contains(prevPos) || expanded.contains(nextPos)
                    || expanded.clip(prevPos, nextPos).isPresent();
            if (hit) {
                sweepHits.add(target);
            }
        }
        // 按与 prevPos 的距离平方从近到远排序（贴近真实飞行顺序）
        sweepHits.sort(java.util.Comparator.comparingDouble(t -> t.distanceToSqr(prevPos)));
        for (LivingEntity target : sweepHits) {
            if (this.phantomHitsUsed >= maxHits) {
                break;
            }
            int until = this.phantomHitCooldowns.getOrDefault(target.getId(), 0);
            if (this.tickCount < until) {
                continue;
            }
            this.phantomHitCooldowns.put(target.getId(), this.tickCount + 10);
            this.phantomHitsUsed++;
            hitTargetsThisStep.add(target.getUUID());
            Vec3 preVel = target.getDeltaMovement();
            int preHurt = target.hurtTime;
            final LivingEntity phantomHitTarget = target;
            com.mcmodworkspace.rotationcraft.PhantomIFrameTracker.runWithChannel(this.getUUID(), () -> {
            this.onHitEntity(new EntityHitResult(phantomHitTarget, phantomHitTarget.getBoundingBox().getCenter()));
            this.triggerPhantomImpactEffects(level, phantomHitTarget.getBoundingBox().getCenter(), delta, true);
            });
            if (backstab && target.isAlive() && !target.isRemoved()
                    && (target.hurtTime > preHurt || !target.getDeltaMovement().equals(preVel))) {
                double sign = com.mcmodworkspace.rotationcraft.TimeInvertLogic.knockbackDirectionSign(true);
                target.setDeltaMovement(preVel);
                target.knockback(0.35D, sign * delta.x, sign * delta.z,
                        level.damageSources().generic(), 0.0F);
                target.syncVelocity = true;
            }
        }
        // 第二重：实录因果补位（目标仍在 6 格内则补打，否则在原记录点放范围效果）
        java.util.List<UUID> recordedIds = new java.util.ArrayList<>();
        java.util.Map<UUID, Vec3> recordedPos = new java.util.HashMap<>();
        if (tickHits != null) {
            for (TimeRecordBuffer.RecordedProjectile.RecordedHit h : tickHits) {
                if (h != null && h.targetId != null && !recordedIds.contains(h.targetId)) {
                    recordedIds.add(h.targetId);
                }
                if (h != null && h.targetId != null) {
                    recordedPos.putIfAbsent(h.targetId, new Vec3(h.x, h.y, h.z));
                }
            }
        }
        if (tickImpacts != null) {
            for (TimeRecordBuffer.RecordedProjectile.RecordedImpact im : tickImpacts) {
                if (im != null && im.entityHit && im.targetId != null) {
                    if (!recordedIds.contains(im.targetId)) {
                        recordedIds.add(im.targetId);
                    }
                    recordedPos.putIfAbsent(im.targetId, new Vec3(im.x, im.y, im.z));
                }
            }
        }
        for (UUID tid : recordedIds) {
            if (this.phantomHitsUsed >= maxHits) {
                break;
            }
            if (tid == null || hitTargetsThisStep.contains(tid)) {
                continue;
            }
            Entity e = level.getEntity(tid);
            Vec3 rp = recordedPos.getOrDefault(tid, nextPos);
            if (e instanceof LivingEntity target && isValidPhantomTarget(target, owner)) {
                double d2 = Math.min(target.position().distanceToSqr(this.position()),
                        target.position().distanceToSqr(rp));
                if (com.mcmodworkspace.rotationcraft.TimeInvertLogic.isRecordedTargetWithinRange(d2, 6.0D)) {
                    int until = this.phantomHitCooldowns.getOrDefault(target.getId(), 0);
                    if (this.tickCount >= until) {
                        this.phantomHitCooldowns.put(target.getId(), this.tickCount + 10);
                        this.phantomHitsUsed++;
                        hitTargetsThisStep.add(tid);
                        Vec3 preVel = target.getDeltaMovement();
                        int preHurt = target.hurtTime;
                        final LivingEntity phantomHitTarget = target;
                        com.mcmodworkspace.rotationcraft.PhantomIFrameTracker.runWithChannel(this.getUUID(), () -> {
                        this.onHitEntity(new EntityHitResult(phantomHitTarget, phantomHitTarget.getBoundingBox().getCenter()));
                        this.triggerPhantomImpactEffects(level, phantomHitTarget.getBoundingBox().getCenter(), delta, true);
                        });
                        if (backstab && target.isAlive() && !target.isRemoved()
                                && (target.hurtTime > preHurt || !target.getDeltaMovement().equals(preVel))) {
                            double sign = com.mcmodworkspace.rotationcraft.TimeInvertLogic.knockbackDirectionSign(true);
                            target.setDeltaMovement(preVel);
                            target.knockback(0.35D, sign * delta.x, sign * delta.z,
                                    level.damageSources().generic(), 0.0F);
                            target.syncVelocity = true;
                        }
                        continue;
                    }
                }
            }
            this.triggerPhantomImpactEffects(level, rp, delta, false);
        }
    }
    // ⚠️ 必须是 INT，不能是 BYTE（作者 2026-12-06 指出的溢出坑）：
    //    (byte) 999 == -25，回响球的【穿透 999】会直接变成负数穿不动，
    //    组合球拆出来的 499 / 249 同理。穿透额度是「次数」，天然是无界整数。
    private static final EntityDataAccessor<Integer> PIERCE_LEVEL =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WEIGHT =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FROM_CROSSBOW =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_AIRBURST_STAGING =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_WISDOM_ORBIT_TARGET_ID =             SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TOUGHNESS =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BOUNCE =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SETTLED =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ROLLING =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.BOOLEAN);
    /** 【潮涌】状态 —— 球在水里时由服务端置位；客户端据此决定要不要画激流的环绕纹理 */
    private static final EntityDataAccessor<Boolean> TIDAL_SURGE =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.BOOLEAN);
    /**
     * 本趟投掷**生效的特性位**（服务端掷定、自动同步到客户端 —— 客户端只负责按它放粒子）。
     */
    private static final EntityDataAccessor<Integer> FIRED_TRAITS =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.INT);

    /** 虚影弹射物：位置由服务端虚影逐刻推送，客户端不跑本地物理 */
    private static final EntityDataAccessor<Boolean> PHANTOM_REPLAY =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.BOOLEAN);

    /** 【头皮屑】喷射状态（同步到客户端：喷射期间冻结、不闪不抖、不走客户端 onHit） */
    private static final EntityDataAccessor<Boolean> DANDRUFF_SPRAYING =
            SynchedEntityData.defineId(BallPhysicsCore.class, EntityDataSerializers.BOOLEAN);

    /** 判定为静止的速度平方阈值（约 0.03 格/刻） */
    static final double SETTLE_SPEED_SQR = 0.0009D;

    // ===== 特性类词条的「触发概率闸门」（作者 2026-10-13 统一口径）=====
    //
    // 每个常量只控制「它自己那一个词条的那一次触发」，口径全文件统一：
    //   随机源   —— 一律 this.level().getRandom()
    //   比较方向 —— 一律 nextFloat() < 常量
    //   闸门位置 —— 一律包在原触发逻辑的最外层，原逻辑一字不动
    // 当前全部为 1.0F = 100% 必触发，与加闸门之前的行为完全一致。
    // 以后要削弱某个词条，只调它自己那一个常量（调小即按概率触发），
    // 不要动其它常量，也不要把比较方向改反 —— 改反会变成「概率不触发」。
    //
    // 注：照明 / 透镜 / 魔法 / 点金 / 脉冲 / 导电 / 金光闪闪 这几个词条的闸门
    //     落在各自的 helper 类里（BallIlluminate / BallLens / BallMagic /
    //     BallTransmute / RedstonePulse / BallConduction / PiglinLure），
    //     本文件只是调用方，故不在此重复加闸门（否则同一效果会被乘两次概率）。

    // ===== 特性类词条的「本次投掷/发射是否生效」判定（作者 2026-10-13 规格）=====
    //
    // 语义：每个特性各有一个**独立的**判定 —— 这一趟投掷/发射里它到底生不生效。
    //   · 判定时机：球被掷出后**第一个 tick** 判一次，整趟飞行沿用结果（不是每刻掷）。
    //   · 判定概率：由 BallFragments.traitChanceFor(item) 现算 ——
    //       完整球 1.0、半球 0.5、四分之一球 0.25；组合时按份数累加（封顶 1.0）。
    //   · 特性各判各的：同一趟里【魔法】中了、【变形】没中，是完全正常的。
    //
    // 数值类（坚固/感应/智慧N/穿透N/破坏王N）与阈值类（融化/熔融/引雷）**不受本机制影响**。

    /** 【善良】命中同阵营时弹开、不结算伤害 */
    public static final int TRAIT_KINDNESS = 1 << 0;

    /** 【电击】直接伤害按「闪电类型」结算 */

    /** 【变形】耐久耗尽时不变碎、改成原地变方块 */
    public static final int TRAIT_MORPH = 1 << 2;

    /** 【导电】像避雷针一样吸引自然闪电 */
    public static final int TRAIT_CONDUCTION = 1 << 3;

    /** 【照明】下方锥形范围内的生物被染色发光 */
    public static final int TRAIT_ILLUMINATE = 1 << 4;

    /** 【透镜】白天晴天时给下方持续积热 */
    public static final int TRAIT_LENS = 1 << 5;

    /** 【魔法】命中给目标随机 debuff */
    public static final int TRAIT_MAGIC = 1 << 6;

    /** 【魔法】回收到主人手里时给随机 buff */
    public static final int TRAIT_MAGIC_RECOVER = 1 << 7;

    /** 【魔法】那 0.1% 的大奖（在【魔法】判定之上再叠一层） */
    public static final int TRAIT_MAGIC_JACKPOT = 1 << 8;

    /** 【金光闪闪】猪灵全套行为 */
    public static final int TRAIT_GOLD_SHINY = 1 << 9;

    /** 【点金】命中方块时把石头类点成矿物 */
    public static final int TRAIT_TRANSMUTE = 1 << 10;

    /** 【脉冲】命中时让周围金属目标晕头转向 */
    public static final int TRAIT_PULSE = 1 << 11;

    /** 【磁吸】飞行时把身边的金属拽向自己 */
    public static final int TRAIT_MAGNET = 1 << 12;

    /** 【磁性】飞行途中朝铁磁性目标偏航 */
    public static final int TRAIT_MAGNETIC = 1 << 13;

    /** 【移形换位】珍珠（含带它的组合球）击中其它生物时与它换位 */
    public static final int TRAIT_TRANSPOSE = 1 << 14;

    // ===== 2026-10-16 补：这六条「其它类」词条此前**没进概率系统** =====
    //
    // ⚠️ 作者 2026-10-16 指出：**其它类特性词条切开要均分概率、组合时再相加**。
    //    这条规格本来就实现好了（`traitChance` 按份数现算、`rollTraitsOnce` 发射时判一次），
    //    但上面那 15 位只覆盖了一部分词条 —— 下面这六条当时是**直接用 `hasFlag` / 字段判**的，
    //    于是它们**恒为 100%**，切开后不按份数分红。
    //    （【忠诚】不在此列：它是「唯一特性」，不参与切球。）

    /** 【敛财】绿宝石球 —— 击中时给被击中者挂【腰缠万贯】 */
    public static final int TRAIT_MONEY = 1 << 15;

    /** 【封印】符箓球 —— 封玩家快捷栏 / 封怪物攻击并打掉它手里的球 */
    public static final int TRAIT_SEAL = 1 << 16;

    /** 【尖刺】滴水石球 —— 击中 / 碰撞 / 破碎时射出 8 枚滴水石锥 */
    public static final int TRAIT_SPIKE = 1 << 17;

    /** 【尖啸】回响球 —— 投出后无飞行过程，直接到终点并在路径上炸出监守者音波 */
    public static final int TRAIT_SHRIEK = 1 << 18;

    /** 【穿甲】回响球 —— 造成的伤害改为「真实物理伤害」（无视护甲、仍吃减伤） */
    public static final int TRAIT_PIERCE = 1 << 19;

    /** 【潮涌】潮汐球 —— 入水后不受重力、速度 ×3，并环绕激流纹理 */
    public static final int TRAIT_TIDAL = 1 << 20;
    /** 【松散】—— 有概率回收材料（仅圆石球携带） */
    public static final int TRAIT_LOOSE = 1 << 21;
public static final int TRAIT_EVOCATION = 1 << 23;
    public static final int TRAIT_DANDRUFF = 1 << 24;
    public static final int TRAIT_FLUORESCENCE = 1 << 25;

    /**
     * 这一颗球允不允许触发「<b>主球专属</b>」的效果。
     *
     * <p>多重射击（原版弩附魔）会一次复制出好几颗球，而<b>有些效果是对掷出者本人生效的</b> ——
     * 目前唯一一个是 {@link #TRAIT_TRANSPOSE 【移形换位】}：它把**掷出者和被击中的目标对调位置**。
     * 那种效果连发三次就是灾难（人被连着丢到三个不同的地方），所以它们<b>只认主球</b>。</p>
     *
     * <p><b>其余一切效果照常在附属弹上生效</b> —— 伤害、穿透、潮涌、忠诚、熔融、引雷……
     * 附属弹只是「落定即碎、不回家、不触发主球专属效果」，它不是半成品。</p>
     *
     * <p>将来若再有「对掷出者产生较大变化」的效果，把它的判据挂到这一处即可，
     * 不用再去 BallAmmo 那边逐个清 profile。</p>
     */
    private boolean primaryOnlyEffectAllowed() {
        return !this.multishotSide;
    }



    /** 是否已经为本趟投掷掷过 —— 保证「一次投掷只判一次」。 */
    private boolean traitsRolled;

    /** 某个 profile 是否带着这个特性位。 */
    public static boolean hasTrait(BallBehavior.BallProfile profile, int traitBit) {
        return BallTraitMapping.hasTrait(profile, traitBit);
    }

    /** 这颗球实际带着哪些特性（还没掷概率）。 */
    private int ownedTraits() {
        int bits = 0;
        // ⚠️ 扫描范围必须覆盖**所有已定义的 TRAIT_* 位**（现在最高是 1 << 20）——
        //    只扫 16 位的话，晚加的词条位永远扫不到，表现就是「携带了但从不触发」。
        for (int bit = 0; bit < 32; bit++) {
            if (hasTrait(this.profile(), 1 << bit)) {
                bits |= 1 << bit;
            }
        }
        return bits;
    }

    /**
     * 某个特性在本趟投掷里的触发概率（作者 2026-10-13 规格）。
     *
     * <p>与数值类词条一样，概率随份数携带：完整球 1.0 / 半球 0.5 / 四分之一球 0.25；
     * 组合球只统计**真正带着这个词条的那些份**，各自 + 本份大小，封顶 1.0。</p>
     *
     * <p>例：1 个红石四分之一球 + 3 个没有【脉冲】的 → 【脉冲】25%；
     * 2 个四分之一球都带 → 50%；4 个都带 → 100%。</p>
     */
    private float traitChance(int traitBit) {
        ItemStack stack = this.getItem();
        Item item = stack.getItem();
        if (item == ModItems.COMBO_BALL.get()) {
            List<Integer> indexes = BallFragments.parseIndexes(
                    stack.getOrDefault(ModComponents.COMBO_SOURCES.get(), ""));
            float per = indexes.size() <= 2 ? 0.5F : 0.25F;
            float sum = 0.0F;
            for (int index : indexes) {
                if (index < 0 || index >= BallFragments.sources().size()) {
                    continue;
                }
                BallBehavior.BallProfile part =
                        BallBehavior.profileFor(new ItemStack(BallFragments.sources().get(index)));
                if (hasTrait(part, traitBit)) {
                    sum += per;
                }
            }
            return Math.min(1.0F, sum);
        }
        if (!hasTrait(this.profile(), traitBit)) {
            return 0.0F;
        }
        if (item == ModItems.BALL_HALF.get()) {
            return 0.5F;
        }
        if (item == ModItems.BALL_QUARTER.get()) {
            return 0.25F;
        }
        return 1.0F;
    }

    /**
     * **伪随机保底**：按「球的来源 + 词条」记账的连续未触发次数（作者 2026-10-13 规格）。
     *
     * <p>键是**扔出这颗球的那个实体**的 UUID（玩家与怪物一视同仁），值是 16 个计数 ——
     * <b>每个特性位各自一个计数器</b>，互不影响。</p>
     *
     * <p>触发后该位清零；全部为 0 时整个条目会被移除，避免长跑后越攒越多。</p>
     */
    public static void clearRuntimeCaches() {
        BallTraitPity.clearRuntimeCaches();
        BallShatterDrops.clearRuntimeCaches();   // 配方缓存也要清（数据包重载后配方可能全变）
        BALL_CAP_LAST_CHECK.clear();
        BallIlluminate.clearRuntimeCaches();
        com.mcmodworkspace.rotationcraft.BallLightManager.clearRuntimeCaches();
    }


    /**
     * 每趟投掷**只判一次**：把球带着的每个特性各掷一次，
     * 每个特性用它**自己的概率**、并享受**它自己的保底计数**。
     */
    void ensureWisdomUsesInitialized() {
        if (this.wisdomUsesLeft < 0 && this.profile().wisdom() > 0) {
            this.wisdomUsesLeft = this.profile().wisdom();
            this.wisdomGravityBefore = false;
        }
    }

    protected void rollTraitsOnce() {
        this.ensureWisdomUsesInitialized();
        if (this.traitsRolled) {
            return;
        }
        // ⚠️ 只在服务端掷！客户端球实体也会 tick，但它不是权威 ——
        //    而且保底计数是 static，两端各掷会把同一个计数器互相冲掉
        //    （2026-10-13 实测日志：判定全在 Render thread、保底却永远攒不满，就是这个）。
        if (this.level().isClientSide()) {
            return;
        }

        this.traitsRolled = true;
        // 【粘附】的「掷骰已发生」标记——即使这条球没有粘附也要置上，
        // 否则 isStickActivated() 会一直以为还没掷过。
        this.stickRolled = true;

        RandomSource random = this.getRandom();
        Entity owner = this.getOwner();
        int fired = 0;

        // ===== 统一遍历所有「每趟投掷掷定一次」的概率词条（作者 2026-12-06 重构）=====
        //
        // 原来是一个 32 位位掩码 + 固定 int[32] 保底数组：
        //   · 词条一多就撞 32 上限；
        //   · 「第几位是什么」只能靠隐式约定，加一条超出就静默失效；
        //   · 组合类词条（【粘附】）还得自己在外面写一段裸随机，享受不到保底。
        //
        // 现在全部走 BallChanceTrait 声明 + BallTraitPity 统一保底：
        // 加新词条只需在枚举里加一行，概率解析与保底都自动获得。
        for (BallChanceTrait trait : BallChanceTrait.PER_THROW) {
            double chance;
            if (trait.mode() == BallChanceTrait.Mode.FRACTION_BY_PART) {
                // 份数均分：完整 1.0 / 半球 0.5 / 四分之一 0.25，组合球按携带份累加
                chance = this.traitChance(trait.traitBit());
            } else {
                // 直接读 BallProfile 的概率字段（组合类词条走这条）
                chance = this.profileChanceOf(trait);
            }
            if (chance <= 0.0D) {
                continue;   // 没这条词条 / 被互斥压掉 / 完整球上的组合类词条 —— 不掷、不污染保底
            }
            boolean hit = BallTraitPity.roll(owner, random, trait.id(), chance);
            if (hit && trait.mode() == BallChanceTrait.Mode.FRACTION_BY_PART) {
                fired |= trait.traitBit();
            }
            if (trait == BallChanceTrait.STICK) {
                this.stickTriggered = hit;
            }
        }
        this.getEntityData().set(FIRED_TRAITS, fired);
    }

    /**
     * 取「直接读 profile 概率字段」类词条的实际概率。
     *
     * <p>组合类词条（{@code comboOnly}）在完整球上一律返回 0 —— 携带但不生效，
     * 也不该拿它去污染保底计数。</p>
     */
    private double profileChanceOf(BallChanceTrait trait) {
        if (trait.comboOnly() && !BallExtraTraits.isComboBall(this.getItem())) {
            return 0.0D;
        }
        if (trait == BallChanceTrait.STICK) {
            // 用 profile()（已过互斥表）而不是 rawProfile()：被【粘附】压掉的词条不该再掷
            return Math.min(1.0D, this.profile().stickChance());
        }
        if (trait == BallChanceTrait.NURTURE) {
            return Math.min(1.0D, this.profile().nurture());
        }
        return 0.0D;
    }

    /** 本趟投掷里，这个特性生不生效（{@code TRAIT_*} 之一）。 */
    public boolean traitFired(int traitBit) {
        if (!this.traitsRolled && !this.level().isClientSide()) {
            this.rollTraitsOnce();
        }
        return (this.getEntityData().get(FIRED_TRAITS) & traitBit) != 0;
    }
    /**
     * 【破坏王】砸掉方块后保留的速度比例。
     *
     * <p>作者 2026-10-10 明确：<b>减速保留</b>（0.85，砸一块掉 15%）。
     *    上一版我误听成「完全不减速」改成了 1.0，已改回。</p>
     *
     * <p>作者真正要的是「<b>别因为反弹让球老是往下掉</b>」—— 那是砸完之后又走了
     * {@code bounceOff()} 导致的，见 {@code onHit} 的方块分支。</p>
     */

    /**
     * 【破坏王】已经砸掉的方块数。
     *
     * <p>作者 2026-10-10 指定：【破坏王10】—— 额度取自 profile 的 breaker 字段
     * 次破坏方块的机会，用完就再也砸不动（不再破坏、也不再扣耐久）。</p>
     *
     * <p>另外，速度衰减到静止阈值以下时也会提前收手 —— 免得下一 tick 速度
     * 刚好微微回升时又来砸一块。</p>
     */
    int breakerUsed;

    /** 静止后存活时长：2 分钟 = 2400 刻 */
    private static final int SETTLED_LIFETIME_TICKS = 2400;

    /**
     * 反弹时把球沿碰撞面法线推离的距离。
     *
     * <p>投射物命中后会被摆到方块<b>表面</b>上，而球的判定盒有 0.25 高 ——
     * 球心贴面意味着下半截嵌在方块里，下一 tick 一动就再次命中地面，
     * 于是每 tick 扣一次耐久。</p>
     */
    private static final double SURFACE_PUSH = 0.02D;


    /** 静止后准星拾取外扩半径 —— 球碰撞箱已与模型统一为 0.5 格（金球 1.0 格），外扩归零以严丝合缝贴合碰撞箱与模型 */
    private static final float PICK_RADIUS = 0.0F;

    /** 飞行中的准星拾取外扩半径 —— 同样归零，避免 Jade 与准星隔空选中 */
    private static final float FLYING_PICK_RADIUS = 0.0F;

    /** 接球时承受的伤害比例 —— 作者指定：原本的一半 */
    private static final float CATCH_DAMAGE_RATIO = 0.5F;

    // （这里原本有个 SPEED_DAMAGE_CAP = 3.0 的伤害上限，作者 2026-10-07 要求去掉，
    //   所以常量本身也一并删了 —— 免得留个名字让人以为还有上限。）

    /**
     * 投掷者要等多少刻之后才能接回自己扔出的球（0.5 秒）。
     *
     * <p>只挡「出手瞬间立刻收回」—— 再往后就是正常的接球，该接得到。</p>
     */
    private static final int OWNER_SELF_PICKUP_DELAY_TICKS = 10;

    /**
     * 出手后的「无害期」：0.1 秒 = 2 刻（作者指定）。
     *
     * <p>贴脸投掷（对着脚边的墙、或往下砸）时球会立刻反弹回来，而那一下速度还满着，
     * 容易把投掷者自己打伤。前 2 刻不结算命中伤害即可避开这一下；
     * 反弹、滚动等物理行为不受影响，只是这段时间内不扣血。</p>
     */
    private static final int SPAWN_GRACE_TICKS = 2;

    /**
     * 被外力撞开后，「禁止判定静止」的窗口（刻）。
     *
     * <p>已经停在地上的球被别的球撞、或者被玩家蹭到之后，本该滚出去一段。
     * 但静止判定只看「速度是否低于 {@link #SETTLE_SPEED_SQR}」——
     * 碰撞刚传过来的速度往往就在阈值附近，下一 tick 立刻又被判回静止，
     * 表现就是「已经静止的球怎么撞都不动」。给一个免疫窗口，让它先滚出去再说。</p>
     */
    private static final int IMPULSE_GRACE_TICKS = 12;

    /**
     * 低于这个竖直速度的向上分量直接抹平（格/刻）。
     *
     * <p>球的重力本来就小，一丁点向上的残余速度够它飘很久 ——
     * 看着就像球自己无端飞起来。这个阈值远低于正常反弹速度
     * （3 格高度落下约反弹 0.24 格/刻），所以不会误伤真正的弹跳。</p>
     */
    private static final double MIN_BOUNCE_UP_SPEED = 0.08D;

    /**
     * 球与球判定为「撞上」的中心距离（格）。
     *
     * <p>球的碰撞箱宽 0.25，取 0.35 留一点余量 —— 连续碰撞检测就靠这个半径去判
     * 「这一 tick 的路径有没有擦到对方」。</p>
     */
    private static final double CONTACT_DISTANCE = 0.35D;


    /** 【空气动力球】回归的起始速度（格/刻）—— 参考忠诚附魔：起步不快，然后加速 */
    static final double RETURN_BASE_SPEED = 0.6D;

    /** 【空气动力球】回归每刻的加速度 */
    static final double RETURN_ACCEL = 0.09D;

    /** 【空气动力球】回归速度上限 */
    static final double RETURN_MAX_SPEED = 4.0D;

    /** 【空气动力球】离主人多近算「到家」（格） */
    static final double RETURN_ARRIVE_DISTANCE = 1.8D;

    /** 直飞被挡时，往主人上方逐格试探的最大步数（每步 1 格） */
    static final int RETURN_CLIMB_STEPS = 8;

    /** 视线/穿墙采样的步长（格） */
    static final double PATH_SAMPLE_STEP = 0.5D;
    /**
     * 回归方向的重新计算间隔（刻）。
     *
     * <p>⚠️⚠️ <b>必须是 5，不要改成 1</b>（作者 2026-11-01：「原来是丝滑并且很快飞回来，
     * 现在一动一停」—— 1.2.0.81 把它改成 1 就是那次回归手感坏掉的直接原因）。</p>
     *
     * <p>方向由 {@link #chooseReturnDirection} 给出，而那个方法会做「直线是否通」的
     * 采样判定：直线通就朝主人、不通就往上抬几格绕过去。玩家一移动、或者球贴着障碍物
     * 边缘时，那条判定会**时通时不通** —— 每刻重算的话方向就在「直线」与「抬升点」
     * 之间来回跳，球于是上下左右摆，表现正是「一动一停」。</p>
     *
     * <p>隔几刻定一次方向就够：球在这几刻里沿同一个方向持续推进，速度照常累加，
     * 观感是「丝滑地一口气飞回来」。</p>
     */
    static final int RETURN_RETARGET_INTERVAL = 5;

    /**
     * 「悬空」总兜底的计时上限（刻）。
     *
     * <p>见 {@link #tickNoGravityStall()}。取 <b>100 刻 = 5 秒</b>。</p>
     */
    private static final int NO_GRAVITY_STALL_LIMIT = 100;

    /** 「无重力 + 完全静止」已经持续了多少刻（见 {@link #tickNoGravityStall()}） */
    private int noGravityStallTicks;

    /**
     * <b>悬空总兜底</b> —— 无重力 + 完全静止持续 {@value #NO_GRAVITY_STALL_LIMIT} 刻就强制放开重力。
     *
     * <h2>为什么要一条「与具体路径无关」的兜底</h2>
     * <p>球一共有 <b>5 条</b>会 {@code setNoGravity(true)} 的路径：
     * 【潮涌】（{@code tickTidalSurge}）、【智慧】（追踪中 + 初始化）、回归（起飞 + 每刻维持）。
     * 它们各自都配了「还原重力」，但只要<b>任何一条因为某个没预料到的条件没走到还原</b>，
     * 球就会永久悬停在半空 —— 更麻烦的是 {@code setSettled()} 在 {@code isNoGravity()} 时
     * <b>拒绝进入静止态</b>，于是它既不落地、也不静止、也走不到 2400 刻的自动消失。</p>
     *
     * <p>作者 2026-10-17 报「还是有悬空的球」，而那颗球是<b>空心铜球</b>（没有【智慧】词条）——
     * 说明智慧那段的还原压根不会执行。逐条去堵已经被证明会漏，所以这里改成
     * <b>与路径无关的总兜底</b>：只要球「无重力 + 完全静止」撑够 5 秒，一律强制放开重力。</p>
     *
     * <h2>为什么不会误伤</h2>
     * <ul>
     *   <li><b>尖啸飞行中</b>（{@link #isShriekFlying()}）—— 速度是 32，不静止，排除；</li>
     *   <li><b>回归途中</b>（{@code homingBack}）—— 每刻都在加速，且它自己有超时兜底，排除；</li>
     *   <li><b>【潮涌】入水</b> —— 水里球会被水流推、且在浮沉，另外下面还单独用
     *       {@code isInWater()} 挡了一层。</li>
     * </ul>
     * <p>真正会命中这条的，是<b>那些「既无重力又不动」的球</b> —— 也就是玩家看到的悬空球。</p>
     */
    private void tickNoGravityStall() {
        if (!(this.level() instanceof ServerLevel)) {
            return;   // 客户端不参与判定
        }
        boolean hovering = this.isNoGravity()
                && !this.stickActive && !this.isDandruffSpraying()
                && !this.isShriekFlying()
                && !this.homingBack
                && !this.isActiveMagneticPulling()   // 0.1× 主动吸引起步速度 0.045 < 0.05，别误判成悬空停滞（作者 2026-12-16）
                && !this.isInWater()
                && this.getDeltaMovement().lengthSqr() < 0.0025D;   // 速度 < 0.05 格/刻
        if (!hovering) {
            this.noGravityStallTicks = 0;
            return;
        }
        if (++this.noGravityStallTicks < NO_GRAVITY_STALL_LIMIT) {
            return;
        }
        this.noGravityStallTicks = 0;
        this.setNoGravity(false);
        // 放开重力后**必须放掉落定**：正常物理接管，球下一 tick 就会开始下落。
        this.setSettled(false);
        RotationCraft.LOGGER.info("[ball] 悬空兜底：无重力且静止已满 {} 刻，强制放开重力（位置 {}）",
                NO_GRAVITY_STALL_LIMIT, this.position());
    }

    /**
     * 回归的<b>时间上限</b>（刻）—— 超过就放弃回归、还原「恼鬼三件套」。
     *
     * <p>作者 2026-10-16 报的「偶尔出现悬在空中的球」：回归期间球是 noPhysics + 无重力的，
     * 而且拒绝进入静止态；一旦回归卡住不结束（在障碍里打转、方向一直选不通），
     * 它就会<b>永远悬空飞、永不落定也不消失</b>。</p>
     *
     * <p>取 <b>600 刻（30 秒）</b>：正常回归几秒内就该到主人手里，30 秒还没到必然是卡住了 ——
     * 这时宁可让它掉下来落地，也不要留一颗飘着的球。</p>
     */
    protected static final int RETURN_GIVE_UP_TICKS = 600;

    /** 超时上限的封顶值（刻）—— 防止极小倍率下 600/scale 整数溢出（作者 2026-12-07） */
    private static final int RETURN_GIVE_UP_MAX_TICKS = 6000;

    /**
     * 回归启动前的等待刻数 —— <b>0.5 秒 = 10 刻</b>（作者 2026-11-02：「为回归功能在落地后
     * 添加 0.5s 的等待时间，不要立即回归」）。
     *
     * <p>球一落定就被拽走的话，玩家看不到它停下来的样子；而且刚落地那几刻位置还在微调
     * （settleDrop 坐实、与地面的浮点贴面修正），立刻起飞会把这些微调带进飞行轨迹。</p>
     */
    static final int HOMING_DELAY_TICKS = 10;

    /**
     * 球在水里泡这么多刻，就当它「落定」了。
     *
     * <p>水里的球被浮力托着，速度永远压不到静止阈值以下，正常那套落定判定根本走不到 ——
     * 于是掉进水里就永远不会启动回归（作者反馈的 bug）。这里给个替代条件：
     * 泡够 1 秒，该回家就回家。离开水面会清零。</p>
     */
    private static final int WATER_SETTLE_TICKS = 20;

    /**
     * 兜底落定的速度阈值（平方）—— 比严格静止阈值（0.03）宽松得多。
     *
     * <p>球卡在方块边缘打转时，速度常常在 0.05~0.08 之间晃，永远压不到 0.03 以下。</p>
     */
    private static final double STUCK_SPEED_SQR = 0.01D;

    /** 低速持续多少刻就当球停下了（1 秒） */
    private static final int STUCK_SETTLE_TICKS = 20;

    private @Nullable IntOpenHashSet piercingIgnoreEntityIds;

    /** 撞击实体并反弹后，对同一实体的短暂免重击冷却（刻）：防止球黏在目标膨胀碰撞箱内连续多刻重复触发 onHitEntity */
    private static final int ENTITY_REHIT_COOLDOWN_TICKS = 6;

    /** 最近一次被本球撞击反弹的实体 ID 与冷却结束刻（仅运行时有效，防黏壳连击） */
    private int lastHitEntityId = -1;
    private int lastHitEntityUntilTick = -1;


    /**
     * <b>【一杆清台】用的计数</b>（作者 2026-12-05 指定）：这一趟飞行里，
     * 「弹射之后撞到生物」的次数。
     *
     * <p>语义是「落地前」：撞到朝上的方块面（{@code Direction.UP}）或进入静止态就清零，
     * 撞墙 / 撞天花板不算。达到 3 次时发给主人。
     */
    private int airborneBounceEntityHits = 0;

    // ===== 【粘附】状态（作者 2026-12-05）=====
    //
    // 【粘附 N】是粘液球的**组合类**词条：组合球首次碰撞就吸附在目标上、
    // 每刻做一次命中判定、每次扣 5 点耐久，共 N 次（N = 原【弹性】值）。
    //
    // ⚠️ 这里**故意不做持久化**（不写 NBT）：吸附是一次投掷过程中的临时状态，
    //    球一旦被回收就变回物品，下次掷出是新的实体、新的状态。

    /** 是否正在吸附在目标上 */
    /** 吸附瞬间的速度（effectiveSpeed() 在粘附期间读它，避免速度被清零后伤害恒 0） */
    double stickImpactSpeed;
    boolean stickActive;
    /** 脱离后的沉默标记：本实体不再吸附、不再触发任何词条，直到重新掷出 */
    boolean stickSilenced;
    /** 吸附后的等待刻数（0.5 秒 = 10 刻，让玩家看清「粘上了」） */
    int stickDelayTicks;
    /** 剩余判定次数（初值 = 原【弹性】值） */
    int stickHitsRemaining;
    /** 吸附实体时的目标 UUID；吸附方块时为 null */
    java.util.UUID stickTargetEntityId;
    /** 球相对目标的偏移（随目标移动） */
    net.minecraft.world.phys.Vec3 stickEntityOffset = net.minecraft.world.phys.Vec3.ZERO;
    /** 吸附方块时的方块位置；吸附实体时为 null */
    net.minecraft.core.BlockPos stickBlockPos;
    /** 吸附方块时的碰撞面 */
    net.minecraft.core.Direction stickBlockFace;
    /** 吸附方块时的锚点坐标 */
    net.minecraft.world.phys.Vec3 stickAnchorPos = net.minecraft.world.phys.Vec3.ZERO;
    /** 脱离时向外推的方向 */
    net.minecraft.world.phys.Vec3 stickDetachDir = net.minecraft.world.phys.Vec3.ZERO;
    /**
     * 【滚雪球】的重抽轮次（作者 2026-12-05 特别强调）。
     *
     * <p>原来子球是用「母球 UUID + 序号」做种子稳定选定的 —— 一颗球从头到尾都是同一批子球。
     * 但【粘附】每刻判定一次，作者要求<b>每次都重新生成 x 个随机雪球</b>再合并。
     * 所以把它混进种子：轮次一变，整批子球就换一批。</p>
     */
    int snowballRollEpoch;

    /**
     * <b>「现在正在做粘附判定」的服务端标记</b>（作者 2026-12-06）。
     *
     * <p>{@code stickStrike} 整段用 try/finally 置真 —— 期间<b>任何</b>伤害
     * （直接 hurtServer、引雷闪电、熔融烧伤、当场射出的尖刺锥子……）都算粘附伤害，
     * 由 {@code BallStickDamageGuard} 统一处理成「无视且不产生无敌帧」。</p>
     *
     * <p>⚠️ 用 ThreadLocal 而不是实例字段：伤害结算可能在别的上下文里重入
     * （锥子命中、闪电落地），实例字段会被「同一颗球的另一次判定」误清。</p>
     */
    public static final ThreadLocal<Boolean> IN_STICK_STRIKE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /**
     * <b>本趟投掷的【粘附】掷骰结果</b>（作者 2026-12-06）。
     *
     * <p>⚠️ 必须「每趟只掷一次」：原来是在每次 {@code beginStick} 里掷，
     * 于是同一颗球连续反弹时会反复重掷 —— 概率被放大成「迟早会中」，
     * 违背「每趟按概率生效一次」的规则。</p>
     *
     * <p>在 {@code rollTraitsOnce()} 里连同其它词条一次性掷定（服务端）。</p>
     */
    private boolean stickRolled;
    boolean stickTriggered;
    private int settledTicks;

    /** 剩余多少刻内禁止判定静止（被撞飞 / 被推开之后的一小段） */
    private int impulseTicks;


    /** 【空气动力球】：这颗球静止后要自己飞回主人 */
    boolean returnToOwner;

    /**
     * <b>基础回归速度倍率</b>（作者 2026-12-07 数值化）。
     *
     * <p>标准回归速度 = {@code 1.0}；<b>默认 {@code 0.0} = 不回归</b>。</p>
     * <p>【空气动力球】与【忠诚】都把它抬到 {@code 1.0}（取 max，两者不叠加）；
     * 磁引手环走下面的 {@link #returnSpeedBonus}，因此定稿的三种组合是：
     * 手环单独 = {@code 0.25}、附魔/忠诚 = {@code 1.0}、两者齐 = {@code 1.25}。</p>
     */
    double baseReturnSpeed;

    /**
     * <b>额外回归速度加成</b>（磁引手环 +0.25）。
     *
     * <p>只在<b>出手那一刻</b>由投掷/发射路径写入一次，绝不做每刻全服扫描。</p>
     */
    double returnSpeedBonus;

    /**
     * <b>磁引手环被动吸引已持续的刻数</b>（作者 2026-12-15）。
     *
     * <p>只服务「每满 100 刻扣 1 点耐久」的节奏（见 {@code MagneticBraceletItem#shouldDrainDurabilityAtTick}）。
     * 不持久化 —— 球被打断重来就从 0 重新数。</p>
     */
    int braceletPassiveDrainTicks;

    // ===== 长按右键主动吸引（作者 2026-12-15）=====

    /** 主动吸引的有效截止时刻（游戏刻）—— 超过它就算「松手了」 */
    long activePullUntilTick;

    /** 当前拉着这颗球的玩家 UUID */
    java.util.UUID activePullerId;

    /** 主动吸引用的回归速度倍率（默认 0.1） */
    double activePullSpeed;

    /** 主动吸引已持续的刻数 —— 既用于「越飞越快」，也用于耐久节奏 */
    int activePullTicks;

    /** 主动吸引的飞行方向（隔几刻重算一次，与 returnDirection 同一套思路） */
    Vec3 activePullDirection;

    /** 正在回家的路上（回归期间免重力，免得飞一半掉下去） */
    protected boolean homingBack;

    /** 回归已经飞了几刻 —— 用来做「越飞越快」的加速 */
    protected int homingTicks;

    /** 已经等了多久还没起飞（见 HOMING_DELAY_TICKS）。起飞后归零。 */
    protected int homingDelayTicks;

    /** 上一刻是否在实心里 —— 用来把「连续实心段」和「被空气隔开的另一段」区分开 */
    protected boolean wasInsideBlock;


    /** 当前这一段回归用的方向（隔几刻才重算一次，见 RETURN_RETARGET_INTERVAL） */
    Vec3 returnDirection;

    /** 连着泡在水里的刻数 —— 够了就当作「落定」，见 WATER_SETTLE_TICKS */
    private int inWaterTicks;
    /** 【潮涌】是否已激活（服务端权威；客户端读同步位） */
    private boolean tidalSurgeActive;
    /** 【潮涌】激活前的重力状态 —— 出水时要还原成它，而不是硬写 false */
    private boolean tidalGravityBefore = true;

    /**
     * <b>本颗球已被狗拦下</b>（作者 2026-11-19 指定）。
     *
     * <p>狗把自身插到球的飞行路线上、被球命中 → 拦截成功。置位后：
     * <ul>
     *   <li>狗<b>不受伤害</b> —— {@code onHitEntity} 在伤害结算之前早退；</li>
     *   <li><b>命中类效果被沉默</b> —— {@code onHit} 里跳过【脉冲】等结算；</li>
     *   <li><b>轨迹类效果照常</b> —— 【感应】的积热、尖啸的路径音波都在 tick 里跑，
     *       这个位管不到它们，也不需要管（作者明确「感应这种轨迹效果无法沉默」）。</li>
     * </ul>
     *
     * <p>拦截<b>失败</b>时这个位保持 false，球按正常流程打中狗（伤害与效果都不沉默）。</p>
     */
    protected boolean interceptedByDog;

    /** 本颗球是否已经被狗拦下（渲染/日志/调试用） */
    public boolean wasInterceptedByDog() {
        return this.interceptedByDog;
    }

    /**
     * 潮涌期间的速度上限 —— 进入潮涌那一刻的速度。
     *
     * <p>用来兜住「不受阻力」那段预乘的副作用：预乘是为了抵消水里的 0.8 衰减，
     * 但 {@code super.tick()} 里到底用哪个衰减系数取决于<b>那一刻</b>球在不在水里 ——
     * 球正好卡在水面时会出现「预乘生效、衰减却按空气算」的情况，速度凭空涨 25%。
     * 涨过这个上限就压回去；它<b>不限制</b>「重新入水再 ×3」——上限在每次进入时按当时的速度重设。</p>
     */
    private double tidalSpeedCap;

    /** 低速持续的刻数 —— 够了就当作「落定」（只给带空气动力球的球用） */
    private int stuckTicks;

    /** 回归期间挂着区块票据的那一格区块；球换区块时要跟着换票据 */
    private ChunkPos ticketChunk;

    /**
     * 这是多重射击复制出来的<b>附属弹</b>。作者指定：附属弹停下来就碎，
     * 不留在地上、也不触发【空气动力球】之类的效果 —— 只有主弹药享受完整待遇。
     */
    boolean multishotSide;

    /**
     * 球自身的热量 —— 感应累积的热量；攒到配置的「融化」阈值（雪球类默认 200）就化掉。
     *
     * <p><b>是 float 而不是 int</b>（2.8.0 改）：热量按「当前速度 / 初速度」折算效率，
     * 慢速飞行时每刻的增量可能远小于 1，用 int 会被直接截成 0 —— 表现就是
     * 「球慢下来之后完全不再积热」。整数化只在显示档位时才做。</p>
     */
    float heat;
    /** 上一次被加热/传导的时刻（0 热量不散热） */
    public int lastHeatedTick = -1000;
    /** 【头皮屑】本趟是否已触发烟幕（含粘附/破碎/静止任一入口） */
    boolean dandruffTriggered;
    /** 【头皮屑】喷射状态：服务端写入同步数据，客户端通过 isDandruffSpraying() 读取 */
    public boolean isDandruffSpraying() {
        return this.entityData.get(DANDRUFF_SPRAYING);
    }

    public void setDandruffSpraying(boolean spraying) {
        this.entityData.set(DANDRUFF_SPRAYING, spraying);
    }
    /** 粘附结束就地锚定喷完剩余烟幕；返回是否已进入锚定喷射态 */
boolean tryAnchorStickSmoke(ServerLevel level, boolean forceBurst) {
        if (BasaltSmokeManager.shouldLaunchStickSmoke(
                this.dandruffStickStacks, this.isDandruffSpraying(), this.isPhantomReplay())) {
            int stacks = this.dandruffStickStacks;
            this.dandruffStickStacks = 0;
            BallStickHelper.finishStickForSmokeAnchor(this);
            Vec3 anchor = this.position();
            BasaltSmokeManager.SmokeCloud cloud = BasaltSmokeManager.startStickSpray(
                    level, anchor, this, this.getId(), stacks);
            this.setDandruffSpraying(true);
            this.dandruffPendingBurst = forceBurst || this.multishotSide || this.shatterOnSettle;
            this.dandruffAnchorPos = anchor;
            this.dandruffSprayEndTick = cloud.sprayEndTick;
            this.setDeltaMovement(Vec3.ZERO);
            this.setRolling(false);
            this.setNoGravity(true);
            return true;
        }
        return false;
    }
    long dandruffSprayEndTick;
    /** 【头皮屑】粘附期间累积的层数（粘附彻底结束后一次性喷满） */
    int dandruffStickStacks;
    // ===== 2.0.0.25 空爆球筒 =====
    private boolean airburstArmed;
    private boolean airburstSilenced;
    private int airburstFlightTicks;
    private int airburstInitialToughness = BallBehavior.NOT_TOUGH;
    private float airburstLaunchSpeed;
    private Vec3 airburstStageOrigin;
    private Vec3 airburstStageDir;
    private float airburstStageReleaseSpeed;
    private double airburstStageRadius;
    private int airburstStageTicks;
    private int airburstStageExpandTicks;
    private int airburstStagePauseTicks;
    private enum AirburstTriggerReason {
        FUSE_TIMEOUT,
        PROXIMITY_ENTITY,
        DEFAULT
    }
    java.util.UUID airburstAimTargetId;
    int airburstReleaseTick = -1;
    int airburstVolleyId = 0;
    private boolean durabilityConsumedThisThrow = false;
    boolean activeDefenseInterceptor;
    boolean activeDefenseIntercepted;
    java.util.UUID activeDefenseTargetId;
    java.util.UUID activeDefenseProtectedPlayerId;
java.util.UUID activeDefenseCarrierId;
    /** \u3010\u5934\u76ae\u5c51\u3011\u55b7\u5c04\u7ed3\u675f\u540e\u662f\u5426\u6b63\u5f0f\u7834\u788e */
    boolean dandruffPendingBurst;
    /** \u3010\u5934\u76ae\u5c51\u3011\u55b7\u5c04\u671f\u95f4\u951a\u5b9a\u4f4d\u7f6e */
    Vec3 dandruffAnchorPos;
boolean thunderTriggeredAtFull = false;
boolean hellfireIgnited = false;

    /**
     * <b>实体状态球的隐藏血量</b>（作者 2026-12-08）。
     *
     * <p>玩家左键 / 武器打它一次扣 1 点，扣完变回掉落物（不是碎裂！）。
     * {@code -1} = 还没初始化，第一次读或第一次受击时取 {@code Config.ballHiddenMaxHp()}。</p>
     *
     * <p>⚠️ <b>只存在实体里，绝不进 ItemStack 组件</b> —— 球一旦以任何形式脱离实体状态
     * （捡起、吸进收纳袋、狗叼走、怪捡走、回归入包），下次扔出来的新实体天然是满血。</p>
     *
     * <p>⚠️ <b>流星锤头不用这套</b>（见各处的 {@code instanceof FlailHeadEntity} 排除）。</p>
     */
    private int hiddenHp = -1;

    /**
     * 隐藏血量的受击冷却（刻）。每次真正扣血后置 {@code 5}（0.25 秒）。
     *
     * <p>没有它的话，站在火里 / 岩浆里每刻都吃一段伤害，5 点血会在 5 刻内（0.25 秒）
     * 直接扣光 —— 而作者要的是「能连敲、但不会被火一瞬烧没」。
     * 5 刻那个间隔正好保住左键连敲的流畅手感。</p>
     */
    private int hiddenHpHurtCooldown = 0;

    /** 隐藏血量两次受击之间的最小间隔（刻）—— 0.25 秒，见 {@link #hiddenHpHurtCooldown} */
    private static final int HIDDEN_HP_HURT_GAP = 5;

    /**
     * 上一次打过诊断日志的热量档位（每跨过一个 {@link #HEAT_DIAG_STEP} 就打一条）。
     *
     * <p>热量是<b>实体内部字段</b>：没进 NBT、也没同步给客户端，所以游戏外只能靠日志看。
     * 作者要求「看攒到多少了」时，翻 latest.log 里 {@code [ball] … 热量} 那几行即可。</p>
     */
    int heatDiagMilestone = Integer.MIN_VALUE;

    /** 热量诊断日志的档位宽度：每跨过这么多点记一条 */
    static final int HEAT_DIAG_STEP = 100;

    /** 距离下次重新扫描还有几刻（扫描很贵，不必每刻做） */
    int scanCooldown;

    /** 上次扫描到的金属矿物格数 */
    int nearbyMetalBlocks;

    /** 上次扫描到的范围内生物（含玩家；每 SCAN_INTERVAL 刻刷新一次） */
    List<LivingEntity> nearbyEntities = List.of();

    /** 上次扫描到的范围内非生物金属感应目标（掷出的金属球、金属流星锤锤头、联动金属实体等） */
    List<Entity> nearbyExtraSenseEntities = List.of();

    /** 上次扫描到的金属矿物位置（每刻给它们升温） */
    List<BlockPos> nearbyOres = List.of();

    /** 磁吸目标：矿物与生物按「热量积累速度」竞争后的胜者 */
    BallProspecting.MagnetTarget magnetTarget;

    /** 上一次扣耐久的刻，用于挡住同一瞬间的重复结算 */
    private int lastDamageTick = Integer.MIN_VALUE;

    /**
     * 命中伤害 —— <b>按「击中速度 ÷ 出手速度」的比例缩放</b>（作者 2026-10-07 指定）。
     *
     * <h2>为什么要这一层</h2>
     * <p>原本伤害是「出手那一刻」定死的，之后球被怎么加速、怎么减速都不影响。
     * 而持球苦力怕那套是<b>拿爆炸当发射药</b> —— 球会被炸到远超正常投掷的速度，
     * 伤害却还是原来那个数，所以「超快的球不疼」。</p>
     *
     * <h2>比例可缩可放、不设上限</h2>
     * <p>作者明确：**两边都要**（比出手快就加成、比出手慢就缩水），而且
     * **不要上限**（参考原版箭矢的直算思路）。所以这里就是最朴素的
     * {@code damage × (击中速度 / 出手速度)}，没有 clamp。</p>
     *
     * <p>基准改用「<b>基础物理速度</b>」{@code profile.physicalVelocity()}（作者 2026-12-08）——
     * 也就是这颗球面板上【初速度】换算成格/刻的值（{@code launchSpeed × 0.15}），
     * 与分子 {@code effectiveSpeed()} 同量纲，也与 {@code heatEfficiency()} 口径一致。</p>
     *
     * <p>所以手扔蓄力、弩的 3.15 高初速、【强弩】【极速】、幻翼俯冲加速 ——
     * <b>全部统一通过 {@code 击中速度 / 基础物理速度} 自然结算</b>，
     * 各发射路径不再需要额外的伤害预乘（那些预乘会和这里重复计算）。</p>
     */
    float impactDamage() {
        // 基准 = 这颗球的基础物理速度（panel 初速度 → 格/刻），与 effectiveSpeed() 同量纲
        double base = this.profile().physicalVelocity();
        if (base <= 1.0E-4D) {
            return this.damage;
        }
        // ⚠️ 用 effectiveSpeed() 而不是 getDeltaMovement()（作者 2026-10-30：
        //    「蓄力期间，球对生物似乎没有碰撞效果」）。
        //
        //   流星锤蓄力（SPIN）时位置由公式摆放、速度被清成 0 ⇒ 原来这里读到 hitSpeed=0
        //   ⇒ ratio=0 ⇒ 伤害恒为 0，打上去毫无反馈。effectiveSpeed() 是给「等效速度」
        //   留的钩子（尖啸那套也在用），锤头可以覆写它返回环绕速度。
        double hitSpeed = this.effectiveSpeed();
        float ratio = (float) (hitSpeed / base);
        float result = this.damage * ratio * this.wisdomHitMultiplier;
        // 【滚雪球】子球伤害叠加到母球（作者 2026-11-27）
        result += this.snowballBonusDamage();

        // 诊断日志：这条链上有好几个量（基础伤害、出手速度、击中速度），
        // 光看画面分不清是哪一环不对 —— 打出来一看就知道。
        // 降级为 debug —— 这条每次命中都打，实测一局刷了 24 条 INFO（作者反馈刷屏）
        // ⚠️ 已改回 debug —— 每命中一次打一条，会刷屏。
        //    而这条正好能把「基础伤害 / 出手速度 / 击中速度」三个量一次摊开。
        //    查清后改回 debug（原来就是 debug —— 每命中一次打一条，会刷屏）。
        RotationCraft.LOGGER.debug("[ball] 命中伤害 {} = 基础 {} × 速度比 {}（击中速度 {} / 基础速度 {}）",
                result, this.damage, ratio, hitSpeed, base);
        return result;
    }


    private float damage = 3.0F;

    /** 发射力度倍率（强弩附魔加成），在 shoot 时乘到初速度上 */
    private float launchMultiplier = 1.0F;
    int launchChargeLevel = 0;
    boolean trampleTriggered = false;
    double tramplePeakY = Double.NEGATIVE_INFINITY;
    long heavyLandOrder = 0L;

    public long getHeavyLandOrder() { return heavyLandOrder; }
    public void markHeavyLandedIfNeeded() {
        if (this.heavyLandOrder <= 0L) {
            this.heavyLandOrder = com.mcmodworkspace.rotationcraft.BallTrampleHelper.nextHeavyLandOrder();
        }
    }

    public void setTramplePeakY(double y) {
        this.tramplePeakY = y;
    }

    public double effectiveTrampleFallDistance(double hitY) {
        boolean ownerFallFlying = this.getOwner() instanceof LivingEntity living && living.isFallFlying();
        double ownerFall = (this.getOwner() instanceof LivingEntity living) ? living.fallDistance : 0.0D;
        return com.mcmodworkspace.rotationcraft.BallTrampleHelper.computeEffectiveTrampleFallDistance(
                this.tramplePeakY, hitY, ownerFall, ownerFallFlying);
    }

    public int getLaunchChargeLevel() { return launchChargeLevel; }
    public void setLaunchChargeLevel(int level) {
        this.launchChargeLevel = Math.max(0, level);
        this.trampleTriggered = false;
    }

    /**
     * 【金光闪闪】的<b>吸引窗口</b>截止时刻（游戏刻）。
     *
     * <h2>规则（作者 2026-10-08 指定）</h2>
     * <p>金球<b>第一次碰撞</b>之后的 5 秒（100 刻）内：</p>
     * <ul>
     *   <li>猪灵与猪灵蛮兵<b>不会被它捡起</b></li>
     *   <li>它们被<b>强制禁用仇恨</b>（清掉记恨与当前攻击目标）</li>
     *   <li>并被这颗金球<b>吸引</b>过去</li>
     * </ul>
     * <p>每次碰撞都会把这个截止时刻往后推 5 秒，所以「撞一下 → 猪灵围过来」可以反复触发。</p>
     */
    private long goldLureUntilTick = 0L;

    /**
     * <b>这颗球是否被苦力怕的爆炸推过</b>（作者 2026-12-07，【子弹我都抓得住！】用）。
     *
     * <p>只有同时满足「苦力怕炸的那一下」「球是它自己发射的」才会置位 ——
     * 玩家扔在地上被苦力怕爆炸波及的球**不算**，否则那条挑战成就就白送了。</p>
     *
     * <p>一旦进入静止态就清零（见 {@code setSettled}），避免球停稳后再被外力推起来蹭成就。</p>
     */
    private boolean creeperBlastBoosted;
    private boolean fromDispenser = false;


    /** 标记「这颗球被苦力怕的爆炸加速过」（由 {@code CreeperBallBehavior.pushNearbyBalls} 调） */
    public void markCreeperBlastBoosted() {
        this.creeperBlastBoosted = true;
    }

    /** 这颗球是否被苦力怕的爆炸加速过 */
    public boolean isCreeperBlastBoosted() {
        return this.creeperBlastBoosted;
    }
    /** 【金光闪闪】的窗口时长：5 秒 */
    public static final int GOLD_LURE_WINDOW_TICKS = 100;

    /** 这颗金球此刻是否处于吸引窗口内 */
    public boolean isGoldLuring(long now) {
        return this.getGoldLureUntil() > now;
    }

    // ==================================================================
    // NBT 持久化（作者 2026-12-07 补）
    // ==================================================================

    /**
     * <b>把关键的运行时状态写进存档</b>。
     *
     * <p>这些字段原来全都只活在内存里 —— 退出重进之后：</p>
     * <ul>
     *   <li>磁引手环 / 空气动力球设的回归速度没了 → 球飞出去不回来；</li>
     *   <li>{@code multishotSide} 丢了 → 多重射击的附属弹被当成真球，开始正常回归、
     *       甚至能被别的怪捡起来；</li>
     *   <li>{@code settled} 丢了 → 已经停在地上的金球重新变「飞行中」，
     *       被 {@code isGoldLureLocked} 判成未落定，于是猪灵永远捡不起它；</li>
     *   <li>耐久与弹射值回落到默认 → 穿过末地门 / 换维度之后手感突变。</li>
     * </ul>
     *
     * <p>父类 {@code Projectile} 已经实现了这一对方法，这里调 {@code super} 之后追加自己的。</p>
     */
    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("rc_toughness", this.getToughness());
        output.putBoolean("rc_settled", this.isSettled());
        output.putInt("rc_bounce", this.getBounce());
        // ---- 回归体系 ----
        output.putBoolean("rc_return_to_owner", this.returnToOwner);
        output.putDouble("rc_base_return_speed", this.baseReturnSpeed);
        output.putDouble("rc_return_speed_bonus", this.returnSpeedBonus);
        output.putBoolean("rc_homing_back", this.homingBack);
        output.putInt("rc_homing_ticks", this.homingTicks);
        output.putBoolean("rc_multishot_side", this.multishotSide);
        output.putBoolean("rc_from_dispenser", this.fromDispenser);
        // ---- 金球吸引窗口 ----
        output.putLong("rc_gold_lure_until", this.goldLureUntilTick);
        // ---- 苦力怕爆炸加速标记（【子弹我都抓得住！】成就用）----
        output.putBoolean("rc_creeper_blast_boosted", this.creeperBlastBoosted);
        // ---- 隐藏血量（作者 2026-12-08：不进 ItemStack，只进实体 NBT，防区块重载回满）----
        output.putInt("HiddenHp", this.hiddenHp);
        output.putFloat("rc_heat", this.heat);
        output.putBoolean("rc_airburst_armed", this.airburstArmed);
        output.putBoolean("rc_airburst_silenced", this.airburstSilenced);
        if (this.airburstAimTargetId != null) {
            output.putString("rc_airburst_aim_target", this.airburstAimTargetId.toString());
        }
        output.putBoolean("rc_durability_consumed", this.durabilityConsumedThisThrow);
        output.putInt("rc_airburst_ticks", this.airburstFlightTicks);
        output.putInt("rc_airburst_init_tough", this.airburstInitialToughness);
        output.putFloat("rc_airburst_speed", this.airburstLaunchSpeed);
        output.putInt("rc_airburst_release_tick", this.airburstReleaseTick);
        output.putInt("rc_airburst_volley_id", this.airburstVolleyId);
        output.putInt("rc_launch_charge_level", this.launchChargeLevel);
        output.putBoolean("rc_trample_triggered", this.trampleTriggered);
        output.putDouble("rc_trample_peak_y", this.tramplePeakY);
        output.putLong("rc_heavy_land_order", this.heavyLandOrder);
        output.putBoolean("rc_active_defense_interceptor", this.activeDefenseInterceptor);
        output.putBoolean("rc_active_defense_intercepted", this.activeDefenseIntercepted);
        if (this.activeDefenseTargetId != null) {
            output.putLong("rc_active_defense_target_msb", this.activeDefenseTargetId.getMostSignificantBits());
            output.putLong("rc_active_defense_target_lsb", this.activeDefenseTargetId.getLeastSignificantBits());
        }
        if (this.activeDefenseProtectedPlayerId != null) {
            output.putLong("rc_active_defense_protected_msb", this.activeDefenseProtectedPlayerId.getMostSignificantBits());
            output.putLong("rc_active_defense_protected_lsb", this.activeDefenseProtectedPlayerId.getLeastSignificantBits());
        }
        if (this.activeDefenseCarrierId != null) {
            output.putLong("rc_active_defense_carrier_msb", this.activeDefenseCarrierId.getMostSignificantBits());
            output.putLong("rc_active_defense_carrier_lsb", this.activeDefenseCarrierId.getLeastSignificantBits());
        }
        output.putBoolean("rc_airburst_staging", this.isAirburstStaging());
        if (this.airburstStageOrigin != null) {
            output.putDouble("rc_airburst_origin_x", this.airburstStageOrigin.x);
            output.putDouble("rc_airburst_origin_y", this.airburstStageOrigin.y);
            output.putDouble("rc_airburst_origin_z", this.airburstStageOrigin.z);
        }
        if (this.airburstStageDir != null) {
            output.putDouble("rc_airburst_dir_x", this.airburstStageDir.x);
            output.putDouble("rc_airburst_dir_y", this.airburstStageDir.y);
            output.putDouble("rc_airburst_dir_z", this.airburstStageDir.z);
        }
        output.putFloat("rc_airburst_stage_speed", this.airburstStageReleaseSpeed);
        output.putDouble("rc_airburst_stage_radius", this.airburstStageRadius);
        output.putInt("rc_airburst_stage_ticks", this.airburstStageTicks);
        output.putInt("rc_airburst_stage_expand", this.airburstStageExpandTicks);
        output.putInt("rc_airburst_stage_pause", this.airburstStagePauseTicks);
    }

    /** 读回 {@link #addAdditionalSaveData} 写下的那些状态（缺字段时用安全默认值） */
    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setToughness(input.getIntOr("rc_toughness", this.getToughness()));
        this.setSettled(input.getBooleanOr("rc_settled", false));
        this.setBounce(input.getIntOr("rc_bounce", this.getBounce()));
        this.returnToOwner = input.getBooleanOr("rc_return_to_owner", false);
        this.baseReturnSpeed = input.getDoubleOr("rc_base_return_speed", 0.0D);
        this.returnSpeedBonus = input.getDoubleOr("rc_return_speed_bonus", 0.0D);
        this.homingBack = input.getBooleanOr("rc_homing_back", false);
        this.homingTicks = input.getIntOr("rc_homing_ticks", 0);
        this.multishotSide = input.getBooleanOr("rc_multishot_side", false);
        this.fromDispenser = input.getBooleanOr("rc_from_dispenser", false);
        this.goldLureUntilTick = input.getLongOr("rc_gold_lure_until", 0L);
        this.creeperBlastBoosted = input.getBooleanOr("rc_creeper_blast_boosted", false);
        this.hiddenHp = input.getIntOr("HiddenHp", -1);   // -1 = 没存过，交给懒初始化
        this.airburstArmed = input.getBooleanOr("rc_airburst_armed", false);
        this.airburstSilenced = input.getBooleanOr("rc_airburst_silenced", false);
        this.airburstAimTargetId = null;
        String aimTargetStr = input.getStringOr("rc_airburst_aim_target", "");
        if (!aimTargetStr.isEmpty()) {
            try {
                this.airburstAimTargetId = java.util.UUID.fromString(aimTargetStr);
            } catch (IllegalArgumentException ignored) {
                this.airburstAimTargetId = null;
            }
        }
        this.durabilityConsumedThisThrow = input.getBooleanOr("rc_durability_consumed", false);
        this.airburstFlightTicks = input.getIntOr("rc_airburst_ticks", 0);
        this.airburstInitialToughness = input.getIntOr("rc_airburst_init_tough", BallBehavior.NOT_TOUGH);
        this.airburstLaunchSpeed = input.getFloatOr("rc_airburst_speed", 0.0F);
        this.airburstReleaseTick = input.getIntOr("rc_airburst_release_tick", -1);
        this.airburstVolleyId = input.getIntOr("rc_airburst_volley_id", 0);
        this.launchChargeLevel = input.getIntOr("rc_launch_charge_level", 0);
        this.trampleTriggered = input.getBooleanOr("rc_trample_triggered", false);
        this.tramplePeakY = input.getDoubleOr("rc_trample_peak_y", Double.NEGATIVE_INFINITY);
        this.heavyLandOrder = input.getLongOr("rc_heavy_land_order", 0L);
        com.mcmodworkspace.rotationcraft.BallTrampleHelper.syncHeavyLandOrderFloor(this.heavyLandOrder);
        this.activeDefenseInterceptor = input.getBooleanOr("rc_active_defense_interceptor", false);
        this.activeDefenseIntercepted = input.getBooleanOr("rc_active_defense_intercepted", false);
        long targetMsb = input.getLongOr("rc_active_defense_target_msb", 0L);
        long targetLsb = input.getLongOr("rc_active_defense_target_lsb", 0L);
        this.activeDefenseTargetId = (targetMsb == 0L && targetLsb == 0L) ? null : new java.util.UUID(targetMsb, targetLsb);
        long protectedMsb = input.getLongOr("rc_active_defense_protected_msb", 0L);
        long protectedLsb = input.getLongOr("rc_active_defense_protected_lsb", 0L);
        this.activeDefenseProtectedPlayerId = (protectedMsb == 0L && protectedLsb == 0L) ? null : new java.util.UUID(protectedMsb, protectedLsb);
        long carrierMsb = input.getLongOr("rc_active_defense_carrier_msb", 0L);
        long carrierLsb = input.getLongOr("rc_active_defense_carrier_lsb", 0L);
        this.activeDefenseCarrierId = (carrierMsb == 0L && carrierLsb == 0L) ? null : new java.util.UUID(carrierMsb, carrierLsb);
        boolean stageStaging = input.getBooleanOr("rc_airburst_staging", false);
        double originX = input.getDoubleOr("rc_airburst_origin_x", Double.NaN);
        double originY = input.getDoubleOr("rc_airburst_origin_y", Double.NaN);
        double originZ = input.getDoubleOr("rc_airburst_origin_z", Double.NaN);
        double dirX = input.getDoubleOr("rc_airburst_dir_x", Double.NaN);
        double dirY = input.getDoubleOr("rc_airburst_dir_y", Double.NaN);
        double dirZ = input.getDoubleOr("rc_airburst_dir_z", Double.NaN);
        float stageSpeed = input.getFloatOr("rc_airburst_stage_speed", 0.0F);
        double stageRadius = input.getDoubleOr("rc_airburst_stage_radius", 0.0D);
        int stageTicks = input.getIntOr("rc_airburst_stage_ticks", 0);
        int stageExpand = input.getIntOr("rc_airburst_stage_expand", 1);
        int stagePause = input.getIntOr("rc_airburst_stage_pause", 0);
        if (stageStaging && (Double.isNaN(originX) || Double.isNaN(originY) || Double.isNaN(originZ)
                || Double.isNaN(dirX) || Double.isNaN(dirY) || Double.isNaN(dirZ))) {
            this.setAirburstStaging(false);
            this.airburstStageOrigin = null;
            this.airburstStageDir = null;
            this.noPhysics = false;
            this.setNoGravity(false);
        } else {
            this.setAirburstStaging(stageStaging);
            if (stageStaging) {
                this.airburstStageOrigin = new Vec3(originX, originY, originZ);
                this.airburstStageDir = new Vec3(dirX, dirY, dirZ);
                this.airburstStageReleaseSpeed = stageSpeed;
                this.airburstStageRadius = Math.max(0.0D, stageRadius);
                this.airburstStageTicks = stageTicks;
                this.airburstStageExpandTicks = Math.max(1, stageExpand);
                this.airburstStagePauseTicks = Math.max(0, stagePause);
            }
        }
        this.heat = Math.max(0.0F, input.getFloatOr("rc_heat", this.heat));
        this.heat = Math.min(this.maxHeat(), BallHeatHelper.hellfireInitialHeat(
                this.profile().hasHellfire(), this.profile().hellfireThreshold(), this.heat));
    }

    /** <b>这颗球当前的热量</b> —— 只读，给 Jade 显示进度条用（作者 2026-12-08） */
    /**
     * <b>这颗球的热量上限</b> —— 取【融化】【熔融】【引雷】三条阈值里<b>最小</b>的那个 {@code >0} 值。
     *
     * <p>给 Jade 画进度条用（作者 2026-12-08）：三条都是「攒到它就会发生点什么」，
     * 所以进度条该以最先触发的那条为满格。三条全是 0（没这些词条）时返回 {@code 0}，
     * 调用方据此只显示数值、不画条。</p>
     */
    public float heatThresholdLimit() {
        var p = this.profile();
        int min = 0;
        for (int v : new int[]{p.meltThreshold(), p.moltenThreshold(), p.thunderThreshold()}) {
            if (v > 0 && (min == 0 || v < min)) {
                min = v;
            }
        }
        return min;
    }

    public float getHeat() {
        return this.heat;
    }

    public long getGoldLureUntil() {
        return this.goldLureUntilTick;
    }

    /** 刷新吸引窗口 —— 由碰撞触发 */
    public void refreshGoldLureWindow() {
        this.goldLureUntilTick = this.level().getGameTime() + Config.goldLureWindowTicks();
    }
    public BallPhysicsCore(EntityType<? extends BallPhysicsCore> type, Level level) {
        super(type, level);
    }

    public BallPhysicsCore(Level level, LivingEntity shooter, ItemStack stack) {
        super(ModEntities.BALL.get(), shooter, level, stack);
        // 弩在装填/发射时会往被消耗的弹药上打「intangible_projectile」（不可回收）标记，
        // 原版箭在 AbstractArrow 构造里主动移除了它 —— 我们的球是可以被捡回来的，
        // 不清掉的话捡回来的球会显示「不可回收」，而且因为多了一个数据组件而叠不进普通堆。
        ItemStack held = this.getItem();
        BallItem.stripIntangible(held);
        this.setItem(held);
    }

    /** 无主人构造器（作者 2026-12-17）：发射器发射的球没有发射者实体 */
    public BallPhysicsCore(EntityType<? extends BallPhysicsCore> type, double x, double y, double z,
                           Level level, ItemStack stack) {
        super(type, level);
        this.setPos(x, y, z);
        this.setItem(stack);
    }

    /**
     * 实体的名字 —— 跟着物品走：木球扔出去就叫「木球」，铁球就叫「铁球」。
     *
     * <h2>为什么不走原版 custom name</h2>
     * 原版的 {@code setCustomName} 自带「把名字渲染到世界里」这条绑定，
     * 一堆球飞起来就满天是字，怎么压都压不干净。
     * 这里改成<b>直接覆写取名字的方法</b> —— 名字只存在于「查询接口」这一层：
     * Jade 之类的信息面板读的就是它，而渲染器拿不到任何可显示的名字。
     *
     * <p>构造阶段可能还没拿到物品，取不到就退回超类的行为，不会抛异常。</p>
     */
    @Override
    public Component getName() {
        ItemStack stack = this.getItem();
        if (stack.isEmpty()) {
            return super.getName();
        }
        return stack.getHoverName();
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    public float getDamage() {
        return this.damage;
    }

    public void setLaunchMultiplier(float launchMultiplier) {
        this.launchMultiplier = Math.max(0.0F, launchMultiplier);
    }

    /** 出手时把力度倍率乘进初速度（射程与初速平方成正比，故用开方换算） */
    @Override
    public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
        this.resetThrowTraitFlags();
        super.shoot(x, y, z, velocity * this.launchMultiplier, inaccuracy);
        // 记下「出手速度」—— 命中伤害要按「击中速度 / 出手速度」算（作者 2026-10-07 指定）。
        //
    }

    public int getPierceLevel() {
        int fromLaunch = this.entityData.get(PIERCE_LEVEL);
        if (fromLaunch > 0) {
            return fromLaunch;
        }
        // ⚠️ 回退到**球自带的【穿透N】**（作者 2026-10-13 报「潮汐球的【穿透5】未生效」）。
        //
        //    PIERCE_LEVEL 这个同步位**只有** BallAmmo.createProjectile() 写过一处
        //    （BallAmmo.java:322），而那个方法**只被弩的发射路径调用**
        //    （CrossbowItemMixin.java:81）。也就是说：**手扔的球根本走不到那里**，
        //    这个位从头到尾是 0 → onHitEntity 里的 `getPierceLevel() > 0` 不成立
        //    → 穿透分支根本不进，表现就是「手扔一颗带穿透的球，永远不穿透」。
        //    钻石球自带的【穿透3】其实也一直受这个影响（那边只修过「弩没附魔」那半边）。
        //    球自带的穿透是**球自己的性质**，不该因为发射方式不同就失效。
        //
        //    弩射时仍然优先用发射时算好的值（那里已把「弩的穿透附魔」和球自带的取过 max）。
        if (this.profile().hasPenetration()) {
            // 不再截断到 127 —— 回响球的 999 是有效值
            return Math.max(0, this.profile().penetration());
        }
        return 0;
    }

    public void setPierceLevel(int pierceLevel) {
        this.entityData.set(PIERCE_LEVEL, pierceLevel);
    }

    public int getWeight() {
        return this.entityData.get(WEIGHT);
    }

    public void setWeight(int weight) {
        this.entityData.set(WEIGHT, Mth.clamp(weight, BallWeight.MIN, BallWeight.MAX));
    }

    public boolean isFromCrossbow() {
        return this.entityData.get(FROM_CROSSBOW);
    }

    public void setFromCrossbow(boolean fromCrossbow) {
        this.entityData.set(FROM_CROSSBOW, fromCrossbow);
    }

    public int getToughness() {
        return this.entityData.get(TOUGHNESS);
    }

    public void setToughness(int toughness) {
        this.entityData.set(TOUGHNESS, toughness);
    }

    /** 空爆球筒标记：记录出膛初始耐久与分身子弹发射初速 */
    public void armAirburst(int initialToughness, float launchSpeed) {
        this.airburstArmed = true;
        this.airburstSilenced = false;
        this.airburstFlightTicks = 0;
        this.airburstInitialToughness = initialToughness;
        this.airburstLaunchSpeed = launchSpeed;
    }

    public void configureActiveDefenseInterceptor(java.util.UUID targetId, java.util.UUID protectedPlayerId) {
        this.configureActiveDefenseInterceptor(targetId, protectedPlayerId, protectedPlayerId);
    }

    public void configureActiveDefenseInterceptor(java.util.UUID targetId,
                                                  java.util.UUID carrierId,
                                                  java.util.UUID protectedPlayerId) {
        this.activeDefenseInterceptor = true;
        this.activeDefenseIntercepted = false;
        this.activeDefenseTargetId = targetId;
        this.activeDefenseCarrierId = carrierId;
        this.activeDefenseProtectedPlayerId = protectedPlayerId;
    }

    public boolean isActiveDefenseInterceptor() {
        return this.activeDefenseInterceptor;
    }

    public boolean isActiveDefenseIntercepted() {
        return this.activeDefenseIntercepted;
    }

    public void setActiveDefenseIntercepted(boolean intercepted) {
        this.activeDefenseIntercepted = intercepted;
    }

    public java.util.UUID getActiveDefenseTargetId() {
        return this.activeDefenseTargetId;
    }

    public java.util.UUID getActiveDefenseProtectedPlayerId() {
        return this.activeDefenseProtectedPlayerId;
    }

    public boolean isAirburstStaging() {
        return this.entityData.get(DATA_AIRBURST_STAGING);
    }

    private void setAirburstStaging(boolean staging) {
        this.entityData.set(DATA_AIRBURST_STAGING, staging);
    }

    /** 空爆子球三阶段：沉默匀速展开 → 顶点停顿 → 解除沉默原速齐射 */
    public void startAirburstStaging(
            Vec3 origin, Vec3 dir, float releaseSpeed, double circumradius, int expandTicks, int pauseTicks) {
        Vec3 unitDir = dir.lengthSqr() > 1.0E-9D ? dir.normalize() : new Vec3(0.0D, 1.0D, 0.0D);
        int exp = Math.max(1, expandTicks);
        this.airburstStageOrigin = origin;
        this.airburstStageDir = unitDir;
        this.airburstStageReleaseSpeed = releaseSpeed;
        this.airburstStageRadius = Math.max(0.0D, circumradius);
        this.airburstStageTicks = 0;
        this.airburstStageExpandTicks = exp;
        this.airburstStagePauseTicks = Math.max(0, pauseTicks);
        this.setAirburstStaging(true);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setGlowingTag(true);
        this.xo = origin.x;
        this.yo = origin.y;
        this.zo = origin.z;
        this.setPos(origin.x, origin.y, origin.z);
        this.setDeltaMovement(unitDir.scale(this.airburstStageRadius / exp));
        this.needsSync = true;
    }

    private void triggerAirburst(ServerLevel level) {
        this.triggerAirburst(level, AirburstTriggerReason.DEFAULT, java.util.List.of());
    }

    private void triggerAirburst(ServerLevel level, AirburstTriggerReason reason,
                                 java.util.List<LivingEntity> proximityTargets) {
        this.airburstArmed = false;
        this.airburstSilenced = true;
        Vec3 burstOrigin = this.position();
        double circumradius = BallTubeLogic.dodecahedronCircumradius(Config.airburstDodecahedronEdgeLength());
        int expandTicks = Config.airburstExpandTicks();
        int pauseTicks = Config.airburstPauseTicks();
        BallTubeLogic.AirburstPlan plan = BallTubeLogic.computeAirburstPlan(
                this.getToughness(), Config.airburstToughnessCost());
        java.util.Random rng = new java.util.Random(this.random.nextLong());
        java.util.List<BallTubeLogic.AirburstAssignedSlot> assigned;
        if (reason == AirburstTriggerReason.PROXIMITY_ENTITY
                && proximityTargets != null && !proximityTargets.isEmpty()) {
            Vec3 toMain = proximityTargets.get(0).getBoundingBox().getCenter().subtract(burstOrigin);
            Vec3 anchorDir = toMain.lengthSqr() > 1.0E-8D
                    ? toMain.normalize()
                    : BallTubeLogic.AIRBURST_DOWN_ANCHOR;
            java.util.List<Vec3> rotated = BallTubeLogic.rotateIcosahedronToAnchor(anchorDir);
            java.util.List<Vec3> targetDirs = new java.util.ArrayList<>(proximityTargets.size());
            for (LivingEntity target : proximityTargets) {
                Vec3 toTarget = target.getBoundingBox().getCenter().subtract(burstOrigin);
                targetDirs.add(toTarget.lengthSqr() > 1.0E-8D ? toTarget.normalize() : anchorDir);
            }
            assigned = BallTubeLogic.assignAirburstTargets(
                    rotated, plan.projectileCount(), targetDirs, rng);
        } else {
            Vec3 anchorDir = (reason == AirburstTriggerReason.FUSE_TIMEOUT)
                    ? BallTubeLogic.AIRBURST_DOWN_ANCHOR
                    : null;
            java.util.List<Vec3> dirs = BallTubeLogic.pickAirburstDirections(
                    plan.projectileCount(), anchorDir, rng);
            assigned = new java.util.ArrayList<>(dirs.size());
            for (Vec3 dir : dirs) {
                assigned.add(new BallTubeLogic.AirburstAssignedSlot(dir, -1));
            }
        }
        ItemStack templateStack = this.getItem().copyWithCount(1);
        Entity ownerEntity = this.getOwner();
        LivingEntity owner = ownerEntity instanceof LivingEntity living ? living : null;
        for (BallTubeLogic.AirburstAssignedSlot slot : assigned) {
            Vec3 dir = slot.direction();
            BallProjectile child = new BallProjectile(level, owner, templateStack);
            child.airburstVolleyId = this.getId();
            child.setMultishotSide(true);
            child.setToughness(this.airburstInitialToughness);
            child.setDamage(this.getDamage());
            child.setWeight(this.getWeight());
            child.setBounce(this.getBounce());
            child.setLaunchMultiplier(this.launchMultiplier);
            child.setPierceLevel(this.getPierceLevel());
            child.setFromCrossbow(this.isFromCrossbow());
            int tIdx = slot.targetIndex();
            if (reason == AirburstTriggerReason.PROXIMITY_ENTITY
                    && proximityTargets != null && tIdx >= 0 && tIdx < proximityTargets.size()) {
                child.airburstAimTargetId = proximityTargets.get(tIdx).getUUID();
            } else {
                child.airburstAimTargetId = null;
            }
            Vec3 probeEnd = burstOrigin.add(dir.scale(circumradius + BallTubeLogic.AIRBURST_WALL_MARGIN));
            net.minecraft.world.phys.BlockHitResult probeHit = level.clip(new net.minecraft.world.level.ClipContext(
                    burstOrigin, probeEnd, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE,
                    net.minecraft.world.phys.shapes.CollisionContext.empty()));
            boolean hitWall = probeHit.getType() != net.minecraft.world.phys.HitResult.Type.MISS;
            double hitDist = hitWall ? burstOrigin.distanceTo(probeHit.getLocation()) : circumradius;
            double safeRadius = BallTubeLogic.clampedAirburstRadius(
                    circumradius, hitWall, hitDist, BallTubeLogic.AIRBURST_WALL_MARGIN);
            child.startAirburstStaging(burstOrigin, dir, this.airburstLaunchSpeed, safeRadius, expandTicks, pauseTicks);
            level.addFreshEntity(child);
        }
        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                ModSounds.BALL_AIRBURST.get(), SoundSource.PLAYERS,
                1.0F, 0.95F + this.random.nextFloat() * 0.1F);
        if (plan.destroyParent()) {
            this.discard();
        } else {
            this.setToughness(plan.remainingParentToughness());
            this.durabilityConsumedThisThrow = true;
            this.setDeltaMovement(Vec3.ZERO);
            this.homingBack = false;
            this.noPhysics = false;
            this.setNoGravity(false);
        }
    }
    public boolean isTough() {
        return this.getToughness() != BallBehavior.NOT_TOUGH;
    }

    public int getBounce() {
        return this.entityData.get(BOUNCE);
    }

    public void setBounce(int bounce) {
        this.entityData.set(BOUNCE, Mth.clamp(bounce, 0, 10));
    }

    public boolean isSettled() {
        return this.entityData.get(SETTLED);
    }

    /** 处于静止态并连续维持脚下有支撑的刻数（作者 2026-12-17） */
    public int getSettledTicks() {
        return this.settledTicks;
    }

    /** 是否已真正停稳至少 {@code minTicks} 刻（避免撞击/滚停当帧就被漏斗瞬间吞掉） */
    public boolean isFullySettled(int minTicks) {
        return this.isSettled() && this.settledTicks >= minTicks;
    }

    /**
     * 是否允许在 ballTickPost 中进入静止态（作者 2026-12-16）。
     *
     * <p>默认 true。子类可在「速度清零但实际处于高速运动」的阶段（如流星锤蓄力 SPIN）
     * 覆写为 false —— 否则会被误判为静止，所有持续运动类词条（感应 / 磁吸 / 透镜 /
     * 照明 / 熔融 / 引雷 / 滚雪球）全部停摆。</p>
     */
    protected boolean canEnterSettledState() {
        if (this.isAirburstStaging()) {
            return false;
        }
        if (this.wisdomOrbitTargetId != null || this.getWisdomOrbitTargetEntityId() >= 0) {
            return false;
        }
        return true;
    }

    /**
     * 【磁吸】掉落物路径扫掠的起点（作者 2026-12-16）。
     *
     * <p>默认就是本 tick 的起点 {@code tickStartPos}；子类在 SPIN 这类「setPos 直接摆位置」
     * 的阶段可以覆写，返回上一刻的真实位置，保证连续扫掠线段准确。</p>
     */
    protected Vec3 magnetSweepStart(Vec3 tickStartPos) {
        return tickStartPos;
    }

    public void setSettled(boolean settled) {
        // 【智慧x】**正在无视重力飞行**时不进入静止态（作者 2026-10-09 指定）。
        // 静止态的球会被「按在地上」（贴地、可被捡、触发静止特效），
        // 而此时它还在空中追目标 —— 必须拦住。
        //
        // ⚠️ 判据是 **isNoGravity()**，不是 wisdomStillTracking()。
        //    后者在「第一次命中之前」也为真，会让球一扔出去就拒绝静止；
        //    而作者要的是「无视重力的时候才不静止」—— 命中前照常能落地静止。
        if (settled && this.isNoGravity()) {
            this.entityData.set(SETTLED, false);
            return;
        }
        if (settled) {
            this.markHeavyLandedIfNeeded();
        }
        if (settled && !this.trampleTriggered && this.profile().hasTrample()
                && this.level() instanceof ServerLevel trampleLevel) {
            this.trampleTriggered = true;
            com.mcmodworkspace.rotationcraft.BallTrampleHelper.triggerTrample(this, trampleLevel, this.position(), this.impactDamage());
        }
        // 【一杆清台】一旦进入静止态，「落地前」这一趟就结束了（作者 2026-12-05 指定）。
        if (settled) {
            this.wisdomLockedTargetId = null;
            this.clearWisdomOrbitState();
            this.wisdomLockedTicks = 0;
            this.wisdomLockedBlockedTicks = 0;
            this.airborneBounceEntityHits = 0;
            // 「苦力怕爆炸加速」标记一旦落定就失效（作者 2026-12-07）——
            // 否则球停稳之后被活塞/爆炸再推起来，还能蹭到「徒手接子弹」的成就。
            this.creeperBlastBoosted = false;
        }
        this.entityData.set(SETTLED, settled);
    }

    public boolean isRolling() {
        return this.entityData.get(ROLLING);
    }

    private void setRolling(boolean rolling) {
        this.entityData.set(ROLLING, rolling);
    }

    /** 从地面静止 / 滚动状态唤醒，用于流星锤进入物理拉回阶段 */
    protected void wakeFromSettle() {
        this.setSettled(false);
        this.setRolling(false);
    }

    /**
     * 一律不显示名字标签 —— 任何情况都不显示（作者指定）。
     *
     * <p>名字只存在于 {@link #getName()} 这一层（给信息面板读），
     * 世界里飘着的名字标签归这个开关管，直接关死。</p>
     */
    @Override
    public boolean shouldShowName() {
        return false;
    }

    /**
     * 能否被玩家的准星选中做交互。
     *
     * <p><b>必须覆写</b>：原版 {@code Projectile} 把它写死成
     * {@code this.is(EntityTypeTags.REDIRECTABLE_PROJECTILE)}，普通投射物一律返回 false，
     * 于是球根本不在射线候选里、右键完全没反应。</p>
     *
     * <p>这里对所有存活的球都返回 true —— 地上的球要能捡，飞在空中的球要能接。</p>
     */
    @Override
    public boolean isPickable() {
        return this.isAlive();
    }

    /**
     * 拾取外扩半径：必须保留此覆写以压掉原版 {@code Projectile#getPickRadius()} 在
     * {@code isPickable()==true} 时默认返回的 {@code 1.0F}，让准星与 Jade 判定盒与碰撞箱严格 1:1 贴合。
     */
    @Override
    public float getPickRadius() {
        return this.isSettled() ? PICK_RADIUS : FLYING_PICK_RADIUS;
    }

    /**
     * 允许被其它实体推动 —— 玩家或生物蹭一下，球就会滚起来。
     *
     * <h2>为什么【金光闪闪】的吸引窗口内不给推</h2>
     * <p>被吸引的猪灵会一拥而上，而它们会把球<b>顶着一路走</b>。球每滚一下就会撞到方块，
     * 走 {@code consumeDurability("反弹")} 扣耐久 —— 金球耐久本来就低，推一会儿耐久就空了，
     * 于是 {@code burst()} 里走 morph 直接变成金块（作者 2026-10-09 报的
     * 「猪灵推动金球导致金球提前变成金块」）。</p>
     *
     * <p>那 5 秒窗口本来就是要让玩家看清楚「猪灵被吸引过来」，球在这段时间里
     * 原地不动才符合设计意图 —— 而且窗口一过就恢复可推。</p>
     */
    /**
     * <b>碰撞箱随 entityScale 缩放</b>（作者 2026-10-29：「金球的碰撞箱你忘了跟着模型一起放大」）。
     *
     * <p>模型直径是 0.5 格（8 单位），但金球那类"大个头"在渲染时会再乘一个
     * {@code entityScale}。原来碰撞箱写死在 EntityType 上（0.5），渲染放大后
     * 球就比判定盒大一圈，滚动旋转的轴心也跟着偏。</p>
     *
     * <p>所以改成**动态算**：基准 0.5 格 × 当前物品的 entityScale。</p>
     */
    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(
            net.minecraft.world.entity.Pose pose) {
        float scale = BallBehavior.profileFor(this.getItem()).entityScale();
        if (scale <= 0.0F) {
            scale = 1.0F;
        }
        return net.minecraft.world.entity.EntityDimensions.scalable(0.5F * scale, 0.5F * scale);
    }

    @Override
    public boolean isPushable() {
        if (this.level() instanceof ServerLevel server
                && BallBehavior.isGoldShiny(this.getItem())
                && this.isGoldLuring(server.getGameTime())) {
            return false;
        }
        return true;
    }

    /**
     * 被推动时把位移转成「滚动」：直接切到贴地滚动状态，而不是被弹回空中。
     */
    @Override
    public void push(double x, double y, double z) {
        super.push(x, y, z);
        if (!this.level().isClientSide() && this.isTough()) {
            Vec3 velocity = this.getDeltaMovement();
            this.setDeltaMovement(velocity.x, 0.0D, velocity.z);
            if (!this.isRolling()) {
                this.setRolling(true);
            }
            this.setSettled(false);
            this.impulseTicks = IMPULSE_GRACE_TICKS;
        }
    }

    /**
     * 重力：滚动中贴地、或已经停下等人来捡，都不再受重力；其余情况按重量与发射方式换算。
     *
     * <p>静止态也必须切断重力 —— 否则球停下后会被重力拽向地面、撞出一次「微型反弹」，
     * 接着又弹又停又沉，视觉上就是停下来时的一顿一顿。</p>
     */
    @Override
    protected double getDefaultGravity() {
        // 只有「还踩在地上」的滚动 / 静止球才断重力。
        // 一旦离地（被弹起、被撞飞、被拽开），重力必须恢复 ——
        // 否则球会带着一丁点向上的速度永远飘着上升（作者反馈过这个现象）。
        //
        // 【空气动力球】回归途中同样断重力：它是「飞回去」，不是「掉回去」。
        // 判定用 homingTicks > 0 兜底 —— 只要这颗球已经起飞过，就一直是回归状态，
        // 哪怕中间某一刻拿不到主人（下线、维度切换）也不该突然被重力拽下去。
        if (this.isSettled() || this.homingBack || this.isReturning()
                || this.isActiveMagneticPulling()   // 主动磁吸也断重力（作者 2026-12-15）
                || (this.isRolling() && this.hasSupportBelow())) {
            return 0.0D;
        }
        return BallWeight.gravityFor(this.getWeight(), this.isFromCrossbow());
    }

    /** 这颗球是不是已经在回家的路上了（起飞过就一直算） */
    private boolean isReturning() {
        // 注：「次数未耗尽就不回家」的**主拦截点在 homingToOwner()**，
        // 这里再判一次是为了让「已经在回家路上」的球在次数被重置时也能立刻停 —— 双保险。
        if (this.wisdomStillTracking()) {
            return false;
        }
        return this.returnToOwner && this.homingTicks > 0;
    }

    /**
     * 回归期间不受方块影响。
     *
     * <p><b>注意：这条不是恼鬼的做法。</b>翻 `Vex.isAffectedByBlocks()` 的字节码，
     * 它其实是 {@code return !isRemoved();} —— 返回 {@code true}，也就是<b>默认行为</b>，
     * 恼鬼压根没动这个方法。我先前误判成「它靠这个穿墙」，还照着改了一版，属于走错路。
     *
     * <p>这里保留覆盖是因为「回归期间确实不该受方块影响」本身是对的，
     * 但要清楚：<b>穿墙真正靠的是 {@code noPhysics}</b>，别再把希望寄托在这个方法上。</p>
     */
    @Override
    protected boolean isAffectedByBlocks() {
        return !this.homingBack && !this.isActiveMagneticPulling() && super.isAffectedByBlocks();
    }

    /**
     * 维持回归路上的<b>区块票据</b> —— 让球能在自己飞出去的那片未加载区域里继续存在、继续 tick。
     *
     * <p>用 {@code ServerLevel.setChunkForced} 直接强制加载球所在的那<b>一格</b>区块：
     * 够球飞出当前区块前把下一块准备好，又不像传送门票据那样一次拉一大片、外头刷满怪。
     * 球跨区块时先撤旧的再挂新的，移除时释放，所以身后不会留一串。</p>
     *
     * <p><b>只给带【空气动力球】的球挂</b>——调用点在 {@link #homingToOwner()} 里，
     * 那里有 {@code returnToOwner} 守卫。普通球不会回家，没必要为它开区块。</p>
     */
    void updateLoadTicket(ServerLevel level) {
        ChunkPos now = this.chunkPosition();
        if (now.equals(this.ticketChunk)) {
            return; // 还在同一块里，不用动
        }
        Entity owner = this.getOwner();
        UUID ownerUuid = owner != null ? owner.getUUID() : null;
        com.mcmodworkspace.rotationcraft.BallChunkTicketManager.updateTicket(
                level, this.getUUID(), ownerUuid, now);
        this.ticketChunk = now;
    }

    /**
     * 释放强制加载。回归结束、或者球被移除时都要调 ——
     * 否则那一格会永久留在 forcedchunks 里，变成实打实的泄漏。
     */
    void releaseLoadTicket(ServerLevel level) {
        com.mcmodworkspace.rotationcraft.BallChunkTicketManager.releaseTicket(level, this.getUUID());
        this.ticketChunk = null;
    }

    @Override
    public void onRemoval(Entity.RemovalReason reason) {
        if (this.level() instanceof ServerLevel level) {
            this.releaseLoadTicket(level);
            if (this instanceof BallProjectile selfBall) {
                // 移除/卸载回调内禁止直接 discard 别的实体，延迟到 ServerTickEvent.Post 统一清理
                com.mcmodworkspace.rotationcraft.BallSnowballRoller.scheduleClear(selfBall);
            }
        }
        super.onRemoval(reason);
    }

    /**
     * 水里待着时的替代「落定」判定。     *
     * <p>水里的球被浮力托着，速度压不到静止阈值以下，正常那套判定永远不成立。
     * 这里按「连着泡够 {@value #WATER_SETTLE_TICKS} 刻」当作落定；一出水就清零重算，
     * 所以球在水里漂的前一秒仍然跟着水流走，不会被硬拽。</p>
     */
    private boolean tickInWater() {
        if (!this.isInWater()) {
            this.inWaterTicks = 0;
            return false;
        }
        return ++this.inWaterTicks >= WATER_SETTLE_TICKS;
    }

    /**
     * 【潮涌】的状态机（作者 2026-10-13 规格）。
     *
     * <p>判据只有一条：<b>有【潮涌】词条 且 {@link #isInWater()}</b> —— 「雨天不算」天然成立，
     * 因为 {@code isInWater} 只认流体方块，不看天气。所以「离开水面就结束、落回水面又触发」
     * 不需要额外记忆，每一刻按当前是否在水里重新判定即可。</p>
     *
     * <p>两件事只在<b>状态真正翻转</b>时做（{@code setNoGravity} 是同步数据，
     * 每 tick 都调会出现「卡一下闪现一下」—— 这条坑在【智慧】球那边踩过）：</p>
     * <ul>
     *   <li>进入潮涌：记下原重力状态 → 关重力 → <b>当前速度 ×3</b> → 放三叉戟「激流」音效</li>
     *   <li>结束潮涌：还原重力（用记下的原值，不是硬写 false）</li>
     * </ul>
     *
     * <p>速度只在进入的那一刻乘一次 —— 不是每刻 ×3（那会指数爆炸）。潮涌期间不受重力，
     * 所以这个速度会一直保持到出水或撞上东西。</p>
     */
    private void tickTidalSurge() {
        boolean hasSurge = this.traitFired(TRAIT_TIDAL);
        boolean inWater = hasSurge && this.isInWater();

        if (inWater && !this.tidalSurgeActive) {
            this.tidalGravityBefore = this.isNoGravity();
            this.setNoGravity(true);
            // 速度 ×3 —— 作者 2026-10-16 明确：**每次重新入水都要再乘一遍**，这是设计不是 bug。
            // （我上一版擅自改成「每趟只乘一次」，被作者纠正，已撤回。）
            this.setDeltaMovement(this.getDeltaMovement().scale(Config.tidalSpeedMultiplier()));
            // 潮涌期间的速度上限 = 这一刻的速度（防止预乘与真实衰减不同步时凭空加速，见字段注释）
            this.tidalSpeedCap = this.getDeltaMovement().length();
            if (this.level() instanceof ServerLevel surgeLevel) {
                surgeLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                        net.minecraft.sounds.SoundEvents.TRIDENT_RIPTIDE_1,
                        net.minecraft.sounds.SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            this.tidalSurgeActive = true;
        } else if (!inWater && this.tidalSurgeActive) {
            // 还原成**进入前**的重力状态（不是硬写 false）—— 见【智慧】球那边同款注释
            this.setNoGravity(this.tidalGravityBefore);
            this.tidalSurgeActive = false;
        }

        // ===== 【潮涌】的「不受阻力」（作者 2026-10-13 第三轮追加）=====
        //
        // ⚠️ 为什么不能像原来那样改 getAirDrag()：原版的阻力**不在** getAirDrag 里。
        //    ThrowableProjectile.applyInertia()（private，覆盖不了）在水里是**写死的**
        //    `inertia = 0.8F`，只有不在水里时才去问 getAirDrag() —— 所以那处改了等于没改，
        //    这正是作者实测报的「水中速度不衰减未生效」。
        //
        // 做法：在这里（= super.tick() **之前**）把系数反向预乘回去 ——
        //    tick 内 applyInertia() 再乘 0.8，净效果 1.0 = 完全不衰减。
        //    位移不受影响：applyInertia() 是在算新位置**之前**乘的，
        //    所以位置用的仍然是抵消后的正确速度。
        if (this.tidalSurgeActive) {
            this.setDeltaMovement(this.getDeltaMovement().scale(1.0F / Config.waterInertia()));

            // 限速兜底（作者 2026-10-16 报的「像被水反弹了一样」）：
            // 上面那次预乘抵消的是「水里 0.8 的衰减」，但 super.tick() 里究竟用哪个衰减系数，
            // 取决于**跑物理那一刻**球在不在水里 —— 球卡在水面时会出现「预乘生效、衰减按空气算」，
            // 速度凭空涨 25%。这里按进入潮涌时的速度封顶，涨出去的一律压回来。
            double speed = this.getDeltaMovement().length();
            if (this.tidalSpeedCap > 1.0E-4D && speed > this.tidalSpeedCap) {
                this.setDeltaMovement(this.getDeltaMovement().scale(this.tidalSpeedCap / speed));
            }
        }

        if (this.level() instanceof ServerLevel && this.getEntityData().get(TIDAL_SURGE) != this.tidalSurgeActive) {
            this.getEntityData().set(TIDAL_SURGE, this.tidalSurgeActive);
        }
    }

    /**
     * 原版 {@code ThrowableProjectile.applyInertia()} 在水里写死的衰减系数。
     *
     * <p>⚠️ 它是<b>硬编码</b>的（且那个方法是 private，既重写不了、也不会走 {@code getAirDrag()}），
     * 所以【潮涌】要「不受阻力」只能反着抵消 —— 见 {@code tickTidalSurge}。</p>
     */
    private static final float WATER_INERTIA = 0.8F;

    /** 【潮涌】速度倍率（作者指定：当前值的 3 倍） */
    public static final float TIDAL_SPEED_MULTIPLIER = 3.0F;

    /** 客户端渲染用：这颗球此刻在不在潮涌状态 */
    public boolean isTidalSurge() {
        return this.getEntityData().get(TIDAL_SURGE);
    }
    /**
     * 【空气动力球】的兜底落定：连续 {@value #STUCK_SETTLE_TICKS} 刻速度都不高，就当球停下了。
     *
     * <p>严格的静止条件（速度 &lt; 0.03 格/刻、脚下有支撑、不在脉冲保护期）在球卡进方块边缘、
     * 贴着墙打转时可能永远凑不齐 —— 实测日志里 {@code settled} 从头到尾没变成过 {@code true}，
     * 球就那么干卡在原地：既不落定（于是不启动回归），也不碎。这正是作者反馈的「卡住」。</p>
     *
     * <p>阈值 0.1 格/刻比严格静止宽三倍多，只给带【空气动力球】的球用（调用点有
     * {@code returnToOwner} 守卫），所以不会影响普通球的落定手感。</p>
     *
     * <h2>⚠️ 只算<b>水平</b>速度（作者 2026-10-15 报的「打在墙上残留」）</h2>
     * <p>原来判的是 {@code getDeltaMovement().lengthSqr()} —— <b>总速度，含垂直分量</b>。
     * 而球贴着墙的时候会一直在<b>往下滑</b>：垂直速度稳定在 0.1 格/刻 以上，
     * 于是 {@code stuckTicks} <b>每刻都被清零</b>，那 20 刻永远攒不满。</p>
     *
     * <p>结果是球既不落定也不碎，**球实体和【潮涌】的环绕水纹一起留在墙边** ——
     * 而严格条件那条也救不了它：{@code hasSupportBelow()} 只看正下方那一格，
     * 贴墙时脚下是空气，那条同样不成立。两条路都堵死。</p>
     *
     * <p>改成只看水平分量之后：球贴着墙往下掉时水平速度≈0，
     * 它就能攒满 {@link #STUCK_SETTLE_TICKS} → 落定 → 5 刻坐实 → {@code burst()}，
     * 球与特效一并消失。</p>
     *
     * <p>这个改动<b>不影响正常飞行的球</b>：飞行时水平速度远大于 0.1，照样清零重算。</p>
     */
    private boolean tickSlowStuck() {
        Vec3 velocity = this.getDeltaMovement();
        // 只取水平分量 —— 垂直那一份是重力在拖它，不该算进「有没有在动」
        double horizontalSqr = velocity.x * velocity.x + velocity.z * velocity.z;
        if (horizontalSqr > STUCK_SPEED_SQR) {
            this.stuckTicks = 0;
            return false;
        }
        return ++this.stuckTicks >= STUCK_SETTLE_TICKS;
    }

    /** 滚动（以及静止）时阻力由地面摩擦负责，不叠加空气阻力 */
    @Override
    protected float getAirDrag() {
        // 【潮涌】（「其它特殊」类，作者 2026-10-13 追加的规格）——
        // 在水中时除了不受重力，**也不受阻力**（即没有速度衰减）。
        // 返回 1.0 就是「完全不衰减」，和下面滚动/静止用的是同一个手法。
        // 为什么只改这一处就够：26.2 的原版 Entity 没有单独的「水中阻力」钩子
        // （fluidInteraction 那条是「被流体推动」，不是减速），在水里走的同样是 getAirDrag()。
        if (this.isAirburstStaging()) {
            return 1.0F;
        }
        if (this.tidalSurgeActive || this.isWisdomOrbiting()) {
            return 1.0F;
        }
        return (this.isRolling() || this.isSettled()) ? 1.0F : super.getAirDrag();
    }

    /** 球间弹性碰撞 —— 只有球才做（球覆写；锤头不是球，不参与） */
    protected void collideBallsTick() {
    }

    /** 球数上限清理 —— 只有球才做（球覆写） */
    protected void enforceCapTick() {
    }
    // ===== 球特有的回归逻辑 —— 钩子（作者 2026-10-20 方案 A 第②步）=====
    //
    // 这些是**只有球才有**的行为（空气动力球 / 忠诚 / 魔法回收让球自己飞回主人）。
    // 锤头没有「飞回主人」这回事 —— 它对应的是**收线**，由 FlailHeadEntity 自己实现。
    // 所以 Core 只留空实现，BallProjectile 覆写它们做真正的事。

    /** 回归途中、父类 tick 之前的「恼鬼三件套」压设（球覆写） */
    protected void homingPhysicsPre() {
    }

    /** 回归途中、父类 tick 之后的「恼鬼三件套」压设（球覆写） */
    protected void homingPhysicsPost() {
    }

    /**
     * 回归推进 + 超时兜底（球覆写）。
     *
     * @return true 表示「这一 tick 到此为止」
     */
    protected boolean tickHomingReturn() {
        return false;
    }
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PIERCE_LEVEL, 0);
        builder.define(WEIGHT, BallWeight.BASELINE);
        builder.define(FROM_CROSSBOW, false);
        builder.define(TOUGHNESS, BallBehavior.NOT_TOUGH);
        builder.define(BOUNCE, BallBehavior.DEFAULT_BOUNCE);
        builder.define(SETTLED, false);
        builder.define(ROLLING, false);
        builder.define(TIDAL_SURGE, false);
        builder.define(FIRED_TRAITS, 0);
        builder.define(PHANTOM_REPLAY, false);
        builder.define(DANDRUFF_SPRAYING, false);
        builder.define(DATA_WISDOM_ORBIT_TARGET_ID, -1);
        builder.define(DATA_AIRBURST_STAGING, false);
    }

        int getWisdomOrbitTargetEntityId() {
        return this.entityData.get(DATA_WISDOM_ORBIT_TARGET_ID);
    }

    void setWisdomOrbitTargetEntityId(int id) {
        this.entityData.set(DATA_WISDOM_ORBIT_TARGET_ID, id);
    }

    boolean isWisdomOrbiting() {
        return this.wisdomOrbitTargetId != null || this.getWisdomOrbitTargetEntityId() >= 0;
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SNOWBALL;
    }

    /**
     * 能否命中某个实体。
     *
     * <p>这里<b>不</b>排除投掷者 —— 球允许撞到自己（碰撞本身是正常的），
     * 只是出手瞬间（{@link #SPAWN_GRACE_TICKS} 刻）不结算伤害，
     * 见 {@link #onHitEntity}。原版 {@code Projectile} 自带的那套
     * 「离开投掷者之后才可命中」逻辑保持不动。</p>
     */
    void markEntityHitCooldown(Entity target) {
        if (target != null) {
            this.lastHitEntityId = target.getId();
            this.lastHitEntityUntilTick = this.tickCount + ENTITY_REHIT_COOLDOWN_TICKS;
        }
    }

    void clearEntityRehitCooldown(Entity target) {
        if (target != null && this.lastHitEntityId == target.getId()) {
            this.lastHitEntityId = -1;
            this.lastHitEntityUntilTick = -1;
        }
    }
    boolean isPiercingIgnored(Entity target) {
        return target != null && this.piercingIgnoreEntityIds != null
                && this.piercingIgnoreEntityIds.contains(target.getId());
    }

    /** 【智慧】锁敌/制导统一可命中门控：绝不锁定或持续制导任何 canHitEntity 返回 false 的实体 */
    boolean canWisdomHitTarget(Entity target) {
        if (target == null || this.isPiercingIgnored(target)) {
            return false;
        }
        return this.canHitEntity(target);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (this.isAirburstStaging()) {
            return false;
        }
        if (target instanceof BallPhysicsCore otherStaging && otherStaging.isAirburstStaging()) {
            return false;
        }
        if (this.airburstSilenced) {
            return false;
        }
        if (target instanceof BallPhysicsCore otherSilenced && otherSilenced.airburstSilenced) {
            return false;
        }
        if (BallWisdomHelper.shouldIgnoreOrbitCenterCollision(this, target)) {
            return false;
        }
        if (target instanceof LivingEntity protectedTarget
                && this.level() instanceof net.minecraft.server.level.ServerLevel guardLevel
                && !com.mcmodworkspace.rotationcraft.ServerProtectionGuard.canHarmOrAffectLiving(
                        guardLevel, this, protectedTarget, false)) {
            return false;
        }
        // 作者 2026-12-16：出手前 2 刻只豁免与发射者自己碰撞，不豁免其他目标
        if (ProjectileDamageLogic.spawnGraceBlocksHit(this.tickCount, target == this.getOwner())) {
            return false;
        }
        if (target instanceof BallPhysicsCore otherBall) {
            if (this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()) {
                return false;
            }
            if (otherBall.isDandruffSpraying() || otherBall.isStickActive()) {
                return false;
            }
            boolean sameOwner = this.getOwner() != null && this.getOwner() == otherBall.getOwner();
            boolean sameAirburstBatch = this.airburstVolleyId != 0 && this.airburstVolleyId == otherBall.airburstVolleyId;
            boolean keepInterceptor = this.activeDefenseInterceptor || otherBall.activeDefenseInterceptor;
            int selfAge = ProjectileDamageLogic.effectiveVolleyAge(this.tickCount, this.airburstReleaseTick);
            int otherAge = ProjectileDamageLogic.effectiveVolleyAge(otherBall.tickCount, otherBall.airburstReleaseTick);
            if (!keepInterceptor
                    && ProjectileDamageLogic.sameVolleyGraceBlocksHit(selfAge, otherAge, sameOwner || sameAirburstBatch)) {
                return false;
            }
        }
        if (this.isSettled() && !this.homingBack) {
            return false;
        }
        if (target.getId() == this.lastHitEntityId && this.tickCount < this.lastHitEntityUntilTick) {
            return false;
        }
        // 怪物扔出来的球不该打到自己（作者指定）。
        // 超类那句「离开投掷者之后才可命中」只兜住出手瞬间，而怪物都是贴脸出手的，
        // 几刻之后球还在它自己身上 → 被自己的球打疼 → 一头扎进去和球纠缠不休。
        // 玩家投掷的球维持原样：弹回来打到自己是明确定过的手感，不动。
        if (target == this.getOwner() && this.getOwner() instanceof Mob) {
            return false;
        }
        // 【招蜂引蝶】召唤出来的蜜蜂**不吃自己人的球**（作者 2026-10-15 实测反馈）。
        //
        // 现象：「【招蜂引蝶x】会击中蜜蜂，导致后续所有蜜蜂的仇恨不在目标上而是在蜜蜂上」。
        // 链条：球打中一只召唤蜂 → 原版蜜蜂「被打就反击 + 通知同伴」
        //      （HurtByTargetGoal.setAlertOthers → BeeHurtByOtherGoal.alertOther，
        //        L192 / L1018-1022）把它和同伴的目标全改成「打它的那个」
        //      → 蜂群内讧、目标反而没人咬。
        //
        // 修法：球**直接无视**这些蜜蜂（连碰撞都不算，直接穿过去）——
        // 配合 BallExtraTraits 每 10 刻的仇恨纠偏，双保险。
        if (BallExtraTraits.isSummonedBee(target)) {
            return false;
        }
        return super.canHitEntity(target)
                && (this.piercingIgnoreEntityIds == null
                        || !this.piercingIgnoreEntityIds.contains(target.getId()));
    }

    /**
     * <b>单个维度**内允许同时存在的球实体上限（作者 2026-10-09 指定）。</b>
     *
     * <p>超出之后从**最旧的**开始消失：球的飞行、静止、区块加载、回归寻路都会占资源，
     * 玩家在外面狂扔一通再传走，那些球会一直挂在那儿 tick。上限本身就是防堆积。</p>
     */
    public static final int BALL_CAP = 50;

    /**
     * 上限检查的间隔（刻）。
     *
     * <p>原为 20（一秒一次）。作者 2026-10-09 指定放宽到 <b>100（五秒一次）</b> ——
     * 这是整个卡顿问题里最大的开销源：每次检查都要拿 {@link #WHOLE_LEVEL_BOX}
     * 扫一遍**全世界已加载区块的实体**，实测单次累计 110ms/200 采样。</p>
     *
     * <p>这个机制本身是「防堆积」的兜底，晚五秒清理完全不影响体验
     * （球本来也不会瞬间堆到 50 颗）。</p>
     */
    public static final int BALL_CAP_CHECK_INTERVAL = 100;

    /**
     * 覆盖整个维度的包围盒 —— {@code getEntitiesOfClass} 需要一个 AABB，
     * 而我们要的是「这个维度里的全部球」。取值按 MC 的世界边界上界再放宽一点。
     */
    private static final net.minecraft.world.phys.AABB WHOLE_LEVEL_BOX =
            new net.minecraft.world.phys.AABB(
                    -3.0E7D, -2048.0D, -3.0E7D,
                    3.0E7D, 2048.0D, 3.0E7D);

    /**
     * 上一次做上限检查的游戏刻 —— <b>全局共享</b>。
     *
     * <p>⚠️ 这是性能修复的关键（作者 2026-10-09：卡顿真凶，实测 110.1ms/200 采样）。</p>
     *
     * <p>原来判据只有 {@code gameTime % 20 == 0}，那是**每个球各自**成立的 ——
     * 25 个球在同一个 tick 里各做一次 {@code WHOLE_LEVEL_BOX} 全维度扫描，
     * 等于同一件事重复 25 遍。单人游戏的集成服务器跟客户端同线程，
     * 于是卡感直接体现在操作上（但帧率统计看不出来，因为不是渲染管线本身慢）。</p>
     *
     * <p>改成「记下上次检查的刻，同一个刻只跑一次」—— 同一刻的重复扫描从 25 次降到 1 次。
     * 再叠加 {@link #BALL_CAP_CHECK_INTERVAL} 从 20 放宽到 100，总开销约为原来的 1/125。</p>
     *
     * <p>注：gameTime 是全服务器共享的，所以多维度同刻只会让先到的那个维度跑检查，
     * 另一个维度下一轮再查 —— 对「防堆积」这种兜底机制来说，晚几秒完全无所谓。</p>
     */
    protected static final java.util.Map<net.minecraft.resources.ResourceKey<Level>, Long> BALL_CAP_LAST_CHECK =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** 发射器用：当前维度球数量是否已达上限 */
    public static boolean isBallCapExceeded(ServerLevel level) {
        if (level == null) {
            return true;
        }
        return level.getEntitiesOfClass(BallProjectile.class, WHOLE_LEVEL_BOX).size() >= Config.ballCap();
    }

    protected static void enforceBallCap(net.minecraft.server.level.ServerLevel server) {
        java.util.List<BallProjectile> all =
                server.getEntitiesOfClass(BallProjectile.class, WHOLE_LEVEL_BOX)
                        .stream()
                        .filter(b -> !(b instanceof FlailHeadEntity)
                && !com.mcmodworkspace.rotationcraft.TimeInvertManager.isActiveInvertBall(b.getUUID())
                && !b.isMultishotSide()
                && !b.isPhantomReplay())
                        .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
        int overflow = all.size() - Config.ballCap();
        if (overflow <= 0) {
            return;
        }
        all.sort((a, b) -> Integer.compare(b.tickCount, a.tickCount));
        for (int i = 0; i < overflow; i++) {
            all.get(i).discard();
        }
        RotationCraft.LOGGER.debug("[ball] 实体上限 {}：本维度有 {} 颗，清掉最旧的 {} 颗",
                Config.ballCap(), all.size(), overflow);
    }

    /** 【尖啸】是否已经炸过 —— 一只球只炸一次（回收后再放出不该重复触发） */
    protected boolean shriekFired;

    /**
     * 本刻是否允许结算【尖啸】（球恒 true，锤头蓄力时覆写为 false）。
     *
     * @see #ballTickPre()
     */
    protected boolean shriekAllowed() {
        return true;
    }

    /** 【尖啸】落点扩散动画的剩余帧数；<= 0 表示不在播 */
    int shriekWaveFrames;

    /**
     * <b>【尖啸】飞行期间的「一 tick 多步」步数</b>（作者 2026-10-16 要求）。
     *
     * <p>作者要的是「把路径与数值的计算一并纳入」—— 也就是【尖啸】飞出去的那一趟里，
     * <b>所有受速度 / 方向影响的词条都要照常参与</b>：【智慧】的索敌转向、【感应】的积热、
     * 【磁吸】的牵引、【磁性】的偏航、【潮涌】的入水、【照明】【透镜】的下方积热……
     * 逐个去接是不可能接全的。</p>
     *
     * <p>所以改成：<b>尖啸期间把速度拉到极大，然后在同一 tick 内把
     * {@code super.tick() + ballTickPost()} 多跑若干遍</b> ——
     * 球就是<b>真的在按物理飞</b>，该撞墙撞墙、该转向转向，词的逻辑一条都不用另写。
     * 速度足够大时视觉上仍然是「瞬间抵达」。</p>
     */
    private int shriekExtraSteps;

    /** 由 {@link BallExtraTraits} 在尖啸起飞时调用：本趟要在一 tick 内多跑几步 */
    public void setShriekFlight(int extraSteps) {
        this.shriekExtraSteps = Math.max(0, extraSteps);
    }

    /** 【尖啸】飞行中「上一步的位置」—— 用来把每步的位移当成一段路径做判定 */
    private Vec3 shriekStepFrom;

    /** 【尖啸】这一趟是否已经收尾（撞到东西、落点结算过了） */
    boolean shriekDone;

    /**
     * 【尖啸】的等效速度：一 tick 飞完 256 格 ⇒ <b>256 格/刻</b>。
     *
     * <p>出手速度约 1.5 格/刻，所以这相当于把按速度缩放的词条拉到约 <b>170 倍</b> ——
     * 任何「速度 / 出手速度」形式的效率都会直接顶满。</p>
     */
    public static final double SHRIEK_EQUIVALENT_SPEED = 256.0D;

    /**
     * 【尖啸】期间给「按速度缩放」的词条用的<b>等效速度</b>（作者 2026-10-17 定的方案）。
     *
     * <p>作者原话：「把球的轨迹改回原来的计算，然后在计算其它词条的相互作用时用这种
     * 1 刻跑 256 的速度，<b>就是两边分开算</b>」。</p>
     *
     * <p>也就是说：<b>弹道</b>走几何射线（球不再是一颗高速实体，轨迹由 {@code shriek()}
     * 当场算完），而<b>词条的数值</b>仍按「一 tick 跑完 256 格」的等效速度算 ——
     * 谁也不用迁就谁。凡是要读速度做缩放的词条，一律读这个方法，
     * 而不是直接读 {@code getDeltaMovement()}。</p>
     */
    public double effectiveSpeed() {
        if (this.isPhantomReplay()) {
            return com.mcmodworkspace.rotationcraft.TimeInvertLogic.phantomEffectiveSpeed(
                    this.getDeltaMovement().length(), this.phantomFallbackSpeed,
                    this.profile().physicalVelocity());
        }
        if (this.shriekFired && !this.shriekDone) {
            return SHRIEK_EQUIVALENT_SPEED;
        }
        if (this.stickActive) {
            // 粘附会把速度清零 —— 用吸附瞬间记下的速度（作者 2026-12-16）
            return ProjectileDamageLogic.stickSpeedFor(this.stickImpactSpeed, this.profile().physicalVelocity());
        }
        return this.getDeltaMovement().length();
    }

    /**
     * 【尖啸】<b>待播放的路径音波点</b>（按飞行顺序排队）。
     *
     * <p>⚠️ 为什么要排队而不是「当场画完」（作者 2026-10-17 两次指出）：
     * 尖啸是<b>一 tick 内飞完 256 格</b>，如果路径音波也在一 tick 内全部生成，
     * 那整条光束就在同一帧铺好、下一帧散掉 —— 肉眼看不出「打出去有一道音波」。</p>
     *
     * <p>所以这里改成：飞行时只把路径点<b>登记</b>进来，之后由
     * {@link #emitShriekTrail()} 每 tick 取一段真正生成，整条音波就被摊开成
     * 十几 tick 的「一道横扫过去的光束」。</p>
     */
    private final java.util.ArrayDeque<Vec3> shriekTrail = new java.util.ArrayDeque<>();

    /**
     * 排队中的音波点里，<b>每 tick 生成多少个</b>。
     *
     * <p>取 12：256 格的路径大约排进 512 个点（每格 2 个），
     * 每 tick 12 个 ≈ 43 tick（2 秒多）走完整条 —— 足够看清那一道光，
     * 又不至于拖太久像「残留特效」。想更快就调大这个数。</p>
     */
    private static final int SHRIEK_TRAIL_PER_TICK = 12;

    /** 把一个路径点登记进待播放队列（由 {@link BallExtraTraits} 在飞行判定时调用） */
    public void enqueueShriekTrail(Vec3 point) {
        this.shriekTrail.addLast(point);
    }

    /** 把排队中的路径音波每 tick 放一段出来（见 {@link #shriekTrail} 的说明） */
    private void emitShriekTrail() {        if (this.shriekTrail.isEmpty()) {
            return;
        }
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        int budget = SHRIEK_TRAIL_PER_TICK;
        while (budget-- > 0 && !this.shriekTrail.isEmpty()) {
            Vec3 point = this.shriekTrail.pollFirst();
            BallExtraTraits.shriekTrailPoint(level, point);
        }
    }

    /**
     * 【尖啸】的<b>路径音波</b>是否还在生效 —— 起飞后为真，撞到东西收尾后转假。
     *
     * <p>⚠️ 与 {@link #isShriekFlying()} 不是一回事：那个判的是「本 tick 还要不要再跑几步」
     * （只在起飞那一 tick 成立），这个判的是「这一趟尖啸还在不在飞」——
     * 主 tick 要靠它决定要不要沿路径画音波。</p>
     *
     * <p>作者 2026-10-17 报「回来的时候一直挂着特效」：原来主 tick 只判 {@code shriekFired}，
     * 而那个位<b>一旦置位就永不清除</b>，于是球之后每 tick（包括回归回家的路上）都在画音波。
     * 加上 {@link #shriekDone} 之后，撞到东西就停止。</p>
     */
    boolean shriekPathActive() {
        return ShriekState.isPathActive(this.shriekFired, this.shriekDone);
    }

    /** 【尖啸】是否正在「极速飞行」中（每步都要补路径判定） */
    public boolean isShriekFlying() {
        return this.shriekFired && this.shriekExtraSteps > 0;
    }

    /** 尖啸飞行时每步调一次：把「上一步 → 当前位置」这一段交给路径判定 */
    private void shriekFlightStep() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 now = this.position();
        Vec3 fromPos = this.shriekStepFrom == null ? now : this.shriekStepFrom;
        if (fromPos.distanceToSqr(now) > 1.0E-9D) {
            BallExtraTraits.shriekFlightTick(this, level, this.traitFired(TRAIT_PIERCE), fromPos, now);
        }
        this.shriekStepFrom = now;
    }

    @Override
    public void tick() {
        if (!this.isSettled() && !(this instanceof FlailHeadEntity fh
                && fh.stage() == FlailHeadEntity.Stage.SPIN)) {
            if (!Double.isFinite(this.tramplePeakY)) {
                this.tramplePeakY = this.getY();
            }
            if (this.getY() > this.tramplePeakY) {
                this.tramplePeakY = this.getY();
            }
        }
        if (this.isPhantomReplay()) {
            if (!this.level().isClientSide()) {
                this.rollTraitsOnce();
            }
            this.setGlowingTag(true);
            this.tickCount++;
            return;
        }
        if (this.isAirburstStaging()) {
            if (this.level().isClientSide()) {
                this.setGlowingTag(true);
                this.noPhysics = true;
                if (!this.isNoGravity()) {
                    this.setNoGravity(true);
                }
                this.xo = this.getX();
                this.yo = this.getY();
                this.zo = this.getZ();
                Vec3 vel = this.getDeltaMovement();
                if (vel.lengthSqr() > 1.0E-9D) {
                    this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
                }
                this.tickCount++;
                return;
            }
            if (this.airburstStageOrigin == null || this.airburstStageDir == null) {
                this.setAirburstStaging(false);
                this.airburstReleaseTick = this.tickCount;
                this.noPhysics = false;
                this.setNoGravity(false);
            } else {
                this.airburstStageTicks++;
                BallTubeLogic.AirburstStageStep step = BallTubeLogic.computeAirburstStageStep(
                        this.airburstStageOrigin, this.airburstStageDir, this.airburstStageRadius,
                        this.airburstStageTicks, this.airburstStageExpandTicks, this.airburstStagePauseTicks);
                if (step.phase() != BallTubeLogic.AirburstStagePhase.RELEASE) {
                    this.setGlowingTag(true);
                    this.noPhysics = true;
                    if (!this.isNoGravity()) {
                        this.setNoGravity(true);
                    }
                    this.xo = this.getX();
                    this.yo = this.getY();
                    this.zo = this.getZ();
                    this.setPos(step.position().x, step.position().y, step.position().z);
                    this.setDeltaMovement(step.velocity());
                    this.needsSync = true;
                    this.tickCount++;
                    return;
                }
                Vec3 releaseDir = this.airburstStageDir;
                float releaseSpeed = this.airburstStageReleaseSpeed;
                Vec3 releasePos = step.position();
                net.minecraft.world.entity.EntityDimensions stageDims = this.getDimensions(this.getPose());
                if (!this.level().noCollision(this, stageDims.makeBoundingBox(releasePos.x, releasePos.y, releasePos.z))) {
                    Vec3 fallbackPos = releasePos;
                    boolean foundSafe = false;
                    for (int i = 0; i < 4; i++) {
                        fallbackPos = fallbackPos.add(releaseDir.scale(-0.35D));
                        if (this.level().noCollision(this, stageDims.makeBoundingBox(fallbackPos.x, fallbackPos.y, fallbackPos.z))) {
                            releasePos = fallbackPos;
                            foundSafe = true;
                            break;
                        }
                    }
                    if (!foundSafe) {
                        releasePos = this.airburstStageOrigin;
                    }
                }
                this.setPos(releasePos.x, releasePos.y, releasePos.z);
                this.setAirburstStaging(false);
                this.airburstReleaseTick = this.tickCount;
                this.noPhysics = false;
                this.setNoGravity(false);
                this.airburstStageOrigin = null;
                this.airburstStageDir = null;
                if (this.airburstAimTargetId != null && this.level() instanceof ServerLevel releaseLevel) {
            Entity aimEntity = releaseLevel.getEntity(this.airburstAimTargetId);
            if (aimEntity instanceof LivingEntity aimTarget && aimTarget.isAlive()) {
                Vec3 targetCenter = aimTarget.getBoundingBox().getCenter();
                boolean instantShriek = this.shriekAllowed()
                        && !this.shriekFired
                        && this.profile().hasFlag(BallBehavior.BallProfile.FLAG_SHRIEK)
                        && this.traitFired(TRAIT_SHRIEK);
                if (instantShriek) {
                    Vec3 direct = targetCenter.subtract(releasePos);
                    if (direct.lengthSqr() > 1.0E-8D) {
                        releaseDir = direct.normalize();
                    }
                } else {
                    Vec3 rawVel = aimTarget.getDeltaMovement();
                    Vec3 targetVel = (aimTarget.onGround() && rawVel.y < 0.0D)
                            ? new Vec3(rawVel.x, 0.0D, rawVel.z)
                            : rawVel;
                    double effectiveSpeed = (double) releaseSpeed * (double) this.launchMultiplier;
                    double gravity = BallWeight.gravityFor(this.getWeight(), this.isFromCrossbow());
                    double drag = (this.isInWater() && !this.profile().hasFlag(BallBehavior.BallProfile.FLAG_WATERPROOF))
                            ? WATER_INERTIA
                            : 0.99D;
                    Vec3 solved = BallTubeLogic.solveBallisticAimDirection(
                            releasePos, targetCenter, targetVel, effectiveSpeed, gravity, drag);
                    if (solved != null && solved.lengthSqr() > 1.0E-8D) {
                        releaseDir = solved;
                    }
                }
            }
            this.airburstAimTargetId = null;
        }
        this.shoot(releaseDir.x, releaseDir.y, releaseDir.z, releaseSpeed, 0.0F);
                this.needsSync = true;
            }
        }
        // 隐藏血量的受击冷却（作者 2026-12-08）—— 这里只管递减，真正的判定在 hurtServer 里
        if (this.hiddenHpHurtCooldown > 0) {
            this.hiddenHpHurtCooldown--;
        }
        // ===== 【头皮屑】喷射期间锚定物理（置于常规 super.tick 之前）=====
        if (this.isDandruffSpraying()) {
            if (this.dandruffAnchorPos != null) {
                this.setPos(this.dandruffAnchorPos);
            }
            this.setDeltaMovement(Vec3.ZERO);
            if (this.level() instanceof ServerLevel dandruffLevel) {
                BasaltSmokeManager.SprayAction action = BasaltSmokeManager.sprayAction(
                        true, this.dandruffPendingBurst, dandruffLevel.getGameTime(), this.dandruffSprayEndTick);
                if (action == BasaltSmokeManager.SprayAction.HOLD) {
                    this.tickCount++;
                    if (this.profile().hasFlag(BallBehavior.BallProfile.FLAG_FLUORESCENCE)
                            && this.traitFired(TRAIT_FLUORESCENCE)) {
                        BallLightManager.tickFluorescence(this, dandruffLevel);
                    }
                    return;
                }
                this.setDandruffSpraying(false);
                this.dandruffAnchorPos = null;
        this.dandruffStickStacks = 0;
                this.setNoGravity(false);
                if (action == BasaltSmokeManager.SprayAction.BURST) {
                    this.dandruffPendingBurst = false;
                    this.burst();
                    return;
                }
                this.dandruffPendingBurst = false;
                if (BasaltSmokeManager.shouldDetachAfterSpray(false, this.stickSilenced)) {                     BallStickHelper.applyStickDetachImpulse(this);                     return;                 }
                this.enterSettledState(null);
                return;
            }
            this.tickCount++;
            return;
        }
        // ===== 【粘附】吸附期驱动（作者 2026-12-05）=====
        //
        // 放在一切常规运动物理之前：吸附中的球不做重力、不做弹道，
        // 位置由 stickTick 贴到目标上。⚠️ 沉默之后什么都不做 —— 那时它
        // 只是一颗普通掉落物，走原版重力落地与拾取。
        if (this.stickActive) {
            this.stickTick();
            return;
        }
        // ===== 【空爆】引信与近炸检测 =====
        if (this.level() instanceof ServerLevel airburstLevel
                && this.airburstArmed && !this.airburstSilenced
                && !this.homingBack && !this.shriekDone
                && !this.isRemoved() && !this.isSettled()
                && !this.isStickActive() && !this.isDandruffSpraying()) {
            this.airburstFlightTicks++;
            double radius = Config.airburstProximityRadius();
            double radiusSqr = radius * radius;
            net.minecraft.world.phys.AABB scanBox = this.getBoundingBox().inflate(radius);
            java.util.List<LivingEntity> proximityTargets = new java.util.ArrayList<>();
            for (LivingEntity target : airburstLevel.getEntitiesOfClass(LivingEntity.class, scanBox)) {
                if (!target.isAlive() || target == this.getOwner()) {
                    continue;
                }
                if (target instanceof Player playerTarget && playerTarget.isSpectator()) {
                    continue;
                }
                double distSqr = this.getBoundingBox().distanceToSqr(target.getBoundingBox());
                if (distSqr <= radiusSqr) {
                    proximityTargets.add(target);
                }
            }
            proximityTargets.sort(java.util.Comparator.comparingDouble(
                    target -> this.getBoundingBox().distanceToSqr(target.getBoundingBox())));
            if (!proximityTargets.isEmpty()) {
                this.triggerAirburst(airburstLevel, AirburstTriggerReason.PROXIMITY_ENTITY, proximityTargets);
                if (this.isRemoved()) {
                    return;
                }
            } else if (this.airburstFlightTicks >= Config.airburstFuseTicks()) {
                this.triggerAirburst(airburstLevel, AirburstTriggerReason.FUSE_TIMEOUT, java.util.List.of());
                if (this.isRemoved()) {
                    return;
                }
            }        }// 作者 2026-10-18：世界里的球实体一直带「发光」轮廓（无限时长）。
        // 用 setGlowingTag 而不是 GLOWING 药水效果 —— 药水有持续时间要每 tick 续期，
        // 而发光标记是实体上的布尔状态，设置一次就是永久的。
        this.setGlowingTag(true);

        this.tickNetherTraitFx();

        ballTickPre();
        // 若刚才的尖啸触发了【粘附】把球吸住，本刻到此为止（作者 2026-12-09 热修）——
        // 否则会继续跑 super.tick() / ballTickPost() / shriekFlightStep()，
        // 刚吸附成功的球当场又被推进一次物理。
        if (this.stickActive || this.isRemoved()) {
            return;
        }


        // 父类 tick —— 物理、移动、碰撞检测都在里面。
        //
        // ⚠️⚠️ **回归途中也照常跑它**（作者 2026-11-01：「原来是丝滑并且很快飞回来」）。
        //
        //    1.2.0.81 我曾经在这里加了一个 `if (homingPhysicsActive)` 分支，
        //    直接 setPos(位置 + 速度) 来「绕过射线移动」，理由是我判断
        //    「父类的射线移动不看 noPhysics，会把球钉在墙上」。
        //    **那个判断是错的** —— 回归本来就靠 `noPhysics = true` + 正常 `super.tick()`
        //    一直飞得很顺（这段代码从空气动力球那一版起就是这样），
        //    绕过父类反而把手感改坏了。已经撤掉，恢复成直接 super.tick()。
super.tick();
        if (this.level() instanceof ServerLevel trailLevel
                && this.activeDefenseInterceptor && !this.activeDefenseIntercepted) {
            ActiveDefenseSystem.spawnInterceptTrail(trailLevel,
                    new Vec3(this.xo, this.yo, this.zo), this.position());
        }
        if (BasaltSmokeManager.shouldSkipPostTick(this.stickActive, this.isDandruffSpraying(), this.isRemoved())) {
            return;
        }
        ballTickPost();

        // ⚠️ **主 tick 也要补一次「这一步的位移」判定**（作者 2026-10-17 报「路径上的音波消失了」）。
        //
        //    1.1.1.33 之后 `shriekFlightStep()` 原来**只挂在下面的多步循环里**，
        //    而那个循环只在起飞那一 tick 跑一次（`shriekExtraSteps` 消费即清零）。
        //    于是尖啸球飞行途中的**每一个普通 tick 都没有任何路径判定** ——
        //    音波只在起飞那一刻出现一次，之后就消失了。
        //    这里补上：只要这一趟尖啸还在生效，每 tick 都把位移交给路径判定。
        if (this.shriekPathActive() && !this.isRemoved()) {
            shriekFlightStep();
        }

        // ===== 【尖啸】的「一 tick 多步」（作者 2026-10-16）=====
        // 同一 tick 内继续把「物理 + 后段逻辑」跑几遍：
        // 球按极速飞，途中该撞墙撞墙、该由【智慧】改向就改向、该由【感应】积热就积热。
        // 每跑一步都要判一下「是不是已经不该继续了」（被移除 / 已落定 / 尖啸收尾完毕）。
        if (this.shriekExtraSteps > 0 && !this.isRemoved()) {
            int steps = this.shriekExtraSteps;
            this.shriekExtraSteps = 0;   // 只在起飞那一 tick 用一次，之后恢复普通飞行
            for (int i = 0; i < steps; i++) {
                if (this.isRemoved() || this.isSettled() || this.stickActive || this.isDandruffSpraying()) {
                    break;
                }
                super.tick();
                if (BasaltSmokeManager.shouldSkipPostTick(this.stickActive, this.isDandruffSpraying(), this.isRemoved())) {
                    break;
                }
                ballTickPost();
                shriekFlightStep();
            }
        }

        // ===== 悬空总兜底（放在最末，覆盖上面所有分支）=====
        // 见 tickNoGravityStall() 的说明：无重力 + 完全静止撑满 5 秒就强制放开重力。
        this.tickNoGravityStall();

        // ===== 【尖啸】路径音波：每 tick 放一段（见 shriekTrail 的说明）=====
        // 放的是「这一趟飞过的路径」排下来的队，与球现在在哪无关，
        // 所以撞到东西之后它还会把剩下的那一段播完 —— 那才是「一道音波扫过去」。
        this.emitShriekTrail();

        // ===== 漏斗 / 漏斗矿车自动收集钩子（作者 2026-12-17）=====
        this.tickHopperCollect();


    }

    /**
     * 漏斗 / 漏斗矿车自动收集钩子（作者 2026-12-17）——
     * 默认空实现；仅 {@code BallProjectile} 覆写，流星锤锤头不走此分支。
     */
    protected void tickHopperCollect() {
    }

    /** tick 的前半段：上限检查、回归开关、票据 */
    private void ballTickPre() {
        // ⚠️⚠️ **本趟投掷的特性判定必须最先做**（作者 2026-10-16 报的【穿甲】未生效，根因就在这）。
        //
        //    原来这行排在【尖啸】判定**之后**（文末那句「放这里能覆盖所有发射入口」）。
        //    但第一个 tick 里 `FIRED_TRAITS` 还是 0 —— 而【尖啸】这类「投出第一刻就结算」
        //    的词条正好在那一刻读它，于是 `traitFired(TRAIT_SHRIEK / TRAIT_PIERCE)` 全是 false：
        //      · 【尖啸】要等到第二刻才触发；
        //      · 更要命的是那一刻的伤害**拿不到穿甲**，走成了普通伤害源 ⇒ 护甲照常减免
        //        （主人实测：下界合金套 + 保护4 只掉 4 血，而正确行为应是只吃附魔那层）。
        //    提到函数最前面之后，同一 tick 内所有 traitFired 判据都拿到本趟的真实结果。
        this.rollTraitsOnce();

        // ===== 【尖啸】（回响球专属，作者 2026-10-16）=====
        // 投出后的**第一刻**就结算：射线找终点 → 路径与落点两轮效果 → 球瞬移过去并停下。
        // 之后若干刻由球自己把落点那三道扩散音波逐帧画完。
        // 详细规格见 BallExtraTraits 的【尖啸】段。
        // ⚠️ `shriekAllowed()` 是给流星锤锤头留的开关（作者 2026-10-29）：
        //    锤头蓄力时位置每 tick 由公式算出再 setPos，等于不停瞬移，
        //    尖啸的轨迹射线会每刻重算一遍 ⇒ 特效刷屏 + 落点反复生成掉落物。
        //    球永远返回 true，行为一个字不变。
        if (this.shriekAllowed() && !this.airburstSilenced && this.traitFired(TRAIT_SHRIEK)
                && this.level() instanceof ServerLevel shriekLevel) {
            if (!this.shriekFired) {
                this.shriekFired = true;
                this.lastShriekTriggerTick = shriekLevel.getGameTime();
                this.shriekWaveFrames = BallExtraTraits.shriek(this, shriekLevel,
                        this.traitFired(TRAIT_PIERCE));
                // ⚠️⚠️ **无条件**置位（作者 2026-12-09 热修）——
                //    几何射线版在一刻内就把整条轨迹算完了，不论 shriek() 走的是
                //    正常落点 shriekLand、还是【粘附】早退 return 1、还是无速度早退 return 0。
                //    原来只有 shriekLand 会置它，于是粘附早退那一趟 shriekDone 永远 false ⇒
                //    shriekPathActive() 恒真 ⇒ 每刻重复尖啸，且 effectiveSpeed() 一直卡在 256
                //    造成粘附期间异常增伤。
                this.shriekDone = true;
                this.wisdomLockedTargetId = null;
                this.wisdomLockedTicks = 0;
                this.wisdomLockedBlockedTicks = 0;
                if (this.airburstArmed && !this.airburstSilenced
                        && !this.isRemoved() && !this.stickActive) {
                    this.triggerAirburst(shriekLevel);
                }
            } else if (this.shriekWaveFrames > 0) {
                BallExtraTraits.shriekWaves(this, shriekLevel, this.shriekWaveFrames--);
            }
        }

        // 【忠诚】—— 「唯一特性」类（切开不继承、不参与合成）——
        // 潮汐球**永远带忠诚附魔**，且这个附魔不能因为球被改变状态而消失。
        //
        // 实现上不逐个改 returnToOwner 的 5 个读取点（homingToOwner + 4 个分支），
        // 而是**每刻把它压成 true**。
        //
        // ⚠️⚠️ **但多重射击的附属弹必须排除在外**（作者 2026-10-14 报的 bug）。
        //
        //   附属弹按设计是「一落定就碎、不留在地上、也不回家」——
        //   `BallAmmo.createProjectile()` 那边专门写成 `if (!side) setReturnToOwner(...)`，
        //   而 `setMultishotSide(true)` 内部也会把 returnToOwner 清掉（见 L3200）。
        //
        //   原先这里是**无条件**压 true，把那两处清除全盖回来了：附属弹于是也变成「要回家」的球，
        //   落定之后先撞上「已落定分支」里那句 `if (returnToOwner && homingToOwner()) return;`，
        //   **永远走不到下面的 burst()**。表现就是作者说的「有时碎有时不碎」——
        //   取决于那一 tick 是被「第一次静止判定」接住（那里 burst 在前，会碎），
        //   还是被「已落定分支」接住（那里 homingToOwner 的 return 在前，不碎）。
        //
        //   主球（非附属弹）的行为一个字不变。
        //
        // 判据走 profile，所以带潮汐球的组合球同样享有忠诚。
        // ⚠️ **附属弹也必须走这条** —— 不是为了回家，而是为了保留「回收体系」里的那些**兜底**：
        //    挂区块票据、tickSlowStuck() 的「卡住就当落定」、水里那条替代落定，
        //    全都挂在 returnToOwner 上。少了它们，附属弹卡在墙上就**永远不落定、也不碎**，
        //    【潮涌】的激流特效会一直挂着（作者 2026-10-14 报的现象②）；
        //    水里那条替代落定没了之后，球会落到严格条件那条路上，
        //    而那里的 burst() 排在 homingToOwner() 检查**之前** → 表现为「提前破碎」（现象①）。
        //
        //    「不回家」由 homingToOwner0() 开头那条 multishotSide 判据负责，与这里解耦。
        // 【真回归】只由「忠诚」给基础速度 —— 标准值 1.0（取 max，与【空气动力球】不叠加）。
        if (this.isLoyaltyActive()) {
            this.returnToOwner = true;
            this.setBaseReturnSpeed(1.0D);
        }
        // 【多重射击附属弹】只开「落定兜底链路」，**绝不给回归速度**（作者 2026-12-07）。
        // 它要的是区块票据 / 卡住兜底 / 水里替代落定那些回收体系的东西；
        // 「不真的回家」由 homingToOwner0() 开头那条 multishotSide 判据负责。
        if (this.multishotSide) {
            this.returnToOwner = true;
        }

        // 【潮涌】（「其它特殊」类，作者 2026-10-13）——
        // 有词条 + 球在水里 ⇒ 不受重力、速度 ×3，并环绕激流的纹理特效（雨天不算，靠 isInWater 天然满足）。
        // 从水底射出后离开水面 ⇒ 结束潮涌、还原重力；再落回水面会重新触发；直到停止。
        this.tickTidalSurge();

        // 【实体上限】本维度的球超过上限时，从最旧的开始清掉。
        //
        // 每 100 刻（5 秒）才查一次 —— 逐刻遍历整个维度的实体没意义，
        // 而这个上限本身是「防堆积」用的，晚五秒清理完全够。
        // 只在服务端做：客户端的实体列表不完整，也轮不到它决定谁该消失。
        //
        // ⚠️ **同一个刻只让一个球跑**（`ballCapLastCheckTick` 是全局静态的）。
        //    原来只判 `gameTime % 20 == 0`，那是**每个球各自成立**的 ——
        //    25 个球在同一刻各做一次全维度扫描，等于同一件事重复 25 遍。
        this.enforceCapTick();

        // 回归期间，<b>在 super.tick() 之前</b>先把恼鬼的开关压上。
        //
        // 这是照着恼鬼的字节码来的：它的 tick() 在父类 tick <b>前后各设一次</b>
        // noPhysics、并且每刻重设 noGravity —— 说明这些开关在父类 tick 过程里会被动到。
        // 我之前的写法全在事后设，于是「这一 tick 里跑的物理」用的还是旧值，
        // 球照样被方块卡住。前后都压住才算真的一样。
        // 回归途中的「恼鬼三件套」压设 —— 球特有的，已挪回 BallProjectile（钩子）
        this.homingPhysicsPre();


        // 【区块加载】带空气动力球的球<b>从落地那刻就得挂上</b>，不能等回归启动再挂。
        //
        // 踩过：之前只在 homingToOwner() 里挂，也就是「回归已启动」之后才挂 ——
        // 而球真正需要被加载的恰恰是它<b>停下来等着落定</b>的那段时间。
        // 实测往 100 格外扔一颗，区块一卸载球就冻结在那儿不 tick，
        // 于是永远等不到落定、也就永远不启动回归，看起来就是「最后几发没回来」。
        //
        // 判据是 returnToOwner（= 武器带空气动力球附魔），普通球不参与，不浪费加载。
        if (this.returnToOwner && !this.multishotSide && this.level() instanceof ServerLevel ticketLevel) {
            Entity ticketOwner = this.getOwner();
            boolean ownerValid = ticketOwner instanceof LivingEntity ticketLiving
                    && ticketLiving.isAlive() && ticketLiving.level() == this.level();
            if (ownerValid || (!this.multishotSide && this.homingBack)) {
                this.updateLoadTicket(ticketLevel);
            } else {
                this.releaseLoadTicket(ticketLevel);
            }
        }

        // 记下这一 tick 开始时的状态，super.tick() 之后要用它补位移
        this.tickTickStartPos = this.position();
        this.tickTickStartVel = this.getDeltaMovement();
    }

    /** tick 的后半段：回归补位、落定、磁吸、粒子等 */
    private void ballTickPost() {
        if (BasaltSmokeManager.shouldSkipPostTick(this.stickActive, this.isDandruffSpraying(), this.isRemoved())) {
            return;
        }
        Vec3 tickStartPos = this.tickTickStartPos;
        Vec3 tickStartVel = this.tickTickStartVel;

        // 【回归虚化】把被「钉住」的位移补回来。
        //
        // 父类 ThrowableProjectile.tick() 是这么移动的：
        //     HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, ...);
        //     if (hit != MISS) this.setPos(hit.getLocation());      // ← 钉在命中点
        //     else            this.setPos(position().add(delta));
        // 球一旦落在方块里，射线检测每刻立刻命中（距离 0），于是位置被设成
        // 「紧贴方块表面的那一点」—— 表现就是速度 4.0、而 110 刻只挪了 0.2 格
        // （实测日志）。那个 setPos 是无条件的，noPhysics 也好、覆盖
        // hitTargetOrDeflectSelf 也好，都拦不住它。
        //
        // 所以这里按「本刻起点 + 本刻速度」把正确位置补回去。
        if (this.homingBack || this.isActiveMagneticPulling()) {   // 主动磁吸同样补位移（作者 2026-12-15）
            Vec3 wanted = tickStartPos.add(tickStartVel);
            if (this.position().distanceToSqr(wanted) > 1.0E-6D) {
                this.setPos(wanted.x, wanted.y, wanted.z);
            }
        }
        if (this.level().isClientSide()) {
            return;
        }
        // ===== 【滚雪球 N】子球维护（作者 2026-11-27）=====

        // ===== 磁引手环「长按右键主动吸引」（作者 2026-12-15）=====
        // 放在普通落定静止逻辑之前 —— 否则一颗已经停稳的球长按右键根本起不来。
        if (BallReturnHelper.tickActiveMagneticPull(this)) {
            return;
        }
        // ⚠️ 必须在 **ballTickPost**（每刻都跑），不能放 rollTraitsOnce（每颗球只跑一次）。
        //    放在这里是因为位置与速度都已是本刻最终值，子球绕转的平面才跟得上母球真实方向。
        //
        // ⚠️⚠️ **锤头也要走这条路**（作者 2026-12-03 报「冰流星锤的【滚雪球】子球不显示」）。
        //    原来这里写了 `&& !(this instanceof FlailHeadEntity)`，于是锤头整条子球逻辑被跳过 ——
        //    但 `impactDamage()` 里的 `snowballBonusDamage()` **没有**排除锤头，
        //    所以出现「伤害叠加生效、子球却一个都不显示」的割裂状态。
        //    锤头同样携带词条（getItem() 暴露内嵌球），理所应当也有子球。
        if (this instanceof BallProjectile selfBall) {
            com.mcmodworkspace.rotationcraft.BallSnowballRoller.tick(selfBall);
        }

        // 「感应」必须在 isTough() 之前执行：带这个性质的「雪球？（铁粒）」本身<b>不坚固</b>，
        // 若放在坚固分支之后，会被上面那道 return 直接跳过 —— 表现就是「感应完全不生效」。
        //
        // 判据是底层词条 BallProfile#hasSense()，不再硬编码具体物品 ——
        // 以后任何球加上 .withSense(n) 就自动具备这套能力。
        // 【作者 2026-10-09 指定】**静止后停止一切扫描/加热/判定**。
        //
        //    球一旦停下就没什么可做的了 —— 不需要再扫矿物、扫生物、算热量、
        //    检测球间碰撞。球多的时候这些「静止球的无用功」是卡顿的主要来源。
        //    （落定后的球只剩「等空气动力球回收」一件事，那个由 homingToOwner 管，
        //    不需要这些扫描。）
        boolean idle = this.isSettled();
        if (!idle && this.profile().hasSense()) {
            this.prospectingTick();
        }

        // 【智慧】—— 紫水晶球：发射后扫描 10 格内无遮挡可直达的敌对（或仇恨中的中立）
        // 生物，找到最近的立刻锁定、把速度改成朝它飞。锁定一次即生效，之后不再改方向。
        // 【智慧】原来是「锁一次就不再评估」（wisdomLocked 一置位永不复评），
        // 而且搜索窗口只有前 40 刻。结果：怪物扔回来的球出手时方向已经对着目标，
        // 那一次锁定几乎不改变弹道，之后再也不会拐弯 —— 表现就是「智慧不生效」。
        // 改成周期性重锁：持续跟踪目标，直到球失效。
        if (this.profile().wisdom() > 0) {
            this.ensureWisdomUsesInitialized();
            // 【智慧x】的三段式重力（作者 2026-10-09 修正）：
            //   第一次命中**之前** —— 照常受重力（正常弹道，扔出去该抛就该抛）
            //   命中一次之后、次数未耗尽 —— **无视重力**，锁定目标追过去
            //   最后一次机会消耗完 —— **恢复重力**，正常掉落在原地静止
            // ⚠️ 「追踪」与「无重力」是**两件事**，不能绑在一起。
            //    作者 2026-10-09 实测：绑在一起时第一次命中之前连追踪都不做了。
            //
            //   追踪：只要还有次数就一直做（包括第一次出手的飞行途中）
            //   重力：第一次命中**之前**照常受重力；命中一次后改用无重力飞行；
            //         次数耗尽后恢复重力，让它正常掉落静止
            if (this.wisdomHitGrace > 0) {
                this.wisdomHitGrace--;
            }
            if (!this.isSettled() && this.wisdomOrbitTargetId != null
                    && this.level() instanceof ServerLevel wisdomOrbitLevel) {
                BallWisdomHelper.tickOrbit(this, wisdomOrbitLevel);
            } else if (!this.isSettled() && this.wisdomLockedTargetId != null
                    && this.level() instanceof ServerLevel wisdomSteerLevel) {
                BallWisdomHelper.steerLockedTarget(this, wisdomSteerLevel);
            }
            if (!this.isSettled() && this.wisdomUsesLeft > 0 && this.wisdomLockedTargetId == null
                    && this.wisdomOrbitTargetId == null) {
                if (this.wisdomRelockCooldown-- <= 0) {
                    int interval = BallWisdomHelper.effectiveRelockInterval(
                            this.getDeltaMovement().length(), Config.wisdomRelockInterval(), Config.wisdomRadius());
                    this.wisdomRelockCooldown = interval;
                    // 比对尝试前后的剩余次数就知道这一轮有没有锁到（tryWisdomLock 是 void）
                    this.wisdomLockedThisRound = false;
                    this.tryWisdomLock();
                    if (this.wisdomLockedThisRound) {
                        this.wisdomNoTargetTicks = 0;        // 锁到了 —— 重新计时
                    } else {
                        // ⚠️ **只累计，绝不作废剩余次数**（作者 2026-10-11 报的
                        //    「第一次锁定之后不会变向」）。
                        //
                        //    0.4.0.3 那版在这里把 `wisdomUsesLeft` 清零，于是球只要
                        //    空追 5 秒就**永久失去追踪能力**。次数是【智慧】的本体，不能动。
                        //
                        //    这个计数现在的唯一用途是给「要不要放它回家」当判据
                        //    （见 homingToOwner0）—— 空追够久就把球收回来，
                        //    但**追踪能力仍然完好**，下次再遇到目标照样锁定。
                        this.wisdomNoTargetTicks += interval;
                    }
                }
            }
            //    只判「命中过至少一次」的话无重力追踪开不起来 —— 所以把「正锁着发光目标」也算进去。
            //    仍受下面 WISDOM_GLOW_CHASE_MAX_TICKS（400 刻）硬上限约束，不会无限悬空。
            boolean hasActiveLock = this.wisdomLockedTargetId != null || this.wisdomOrbitTargetId != null;
            boolean glowChasing = this.wisdomTargetGlowing
            && this.wisdomGlowChaseTicks < Config.wisdomGlowChaseMaxTicks();
            if (this.wisdomTargetGlowing) {
            this.wisdomGlowChaseTicks++;
            }
            boolean disableGravity = BallWisdomHelper.shouldDisableGravity(
            hasActiveLock, this.wisdomTargetGlowing, this.wisdomUsesLeft,
            this.profile().wisdom(), glowChasing,
            this.wisdomNoTargetTicks, Config.wisdomGiveUpTicks());
            if (disableGravity) {
            if (!this.isNoGravity()) {
            this.setNoGravity(true);
            }
            } else if (!this.tidalSurgeActive && !this.homingBack
            && this.isNoGravity() != this.wisdomGravityBefore) {
            this.setNoGravity(this.wisdomGravityBefore);
            }
        }

        // 【金光闪闪】的吸引窗口：**无论球是不是静止**都要吸引。
        //
        // 原来这段只在「已静止」分支里，于是金球刚撞完还在滚动的那 5 秒里
        // 猪灵完全没反应 —— 而作者要的正是「碰撞后的那 5 秒」。
        if (BallBehavior.isGoldShiny(this.getItem())
                && this.level() instanceof ServerLevel goldLevel
                && this.isGoldLuring(goldLevel.getGameTime())) {
            PiglinLure.lure(goldLevel, this);
        }

        // 【熔融】状态的外观：进了熔融的球周身冒火（环绕 + 拖尾）
        if (!this.isSettled()) {
            this.moltenParticlesTick();
        }

        // ===== 【照明】/【透镜】：必须在「不坚固就早退」之前 =====
        //
        // ⚠️ 作者 2026-10-10 报「【照明】未生效」—— 根因就是位置。
        //    雪球-红石是 **不坚固** 的，而下面那句 `if (!this.isTough()) return;`
        //    会把它直接挡回去，挂在后面的照明逻辑永远执行不到。
        //    这两个词条与「坚固与否」无关，本来就该放在早退之前。
        if (this.profile().hasFlag(BallBehavior.BallProfile.FLAG_ILLUMINATE)
                && !this.isSettled()
                && this.level() instanceof ServerLevel illuminateLevel) {
            // 【照明】本趟是否生效 —— 由 rollTraitsOnce() 在第一个 tick 掷定
            if (this.traitFired(TRAIT_ILLUMINATE)) {
                BallIlluminate.tick(illuminateLevel, this.position(), this.getOwner());
            }
        }
        if (this.profile().hasFlag(BallBehavior.BallProfile.FLAG_LENS)
                && this.level() instanceof ServerLevel lensLevel) {
            // 【透镜】本趟是否生效 —— 由 rollTraitsOnce() 在第一个 tick 掷定
            if (this.traitFired(TRAIT_LENS)) {
                BallLens.tick(lensLevel, this.position());
            }
        }
        if (this.profile().hasFlag(BallBehavior.BallProfile.FLAG_FLUORESCENCE)
                && this.level() instanceof ServerLevel fluorescenceLevel
                && this.traitFired(TRAIT_FLUORESCENCE)) {
            BallLightManager.tickFluorescence(this, fluorescenceLevel);
        }
        // 【照明】的飞行拖尾：红色粒子，每颗滞留约 1 秒（不坚固的雪球也有）
        this.redstoneTrailTick();

        if (!this.isTough()) {
            return;
        }

        if (this.isRolling()) {
            this.rollTick();
        }
        // 球间碰撞无论是否在滚动都要检测 —— 滚动的球撞上静止的球一样该传递动能。
        //
        // ⚠️ **必须限流**：这段每 tick 对每个球做一次 getEntitiesOfClass，
        //    球的数量一多就是 O(n²)。作者实测「十来个球就特别卡、球越多越严重」。
        //    球速上限约 1.5 格/刻，而这段本身用「上一刻→这一刻的线段」做连续检测，
        //    把间隔放到 4 刻（最大相对位移 6 格）仍然接得住 —— 线段判定不会漏。
        // ⚠️ **静止的球也必须参与**（作者 2026-10-09 明确）：停在地上的球正是需要
        //    被别的球撞动的那个 —— 曾经试过「静止就跳过」，结果是
        //    「停着的球怎么撞都不动」。这条不能按静止裁剪，只能靠间隔限流。
        boolean forceCollide = (this.activeDefenseInterceptor && !this.activeDefenseIntercepted)
                || this.getDeltaMovement().lengthSqr() > 4.0D;
        if (!this.isWisdomOrbiting()
                && (forceCollide
                        || (this.level().getGameTime() + this.getId() != 0L
                                && (this.level().getGameTime() + this.getId()) % BALL_COLLIDE_INTERVAL == 0L))) {
            this.collideBallsTick();   // 球特有的钩子（锤头不是球，不参与）
        }
        // 「磁吸」拆两档（作者 2026-12-16）：
        //   ① 金属掉落物（ItemEntity）—— **每 tick** 连续路径扫掠（胶囊线段收束 + 前向尾流，不再硬按死）
        //   ② 穿金属生物（LivingEntity）—— 仍每 MAGNET_SCAN_INTERVAL(5) 刻一次（大范围查询限流）
        if (this.level() instanceof ServerLevel serverLevel) {
            if (!this.isSettled()) {
                // SPIN 阶段的位置由 setPos 直接摆出来 —— 用 magnetSweepStart 拿上一刻的真实位置
                Vec3 sweepFrom = this.magnetSweepStart(tickStartPos);
                BallHeatHelper.magnetItemsTick(this, serverLevel, sweepFrom);
            }
            if (!this.isSettled()
                    && (this.level().getGameTime() + this.getId()) % MAGNET_SCAN_INTERVAL == 0L) {
                BallHeatHelper.magnetEntitiesTick(this, serverLevel);
            }
        }


        if (this.impulseTicks > 0) {
            this.impulseTicks--;
        }

        // 【空气动力球】：回归逻辑必须独立于静止态。
        //
        // 之前这段挂在「静止分支」里，而 homingToOwner 自己会把球拉出静止态
        // （setSettled(false) 才能起飞），于是球只飞一 tick 就掉回普通物理、落地、
        // 再判定静止、再飞一 tick……表现就是「球在主人旁边一直弹，永远回不了背包」。
        // 回归期间<b>全程硬维持</b>「恼鬼三件套」。
        //
        // 作者指定：从开始回归到重新回收为止，这期间一直要拥有全部恼鬼特性。
        // 只在起飞那一刻设一次是不够的 —— 中途任何一步把它还原、或者别的逻辑碰了这些开关，
        // 球就会重新被方块卡住（这正是「还是会卡方块」的原因）。
        // 第三件 isAffectedByBlocks() 是跟随 homingBack 的覆盖，不用在这里管。
        this.homingPhysicsPost();

        // 回归推进 + 超时兜底 —— 球特有的，已挪回 BallProjectile（钩子）
        // 返回 true 表示「这一 tick 到此为止」。
        if (this.tickHomingReturn()) {
            return;
        }

        if (!this.isSettled()) {
            if (this.canEnterSettledState()) {
            // 必须「脚下有支撑」才判定静止。只看速度的话，球飞到抛物线顶点时速度同样接近 0，
            // 一旦被误判成静止就会切断重力 —— 表现就是球飘在半空缓慢移动，
            // 直到玩家死亡、区块重载才掉下来。
            //
            // 刚被撞开的那几刻例外：碰撞传来的速度就在阈值附近，立刻判定静止的话
            // 球会「粘」在原地 —— 现象就是已经停下的球怎么撞都不动。
            SupportSurface support = this.findSupportSurface();
            if (this.impulseTicks <= 0
                    // 【智慧x】刚命中过的那几刻**不判静止** —— 命中瞬间速度会被打到接近 0，
                    // 那一刻判静止就会把球按在地上滑行（作者 2026-10-09 反馈
                    // 「第一下打中之后有时候会掉地上然后滑行追踪」）。
                    && this.wisdomHitGrace <= 0
                    && support != null
                    && this.getDeltaMovement().lengthSqr() < SETTLE_SPEED_SQR) {
                // 多重射击的附属弹：一落定就碎，不留在地上、也不回家
                if (this.multishotSide || this.shatterOnSettle) {
                    this.burst();
                    return;
                }
                // 【智慧x】次数未耗尽时**不触发【空气动力球】回收** —— 它还在追目标，
                // 不该被拽回主人身边（作者 2026-10-09 指定：次数耗尽后才正常掉落并可被回收）。
                // 【空气动力球】：本该停下的球，改成起飞回家
                if (this.returnToOwner && this.homingToOwner()) {
                    return;
                }
                this.enterSettledState(support.topY());
            } else if (this.returnToOwner && this.tickSlowStuck()) {
                // 【空气动力球】的<b>兜底落定</b>。
                //
                // 上面那套严格条件（速度 < 0.03 且脚下有支撑）球卡在方块边缘滚动时可能
                // 永远凑不齐 —— 实测日志里 settled 从头到尾没变成过 true，球就那么干卡在原地，
                // 既不落定（所以不启动回归）也不碎。作者反馈的「卡住了」就是这个。
                // 这里放宽成「连续一秒速度都不高」就当它停下了，直接起飞回家。
                if (this.homingToOwner()) {
                    return;
                }

                // ⚠️⚠️ **不回家的球必须在这里真的落定**（作者 2026-10-14 报的第二轮 bug）。
                //
                //    上面那段注释把它叫「兜底落定」，但它原来只做了一件事：把球交给回归逻辑。
                //    这一句 `setSettled` 都没有 —— 于是不回家的球（多重射击的附属弹）走到这里后
                //    什么都不会发生，而严格条件（速度阈值 + 脚下有支撑）在卡墙时又凑不齐，
                //    结果就是**卡在原地既不落定也不碎、【潮涌】特效一直挂着**。
                //
                //    修法：不回家的球，这里就当作「停了」—— 落定之后走 5 刻「坐实」，
                //    再落到下面那句 `if (multishotSide) burst()`，碎掉、特效随之消失。
                if (this.multishotSide || this.shatterOnSettle) {
                    this.burst();
                    return;
                }
                SupportSurface fallback = this.findSupportSurface();
                this.enterSettledState(fallback != null ? fallback.topY() : null);
            } else if (this.returnToOwner && !this.isLoyaltyActive()
                    && !this.traitFired(TRAIT_TIDAL) && this.tickInWater()) {
                // 【潮涌】同样不走这条捷径（作者 2026-10-15 实测反馈：
                //   「潮汐球参与组合球的时候，组合球在入水之后速度方向会偏移，导致到处乱飞」）。
                //
                //   根因：【忠诚】是**唯一特性**类词条，组合球一律写回 false（见 BallFragments.comboProfile），
                //   于是「带【潮涌】的组合球」在这条判据里**通过了** —— 它一进水泡够 20 刻就被当成落定，
                //   紧接着被 `homingToOwner()` 接管：那里有一句
                //   `this.setDeltaMovement(this.returnDirection.scale(nextSpeed))`，
                //   **把整条飞行方向改写成「朝主人」**，表现就是方向突然偏移、球在水里来回乱窜。
                //   完整潮汐球因为有【忠诚】一直躲过了这一条，所以这个现象只在组合球上看得见。
                //
                //   修法与忠诚球一致：带【潮涌】的球在水里也只走**严格条件**（真的撞停才回收）——
                //   它本来就是「水中不受重力、不减速」的那颗球，不该被这条捷径拽走。
                // 【忠诚】不走水里这条捷径（作者 2026-10-13 第三轮反馈：「水里会过早地触发忠诚回收，
                // 这是最开始写空气动力球代码的时候搞的」）。
                //
                // 「泡水 20 刻 = 落定」本来是给【空气动力球】设计的：水里的球被浮力托着，
                // 速度压不到静止阈值以下，不给它一条捷径就永远不落定、永远回不了家。
                // 但对忠诚球来说这条太早 —— 球刚进水就被拽回去。
                //
                // 所以忠诚球只走上面那套**严格条件**（真的撞停 + 脚下有支撑 + 速度低于阈值），
                // 于是它会一直留在水里，直到撞上东西停下来才回收 —— 即作者要的「撞停再回收」。
                //
                // ⚠️ 这条只在判据里加了一个 !loyalty()，【空气动力球】的行为一个字都没动。
                // 水里的球是另一套：浮力托着它、速度永远压不到静止阈值以下，
                // 走不到上面的落定判定，于是泡在水里一辈子也不会被回收（作者反馈的 bug）。
                // 这里给个替代的「落定」条件 —— 泡够 1 秒就当它落定了。
                if (this.homingToOwner()) {
                    return;
                }
            }
            }
        } else {
            // 【空气动力球】：停在地上的球同样要起飞回家
            if (this.returnToOwner && this.homingToOwner()) {
                return;
            }

            // 附属弹到静止态直接碎掉（不留中间态给收纳袋误捡）
            if (this.multishotSide || this.shatterOnSettle) {
                this.burst();
                return;
            }

            // 静止态强制速度归零（作者 2026-12-17）——
            // 不再保留「向下」的残余分量：那是静止球越沉越深 / 一直撞地面的元凶。
            // 支撑被挖掉时由下方 !hasSupportBelow() 解除静止、重力自然接管。
            if (!this.getDeltaMovement().equals(Vec3.ZERO)) {
                this.setDeltaMovement(Vec3.ZERO);
            }
            // 脚下已经没有支撑的话，解除静止让它按正常物理落回去
            if (!this.hasSupportBelow()) {
                this.setSettled(false);
                this.settledTicks = 0;
            } else if (++this.settledTicks >= Config.settledLifetimeTicks()) {
                // 停够 2 分钟没人来捡就自动消失。
                // 捡球由怪物那边负责（见 BallMobAI#tryPickUpBall：1.5 格 / 每 2 刻一次 / 4%）。
                this.discard();
            }

            // 【金光闪闪】：金球躺在地上就一直在喊猪灵过来 ——
            // 每刻覆写它们的寻路终点与攻击目标，直到球被捡走（球没了这段自然停止）。
            if (BallBehavior.isGoldShiny(this.getItem())
                    && this.level() instanceof ServerLevel lureLevel) {
                PiglinLure.lure(lureLevel, this);
            }
        }
    }

    /**
     * 【照明】的飞行拖尾 —— 红色粒子，每颗滞留约 1 秒。
     *
     * <p>用 {@code DustParticleOptions} 撒红色尘埃：原版这类粒子的存活时间就在 1 秒上下，
     * 正好对上作者要的「单个粒子滞留时长 1s」，不需要额外控制寿命。</p>
     *
     * <p>隔刻撒即可 —— 逐刻撒会连成一条实心红线，反而看不出是拖尾。</p>
     */
    /** 拖尾颜色：带【荧光】的球/组合球为明黄色系，其余保持红石红色系（纯逻辑在 BallIlluminate） */
    public static int illuminateTrailColor(boolean hasFluorescence, int tint) {
        return BallIlluminate.illuminateTrailColor(hasFluorescence, tint);
    }

    private void redstoneTrailTick() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.isSettled()) {
            return;
        }
        if (!this.profile().hasFlag(BallBehavior.BallProfile.FLAG_ILLUMINATE)) {
            return;   // 只有雪球-红石有拖尾
        }
        int trailInterval = this.isMultishotSide() ? 6 : 2;
        if (this.tickCount % trailInterval != 0) {
            return;
        }

        RandomSource random = this.getRandom();
        Vec3 velocity = this.getDeltaMovement();
        // 沿速度反方向拖一点，速度越快尾巴越长；停下来时就撒在自己身上
        Vec3 back = velocity.length() > 0.05D
                ? velocity.normalize().scale(-0.25D)
                : Vec3.ZERO;

        int tint = random.nextInt(3);
        int color = illuminateTrailColor(
                this.profile().hasFlag(BallBehavior.BallProfile.FLAG_FLUORESCENCE), tint);
        level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(color, 1.0F),
                this.getX() + back.x + (random.nextDouble() - 0.5D) * 0.15D,
                this.getY() + 0.1D + back.y + (random.nextDouble() - 0.5D) * 0.15D,
                this.getZ() + back.z + (random.nextDouble() - 0.5D) * 0.15D,
                1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    /**
     * 「磁吸」：飞行过程中把身边的金属拽向自己（空心铁球）。
     *
     * <h2>规则（作者指定）</h2>
     * <ul>
     *   <li>作用半径 {@link BallProspecting#MAGNET_RADIUS}（2.5 格）</li>
     *   <li>范围内<b>任何金属</b>——含粗矿、矿石、矿块、矿粉、以及用金属做出来的装备 ——
     *       都会获得一个<b>指向球、大小等于球速一半</b>的瞬间速度</li>
     *   <li>脱离范围就不再施加（本来就是逐刻检查，天然如此）</li>
     *   <li><b>球静止后停止施加</b></li>
     * </ul>
     *
     * <p>拽得动的有两类：</p>
     * <ul>
     *   <li><b>金属掉落物</b>（{@code ItemEntity}）—— 已经摆在世界里的金属方块拽不动，
     *       能移动的金属形态就是掉在地上的那些</li>
     *   <li><b>生物</b>（2026-10-09 新增）—— 按身上的金属装备数加权（见方法内说明）</li>
     * </ul>
     */
    private void magnetTick(ServerLevel level) {
        // 方法体已迁到 BallHeatHelper（作者 2026-12-20，纯搬家）
        BallHeatHelper.magnetTick(this, level);
    }

    /** 托住球的那个碰撞面（作者 2026-12-17）：顶面高度 + 所在格 + 方块状态 */
    private record SupportSurface(double topY, BlockPos pos, BlockState state) {
    }

    /** 一 tick 内支撑面缓存：位置一动（super.tick / rollTick / bounceOff 推离）立即失效（同 tick 脏缓存根治） */
    private int supportCachedTick = -1;
    private double supportCachedX;
    private double supportCachedY;
    private double supportCachedZ;
    @Nullable
    private SupportSurface supportCachedSurface;

    /** 脚下是否有可站立的碰撞箱（滚到悬崖边、或者还飞在半空时都会是 false；与 rollTick / 落定检测同源同口径） */
    private boolean hasSupportBelow() {
        return this.findSupportSurface() != null;
    }

    /**
     * 查找当前托住球脚底的最佳支撑面（作者 2026-12-17）——
     * 覆盖完整方块、灵魂沙、泥巴、耕地、草径、下半砖、悬空半砖、地毯、漏斗碗底/碗沿。
     * 用零分配 forAllBoxes 遍历，判断口径与 {@link BallGroundLogic} 完全一致。
     */
    @Nullable
    private SupportSurface findSupportSurface() {
        if (this.supportCachedTick == this.tickCount
                && this.supportCachedX == this.getX()
                && this.supportCachedY == this.getY()
                && this.supportCachedZ == this.getZ()) {
            return this.supportCachedSurface;
        }
        AABB bb = this.getBoundingBox();
        double footY = bb.minY;
        int minBx = Mth.floor(bb.minX);
        int maxBx = Mth.floor(bb.maxX);
        int minBz = Mth.floor(bb.minZ);
        int maxBz = Mth.floor(bb.maxZ);
        int minBy = Mth.floor(footY - BallGroundLogic.SUPPORT_PROBE_BELOW - 0.01D);
        int maxBy = Mth.floor(footY + BallGroundLogic.SUPPORT_MAX_STEP_UP);

        double hx0 = bb.minX + BallGroundLogic.HORIZONTAL_INSET;
        double hx1 = bb.maxX - BallGroundLogic.HORIZONTAL_INSET;
        if (hx0 >= hx1) {
            hx0 = bb.minX;
            hx1 = bb.maxX;
        }
        double hz0 = bb.minZ + BallGroundLogic.HORIZONTAL_INSET;
        double hz1 = bb.maxZ - BallGroundLogic.HORIZONTAL_INSET;
        if (hz0 >= hz1) {
            hz0 = bb.minZ;
            hz1 = bb.maxZ;
        }
        double minAllowedY = footY - BallGroundLogic.SUPPORT_PROBE_BELOW;
        double maxAllowedY = footY + BallGroundLogic.SUPPORT_MAX_STEP_UP;
        final double fhx0 = hx0;
        final double fhx1 = hx1;
        final double fhz0 = hz0;
        final double fhz1 = hz1;
        final double fminY = minAllowedY;
        final double fmaxY = maxAllowedY;

        double[] bestTop = {Double.NaN};
        BlockPos[] bestPos = {null};
        BlockState[] bestState = {null};
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int bx = minBx; bx <= maxBx; bx++) {
            final int bx0 = bx;
            for (int bz = minBz; bz <= maxBz; bz++) {
                final int bz0 = bz;
                for (int by = minBy; by <= maxBy; by++) {
                    final int by0 = by;
                    cursor.set(bx, by, bz);
                if (!this.level().isLoaded(cursor)) { continue; }
                    BlockState state = this.level().getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }
                    net.minecraft.world.phys.shapes.VoxelShape shape =
                            state.getCollisionShape(this.level(), cursor);
                    if (shape.isEmpty()) {
                        continue;
                    }
                    shape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
                        double topY = by0 + maxY;
                        if (BallGroundLogic.isBoxSupporting(fhx0, fhz0, fhx1, fhz1, fminY, fmaxY,
                                bx0 + minX, bz0 + minZ, bx0 + maxX, bz0 + maxZ, topY)) {
                            if (Double.isNaN(bestTop[0]) || topY > bestTop[0]) {
                                bestTop[0] = topY;
                                bestPos[0] = cursor.immutable();
                                bestState[0] = state;
                            }
                        }
                    });
                }
            }
        }
        SupportSurface result = bestPos[0] == null
                ? null : new SupportSurface(bestTop[0], bestPos[0], bestState[0]);
        this.supportCachedTick = this.tickCount;
        this.supportCachedX = this.getX();
        this.supportCachedY = this.getY();
        this.supportCachedZ = this.getZ();
        this.supportCachedSurface = result;
        return result;
    }

    /**
     * 滚动一帧：球精确压在方块顶面之上（留一点间隙），再按摩擦与重量衰减水平速度。
     *
     * <p>间隙是必需的：球底正好贴着顶面时，浮点误差会让每 tick 的移动都判成一次地面碰撞，
     * 位置被反复拉低再抬回 —— 那正是肉眼看到的「抽搐」。</p>
     */
    private void rollTick() {
        Vec3 velocity = this.getDeltaMovement();

        SupportSurface support = this.findSupportSurface();
        if (support == null) {
            // 滚离方块边缘、或滚进漏斗碗口中央（不再脚踏任何支撑面）：自然退出滚动、恢复重力下落
            this.setRolling(false);
            return;
        }

        // 精确贴地（作者 2026-12-17）：boost 掉错误的 + bbHeight*0.5 悬浮坑
        this.setPos(this.getX(), support.topY() + BallGroundLogic.GROUND_CLEARANCE, this.getZ());

        double keep = BallRoll.keepFactor(this.getWeight(), support.state().getBlock().getFriction());
        double vx = velocity.x * keep;
        double vz = velocity.z * keep;
        this.setDeltaMovement(vx, 0.0D, vz);

        if (vx * vx + vz * vz < SETTLE_SPEED_SQR) {
            this.setDeltaMovement(Vec3.ZERO);
            this.setRolling(false);
            if (this.multishotSide || this.shatterOnSettle) {
                this.burst();
                return;
            }
            // 统一落定入口（同一 tick 内转入静止态，让重力立刻断掉）
            this.enterSettledState(support.topY());
        }
    }

    /** 统一落定入口（作者 2026-12-17）：精确贴到支撑面顶面 + 速度归零 + 退出滚动 + 进入静止态 */
    boolean ensureMinimumThrowDurabilityCost() {
        if (this.level().isClientSide()) {
            return false;
        }
        if (!ProjectileDamageLogic.shouldApplyMinimumThrowCost(
                this.getToughness(),
                this.durabilityConsumedThisThrow,
                this.airburstSilenced,
                this.phantomOwned,
                this instanceof FlailHeadEntity)) {
            return false;
        }
        this.consumeDurability("投掷保底", 1);
        return this.isRemoved();
    }
    private void enterSettledState(@Nullable Double supportTopY) {
        if (this.stickActive) {
            return;
        }
        if (supportTopY != null) {
            this.setPos(this.getX(), supportTopY + BallGroundLogic.GROUND_CLEARANCE, this.getZ());
        }
        if (this.isDandruffSpraying() && this.level() instanceof ServerLevel dandruffLevel
                && dandruffLevel.getGameTime() < this.dandruffSprayEndTick) {
            if (this.dandruffAnchorPos != null) {
                this.setPos(this.dandruffAnchorPos);
            }
            this.setDeltaMovement(Vec3.ZERO);
            this.setRolling(false);
            return;
        }
        this.setDandruffSpraying(false);
        BallBehavior.BallProfile dandruffProfile = this.profile();
        if (BasaltSmokeManager.shouldStartDandruffSpray(this.dandruffTriggered,
                dandruffProfile.hasFlag(BallBehavior.BallProfile.FLAG_DANDRUFF),
                this.traitFired(TRAIT_DANDRUFF), this.stickSilenced)
                && this.level() instanceof ServerLevel smokeLevel) {
            this.dandruffTriggered = true;
            this.setDandruffSpraying(true);
            this.dandruffPendingBurst = false;
            this.dandruffAnchorPos = this.position();
            this.dandruffSprayEndTick = smokeLevel.getGameTime() + Config.basaltSmokeSprayTicks();
            this.setDeltaMovement(Vec3.ZERO);
            this.setRolling(false);
            this.setNoGravity(true);
            BasaltSmokeManager.startSpray(smokeLevel, this.position(), this, this.getId());
            return;
        }
        this.setDeltaMovement(Vec3.ZERO);
        this.setRolling(false);
        if (this.ensureMinimumThrowDurabilityCost()) {
            return;
        }
        this.setSettled(true);
        this.settledTicks = 0;
    }

    /**
     * 球与球之间的弹性碰撞。
     *
     * <p>沿两球连线做一维弹性碰撞，<b>质量取重量</b>（重量越大越难被撞动）、
     * <b>弹性系数取两球弹射的平均值</b>（弹射 6 → e = 0.6）。
     * 每对球只在 id 较小的一方处理，避免算两遍。</p>
     *
     * <p>球撞球<b>不再消耗耐久</b>（作者 2026-10-09 修正）—— 两球会持续接触，
     * 记账的话不到一秒就把耐久耗光当场炸掉；动能传递照旧，耐久只由撞墙 / 撞生物消耗。
     * 已经在分离的两球不重复处理，所以同一次接触只会处理一次。</p>
     */
    protected void collideWithNearbyBalls() {
        if (this.isAirburstStaging()) {
            return;
        }
        if (this.isDandruffSpraying() || this.stickActive) {
            return;
        }
        // ===== 连续碰撞检测 =====
        // 球速能到 1.5+ 格/刻，而球的碰撞箱只有 0.25 宽 —— 只查「包围盒是否重叠」的话，
        // 飞行球会<b>一整个 tick 直接跨过</b>停在地上的球，两边从未重叠、碰撞被整个跳过。
        // 现象就是「停着的球怎么撞都不动」。所以改成拿「上一刻位置 → 当前位置」
        // 这条线段去判接近，路径擦过就算撞上。
        if (this instanceof FlailHeadEntity) {
            return;
        }
        Vec3 from = new Vec3(this.xo, this.yo, this.zo);
        Vec3 move = this.position().subtract(from);

        // ⚠️ 搜索半径**设上限**：原来直接拿 `move.length()` 去膨胀包围盒，
        //    被爆炸打飞的球一 tick 能移动好几格，查询范围随之膨胀、开销陡增。
        //    超过 MAX_COLLIDE_REACH 之后就交给下几次检测（间隔 4 刻）覆盖。
        double contact = this.activeDefenseInterceptor ? 0.9D : CONTACT_DISTANCE;
        List<BallProjectile> others = this.level().getEntitiesOfClass(
                BallProjectile.class,
                new AABB(from, this.position()).inflate(contact + 1.0D),
                other -> other != this && other.isAlive() && !(other instanceof FlailHeadEntity));

for (BallProjectile other : others) {
            boolean thisInterceptsOther = this.activeDefenseInterceptor
                    && (this.activeDefenseTargetId == null || this.activeDefenseTargetId.equals(other.getUUID()));
            boolean otherInterceptsThis = other.activeDefenseInterceptor
                    && (other.activeDefenseTargetId == null || other.activeDefenseTargetId.equals(this.getUUID()));
            boolean activeDefensePair = thisInterceptsOther || otherInterceptsThis;
            if (!activeDefensePair) {
                if (this.isAirburstStaging() || other.isAirburstStaging()) {
                    continue;
                }
                if (this.isWisdomOrbiting() || other.isWisdomOrbiting()) {
                    continue;
                }
                if (other.isDandruffSpraying() || other.isStickActive()) {
                    continue;
                }
            }
            boolean sameOwner = this.getOwner() != null && this.getOwner() == other.getOwner();
            boolean sameAirburstBatch = this.airburstVolleyId != 0 && this.airburstVolleyId == other.airburstVolleyId;
            boolean keepInterceptor = this.activeDefenseInterceptor || other.activeDefenseInterceptor;
            int selfAge = ProjectileDamageLogic.effectiveVolleyAge(this.tickCount, this.airburstReleaseTick);
            int otherAge = ProjectileDamageLogic.effectiveVolleyAge(other.tickCount, other.airburstReleaseTick);
            if (!keepInterceptor
                    && ProjectileDamageLogic.sameVolleyGraceBlocksHit(selfAge, otherAge, sameOwner || sameAirburstBatch)) {
                continue;
            }
            if (!thisInterceptsOther && this.getId() > other.getId()) {
                continue; // 每对只算一次（主防拦截球需要主动撞目标）
            }

            // 对方这一 tick 也在动，所以拿两者的「相对路径」判断是否擦过
            Vec3 otherFrom = new Vec3(other.xo, other.yo, other.zo);
            Vec3 relativeFrom = from.subtract(otherFrom);
            Vec3 relativeMove = move.subtract(other.position().subtract(otherFrom));
            double t = closestApproachT(relativeFrom, relativeMove);
            double pairContact = thisInterceptsOther ? 0.9D : CONTACT_DISTANCE;
        if (relativeFrom.add(relativeMove.scale(t)).lengthSqr() > pairContact * pairContact) {
                continue; // 这一 tick 的路径根本没碰到
            }

            if (activeDefensePair) {
            BallPhysicsCore interceptor = thisInterceptsOther ? this : other;
            BallPhysicsCore victim = thisInterceptsOther ? other : this;
            Vec3 carrierCenter = null;
            Vec3 ownerCenter = null;
            if (this.level() instanceof ServerLevel interceptLevel) {
                Entity carrierEntity = interceptor.activeDefenseCarrierId != null
                        ? interceptLevel.getEntity(interceptor.activeDefenseCarrierId) : null;
                if (carrierEntity != null) {
                    carrierCenter = carrierEntity.getBoundingBox().getCenter();
                }
                if (interceptor.activeDefenseProtectedPlayerId != null) {
                    Entity ownerEntity = interceptLevel.getEntity(interceptor.activeDefenseProtectedPlayerId);
                    if (ownerEntity != null && ownerEntity != carrierEntity) {
                        ownerCenter = ownerEntity.getBoundingBox().getCenter();
                    }
                }
            }
            Vec3 primaryCenter = carrierCenter != null ? carrierCenter : ownerCenter;
            Vec3 secondaryCenter = carrierCenter != null ? ownerCenter : null;
            ProjectileDamageLogic.DeflectionResult result = ProjectileDamageLogic.computeProjectileDeflection(
                    interceptor.position(), interceptor.getDeltaMovement(),
                    Math.max(1.0D, interceptor.getWeight()), interceptor.getBounce(),
                    victim.position(), victim.getDeltaMovement(), Math.max(1.0D, victim.getWeight()),
                    true, primaryCenter, secondaryCenter);
            interceptor.setDeltaMovement(result.ballVel());
            applyDeflectedImpulse(victim, result.otherVel());
            victim.wisdomLockedTargetId = null;
            victim.wisdomLockedTicks = 0;
            if (this.level() instanceof ServerLevel interceptLevel) {
                Vec3 hitPos = victim.position();
                interceptLevel.sendParticles(ParticleTypes.CRIT, hitPos.x, hitPos.y, hitPos.z,
                        4, 0.1D, 0.1D, 0.1D, 0.05D);
                interceptLevel.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                        SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.35F, 1.4F);
                if (!interceptor.activeDefenseIntercepted) {
                    interceptor.handleActiveDefenseIntercept(interceptLevel, hitPos, victim);
                }
            }
        } else {
            Vec3 delta = other.position().subtract(this.position());
            if (delta.lengthSqr() < 1.0E-6D) {
                continue;
            }
            Vec3 normal = delta.normalize();
            double v1 = this.getDeltaMovement().dot(normal);
            double v2 = other.getDeltaMovement().dot(normal);
            if (v1 - v2 <= 0.0D) {
                continue;
            }
            double m1 = Math.max(1.0D, this.getWeight());
            double m2 = Math.max(1.0D, other.getWeight());
            double e = (this.getBounce() + other.getBounce()) / 20.0D;
            double u1 = ((m1 - e * m2) * v1 + (1.0D + e) * m2 * v2) / (m1 + m2);
            double u2 = ((m2 - e * m1) * v2 + (1.0D + e) * m1 * v1) / (m1 + m2);
            this.setDeltaMovement(this.getDeltaMovement().add(normal.scale(u1 - v1)));
            other.setDeltaMovement(other.getDeltaMovement().add(normal.scale(u2 - v2)));
        }

        // ⚠️ **球撞球不再扣耐久**（作者 2026-10-09 修正）。
            //
            //    原来的规则是「两边各扣 1 点耐久」，但球是会互相持续接触的 ——
            //    两个铁球撞在一起时每刻都在触发，<b>不到一秒就把耐久耗光当场炸掉</b>。
            //    动能传递照旧做（上面已经算过），只是不再记账耐久。
            //    耐久现在只由「撞墙 / 撞生物」这类真正的碰撞消耗。

            // 被撞后转为贴地滚动。
            //
            // ⚠️ **必须限流**：球靠在一起时这一段每 tick 都会重新算一遍，
            //    而 startRollingFromImpulse() 会反复切换状态、还带粒子/音效，
            //    十来个球就足以让服务端每 tick 卡顿（作者 2026-10-09 反馈
            //    「十来个球就特别卡、生物卡一下闪现一下」）。
            //    用「最近碰撞刻」做冷却：同一对球在 COLLIDE_COOLDOWN_TICKS 内只处理一次。
            long now = this.level().getGameTime();
            long thisLast = this.lastBallCollideTick;
            long otherLast = other.lastBallCollideTick;
            if (now - thisLast < COLLIDE_COOLDOWN_TICKS || now - otherLast < COLLIDE_COOLDOWN_TICKS) {
                continue;
            }
            this.lastBallCollideTick = now;
            other.lastBallCollideTick = now;
            this.startRollingFromImpulse();
            other.startRollingFromImpulse();
        }
    
      
        if (this.level() instanceof ServerLevel otherLevel) {
            this.collideWithOtherProjectiles(otherLevel, from, move);
        }
    }

    private void collideWithOtherProjectiles(ServerLevel level, Vec3 from, Vec3 move) {
        if (this.isAirburstStaging() || this.isDandruffSpraying() || this.stickActive) {
            return;
        }
        double contact = this.activeDefenseInterceptor ? 0.9D : 0.45D;
        net.minecraft.world.entity.Entity owner = this.getOwner();
        int selfAge = ProjectileDamageLogic.effectiveVolleyAge(this.tickCount, this.airburstReleaseTick);
        List<net.minecraft.world.entity.projectile.Projectile> others = level.getEntitiesOfClass(
                net.minecraft.world.entity.projectile.Projectile.class,
                new AABB(from, this.position()).inflate(contact + 1.0D),
                other -> other != this && other.isAlive() && !(other instanceof FlailHeadEntity)
                        && !(other instanceof BallProjectile));
        for (net.minecraft.world.entity.projectile.Projectile other : others) {
            if (other instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow
                    && other.getDeltaMovement().lengthSqr() < 1.0E-4D) {
                continue;
            }
            if (!this.activeDefenseInterceptor
                    && other.getOwner() != null && other.getOwner() == owner
                    && selfAge < ProjectileDamageLogic.SPAWN_GRACE_TICKS) {
                continue;
            }
            Vec3 otherFrom = new Vec3(other.xo, other.yo, other.zo);
            Vec3 relativeFrom = from.subtract(otherFrom);
            Vec3 relativeMove = move.subtract(other.position().subtract(otherFrom));
            double t = closestApproachT(relativeFrom, relativeMove);
            if (relativeFrom.add(relativeMove.scale(t)).lengthSqr() > contact * contact) {
                continue;
            }
            Vec3 carrierCenter = null;
        Vec3 ownerCenter = null;
        if (this.activeDefenseInterceptor) {
            if (this.activeDefenseCarrierId != null) {
                Entity carrierEntity = level.getEntity(this.activeDefenseCarrierId);
                if (carrierEntity != null) {
                    carrierCenter = carrierEntity.getBoundingBox().getCenter();
                }
            }
            if (this.activeDefenseProtectedPlayerId != null) {
                Entity ownerEntity = level.getEntity(this.activeDefenseProtectedPlayerId);
                if (ownerEntity != null && ownerEntity != level.getEntity(this.activeDefenseCarrierId)) {
                    ownerCenter = ownerEntity.getBoundingBox().getCenter();
                }
            }
        }
        Vec3 protectedCenter = carrierCenter != null ? carrierCenter : ownerCenter;
        Vec3 secondaryProtectedCenter = carrierCenter != null ? ownerCenter : null;
        ProjectileDamageLogic.DeflectionResult result = ProjectileDamageLogic.computeProjectileDeflection(
                this.position(), this.getDeltaMovement(), Math.max(1.0D, this.getWeight()), this.getBounce(),
                other.position(), other.getDeltaMovement(), 1.0D,
                this.activeDefenseInterceptor && protectedCenter != null,
                protectedCenter, secondaryProtectedCenter);
        this.setDeltaMovement(result.ballVel());
            applyDeflectedImpulse(other, result.otherVel());
            if (other instanceof BallPhysicsCore otherBall) {
                otherBall.wisdomLockedTargetId = null;
                otherBall.wisdomLockedTicks = 0;
            }
            if (other instanceof net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile hurting) {
                hurting.setDeltaMovement(result.otherVel());
            }
            Vec3 hitPos = other.position();
            level.sendParticles(ParticleTypes.CRIT, hitPos.x, hitPos.y, hitPos.z, 4, 0.1D, 0.1D, 0.1D, 0.05D);
            level.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                    SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.35F, 1.4F);
            if (this.activeDefenseInterceptor && !this.activeDefenseIntercepted
                    && (this.activeDefenseTargetId == null || this.activeDefenseTargetId.equals(other.getUUID()))) {
                this.handleActiveDefenseIntercept(level, hitPos, other);
            }
            this.lastBallCollideTick = level.getGameTime();
        }
    }

    private static void applyDeflectedImpulse(net.minecraft.world.entity.Entity target, Vec3 velocity) {
        target.setDeltaMovement(velocity);
        // 26.3 Entity no longer exposes hasImpulse; keep the legacy assignment documented:
        // target.hasImpulse = true;
        target.needsSync = true;
        try {
            java.lang.reflect.Field field = net.minecraft.world.entity.Entity.class.getDeclaredField("hasImpulse");
            field.setAccessible(true);
            field.setBoolean(target, true);
        } catch (ReflectiveOperationException ignored) {
        }
    }
    public void resolveImmediateActiveDefenseIntercept(ServerLevel level,
            net.minecraft.world.entity.projectile.Projectile target, Vec3 hitPos, Vec3 protectedCenter) {
        this.resolveImmediateActiveDefenseIntercept(level, target, hitPos, protectedCenter, null);
    }

    public void resolveImmediateActiveDefenseIntercept(ServerLevel level,
            net.minecraft.world.entity.projectile.Projectile target, Vec3 hitPos,
            Vec3 protectedCenter, Vec3 secondaryProtectedCenter) {
        this.setPos(hitPos.x, hitPos.y, hitPos.z);
        if (!this.traitsRolled) {
            this.rollTraitsOnce();
        }
        ProjectileDamageLogic.DeflectionResult result = ProjectileDamageLogic.computeProjectileDeflection(
                this.position(), this.getDeltaMovement(), Math.max(1.0D, this.getWeight()), this.getBounce(),
                target.position(), target.getDeltaMovement(), 1.0D, true,
                protectedCenter, secondaryProtectedCenter);
        this.setDeltaMovement(result.ballVel());
        applyDeflectedImpulse(target, result.otherVel());
        if (target instanceof BallPhysicsCore otherBall) {
            otherBall.wisdomLockedTargetId = null;
            otherBall.wisdomLockedTicks = 0;
        }
        if (target instanceof net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile hurting) {
            hurting.setDeltaMovement(result.otherVel());
        }
        level.sendParticles(ParticleTypes.CRIT, hitPos.x, hitPos.y, hitPos.z, 6, 0.1D, 0.1D, 0.1D, 0.05D);
        level.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.35F, 1.4F);
        this.handleActiveDefenseIntercept(level, hitPos, target);
    }
    void handleActiveDefenseIntercept(ServerLevel level, Vec3 hitPos,
                                      net.minecraft.world.entity.Entity target) {
        if (!this.activeDefenseInterceptor || this.activeDefenseIntercepted) {
            return;
        }
        if (!this.traitsRolled) {
            this.rollTraitsOnce();
        }
        this.activeDefenseIntercepted = true;
        ActiveDefenseSystem.spawnInterceptTrail(level, this.position(), hitPos);
        this.setPos(hitPos.x, hitPos.y, hitPos.z);
        this.tryTriggerHellfireOnceAt(level, hitPos);
        if (target instanceof BallPhysicsCore otherBall && this.profile().hellfireThreshold() > 0) {
            otherBall.addHeat(this.profile().hellfireThreshold());
            BallHeatHelper.checkExternalHeatThresholds(otherBall, level);
        }
        if (this.profile().hasFlag(BallBehavior.BallProfile.FLAG_PULSE) && this.traitFired(TRAIT_PULSE)) {
            RedstonePulse.detonate(level, hitPos);
        }
        if (this.traitFired(TRAIT_SPIKE)) {
            BallExtraTraits.shootSpikes(level, hitPos, this.getDeltaMovement(), this.getOwner(), this.piercesArmor());
        }
        if (this.traitFired(TRAIT_SHRIEK)) {
            BallExtraTraits.shriekImpactOnly(this, level, hitPos, this.piercesArmor(), null);
        }
        if (this.profile().hasThunder() && BallHeatHelper.shouldTriggerThunder(
                this.heat, this.profile().thunderThreshold(), this.thunderTriggeredAtFull)) {
            this.thunderTriggeredAtFull = true;
            this.tryClearHeat();
            BallThunder.release(level, this, this.piercesArmor());
        }
        if (!this.stickSilenced && !this.stickActive && this.isStickActivated()
                && target != null && target.isAlive()) {
            this.beginStick(level, new net.minecraft.world.phys.EntityHitResult(target, hitPos));
        }
        BallBehavior.BallSound sound = this.profile().sound();
        level.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                sound.resolveHitSound(), SoundSource.NEUTRAL, 0.8F * sound.volume(), 1.0F);
        level.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.8F, 1.2F);

        ProjectileDamageLogic.InterceptDurabilityResult dur = ProjectileDamageLogic.computeInterceptDurability(
                this.getToughness(), Config.activeDefenseInterceptToughnessCost());
        if (dur.shouldBurst()) {
            this.durabilityConsumedThisThrow = true;
            if (this.getToughness() > 0) {
                this.setToughness(0);
            }
            level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(
                            ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(this.getItem())),
                    hitPos.x, hitPos.y, hitPos.z, 8, 0.12D, 0.12D, 0.12D, 0.08D);
            this.burst();
        } else {
            if (dur.remainingToughness() != this.getToughness()) {
                this.durabilityConsumedThisThrow = true;
                this.setToughness(dur.remainingToughness());
            }
            if (BasaltSmokeManager.shouldStartDandruffSpray(this.dandruffTriggered,
                    this.profile().hasFlag(BallBehavior.BallProfile.FLAG_DANDRUFF),
                    this.traitFired(TRAIT_DANDRUFF), this.stickSilenced)
                    && !this.isPhantomReplay()) {
                this.dandruffTriggered = true;
                this.setDandruffSpraying(true);
                this.dandruffPendingBurst = false;
                this.dandruffAnchorPos = hitPos;
                this.dandruffSprayEndTick = level.getGameTime() + Config.basaltSmokeSprayTicks();
                this.setDeltaMovement(Vec3.ZERO);
                this.setRolling(false);
                this.setNoGravity(true);
                BasaltSmokeManager.startSpray(level, hitPos, this, this.getId());
            }
        }
    }
/**
     * 线段与点最接近的位置参数 t ∈ [0,1]。
     *
     * <p>用来做连续碰撞检测：把「上一刻到这一刻的相对位移」当成一条线段，
     * 求它离原点最近的那一点 —— 距离够近就说明这一 tick 里擦到了对方。
     * 不对整条路径采样，所以再快的球也不会漏判。</p>
     *
     * @param origin 线段起点
     * @param dir    线段位移（终点 = origin + dir）
     */
    private static double closestApproachT(Vec3 origin, Vec3 dir) {
        double lengthSqr = dir.lengthSqr();
        if (lengthSqr < 1.0E-9D) {
            return 0.0D; // 相对没动，只有起点本身有意义
        }
        double t = -origin.dot(dir) / lengthSqr;
        if (t < 0.0D) {
            return 0.0D;
        }
        return Math.min(t, 1.0D);
    }

    /** 受到外力后转入滚动状态 */
    protected void startRollingFromImpulse() {        Vec3 velocity = this.getDeltaMovement();
        this.setDeltaMovement(velocity.x, 0.0D, velocity.z);
        this.impulseTicks = IMPULSE_GRACE_TICKS;
        if (!this.isRolling()) {
            this.setRolling(true);
        }
        this.setSettled(false);
    }

    /**
     * 右键交互 —— 分两种：地上的球直接捡走，空中的球「接住」。
     *
     * <p><b>接球</b>（作者指定）：消耗 1 点耐久，同时让玩家承受该球原本伤害的<b>一半</b>。
     * 若这一下把耐久扣到 0，球会当场碎裂、也就拿不到手了。</p>
     */
    @Override
    public void playerTouch(Player player) {
        if (this.isDandruffSpraying()) {
            return;
        }
        super.playerTouch(player);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (this.isDandruffSpraying()) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide() || !this.isAlive() || this.multishotSide) {
            return InteractionResult.PASS;
        }
        if (com.mcmodworkspace.rotationcraft.TimeInvertManager.isActiveInvertBall(this.getUUID())) {
            if (player instanceof net.minecraft.server.level.ServerPlayer sp
                    && com.mcmodworkspace.rotationcraft.TimeInvertManager.isActiveInvertBallOf(sp, this.getUUID())) {
                com.mcmodworkspace.rotationcraft.TimeInvertManager.exitInvert(sp);
            }
            return InteractionResult.SUCCESS;
        }
        if (this.phantomOwned) {
            return InteractionResult.PASS;
        }

        if (this.isSettled()) {
            // 地上的球：作者指定「主手副手都空着」才能捡 ——
            // 手上还拿着东西时右键不该把球顺手收走
            if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) {
                return InteractionResult.PASS;
            }
            this.giveTo(player);
            return InteractionResult.SUCCESS;
        }

        // 空中的球：和捡地上的球同一条规矩 —— <b>主手副手都空着</b>才能接（作者指定）。
        // 手上拿着任何东西（包括另一颗球）时右键，都不该是把球收走。
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        // 投掷者不能把自己<b>刚出手</b>的球立刻收回来（那等于白扔一下）。
        // 但球飞出去一段之后就允许接回来 —— 不设这道时限的话，自己扔的球永远接不到。
        if (player == this.getOwner() && this.tickCount < OWNER_SELF_PICKUP_DELAY_TICKS) {
            return InteractionResult.PASS;
        }
        // 同一条规矩：刚 Q 丢过**这种**球 → 冷却内经原版 40 刻不许把它接回来（作者 2026-10-11 指定，2026-12-05 改为按球种独立）
        if (com.mcmodworkspace.rotationcraft.BallPickupHandler.isDropLocked(player, this.getItem())) {
            return InteractionResult.PASS;
        }

        // 空中的球：接住它 —— 先结算代价（一半伤害）
        if (this.level() instanceof ServerLevel serverLevel) {
            player.hurtServer(serverLevel, this.damageSources().thrown(this, this.getOwner()),
                    this.damage * CATCH_DAMAGE_RATIO);
        }

        // ===== 【子弹我都抓得住！】空手接住「苦力怕爆炸加速球」（作者 2026-12-07）=====
        //
        // 位置很关键：必须在 hurtServer 结算完之后、consumeDurability("接球") 之前。
        //  · 放在 hurtServer 之后 —— 被这一下砸死的玩家不算「接住」；
        //  · 放在 consumeDurability 之前 —— 低耐久球接住瞬间碎在手里也算数，
        //    球的破碎不该抹掉「你确实徒手把子弹捏住了」这件事。
        if (this.creeperBlastBoosted && player.isAlive()) {
            ModAdvancements.award(player, ModAdvancements.CATCH_CREEPER_BULLET);
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 1.4F);

        // 再接一次耐久消耗；限次坚固可能因此当场碎裂
        this.consumeDurability("接球");
        if (this.isRemoved()) {
            return InteractionResult.SUCCESS; // 接球过程中球碎了，拿不到
        }

        this.giveTo(player);
        return InteractionResult.SUCCESS;
    }

    /**
     * 把球收进玩家手里（没地方就掉在原地），随后移除实体。
     *
     * <p>作者指定的拾取顺序：<b>快捷栏最前面的空位 → 手里 → 袋子的中转槽 → 背包最前面</b>。
     * 交给 {@link BallPouchHelper#giveToPlayer} 统一处理。</p>
     */
    private void giveTo(Player player) {
        if (com.mcmodworkspace.rotationcraft.TimeInvertManager.isActiveInvertBall(this.getUUID())) {
            return;
        }
        if (this.ensureMinimumThrowDurabilityCost()) {
            return;
        }
        ItemStack stack = this.getItem().copy();
        // 洗掉弩留下的「不可回收」标记，否则捡回来的球与普通球叠不到一起
        BallItem.stripIntangible(stack);
        // 把飞行中消耗掉的耐久写回物品 —— 这就是「全局耐久」
        BallItem.applyToughness(stack, this.getToughness());

        // 统一交给 BallPouchHelper.giveToPlayer 按「拾取入袋」开关与球堆规则安置：
        // · 开关开启（默认）：优先进收纳袋，袋满/无袋时才并入背包已有球堆或封壳进背包；
        // · 开关关闭：优先并入/放入背包，背包也全满时再兜底进收纳袋。
        if (!stack.isEmpty() && BallPouchHelper.giveToPlayer(player, stack)) {
            this.discard();
            return;
        }

        // 实在没地方 → 掉在脚边
        if (!stack.isEmpty() && this.level() instanceof ServerLevel serverLevel) {
            this.spawnAtLocation(serverLevel, stack, 0.1F);
        }
        this.discard();
    }

    private ParticleOptions getParticle() {
        ItemStack item = this.getItem();
        return item.isEmpty()
                ? ParticleTypes.ITEM_SNOWBALL
                : new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(item));
    }

    /** 碎裂特效：碎屑炸开 + 一圈烟，让「球碎了」一眼可见 */
    @Override
    public void handleEntityEvent(byte id) {
        if (id != 3) {
            return;
        }
        ParticleOptions particle = this.getParticle();
        for (int i = 0; i < 20; i++) {
            this.level().addParticle(particle,
                    this.getX(), this.getY(), this.getZ(),
                    (this.random.nextDouble() - 0.5D) * 0.5D,
                    this.random.nextDouble() * 0.4D,
                    (this.random.nextDouble() - 0.5D) * 0.5D);
        }
        for (int i = 0; i < 10; i++) {
            this.level().addParticle(ParticleTypes.SMOKE,
                    this.getX(), this.getY(), this.getZ(),
                    (this.random.nextDouble() - 0.5D) * 0.3D,
                    this.random.nextDouble() * 0.2D,
                    (this.random.nextDouble() - 0.5D) * 0.3D);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        if (this.isAirburstStaging()) {
            return;
        }
        if (this.airburstSilenced) {
            return;
        }
        if (BallWisdomHelper.shouldIgnoreOrbitCenterCollision(this, hitResult.getEntity())) {
            return;
        }
        this.pendingWisdomOrbitTarget = null;
        this.pendingWisdomOrbitFreeReattack = false;
        super.onHitEntity(hitResult);

        // ===== 【移形换位】（「其它特殊」类，作者 2026-10-13 指定）=====
        //
        // 珠子自身是 BallEnderpearl 管，但**切出来的碎片 / 组合球射的是本类** ——
        // 所以换位逻辑必须在这里也有一份，否则「带词条的组合球打人不换位」（作者实测报的）。
        //
        // 做法就是直接对调两者坐标：先把双方位置都读出来，再各写一次。
        // ⚠️ 必须**先读全、再写**，边读边写的话第二次写入会读到已经被改过的坐标。
        // ⚠️ **只有主球才换位**（作者 2026-10-14 指定）：
        //    多重射击一次射出 2~3 颗，若每颗都换一次，掷出者会被连丢三次。
        //    见 primaryOnlyEffectAllowed() —— 其余效果在附属弹上照常生效。
        if (this.primaryOnlyEffectAllowed()
                && !this.isPhantomOwned()
                && this.profile().transpose() && this.traitFired(TRAIT_TRANSPOSE)
                && this.level() instanceof ServerLevel swapLevel) {
            Entity ballOwner = this.getOwner();
            Entity hitEntity = hitResult.getEntity();
            if (ballOwner instanceof LivingEntity shooter
                    && shooter.isAlive()
                    && !shooter.isRemoved()
                    && hitEntity instanceof LivingEntity target
                    && target != shooter
                    && target.isAlive()
                    && (!(target instanceof net.minecraft.server.level.ServerPlayer)
                            || (com.mcmodworkspace.rotationcraft.Config.allowTransposePlayers()
                                    && com.mcmodworkspace.rotationcraft.ServerProtectionGuard.canHarmOrAffectLiving(
                                            swapLevel, this, target, false)))
                    && shooter.level() == target.level()) {
                double shooterX = shooter.getX();
                double shooterY = shooter.getY();
                double shooterZ = shooter.getZ();
                double targetX = target.getX();
                double targetY = target.getY();
                double targetZ = target.getZ();
                shooter.teleportTo(targetX, targetY, targetZ);
                target.teleportTo(shooterX, shooterY, shooterZ);
                RotationCraft.LOGGER.debug("[ball][移形换位] 与 {} 互换位置", target.getName().getString());
            }
        }

        // 【空气动力球】回家途中撞到主人：这一下就是「到家」，直接交付。
        //
        // 不这么处理的话，球会先撞在主人身上结算伤害、然后被弹开，
        // 于是永远走不到静止态、也就永远回不了背包 ——
        // 现象就是「球在旁边一直弹，就是不进背包」（作者反馈过）。
        if (this.homingBack && hitResult.getEntity() == this.getOwner()
                && hitResult.getEntity() instanceof LivingEntity owner
                && this.level() instanceof ServerLevel level) {
            this.deliverToOwner(level, owner);
            return;
        }

        // 出手后的 0.1 秒内不结算伤害：防止贴脸投掷、反弹回来把自己打死
        // 作者 2026-12-16：只豁免「与发射者自己」的碰撞 —— 其它目标从第 1 刻起正常结算伤害
        if (ProjectileDamageLogic.spawnGraceBlocksHit(this.tickCount, hitResult.getEntity() == this.getOwner())) {
            RotationCraft.LOGGER.debug("[ball][伤害] 早退：出手宽限期内（tick={} < {}），目标={}",
                    this.tickCount, SPAWN_GRACE_TICKS, hitResult.getEntity().getName().getString());
            return;
        }
        Entity entity = hitResult.getEntity();

        // ⚠️ 每次命中先把倍率复位 —— 否则上一击打发光目标时的 N 倍会**粘住**，
        //    之后打普通目标也照样乘 N（这是很容易漏的一处）。
        this.wisdomHitMultiplier = 1.0F;

        // ===== 狗拦截（作者 2026-11-19 指定）=====
        //
        // 狗会主动把自身插到「球 → 主人」的飞行路线上并跳起来挡。这里就是它被挡到的那一刻：
        // 成功率按狗的档位掷（100% / 90% / 75%），中了就：
        //   · 置 interceptedByDog ⇒ 本方法早退（不结算伤害），onHit 里的命中类效果一并沉默
        //   · 狗叼住这颗球、回主人身边吐出来（由 DogBallBehavior 负责）
        // 掷失败就什么都不做 ⇒ 球照常打中狗，伤害与效果都不沉默（作者明确要求）。
        //
        // ⚠️ 必须排在下面「怪接球」之前 —— 狗是驯服的，不该走 Enemy 那条接球路；
        //    排在伤害结算之前，才能做到「拦截时不掉血」。
        if (this instanceof BallProjectile dogBall
                && !(this instanceof FlailHeadEntity)
                && !this.isPhantomOwned()
                && entity instanceof net.minecraft.world.entity.animal.wolf.Wolf wolf
                && com.mcmodworkspace.rotationcraft.DogBallBehavior.tryIntercept(wolf, dogBall)) {
            this.interceptedByDog = true;
            return;
        }
        // 会打架的怪物有可能把球接下来（按难度掷概率），接着蓄力扔回来 ——
        // 接住了就整颗球归它，命中伤害自然不结算
        // 只有**球**会被怪接住；锤头是另一个实体类型，不参与（作者 2026-10-20）
        if (this instanceof BallProjectile selfBall
                && !(this instanceof FlailHeadEntity)
                && !this.isPhantomOwned()
                && entity instanceof Mob mob && BallMobAI.tryCatchBall(mob, selfBall)) {
            RotationCraft.LOGGER.debug("[ball][伤害] 早退：{} 接住了球（Mob 接球），不结算伤害", mob.getName().getString());
            return;
        }

        // 【善良】：<b>不伤害同阵营</b> —— 碰到自己人就原样弹开，不结算伤害。
        //
        // 作者 2026-10-09 明确：判据是「**同阵营**」，而不是「对方是不是友好生物」。
        // 也就是**按发射者**决定：玩家扔出的球不伤玩家阵营（友好 + 中立），
        // 而**敌怪扔出的球不伤敌怪** —— 怪物互相残杀不算「善良」。
        //
        // 阵营用原版的 {@link Enemy} 接口划分：僵尸 / 骷髅 / 苦力怕 / 掠夺者实现它，
        // 中立（猪 / 末影人 / 铁傀儡）与友好（村民 / 铜傀儡）不实现 ——
        // 比按 MobCategory 分类更准，也自动涵盖其它模组添加的生物。
        // ⚠️ 前提是**还知道发射者是谁**。发射者已经消失时（典型的：持球苦力怕扔完球
        //    当场自爆，球的主人 UUID 查不到了）无从判断「是不是自己人」——
        //    此时**不弹开、照常结算伤害**。
        //    否则 owner 为 null 会让 isSameSide 恒返回 true，那颗球就谁都不打
        //    （作者 2026-10-09 实测：苦力怕扔的紫水晶球打玩家不掉血）。
        // 【善良】本趟是否生效 —— 由 rollTraitsOnce() 在第一个 tick 掷定
        if (this.traitFired(TRAIT_KINDNESS)) {
            if (this.getOwner() != null
                    && this.profile().kindness()
                    && entity instanceof LivingEntity other
                    && other != this.getOwner()
                    && isSameSide(this.getOwner(), other)) {
                RotationCraft.LOGGER.debug("[ball][伤害] 早退：{}（kindness={}）判定为「同阵营」被弹开，不结算伤害。"
                                + " 发射者={} 是敌对={}，目标={} 是敌对={}",
                        other.getName().getString(), this.profile().kindness(),
                        String.valueOf(this.getOwner()),
                        BallHostility.isHostile(this.getOwner()),
                        other.getName().getString(),
                        BallHostility.isHostile(other));
                if (!this.isPhantomReplay()) {
                    this.bounceOffEntity(other);
                }
                this.friendlyBounced = true;   // 见 onHit：别让二次 bounceBack 覆盖它
                return;
            }
        }

        if (this.level() instanceof ServerLevel serverLevel) {
            // 命中伤害走 impactDamage()：基础伤害再按「实际速度 / 投掷基准速度」加成，
            // 所以被爆炸打飞的球会比手扔的疼（作者指定）
            // ===== 【智慧】命中发光目标：一次性消耗全部剩余次数，伤害乘以次数（作者 2026-11-27）=====
            //
            // ⚠️ **必须放在这里**（作者 2026-12-08 修的 Bug）：
            //    这一段原来在 {@code onHitEntity} 开头、所有早退门之**前** —— 于是
            //    「锁着发光怪但被狗拦下 / 被怪接住 / 撞到同阵营被【善良】弹开」这几种情况
            //    会把全部剩余次数白白清成 0、倍率也写好了，可**伤害一次都没结算**。
            //    现在排在狗拦截、怪接球、【善良】弹开三道门**之后**，
            //    只有真正要结算伤害的这一颗才算数。
            //
            // ⚠️ 顺序**必须**是「先读 → 再清零 → 再写倍率」。
            //    写成 wisdomUsesLeft = 0; mult = wisdomUsesLeft; 倍率会读成 0，伤害直接归零。
            boolean targetWasInIFrame = entity instanceof LivingEntity iFrameCheck
                    && BallWisdomHelper.isInInvulnerableFrame(iFrameCheck);
            this.ensureWisdomUsesInitialized();
            int pendingGlowUses = 0;
        boolean glowingPending = false;
            if (this.profile().wisdom() > 0
                    && entity instanceof LivingEntity glowingVictim
                    && isWisdomGlowing(glowingVictim)
                    && this.wisdomUsesLeft > 0) {
                pendingGlowUses = this.wisdomUsesLeft;
                this.wisdomHitMultiplier = Math.max(1, pendingGlowUses);
                glowingPending = true;
                RotationCraft.LOGGER.debug("[ball][智慧] 命中发光目标：待结算 {} 次追踪倍率 ×{}",
                        pendingGlowUses, this.wisdomHitMultiplier);
            }

            this.wisdomLockedTargetId = null;
            this.wisdomLockedTicks = 0;
            this.wisdomLockedBlockedTicks = 0;
            this.wisdomOverlapTicks = 0;
            if (this.wisdomUsesLeft > 0) {
                this.wisdomRelockCooldown = Math.min(this.wisdomRelockCooldown, 1);
            }
        float dealt = this.impactDamage();
        if (this.profile().hasTrample()) {
            dealt += com.mcmodworkspace.rotationcraft.BallTrampleHelper.maceHalfFallBonusDamage(
                    this.effectiveTrampleFallDistance(hitResult.getLocation().y));
        }
            boolean hurt;
            if (this.isPhantomReplay() && entity instanceof net.minecraft.world.entity.LivingEntity phantomTarget) {
                hurt = com.mcmodworkspace.rotationcraft.PhantomIFrameTracker.hurtWithIndependentIFrames(
                        serverLevel, phantomTarget, this.getUUID(), this.damageFromOwner(), dealt);
            } else {
                hurt = entity.hurtServer(serverLevel, this.damageFromOwner(), dealt);
            }
                if (entity instanceof LivingEntity wisdomHit) {                     this.wisdomHitTargets.add(wisdomHit.getUUID());                 }
                if (hurt && entity instanceof LivingEntity victim) {                     BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID());                 }
                if (glowingPending) {
            if (hurt) {
                this.wisdomUsesLeft = 0;
                this.wisdomTargetGlowing = false;
                if (!this.isPhantomReplay()) {
                    int extraCost = BallWisdomHelper.extraGlowDurabilityCost(pendingGlowUses);
                    if (extraCost > 0) {
                        this.consumeDurability("智慧发光特攻", extraCost);
                    }
                }
            } else {
                this.wisdomHitMultiplier = 1.0F;
            }
        }
        this.pendingWisdomOrbitTarget = null;                 this.pendingWisdomOrbitFreeReattack = false;                 if (entity instanceof LivingEntity orbitCandidate                         && BallWisdomHelper.shouldEnterOrbitAfterHit(                                 this.profile().wisdom() > 0,                                 this.isPhantomReplay(),                                 orbitCandidate.isAlive(),                                 BallWisdomHelper.isTarget(this, orbitCandidate),                                 hurt,                                 targetWasInIFrame,                                 this.wisdomUsesLeft,                                 this.wisdomTargetGlowing)) {                     this.pendingWisdomOrbitTarget = orbitCandidate;                     this.pendingWisdomOrbitFreeReattack = !hurt && targetWasInIFrame;                 }
        // 【狱火】命中任意实体：每趟一次热量爆发
        if (BallHeatHelper.shouldTriggerHellfireOnHit(this.profile().hellfireThreshold(), this.hellfireIgnited)) {
            this.hellfireIgnited = true;
            BallHeatHelper.triggerHellfireSplash(serverLevel, this, hitResult.getLocation(), this.profile().hellfireThreshold());
        }
if (entity instanceof LivingEntity netherVictim) {
// 【唤魔】窃取附魔
if (BallEvocation.canAttemptEvocation(this.traitFired(TRAIT_EVOCATION), this.multishotSide, this.isPhantomReplay())
&& netherVictim != this.getOwner()
&& (!(netherVictim instanceof Player)
|| ServerProtectionGuard.canHarmOrAffectLiving(serverLevel, this, netherVictim, false))) {
if (BallEvocation.tryStealEnchantment(serverLevel, this, netherVictim)) {
return;
}
}
// 【远古N】命中赋予/升级
if (hurt && dealt > 0.0F && this.profile().hasAncient()) {
AncientExecutionTracker.onAncientHit(serverLevel, this, netherVictim);
}
}

            // 【电击N】弹射闪电链（作者 2026-12-20）
            // 首跳不消耗次数 —— 【电击2】= 直接命中 1 下 + 最多再弹 2 次。
            // ⚠️ 即使目标被这一下打死，也照常从它中心出发弹第一跳，所以只看 dealt、不看 isAlive。
            // ⚠️ 只在这里触发：撞方块（onHit 的 BLOCK 分支）绝不弹射。
            if (entity instanceof LivingEntity shockPrimary && dealt > 0.0F
                    && this.profile().hasShock()) {
                BallShockChain.trigger(serverLevel, this, shockPrimary, dealt, this.profile().shock());
            }

            // 【烈焰人之间不结仇】（作者 2026-10-14 指定）
            //
            // 烈焰人有独立的「球袋」机制（见 BallMobAI 的 BLAZE_BALLS / blazeAddBall），
            // 会主动互相投球；而原版 hurtServer 会把这次伤害的来源记进 lastHurtByMob，
            // 于是被砸中的那只烈焰人**掉头就去打掷出它的那只烈焰人** —— 作者要求这条不生效。
            //
            // 只清「同族互砸」这一种情形：掷出者是烈焰人、挨打的也是另一只烈焰人。
            // 掷出者是玩家或别的怪时照旧结仇，那是本来就该有的行为。
            if (hurt
                    && entity instanceof net.minecraft.world.entity.monster.Blaze hitBlaze
                    && this.getOwner() instanceof net.minecraft.world.entity.monster.Blaze ownerBlaze
                    && hitBlaze != ownerBlaze) {
                hitBlaze.setLastHurtByMob(null);
                if (hitBlaze.getTarget() == ownerBlaze) {
                    hitBlaze.setTarget(null);
                }
            }

            // 【一杆清台】：这一趟飞行中，每弹射击中一个生物 +1（作者 2026-12-05 指定）。
            //
            // ⚠️ 位置很关键：必须在「同实体防粘连冷却」之后 —— 那个冷却在 canHitEntity 里，
            //    早于本方法就已经拦掉了，所以走到这里的命中都是有效命中。
            //    否则坚固球黏在同一个怪身上会连刷 3 次，成就白送。
            // ⚠️ 清零有三处：撞地面（onHit 的 BLOCK 分支）、进入静止态（setSettled）、
            //    以及本字段本身就是「落地前」的语义。
            if (hurt && !this.isPhantomOwned() && entity instanceof LivingEntity) {
                this.airborneBounceEntityHits++;
                if (this.airborneBounceEntityHits >= 3
                        && this.getOwner() instanceof net.minecraft.server.level.ServerPlayer sweeper) {
                    ModAdvancements.award(sweeper, ModAdvancements.CLEAN_SWEEP);
                }
            }

            // ===== 两个「被打」成就（都在确认真的掉了血之后才发）=====
            if (hurt && !this.isPhantomOwned() && entity instanceof Player victim) {
                // 「你咋也有？」：被**怪物**用球击中（玩家之间互扔不算）
                if (this.getOwner() instanceof Mob) {
                    ModAdvancements.award(victim, ModAdvancements.HURT_BY_MOB_BALL);
                }
                // 「重炮手」：被**苦力怕**甩出的球打死（作者 2026-12-05 指定）。
                // 和上面那条可以同时解锁 —— 一击毙命时先发「你咋也有？」再发这条。
                // 球的 owner 由 BallMobAI.throwBall 里的 new BallProjectile(level, mob, stack) 设为苦力怕本身。
                if (this.getOwner() instanceof net.minecraft.world.entity.monster.Creeper && !victim.isAlive()) {
                    ModAdvancements.award(victim, ModAdvancements.HEAVY_GUNNER);
                }
                // 「谁**掺石子了？」：被任意**雪球类**的球打掉血。
                // 判据是名字里带 snowball 的球 —— 也就是「雪球？」系列那四颗，
                // 它们本来就更像雪球而不是石头球。
                if (this.getItem().is(ModTags.Items.BALLS_SNOWBALL)) {
                    ModAdvancements.award(victim, ModAdvancements.SNOWBALL_HURT);
                }
            }

            // 【熔融】触发概率（当前 100% 必触发；以后调这个常量即可）
            // 【熔融】：热量攒够阈值后，这一击会给目标挂上「熔融物烧伤」。
            // 空心铁球那颗是 120 —— 得先在矿脉附近飞一会儿把矿石烤热、自己攒够热量才行。
            BallBehavior.BallProfile moltenProfile = this.profile();
            if (moltenProfile.hasMolten() && this.heat >= moltenProfile.moltenThreshold()
                    && entity instanceof LivingEntity livingTarget) {
                MoltenBurnEffect.applyMoltenBurn(serverLevel, livingTarget,
                        this.getOwner() instanceof LivingEntity livingOwner ? livingOwner : null,
                        Config.moltenBurnTicks());
            }

            // 【魔法】（青金石球）—— 命中目标时随机施加一个负面效果。
            //
            // 作者 2026-10-10 规格：时长 1–20 秒随机、等级 1–5 级随机，
            // 池子取「所有非瞬时的负面效果」，详见 BallMagic。
            //
            // 放在这个 if 块里（而不是 onHit）是因为这里才有**目标实体** ——
            // onHit 的 EntityHitResult 分支虽然也能拿到，但那条路径在
            // 穿透 / 反弹的早退分支后面，会漏掉一部分命中。
            if (this.profile().hasFlag(BallBehavior.BallProfile.FLAG_MAGIC)
                    && entity instanceof LivingEntity magicTarget) {
                // 【魔法】命中本趟是否生效 —— 由 rollTraitsOnce() 在第一个 tick 掷定
                if (this.traitFired(TRAIT_MAGIC)) {
                    BallMagic.applyToVictim(serverLevel, magicTarget, this.getOwner());
                }
            }

            // 【金光闪闪】：金球砸猪灵不结仇。
            // 顺便给这只猪灵留个记号 —— 它之后捡起这颗球时，交易是不是「特殊交易」
            // 就看这个记号（被球打过就只能拿普通回礼）。
            if (entity instanceof AbstractPiglin piglin
                    && BallBehavior.isGoldShiny(this.getItem())) {
                piglin.setData(ModAttachments.GOLD_BALL_HURT.get(), true);
                // 【金光闪闪】「砸猪灵不结仇」本趟是否生效 —— 由本球在第一个 tick 掷定
                if (this.traitFired(TRAIT_GOLD_SHINY)) {
                    PiglinLure.forgetAnger(piglin);
                }
            }

            // 【敌对球 · 蜘蛛系】（作者 2026-10-11 指定）
            // 蜘蛛扔出的球击中任意生物 → 缓慢 IV（5 秒）；洞穴蜘蛛再加中毒 II（5 秒）。
            // 判据只看「投掷者是不是蜘蛛系」，所以玩家自己扔的球不受影响。
            MobBallSpecials.onBallHitCreature(this, serverLevel, entity);

            // ===== 第十三批重做（作者 2026-10-15）：击中类词条 =====
            //
            // 全都放在这个 if (serverLevel) 块里 —— 这里才有**目标实体**，
            // 而且它在穿透 / 反弹那些早退分支之后，不会漏掉一部分命中。

            // 【敛财】绿宝石球：给被击中者挂【腰缠万贯】（10 秒）
            if (this.traitFired(TRAIT_MONEY)
                    && entity instanceof LivingEntity moneyTarget) {
                BallExtraTraits.applyMoney(moneyTarget,
                        this.getOwner() instanceof LivingEntity moneyOwner ? moneyOwner : null);
            }

            // 【招蜂引蝶N】蜜饯球（数值类特性）：召唤 N 只仇恨目标、血量 5 的蜜蜂
            if (this.profile().hasBees() && entity instanceof LivingEntity beeTarget) {
                BallExtraTraits.summonBees(serverLevel, beeTarget, this.profile().beeCount(),
                        this.getOwner(), this.piercesArmor());   // 召唤者 = 球的主人（蜜蜂绝不打他）
            }

            // 【封印】符箓球：封玩家快捷栏 / 封怪物攻击并打掉它手里的球
            if (this.traitFired(TRAIT_SEAL)
                    && entity instanceof LivingEntity sealTarget
                    && (!(sealTarget instanceof net.minecraft.server.level.ServerPlayer)
                            || (com.mcmodworkspace.rotationcraft.Config.allowSealPlayers()
                                    && com.mcmodworkspace.rotationcraft.ServerProtectionGuard.canHarmOrAffectLiving(
                                            serverLevel, this, sealTarget, false)))) {
                BallExtraTraits.seal(serverLevel, sealTarget, this.getOwner());
            }

            // 【尖刺】滴水石球：规格里的「击中」那一档 —— 击中生物时同样射一圈锥子
            if (this.traitFired(TRAIT_SPIKE)) {
                BallExtraTraits.shootSpikes(serverLevel, this.position(),
                        this.getDeltaMovement(), this.getOwner(), this.piercesArmor());
            }
        }
    }

    /**
     * 【善良】碰到友好 / 中立生物时的反弹。
     *
     * <p>做的是<b>标准向量反射</b>：把速度沿「球 → 目标」的法线翻折，
     * 再乘一个阻尼。这样是一次干净的弹开，而不是原路折回 ——
     * 后者会让球沿着来路飞回去打在投掷者身上。</p>
     *
     * <p>弹射值高的球反弹后保留的速度更多（和方块弹射共用 {@code bounce} 这个性质）。</p>
     */
    private void bounceOffEntity(LivingEntity target) {
        Vec3 delta = this.getDeltaMovement();
        Vec3 away = this.position().subtract(target.position());

        // 完全重叠时法线取不到，退化成「原路返回」
        Vec3 normal = away.lengthSqr() < 1.0E-6
                ? (delta.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : delta.reverse().normalize())
                : away.normalize();

        // r = v - 2(v·n)n
        double along = delta.dot(normal);
        Vec3 reflected = delta.subtract(normal.scale(2.0 * along));

        // 弹射越高保留得越多；再追加一点法向推力，确保能脱离目标（不然会黏住反复触发）
        double keep = this.profile().bounce() > 0 ? 0.90 : 0.70;
        Vec3 out = reflected.scale(keep).add(normal.scale(0.12));
        this.setDeltaMovement(out);

        // 沿法线顶出去一点，避免下一刻还判定在同一个命中位置
        this.setPos(this.getX() + normal.x * 0.15, this.getY() + normal.y * 0.15,
                this.getZ() + normal.z * 0.15);

        BallBehavior.BallSound sound = this.profile().sound();
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                sound.resolveHitSound(), SoundSource.NEUTRAL,
                0.7F * sound.volume(), 1.35F);
        this.consumeDurability("反弹");
    }


    /**
     * 【热量积累效率】= 当前速度 / 自身初速度（作者 2026-10-08 指定）。
     *
     * <p>基础增量乘以这个系数才是实际增量。于是：</p>
     * <ul>
     *   <li><b>停住的球效率为 0</b> —— 不再凭空积热（修掉的历史遗留问题）</li>
     *   <li>飞得越快积得越快，扔出去的那一下增量最大</li>
     *   <li>初速度取球自己的 {@code profile.physicalVelocity()}，所以慢球（雪球那类）与
     *       快球各自以「自己扔出去时的速度」为基准</li>
     * </ul>
     *
     * <p>双向的三个入口（球自身、金属矿、生物）都走这一个函数，
     * 保证「热量的叠加是双向的、且两侧同速」。</p>
     */
    /**
     * 【感应N】的积热倍率（作者 2026-10-12 指定）。
     *
     * <p>不带【感应】或 1 级 → 按原版速度积累（×1）；n 级就是 <b>n 倍</b>速度。
     * 没有【感应】的球压根走不到积热代码（调用点前有 {@code profile().hasSense()} 早退），
     * 所以这里只需把 1 当作下限兜底。</p>
     */
    private float senseMultiplier() {
        // 方法体已迁到 BallHeatHelper（作者 2026-12-20，纯搬家）
        return BallHeatHelper.senseMultiplier(this);
    }

    private float heatEfficiency() {
        // 方法体已迁到 BallHeatHelper（作者 2026-12-20，纯搬家）
        return BallHeatHelper.heatEfficiency(this);
    }
    /**
     * 回归虚化：<b>整条命中链都跳过</b>。
     *
     * <h2>为什么非要在这一层拦</h2>
     * 实测日志里球的「速度 = 4.0」而「190 刻只挪了 0.8 格」—— 开关（`noPhysics`、`noGravity`）
     * 全都是对的，速度也对，就是位移不兑现。原因就在这条链上：
     * 投射物撞到方块时，`hitTargetOrDeflectSelf` 会在<b>调用 `onHit` 之前</b>
     * 就把球按到方块表面、并把速度改掉。我只在 `onHit` 里 return，拦到的是第二道工序，
     * 球早被按住了。
     *
     * <p>返回 {@code NONE} 表示「不偏转、什么都不做」，让它老老实实一路穿过去。
     * 穿墙的耐久代价由 {@link #chargeForPhasing()} 独立记账，不受影响。</p>
     */
    @Override
    protected ProjectileDeflection hitTargetOrDeflectSelf(HitResult hitResult) {
        if (this.isAirburstStaging()) {
            return ProjectileDeflection.NONE;
        }
        if (this.homingBack || this.isActiveMagneticPulling()) {   // 主动磁吸同样不偏转（作者 2026-12-15）
            return ProjectileDeflection.NONE;
        }
        return super.hitTargetOrDeflectSelf(hitResult);
    }

    /** 命中分岔：<b>穿透 → 继续飞；坚固 → 反弹；其余 → 碎裂</b> */
    private void tickNetherTraitFx() {
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sl)) {
            return;
        }
        BallBehavior.BallProfile p = this.profile();
        BallHeatHelper.ballHeatTick(this, sl);
        if (p.hasHellfire()) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.DRIPPING_LAVA,
                    this.getX(), this.getY(), this.getZ(), 1, 0.1D, 0.1D, 0.1D, 0.0D);
        }
        if (p.hasEvocation()) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,
                    this.getX(), this.getY() + 0.2D, this.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.02D);
        }
    }

    @Override
protected void onHit(HitResult hitResult) {
    if (this.isAirburstStaging()) {         return;     }
        if (this.airburstSilenced) {
            if (hitResult instanceof net.minecraft.world.phys.BlockHitResult) {
                this.setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        if (this.isDandruffSpraying()) {
            return;
        }
        if (hitResult instanceof EntityHitResult iFrameEntityHit                 && BallWisdomHelper.shouldIgnoreOrbitCenterCollision(this, iFrameEntityHit.getEntity())) {             return;         }
        if (!this.level().isClientSide()) {
            this.rollTraitsOnce();
        }
        // 【金光闪闪】作者 2026-10-08 指定：金球**第一次碰撞**之后 5 秒内，
        // 猪灵与猪灵蛮兵不会被它捡起，且这段时间会被强制禁用仇恨并被它吸引。
        // 每次碰撞都把窗口往后推 5 秒 —— 见 refreshGoldLureWindow()。
        if (BallBehavior.isGoldShiny(this.getItem())) {
            this.refreshGoldLureWindow();
        }
        // 回归虚化期间穿过一切，不结算任何碰撞。
        //
        // 光设 noPhysics 不够：那只让 move() 不再做碰撞推挤，
        // 而投射物自己的射线检测照样会命中方块并回调到这里 ——
        // 于是球回归时仍会撞墙、被弹开甚至撞碎，表现就是「虚化没实现」。
        // 穿墙的耐久代价由 chargeForPhasing 独立记账，不受这里影响。
        if (this.homingBack || this.isActiveMagneticPulling()) {
            return;
            // （主动吸引期间同样虚化穿墙 —— 否则长按右键的球一路被墙弹回来）
        }

        // ===== 【粘附】首次碰撞进入吸附（作者 2026-12-06）=====
        //
        // ⚠️ **必须放在 onHit 顶部**，不能只放 onHitEntity ——
        //    原来那句写在 onHitEntity 里，于是**撞方块永远不会吸附**（方块走的是 onHit 的 BLOCK 分支）。
        //    现在两种碰撞都从这里过：实体（含矿车/船/盔甲架等非生物）与方块。
        //
        // 位置：homingBack 早退之后，脉冲 / 尖刺 / 破坏王 / 点金 / 弹射 / 碎裂之前。
        // 吸附成功就直接 return —— 不弹射、不提前扣普通反弹耐久、不走普通碎裂。
        //
        // ⚠️ 狼的拦截优先：那是 DogBallBehavior 的玩法（狗把球接下来），不能被吸附抢走。
        //    这里只判「目标是不是狼」，真正的拦截动作仍由 onHitEntity 里的 tryIntercept 决定。
        boolean canStick = this.level() instanceof ServerLevel
                && !this.stickSilenced && !this.stickActive && this.isStickActivated();
        if (canStick) {
            boolean isWolfTarget = hitResult instanceof EntityHitResult entityHit
                    && entityHit.getEntity() instanceof net.minecraft.world.entity.animal.wolf.Wolf;
            if (!isWolfTarget && this.beginStick((ServerLevel) this.level(), hitResult)) {
                return;
            }
        }

        // ===== 【尖啸】落点判定（作者 2026-10-17 报「撞到墙没有球体范围和特效」）=====
        // ⚠️ 必须带 `!shriekDone`（作者 2026-12-09 热修）—— 否则尖啸结算完之后，
        //    球在后续反弹 / 粘附脱离落地 / 被外力推撞墙时还会再触发一次 shriekFlightTick。
        //
        // ⚠️ 这是 1.1.1.33 改造时漏掉的一环。那次把【尖啸】从「几何迭代射线」换成了
        //    「极速飞行 + 每步判定」，于是 `shriekLand` 变成了**没有任何调用点的死方法** ——
        //    撞墙时既不补落点音爆、也不做半径 10 的范围判定，玩家看到的就是
        //    「有时候撞到墙什么都没有」。这里把它接回来。
        //
        //    先把「当前位置 → 命中点」这一小段补一次路径判定（保证音波画到墙上），
        //    再把命中点当作尖啸的落点：`bounce > 0` 会反弹（弹射档位用掉一次），
        //    `bounce == 0`（回响球本体）就停下。
        if (this.shriekFired && !this.shriekDone && this.level() instanceof ServerLevel shriekLevel) {
            Vec3 impact = hitResult.getLocation();
            BallExtraTraits.shriekFlightTick(this, shriekLevel,
                    this.traitFired(TRAIT_PIERCE), this.position(), impact);
            Direction face = (hitResult instanceof BlockHitResult blockHit) ? blockHit.getDirection() : null;
            // ⚠️ 这里**不要再调 shriekImpact** —— 轨迹已回到几何射线，
            //    `shriekSegment` 每算完一段就自带「落点音效 + 球爆」，
            //    这里再调一次就是在同一个点炸两圈。
            this.shriekLand(impact, face);
            // ⚠️ **不能 return** —— 后面还有碎裂 / 扣耐久 / 脉冲等常规命中逻辑，
            //    早退会让尖啸球撞墙不扣耐久。这里只补完落点特效与判定，然后照常往下走。
        }

        // ===== 【脉冲】红石球：命中即触发（实体与方块都算）=====
        //
        // 作者 2026-10-10 指定：以「命中点」为球心、半径 7 格，对范围内
        // 「身着金属护甲、或护甲值超过 20 点」的生物施加【震荡】（3 秒）；
        // 若目标「金属装备 ≥ 4 件、或护甲值 ≥ 40」则升级成【震荡 2】（5 秒）。
        //
        // 挂在这里而不是 onHitEntity：作者的规格是「命中时」，没区分撞的是生物还是方块，
        // 挂实体那个分支就漏掉了砸地面 / 砸墙的情形。
        // 位置放在「回归虚化」早退之后 —— 回家途中的球不该炸开脉冲。
        if (this.profile().hasFlag(BallBehavior.BallProfile.FLAG_PULSE)
                && !this.interceptedByDog
                && this.level() instanceof ServerLevel pulseLevel) {
            // 【脉冲】本趟是否生效 —— 由 rollTraitsOnce() 在第一个 tick 掷定
            if (this.traitFired(TRAIT_PULSE)) {
                RotationCraft.LOGGER.debug("[ball][脉冲] 命中触发脉冲，位置={}", hitResult.getLocation());
                RedstonePulse.detonate(pulseLevel, hitResult.getLocation());
            } else {
                RotationCraft.LOGGER.debug("[ball][脉冲] 本趟脉冲未生效（本球判定为未触发）");
            }
        }

        if (hitResult.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHit = (EntityHitResult) hitResult;

            // 【穿透】触发概率（当前 100% 必触发；以后调这个常量即可）
            if (this.getPierceLevel() > 0) {
                if (this.piercingIgnoreEntityIds == null) {
                    this.piercingIgnoreEntityIds = new IntOpenHashSet(5);
                }
                if (this.piercingIgnoreEntityIds.size() >= this.getPierceLevel() + 1) {
                    if (ProjectileDamageLogic.pierceExhaustedRebounds(this.isTough())) {
                        super.onHit(hitResult);
                if (this.isRemoved()) return;
                        this.markEntityHitCooldown(entityHit.getEntity());
                        // 同上：善良已经反射过就不要覆盖
                        if (this.friendlyBounced) {
                            this.friendlyBounced = false;
                            this.pendingWisdomOrbitTarget = null;
                            this.pendingWisdomOrbitFreeReattack = false;
                        } else {
                            this.bounceBack();
                            this.consumePendingWisdomOrbit();
                        }
                    } else {
                    this.pendingWisdomOrbitTarget = null;
                    this.pendingWisdomOrbitFreeReattack = false;
                    super.onHit(hitResult);   // 作者 2026-12-16：先结算伤害与词条，再碎裂
                        this.burst();
                    }
                    return;
                }
                this.piercingIgnoreEntityIds.add(entityHit.getEntity().getId());
                this.pendingWisdomOrbitTarget = null;
                this.pendingWisdomOrbitFreeReattack = false;
                super.onHit(hitResult);
                if (this.isRemoved()) return;
                this.consumeDurability("穿透");
                return;
            }

            // 【反弹】触发概率（当前 100% 必触发；以后调这个常量即可）
            if (this.isTough()) {
                super.onHit(hitResult);
                if (this.isRemoved()) return;
                this.markEntityHitCooldown(entityHit.getEntity());
                // ⚠️ 【善良】命中友好生物时 super.onHit 已经走过 bounceOffEntity
                //    做过标准向量反射；这里再无条件 bounceBack()（水平整体取反）
                //    会把那次反射**覆盖成原路折回** —— 表现就是「善良的反弹不生效」。
                if (this.friendlyBounced) {
                    this.friendlyBounced = false;   // 用完即清，别影响后续命中
                    this.pendingWisdomOrbitTarget = null;
                    this.pendingWisdomOrbitFreeReattack = false;
                } else {
                    this.bounceBack();
                    this.consumePendingWisdomOrbit();
                }
                return;
            }
        } else if (hitResult.getType() == HitResult.Type.BLOCK) {
        BlockHitResult netherBlock = (BlockHitResult) hitResult;
            if (netherBlock.getDirection() == Direction.UP) {
                this.markHeavyLandedIfNeeded();
            }
            if (netherBlock.getDirection() == Direction.UP && !this.trampleTriggered
                    && this.profile().hasTrample() && !this.isSettled() && !this.isRolling()
                    && this.level() instanceof ServerLevel trampleLevel) {
                this.trampleTriggered = true;
                com.mcmodworkspace.rotationcraft.BallTrampleHelper.triggerTrample(
                        this, trampleLevel, netherBlock.getLocation(), this.impactDamage());
            }
        if (this.level() instanceof ServerLevel netherLevel) {
            if (BallHeatHelper.shouldTriggerHellfireOnHit(this.profile().hellfireThreshold(), this.hellfireIgnited)) {
                this.hellfireIgnited = true;
                BallHeatHelper.triggerHellfireSplash(netherLevel, this, hitResult.getLocation(), this.profile().hellfireThreshold());
            }
        }// 【一杆清台】撞到「朝上的面」= 落地 ⇒ 这一趟的弹射连击到此结束（作者 2026-12-05 指定）。
            // 只认 Direction.UP：撞墙、撞天花板属于「弹射」，不该清。
            // ⚠️ 必须在 BLOCK 分支里判 —— 这里才是 BlockHitResult；
            //    放在 ENTITY 分支里强转会在「不坚固球命中生物」时抛 ClassCastException。
            if (((BlockHitResult) hitResult).getDirection() == Direction.UP) {
                this.airborneBounceEntityHits = 0;
            }

            // ===== 【破坏王】钻石球：把撞到的方块砸掉 =====
            //
            // 作者 2026-10-10 指定：破坏接触到的方块，每碎一块速度降到当前的 85%、
            // 扣 1 点耐久；速度衰减到静止阈值之后就停止破坏并静止。
            // 放在 isTough() 判断之前 —— 这是「撞到什么碎什么」，不管球本身坚固与否。
            // ⚠️ 作者 2026-10-10 更正：**砸掉了就不要反弹** ——
            //    原来是砸完照样走下面的 bounceOff()，球被弹开后又被重力带着往下坠，
            //    表现就是「因为反弹老是往下掉」。路已经砸开了，直接放它继续往前飞。
            // 【尖刺】滴水石球：规格里的「碰撞」那一档 —— 撞到方块这一下也射一圈锥子。
            // 放在破坏王 / 点金之前：「碰撞」这个时机与「有没有砸掉方块」无关。
            if (this.traitFired(TRAIT_SPIKE)
                    && this.level() instanceof ServerLevel spikeLevel) {
                BallExtraTraits.shootSpikes(spikeLevel, this.position(),
                        this.getDeltaMovement(), this.getOwner(), this.piercesArmor());
            }

            // 【破坏王】触发概率（当前 100% 必触发；以后调这个常量即可）
            if (this.profile().hasBreaker()
                    && this.breakerUsed < this.profile().breaker()
                    && this.level() instanceof ServerLevel breakerLevel) {
                if (this.breakerHit(breakerLevel, (BlockHitResult) hitResult)) {
                    return;   // 砸成功 → 沿原方向继续飞，不结算反弹
                }
            }

            // 【点金】：命中方块时先把这一片石头点成矿物（不坚固的球也要触发，
            // 所以放在 isTough() 判断之外）
            if (this.profile().transmuteChance() > BallBehavior.NOT_TRANSMUTE
                    && this.level() instanceof ServerLevel serverLevel) {
                // 【点金】本趟是否生效 —— 由 rollTraitsOnce() 在第一个 tick 掷定
                if (this.traitFired(TRAIT_TRANSMUTE)) {
                    BallTransmute.transmute(serverLevel, (BlockHitResult) hitResult);
                }
            }

            if (!this.isTough()) {
                // 不坚固的球落下去走统一的碎裂流程
                super.onHit(hitResult);
                if (this.isRemoved()) return;
                this.burst();
                return;
            }

            BlockHitResult blockHit = (BlockHitResult) hitResult;
            if (this.isRolling() && blockHit.getDirection().getAxis() == Direction.Axis.Y) {
                return;
            }
            // 静止贴地的球绝不触发反弹扣耐久或播撞击音（作者 2026-12-17）
            if (this.isSettled()) {
                return;
            }
            if (this.isWisdomOrbiting()) {                 if (!this.level().isClientSide() && this.wisdomOrbitAxis != null) {                     this.wisdomOrbitAxis = this.wisdomOrbitAxis.scale(-1.0D);                 }                 Vec3 safePos = this.resolveSafeContactPos(this.position(), blockHit.getDirection(), this.getDeltaMovement());                 this.setPos(safePos.x, safePos.y, safePos.z);                 this.setDeltaMovement(Vec3.ZERO);                 this.needsSync = true;                 return;             }
            this.bounceOff(blockHit.getDirection());
            return;
        }

        super.onHit(hitResult);
                if (this.isRemoved()) return;
        this.burst();
    }

    /**
     * <b>【尖啸】的收尾</b> —— 把球放到射线终点，并按<b>弹射</b>决定它是弹开还是停下。
     *
     * <p>⚠️ 作者 2026-10-16 要求「<b>尖啸要能受弹射影响</b>」。原先 {@code BallExtraTraits.shriek}
     * 收尾是写死的 {@code setDeltaMovement(Vec3.ZERO)} —— 于是**不管球的弹射是多少，
     * 撞墙一律钉死在原地**，组合球里带着高弹射的部件也白搭。</p>
     *
     * <p>现在这里分两种情况：</p>
     * <ul>
     *   <li><b>撞到了方块</b>且 {@code bounce > 0} ⇒ 直接调 {@link #bounceOff(Direction)}，
     *       复用现有那套「镜面反射 + 按 {@code bounce/10} 衰减 + 撞击音 + 扣耐久」，
     *       与普通球撞墙完全同一条路径；</li>
     *   <li>没撞到方块（对着天空 / 末地虚空打）或 {@code bounce == 0} ⇒ 停下，维持原行为。
     *       回响球本体是 <b>弹射 0</b>，所以它自己一点不变。</li>
     * </ul>
     *
     * @param end  射线终点
     * @param face 撞到的方块面；没撞到传 {@code null}
     */
    public void shriekLand(Vec3 end, @Nullable Direction face) {
        this.shriekLand(end, face, this.getDeltaMovement());
    }

    /**
     * 【尖啸】落点（作者 2026-12-18 加固）：先按碰撞面法线 / 入射反方向求出<b>完全无碰撞</b>的安全落点，
     * 弹射分支直接 reflectVelocity + applyBounce（不再调 bounceOff 重复推第二次）。
     */
    public void shriekLand(Vec3 end, @Nullable Direction face, Vec3 incomingDir) {
        this.shriekDone = true;
        Vec3 safePos = this.resolveSafeContactPos(end, face, incomingDir);
        this.setPos(safePos.x, safePos.y, safePos.z);
        if (face != null && this.getBounce() > 0) {
            this.applyBounce(this.reflectVelocity(this.getDeltaMovement(), face), face == Direction.UP);
            return;
        }
        this.setDeltaMovement(Vec3.ZERO);
        this.consumeDurability("尖啸");
    }

    /**
     * 安全退墙（作者 2026-12-18）：从碰撞落点 / 撞面法线 / 入射方向生成候选点，
     * 取第一个整颗球碰撞箱完全无碰撞的位置；全部仍碰撞才兜底返回第 0 个候选。
     */
    private Vec3 resolveSafeContactPos(Vec3 impact, @Nullable Direction face, Vec3 incomingDir) {
        EntityDimensions dims = this.getDimensions(this.getPose());
        int sx = face != null ? face.getStepX() : 0;
        int sy = face != null ? face.getStepY() : 0;
        int sz = face != null ? face.getStepZ() : 0;
        List<double[]> candidates = BallGroundLogic.contactSafeCandidates(
                impact.x, impact.y, impact.z,
                incomingDir.x, incomingDir.y, incomingDir.z,
                sx, sy, sz,
                dims.width(), dims.height(), SURFACE_PUSH);
        for (double[] cand : candidates) {
            if (this.level().noCollision(this, dims.makeBoundingBox(cand[0], cand[1], cand[2]))) {
                return new Vec3(cand[0], cand[1], cand[2]);
            }
        }
        double[] fallback = candidates.get(0);
        return new Vec3(fallback[0], fallback[1], fallback[2]);
    }

    /** 撞面镜面反射速度 */
    private Vec3 reflectVelocity(Vec3 vel, Direction face) {
        double nx = face.getStepX();
        double ny = face.getStepY();
        double nz = face.getStepZ();
        double dot = vel.x * nx + vel.y * ny + vel.z * nz;
        return new Vec3(vel.x - 2.0D * dot * nx, vel.y - 2.0D * dot * ny, vel.z - 2.0D * dot * nz);
    }

    /** 撞方块反弹：按统一安全退墙落位后做镜面反射（只有撞地面才允许转入滚动） */
    private void bounceOff(Direction face) {
        Vec3 vel = this.getDeltaMovement();
        Vec3 safePos = this.resolveSafeContactPos(this.position(), face, vel);
        this.setPos(safePos.x, safePos.y, safePos.z);
        this.applyBounce(this.reflectVelocity(vel, face), face == Direction.UP);
    }

    /** 反弹拿到真实弹开速度后，进入待登记的智慧 2 格球壳环绕 */
    private void consumePendingWisdomOrbit() {
        if (this.pendingWisdomOrbitTarget != null) {
            LivingEntity orbitTarget = this.pendingWisdomOrbitTarget;
            boolean freeReattack = this.pendingWisdomOrbitFreeReattack;
            this.pendingWisdomOrbitTarget = null;
            this.pendingWisdomOrbitFreeReattack = false;
            if (!this.isRemoved() && !this.friendlyBounced && !this.interceptedByDog && orbitTarget.isAlive()) {
                BallWisdomHelper.enterOrbit(this, orbitTarget, freeReattack);
            }
        }
    }

    /** 撞实体反弹：水平速度反向，竖直分量保留（绝不转入滚动） */
    private void bounceBack() {
        Vec3 vel = this.getDeltaMovement();
        this.applyBounce(new Vec3(-vel.x, vel.y, -vel.z), false);
    }

    private void applyBounce(Vec3 direction, boolean allowRoll) {
        if (this.level().isClientSide()) {
            return;
        }

        Vec3 bounced = direction.scale(this.getBounce() / 10.0D);

        // 微小的向上分量直接抹掉。
        // 留着它的话，球会带着一丁点速度「慢慢往上飘」—— 因为重力本来就小，
        // 这点速度够它飘很久，看起来就像球自己无端飞起来了（作者反馈过这个现象）。
        if (bounced.y > 0.0D && bounced.y < MIN_BOUNCE_UP_SPEED) {
            bounced = new Vec3(bounced.x, 0.0D, bounced.z);
        }

        // 转入滚动的判据按「这一跳还能弹多高」算（高度 = vy² / 2g），而不是绝对速度
        double gravity = BallWeight.gravityFor(this.getWeight(), this.isFromCrossbow());
        if (allowRoll && BallRoll.shouldRoll(bounced.y, gravity)) {
            bounced = new Vec3(bounced.x, 0.0D, bounced.z);
            this.setRolling(true);
        }

        // 只要这一下真给了速度，就必须退出静止态 ——
        // 静止态是<b>断重力</b>的，带着速度留在静止态就等于永远飘着不落地。
        // 之前的「慢慢往上飞」正是从这里漏出来的：球被弹起却仍被当成静止。
        if (bounced.lengthSqr() > 1.0E-6D) {
            this.setSettled(false);
        }

        this.setDeltaMovement(bounced);
        // 撞击音按每个球的音效配置取，音量也由配置决定（铁球类压到 30%）
        BallBehavior.BallSound sound = this.profile().sound();
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                sound.resolveHitSound(), SoundSource.NEUTRAL, 0.4F * sound.volume(), 1.4F);
        this.consumeDurability("反弹");
    }

    /**
     * 【破坏王】：砸掉撞到的那个方块。
     *
     * <p>三件事按顺序做：<b>碎块 → 扣耐久 → 降速</b>（并消耗一次【破坏王】额度）；降速之后如果掉到静止阈值以下，
     * 就把 {@link #breakerUsed} 立起来 —— 从此不再破坏，让球按正常流程落定。</p>
     *
     * <p><b>两个刻意的取舍</b>（作者没细说，这里按「最符合直觉」定）：</p>
     * <ul>
     *   <li><b>方块正常掉落</b>（{@code destroyBlock(pos, true)}）——
     *       「砸碎东西」的常规语义就是碎块掉出来；如果不想让它变成挖矿神器，说一声改成不掉落</li>
     *   <li><b>硬度为负的方块砸不动</b>（基岩 / 结界方块那种 {@code getDestroySpeed < 0}）——
     *       原版把这些定义为「不可破坏」，球不该绕过它</li>
     * </ul>
     *
     * <p>砸掉的是<b>运动路径上的下一块方块</b>；没砸掉（额度用完 / 硬度 &lt; 0 /
     * 钻石工具挖不动）就返回 false，走正常的反弹流程。</p>
     *
     * @return <b>true 表示真的砸掉了</b> —— 调用方据此决定「不反弹、继续飞」。
     */
    private boolean breakerHit(ServerLevel level, BlockHitResult hit) {
        // 方法体已迁到 BallBreakerHelper（作者 2026-12-20，纯搬家）
        return BallBreakerHelper.breakerHit(this, level, hit);
    }



    /**
     * 找<b>运动路径上的下一块方块</b>。
     *
     * <p>⚠️ 作者 2026-10-10 更正过措辞：「破坏<b>路径上的下一块方块</b>，
     * 不是<b>路径上的下面一块</b>方块」。也就是 —— 沿运动员方向往前<b>扫</b>，
     * 找**第一块真正挡路的方块**，而不是「固定往前一格」。</p>
     *
     * <p>为什么不能固定往前一格：球飞得快时，正前方那一格往往还是空气 ——
     * 固定一格会扑空，然后退回命中格，等于又变成「砸自己贴着的那一格」。</p>
     *
     * @return 路径上第一块非空气方块的坐标；速度几乎为零、或整段都是空气时返回 {@code null}
     */
    private BlockPos aimAheadOfMotion(ServerLevel level) {
        // 方法体已迁到 BallBreakerHelper（作者 2026-12-20，纯搬家）
        return BallBreakerHelper.aimAheadOfMotion(this, level);
    }

    /**
     * 限次坚固：每次碰撞扣 1 点耐久，归零即碎裂。
     *
     * <p>同一 tick 内只结算一次 —— 球在方块表面抖动时可能连续触发碰撞，
     * 那种重复绝不该算成「弹了两次」。</p>
     */
    protected void consumeDurability(String cause) {
        if (this.airburstSilenced) {
            return;
        }
        int toughness = this.getToughness();
        if (toughness == BallBehavior.TOUGH_FOREVER || toughness <= BallBehavior.NOT_TOUGH) {
            return;
        }
        if (this.tickCount == this.lastDamageTick) {
            return; // 同一 tick 内的重复碰撞不计
        }
        this.lastDamageTick = this.tickCount;

        int remaining = Math.max(0, toughness - 1);
        this.setToughness(remaining);
        this.durabilityConsumedThisThrow = true;

        if (remaining == 0) {
            this.burst();
        }
    }

    /**
     * <b>主动扣耐久</b>（作者 2026-12-05）—— 【粘附】每次判定扣 5 点走这条。
     *
     * <p>与单参版本的差别：<b>不复用 {@code lastDamageTick} 的「同 tick 只算一次」保护</b> ——
     * 那条是给碰撞用的（同一 tick 里球可能重复触碰同一目标）；
     * 粘附是主动按节奏扣的，每刻一次本来就各不相同。</p>
     *
     * @param cause  记录用的原因（目前只进日志语义，便于将来排查）
     * @param amount 扣多少点；≤0 时什么都不做
     */
    protected void consumeDurability(String cause, int amount) {
        if (this.airburstSilenced) {
            return;
        }
        if (amount <= 0) {
            return;
        }
        int toughness = this.getToughness();
        if (toughness == BallBehavior.TOUGH_FOREVER || toughness <= BallBehavior.NOT_TOUGH) {
            return;   // 永久坚固 / 不坚固：都不扣
        }
        int remaining = Math.max(0, toughness - amount);
        this.setToughness(remaining);
        this.durabilityConsumedThisThrow = true;
        if (remaining == 0) {
            RotationCraft.LOGGER.debug("[ball][粘附] 耐久耗尽（{}），碎裂", cause);
            this.burst();
        }
    }

    // ===== 【粘附】行为（作者 2026-12-05）=====

    /** 是否正在吸附 */
    public boolean isStickActive() {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        return this.stickActive;
    }

    /** 是否已被沉默（脱离后不再吸附、不再触发词条） */
    public boolean isStickSilenced() {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        return this.stickSilenced;
    }

    /** 这颗球此刻的【粘附】是否**激活**：组合球 + 本趟掷骰掷中 + profile 没被互斥裁掉 */
    private boolean isStickActivated() {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        return BallStickHelper.isActivated(this);
    }

    /**
     * <b>本趟【粘附】是否已掷中、且还没吸附</b>（供 {@code BallExtraTraits.shriek} 判协同）。
     *
     * <p>尖啸走的是几何射线，路径上如果被生物挡住，而本趟粘附又已经掷中，
     * 就应该<b>直接粘在第一个挡路的生物身上</b>，而不是穿过去。
     */
    public boolean isStickReadyForAttach() {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        return BallStickHelper.isReadyForAttach(this);
    }

    /**
     * <b>尖啸被挡时进入吸附</b>（作者 2026-12-06）。
     *
     * <p>{@code beginStick} 是 private，{@code BallExtraTraits} 调不到 ——
     * 这里开一个窄口子，只接受「一个世界坐标 + 可能挡路的实体」。</p>
     *
     * @param hitPos  被挡住的那个点（方块或生物的命中位置）
     * @param blocked 挡路的实体；{@code null} 表示是方块
     * @return true = 已进入吸附（调用方应当结束尖啸循环并返回）
     */
    public boolean tryStickAt(ServerLevel level, net.minecraft.world.phys.Vec3 hitPos,
                              @Nullable Entity blocked,
                              @Nullable BlockHitResult blockHit) {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        return BallStickHelper.tryStickAt(this, level, hitPos, blocked, blockHit);
    }

    /** 【粘附】的判定次数 —— 就是原来的【弹性】值 */
    private int stickValue() {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        return BallStickHelper.stickValue(this);
    }

    /** 退化用的水平随机方向（撞点正好重合时用） */
    private net.minecraft.world.phys.Vec3 randomHorizontalDir(ServerLevel level) {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        return BallStickHelper.randomHorizontalDir(level);
    }

    /**
     * <b>首次碰撞 → 进入吸附</b>。
     *
     * @return true = 已进入吸附（调用方应当直接 return，<b>不做弹射、不扣反弹耐久</b>）
     */
    private boolean beginStick(ServerLevel level, HitResult hitResult) {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        return BallStickHelper.beginStick(this, level, hitResult);
    }

    /**
     * <b>脱离并沉默</b> —— 次数用完 / 目标消失 / 方块被破坏时走这里。
     *
     * <p>沉默之后这个实体不再吸附、不再触发任何词条，只走普通重力落地与拾取；
     * 直到被回收后重新掷出（那是新实体、新状态）才会再次生效。</p>
     */
    private void detachFromStick() {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        BallStickHelper.detachFromStick(this);
    }

    /**
     * <b>吸附期每刻驱动</b>（作者 2026-12-05）。
     *
     * <p>顺序刻意如此：<b>先校验目标还在不在</b>，再做 0.5 秒等待，最后才判定 ——
     * 目标中途死亡或方块被拆掉时必须立刻脱离，不能让它对着空气继续打。</p>
     */
    private void stickTick() {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        BallStickHelper.stickTick(this);
    }

    /**
     * <b>一次粘附判定</b> —— 命中 + 所有「非击中时机」的词条强制生效（作者 2026-12-05）。
     *
     * <p>⚠️ <b>绕过原版无敌帧</b>：{@code LivingEntity} 受伤后有 10 刻 {@code invulnerableTime}，
     * 不清零的话第二次起的 {@code hurtServer} 全部返回 false，
     * 「每刻一次命中判定」就成了空转。每次判定前先把它归零。</p>
     */
    /**
     * <b>一次粘附判定</b> —— 命中 + 所有「非击中时机」与「击中类」词条强制生效（作者 2026-12-06）。
     *
     * <p>⚠️ <b>整段包在 {@link #IN_STICK_STRIKE} 的 try/finally 里</b>：
     * 期间产生的任何伤害都会被 {@code BallStickDamageGuard} 认成粘附伤害，
     * 从而「无视现有无敌帧、且不产生新的无敌帧」。
     * 不加这个的话：{@code hurtServer} 结算后原版把 {@code invulnerableTime} 设成
     * {@code INVULNERABLE_DURATION}(20)，接下来 10 刻内的判定<b>全部被拒</b>，
     * 「每刻一次命中」就成了空转。</p>
     */
    private void stickStrike(ServerLevel level) {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        BallStickHelper.stickStrike(this, level);
    }

    /** {@link #stickStrike} 的本体（拆出来只为让 try/finally 干净） */
    private void stickStrikeInner(ServerLevel level) {
        // 方法体已迁到 BallStickHelper（作者 2026-12-20，纯搬家）
        BallStickHelper.stickStrikeInner(this, level);
    }

    /** 当前球的行为参数 —— 实体通过携带的物品堆反查，不必把一整份参数都塞进同步数据 */
    public BallBehavior.BallProfile profile() {
        return this.mergedProfile();
    }

    /**
     * <b>这颗球自己的原始参数</b>（不含子球叠加）。
     *
     * <p>与 {@link #profile()} 的区别：那个会把【滚雪球】的子球词条合并进来。
     * 凡是「这一颗球本身是什么」的判断（比如 {@link #snowballRolls()}、
     * {@link #snowballOrbiterStack(int)}）都必须走这里 —— 否则合并 → 求子球 → 再合并，无限递归。</p>
     */
    private BallBehavior.BallProfile cachedRawProfile = null;

    @Override
    public void setItem(ItemStack stack) {
        super.setItem(stack);
        this.cachedRawProfile = null;
        this.snowballMerged = null;
        this.heat = Math.min(this.maxHeat(), BallHeatHelper.hellfireInitialHeat(
                this.profile().hasHellfire(), this.profile().hellfireThreshold(), this.heat));
    }

    BallBehavior.BallProfile rawProfile() {
        BallBehavior.BallProfile cached = this.cachedRawProfile;
        if (cached != null) {
            return cached;
        }
        BallBehavior.BallProfile resolved = BallBehavior.profileFor(this.getItem());
        this.cachedRawProfile = resolved;
        return resolved;
    }

    // ===== 【滚雪球 N】（作者 2026-11-27）=====

    /** 这颗球携带的【滚雪球N】档位（0 = 没有这条词条） */
    public int snowballRolls() {
        return this.rawProfile().snowballRolls();
    }

    /**
     * 第 {@code index} 颗子球显示成哪颗「随机雪球类球」。
     *
     * <p>作者规格：「生成 4 个随机的雪球类球」。—— 随机，但要<b>稳定</b>：
     * 每刻重算都换一颗的话视觉上会闪烁，所以种子取母球的 UUID，
     * 同一颗母球的同一位置永远是同一颗子球。</p>
     *
     * @return 空栈 = 取不到雪球类球（这时该位置不显示）
     */
    public net.minecraft.world.item.ItemStack snowballOrbiterStack(int index) {
        // 方法体已迁到 BallSnowballHelper（作者 2026-12-20，纯搬家）
        return BallSnowballHelper.orbiterStack(this, index);
    }

    /** 4 颗子球的伤害总和（作者 2026-11-27：「子球的伤害值叠加到母球」） */
    private float snowballBonusDamage() {
        // 方法体已迁到 BallSnowballHelper（作者 2026-12-20，纯搬家）
        return BallSnowballHelper.bonusDamage(this);
    }

    /** 合并后的 profile 缓存（子球是 UUID 稳定选定的，所以算一次就够） */
    BallBehavior.BallProfile snowballMerged = null;

    /**
     * <b>叠加了子球词条的 profile</b>（作者 2026-11-27：「子球的……所有特殊词条
     * （【融化x】除外）叠加到母球」）。
     *
     * <p>合并口径沿用项目既有的六类规则：</p>
     * <ul>
     *   <li><b>数值类特性</b>（智慧 / 穿透 / 破坏王 / 招蜂引蝶 / 滚雪球）—— <b>相加</b></li>
     *   <li><b>其它特殊</b>（布尔 / 位开关）—— <b>取或</b></li>
     *   <li><b>阈值类</b>（引雷 / 熔融）—— <b>取最高</b>（不是叠加）</li>
     *   <li><b>【融化x】—— 按作者要求<b>不叠加</b>，保留母球自己的值</b></li>
     *   <li><b>伤害</b> —— 相加，由 {@link #snowballBonusDamage()} 在 {@code impactDamage} 里加</li>
     * </ul>
     */
    private BallBehavior.BallProfile mergedProfile() {
        // 方法体已迁到 BallSnowballHelper（作者 2026-12-20，纯搬家）
        return BallSnowballHelper.mergedProfile(this);
    }

    /**
     * 【导电】被自然闪电劈中时的处理 —— 消耗 1 点耐久（作者指定）。
     *
     * <p>走的是和碰撞同一套扣耐久逻辑，所以「耐久归零就碎裂」、
     * 「同一 tick 不重复结算」这些既有规则一并生效。</p>
     *
     * <p>公开给 {@link BallConduction} 调用 —— 它负责把闪电挪到这颗球身上。</p>
     */
    public void onStruckByLightning() {
        this.consumeDurability("lightning");
    }

    /** 【智慧】的扫描半径（格）—— 作者指定 10 */
    public static final double WISDOM_RADIUS = 10.0;

    /** 这颗球是否带【智慧】词条（供 {@code BallExtraTraits} 判断「尖啸至少要拐几段」） */
    void tryRearmShriekFromWisdom(ServerLevel level) {
        if (!this.shriekFired || !this.shriekDone || !this.shriekAllowed()) {
            return;
        }
        if (!BallWisdomHelper.canRearmShriekOnWisdomLock(
                this.traitFired(TRAIT_SHRIEK),
                this.airburstSilenced,
                this.isAirburstStaging(),
                this.stickActive,
                this.isDandruffSpraying(),
                this.homingBack,
                this.wisdomShriekRearmCount,
                Math.max(1, this.profile().wisdom()),
                level.getGameTime(),
                this.lastShriekTriggerTick,
                BallWisdomHelper.WISDOM_SHRIEK_REARM_COOLDOWN_TICKS)) {
            return;
        }
        this.shriekFired = false;
        this.shriekDone = false;
        this.wisdomShriekRearmCount++;
    }

    /** 每趟仅一次触发【狱火】热量爆发（跨包入口，供【尖啸】等非普通碰撞伤害路径复用） */
    public boolean tryTriggerHellfireOnce(ServerLevel level) {
        return this.tryTriggerHellfireOnceAt(level, this.position());
    }

    public boolean tryTriggerHellfireOnceAt(ServerLevel level, Vec3 hitPos) {
        if (BallHeatHelper.shouldTriggerHellfireOnHit(this.profile().hellfireThreshold(), this.hellfireIgnited)) {
            this.hellfireIgnited = true;
            BallHeatHelper.triggerHellfireSplash(level, this, hitPos, this.profile().hellfireThreshold());
            return true;
        }
        return false;
    }

    public int getWisdomRemainingForShriek() {
        if (this.wisdomUsesLeft < 0) {
            return Math.max(0, this.profile().wisdom());
        }
        return Math.max(0, this.wisdomUsesLeft);
    }

    public boolean hasWisdom() {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        return BallWisdomHelper.hasWisdom(this);
    }

    /**
     * 【尖啸】轨迹修正链里<b>【智慧】那一位</b>用：从给定点找 10 格内最近的目标，返回朝它的单位向量。
     *
     * <p>⚠️ 由 {@code BallExtraTraits.steerWisdom}（一个 {@code ShriekPathModifier} 实现）调用，
     * 不再是写死在 {@code shriek()} 里的专用钩子 —— 作者 2026-10-17 指定「要接口不要专用钩子」，
     * 以后任何会改轨迹的词条都往那条修正链里登记一份即可。</p>
     *
     * <p>判据与 {@code tryWisdomLock} 一致（10 格内、活着、非旁观、非主人、敌人或仇恨中的中立），
     * 只是搜索中心换成传入的 {@code point}。</p>
     *
     * @return 朝目标的单位向量；<b>锁不到目标时返回 {@code null}</b>（表示「这一位不干预」）
     */
    public Vec3 wisdomSteerToward(Vec3 point) {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        return BallWisdomHelper.steerToward(this, point);
    }




    /** tick 起始位置 —— 前段记下、后段用（原来用局部变量，拆成两段后要跨方法传） */
    Vec3 tickTickStartPos = Vec3.ZERO;

    /** tick 起始速度 —— 同上 */
    private Vec3 tickTickStartVel = Vec3.ZERO;

    /** 球撞球的处理冷却（刻）—— 防止贴在一起的球每 tick 重复触发 */
    private static final int COLLIDE_COOLDOWN_TICKS = 8;

    /** 球撞球的检测间隔（刻）—— 每 tick 做是 O(n²)，球一多就卡 */
    private static final int BALL_COLLIDE_INTERVAL = 4;

    /** 磁吸扫描间隔（刻）—— 它会遍历附近实体，没必要每 tick */
    private static final int MAGNET_SCAN_INTERVAL = 5;

    /** 熔融粒子的刷新间隔（刻）—— 每 tick 刷 3 组粒子太贵 */
    static final int MOLTEN_PARTICLE_INTERVAL = 2;

    /** 单次球撞球检测的搜索半径上限（格） */
    private static final double MAX_COLLIDE_REACH = 3.0D;

    /** 本球上一次被别的球撞到的游戏刻 */
    protected long lastBallCollideTick = Long.MIN_VALUE / 2;


    /**
     * 【智慧N】的<b>剩余追踪次数</b>。
     *
     * <p>{@code -1} = 还没初始化（首次 tick 时从 {@code profile().wisdom()} 取）。
     * 每次<b>成功锁定</b>扣 1，扣到 0 就彻底不再追踪 —— 于是球会正常坠落、静止、
     * 并交还给【空气动力球】的回收逻辑。</p>
     */
    int wisdomUsesLeft = -1;
    int wisdomShriekRearmCount = 0;
    int wisdomOverlapTicks = 0;
    long lastShriekTriggerTick = Long.MIN_VALUE;

    /** 【智慧x】命中后的「别急着判静止」宽限刻数 —— 见 tick 里静止判定的说明 */
    int wisdomHitGrace;
    /**
     * 【智慧】当前锁定/最近一次锁定的目标<b>是否带发光效果</b>（作者 2026-11-27）。
     *
     * <p>发光目标有两条特殊待遇：追踪期间<b>必中</b>（只要没打中就继续追），
     * 且命中时一次性消耗全部剩余次数、伤害乘以剩余次数。所以要记住"这一趟锁的是不是发光怪"。</p>
     */
    boolean wisdomTargetGlowing = false;

    /** 发光目标「必中」硬上限：连续追踪超过这么多刻就强制放弃（防咬住不放，作者 2026-11-27） */
    private static final int WISDOM_GLOW_CHASE_MAX_TICKS = 400;

    /** 对发光目标已追踪的刻数（只在锁的是发光目标时累加） */
    int wisdomGlowChaseTicks = 0;
    /**
     * 【智慧】<b>本轮 tryWisdomLock 到底有没有锁到目标</b>（作者 2026-11-27 引入）。
     *
     * <p>为什么需要它：原来全项目都用「<code>wisdomUsesLeft</code> 有没有被扣」来判断
     * 「这一轮锁到没有」（<code>tryWisdomLock</code> 是 void）。但新规则下
     * <b>锁定发光目标时**不扣次数**</b>（次数要留到命中时一次性消耗），
     * 那套判断就会把「锁到了发光怪」误判成「没锁到」 ⇒ <code>wisdomNoTargetTicks</code>
     * 持续累加 ⇒ 提前放弃追踪，也就是「必中」根本不生效。</p>
     *
     * <p>所以改成显式标志：<code>lockOnto</code> 里置位，调用方读完即清。</p>
     */
    boolean wisdomLockedThisRound = false;
    /**
     * 【智慧】命中发光目标时的<b>伤害倍率</b>（作者 2026-11-27）。
     *
     * <p>规格：「命中发光目标时一次性消耗所有剩余追踪次数，并将最终伤害乘以剩余追踪次数」。</p>
     *
     * <p>⚠️ 先读准次数、再清零、再把次数写进这个倍率 —— 顺序不能错，
     * 否则「剩余次数」会被自己清零后读成 0（伤害变成 0 倍）。</p>
     */
    float wisdomHitMultiplier = 1.0F;
    /**
     * 【智慧】上一次锁定的是<b>哪一个</b>目标（作者 2026-11-27）。
     *
     * <p>⚠️⚠️ <b>没有它就会「咬住不放」。</b>重锁是周期性的（每 {@code WISDOM_RELOCK_INTERVAL} 刻一次），
     * 如果「锁到发光目标就把 {@link #wisdomGlowChaseTicks} 清零」，那么每重锁一次都会清零 ——
     * 400 刻的硬上限<b>永远触发不到</b>，球就会无重力地追一个追不上的目标直到天荒地老。</p>
     *
     * <p>所以只在<b>换成另一个目标</b>时才清零计时；同一个目标反复重锁要保持累计。</p>
     */
    java.util.UUID wisdomGlowChaseTargetId = null;

    /** 宽限期长度（刻）—— 够球脱离接触、速度重新起来 */
    private static final int WISDOM_HIT_GRACE_TICKS = 10;

    /** 开启【智慧】追踪前的原始重力状态，次数耗尽后还原 */
    boolean wisdomGravityBefore = false;

    /** 【善良】已经在 onHitEntity 里反弹过 —— 告诉 onHit 不要再 bounceBack 覆盖它 */
    protected boolean friendlyBounced;

    /** 【智慧】的重锁倒计时（刻）—— 归零时重新搜索并锁定目标 */
    int wisdomRelockCooldown;

    /** 【智慧】当前持续制导锁定的目标 UUID（1.2.3.89） */
    java.util.UUID wisdomLockedTargetId = null;
    // ===== 2.0.0.30 【智慧】2 格 3D 球壳环绕 =====
    java.util.UUID wisdomOrbitTargetId = null;
    double wisdomOrbitSpeed = 0.0D;
    Vec3 wisdomOrbitAxis = null;
    int wisdomOrbitTicks = 0;
    boolean wisdomOrbitFreeReattack = false;
    LivingEntity pendingWisdomOrbitTarget = null;
    boolean pendingWisdomOrbitFreeReattack = false;
    int wisdomLockedTicks = 0;
    int wisdomLockedBlockedTicks = 0;

    /** 【智慧x】本颗球本趟已经击中过的目标（1.2.3.90：优先选择未击中过的目标） */
    final java.util.Set<java.util.UUID> wisdomHitTargets = new java.util.HashSet<>();

    boolean hasWisdomHit(LivingEntity entity) {
        return entity != null && this.wisdomHitTargets.contains(entity.getUUID());
    }

    /** 目标是否仍处于命中后的同实体防粘连冷却中 */
    boolean isInEntityRehitCooldown(Entity target) {
        return target != null && target.getId() == this.lastHitEntityId
                && this.tickCount < this.lastHitEntityUntilTick;
    }

    /** 【智慧】连续没锁到目标的累计刻数（锁到就清零）—— 见 {@link #WISDOM_GIVEUP_TICKS} */
    int wisdomNoTargetTicks;

    /**
     * 【智慧】多久重新锁定一次目标（刻）—— 作者指定 <b>0.5 秒</b>（10 刻）。
     *
     * <p>原来是「只锁一次」，那对怪物扔回的球几乎无效。</p>
     */
    private static final int WISDOM_RELOCK_INTERVAL = 10;

    /**
     * 【智慧】连续多久没锁到任何目标就<b>放弃这一轮追踪</b>（刻）。
     *
     * <p>⚠️ <b>只影响「要不要放它回家」，绝不动 {@code wisdomUsesLeft}</b> ——
     * 次数是追踪能力的本体，动了就会出现「第一次锁定之后不会变向」。</p>
     *
     * <p>⚠️ 这是「路径 B」的兜底，作者 2026-10-11 报的回收 bug 有两条路：</p>
     * <ul>
     *   <li><b>路径 A</b>：一次都没锁到 → 次数不扣 → {@code wisdomStillTracking()} 恒为真 →
     *       {@code homingToOwner0()} 被永久拦住（那里已加「停稳即作废」）</li>
     *   <li><b>路径 B</b>：<b>锁到过一次</b>之后再没目标 → 次数只剩一部分、扣不完 →
     *       {@code tracked && usesLeft > 0} 让球<b>永远保持无重力</b>，
     *       而 {@code setSettled()} 在 {@code isNoGravity()} 时<b>拒绝进入静止态</b>
     *       （见 L528）→ 球既不落地也不静止，于是<b>永远走不到回收那一步</b>，
     *       就那么无重力地在空中一直飞</li>
     * </ul>
     *
     * <p>5 秒：锁定尝试每 10 刻一次，5 秒 = 10 次都没锁到 —— 已经够说明这一趟没戏了。
     * 场上有目标时会不断重置这个计时（见 tick），所以只在真的空追时才触发。</p>
     */
    private static final int WISDOM_GIVEUP_TICKS = 100;

    /**
     * 【智慧】的扫描与锁定。
     *
     * <p>找的是「最近的一个合格目标」：
     * <b>敌对生物</b>（实现了原版 {@link Enemy}），或<b>正处于仇恨中的中立生物</b>
     * （有 {@code getTarget()}）。后者是按作者的说法「处于仇恨中」——
     * 也就是「你打了它、它记恨了谁」，而不是路过的猪牛羊。</p>
     *
     * <p>「没有方块遮挡可以直接抵达」用一次方块射线判定：从球心到目标胸口，
     * 全程不碰到碰撞体才算通。这样隔墙的怪不会被锁。</p>
     *
     * <p>锁定后<b>保留当前速度大小、只换方向</b> —— 球飞得快的还是快，
     * 不会因为锁定突然减速或加速。</p>
     */
    private void tryWisdomLock() {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        BallWisdomHelper.tryWisdomLock(this);
    }

    /**
     * <b>统一的「【智慧】还能不能索敌」判据</b> —— 凡是要判这个的地方都用它。
     *
     * <p>⚠️⚠️ 为什么必须有这么一个方法（作者 2026-10-17：「改的是那个接口吧，别再只改了这一个」）：
     * `wisdomUsesLeft` 有<b>三态</b>，而它被散落地判在好几个地方，一不留神就写错：
     * <ul>
     *   <li><b>-1 = 还没初始化</b> —— 初值。它要到 {@code ballTickPost()} 的智慧块里才被设成
     *       {@code profile().wisdom()}；</li>
     *   <li><b>0 = 次数用完了</b> —— 真的不能索敌；</li>
     *   <li><b>&gt;0 = 还有次数</b> —— 可以索敌。</li>
     * </ul>
     * 而【尖啸】的轨迹是<b>在 {@code ballTickPre()} 里一次算完的</b>，那时字段基本还是 -1。
     * 所以**绝不能写 `wisdomUsesLeft &gt; 0` 或 `&lt;= 0`** —— 那会把「未初始化」当成「用完」，
     * 转向永远不生效。</p>
     *
     * @return {@code true} 表示这颗球带【智慧】、且次数还没用完（-1 按「可用」算）
     */
    private boolean wisdomCanSeek() {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        return BallWisdomHelper.canSeek(this);
    }

    /**
     * 【智慧x】是否还在追踪中（次数未耗尽）。
     *
     * <p>追踪期间这颗球<b>不受重力</b>、也<b>不被【空气动力球】回收</b> ——
     * 它会一直追到把「机会」用完为止（作者 2026-10-09 指定）。</p>
     *
     * <p>⚠️ 注意这里与 {@link #wisdomCanSeek()} 的差别：这里问的是「<b>正在追踪中</b>」，
     * 而「未初始化（-1）」并不算在追踪（球刚出手、还没走过 tick），所以仍然要求 {@code > 0}。</p>
     */
    private boolean wisdomStillTracking() {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        return BallWisdomHelper.stillTracking(this);
    }

    /**
     * <b>【尖啸】整合用</b>：【智慧】在尖啸轨迹里参与一次索敌（作者 2026-10-16 要求）。
     *
     * <p>【尖啸】把整条轨迹一次算完，球的正常 tick 不再跑，于是【智慧】原本根本来不及索敌。
     * 这里让尖啸的每一段都问一次「有没有可锁的目标」：锁到就 <b>改写航向</b>，
     * 于是轨迹自己拐向目标 —— 也就是作者描述的「直线飞出 → 空中索敌转向 → 延伸一段后再拐回来」。</p>
     *
     * <p>复用 {@link #tryWisdomLock()} 本体（它只找目标 + 调 {@code lockOnto}，观感与正常飞行一致），
     * 通过「次数有没有被扣」判断这次到底锁没锁到 —— 与球自己的重锁循环同一套判据。</p>
     *
     * @return true 表示这次锁到了目标（航向已被改写）
     */
    public boolean shriekWisdomStep() {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        return BallWisdomHelper.shriekStep(this);
    }

    /**
     * <b>【尖啸】整合用</b>：【感应】在尖啸轨迹里参与一次积热（作者 2026-10-16 要求）。
     *
     * <p>积热效率就是 {@code 速度 / physicalVelocity()}（见 {@link #heatEfficiency()}）——
     * 尖啸把速度拉到极大时，这一步自然就是<b>满效率</b>：自身与范围内满足条件的金属目标
     * 一次吃满热量。直接复用正常的 {@link #prospectingTick()}，不另写一套公式。</p>
     */
    public void shriekHeatStep() {
        // 方法体已迁到 BallHeatHelper（作者 2026-12-20，纯搬家）
        BallHeatHelper.shriekStep(this);
    }

    /**
     * 锁定到指定目标 —— 把速度改成朝它飞。
     *
     * <p>瞄<b>胸口</b>高度而不是脚底：不然贴地球飞过去会从腿边擦过。</p>
     *
     * <p><b>保留当前速度大小、只换方向</b> —— 球飞得快的还是快，
     * 不会因为锁定突然减速或加速。</p>
     */
    private void lockOnto(LivingEntity target) {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        BallWisdomHelper.lockOnto(this, target);
    }

    /**
     * 发射者与命中目标是不是「同一阵营」。
     *
     * <p>划分依据是原版的 {@link Enemy} 接口 —— 它是「敌对生物」的标记接口：
     * {@code Monster} 与 {@code Piglin} 系都实现它，而动物、村民、铁傀儡、铜傀儡不实现。</p>
     *
     * <ul>
     *   <li>发射者是敌怪 → 命中敌怪算同阵营（不伤害）</li>
     *   <li>发射者不是敌怪（玩家 / 动物 / 没有发射者） → 命中非敌怪算同阵营</li>
     * </ul>
     *
     * <p>没有发射者时按「玩家阵营」算 —— 无主之球不该误伤村民与动物。</p>
     */
    private static boolean isSameSide(net.minecraft.world.entity.Entity owner, LivingEntity target) {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        return BallWisdomHelper.isSameSide(owner, target);
    }
    /**
     * 这颗生物算不算【智慧】的目标。
     *
     * <p>三个来源：<b>敌对生物</b>（原版 {@link Enemy} 接口，自动涵盖模组生物）、
     * <b>有仇恨目标的中立生物</b>，以及<b>玩家</b>。</p>
     *
     * <p>为什么玩家也算 —— 作者 2026-10-08 报的：怪物拿【智慧】球扔玩家时，
     * 球完全不会锁定。原因是玩家既不是 {@link Enemy}、也不是 {@link Mob}，
     * 在上面两条判据里全部落空。把玩家放进来之后：</p>
     * <ul>
     *   <li>玩家扔的球 —— 自己会被 {@code candidate == getOwner()} 排除，不会自锁</li>
     *   <li>怪物扔的球 —— 锁定最近的玩家，正是想要的行为</li>
     *   <li>玩家之间互扔 —— <b>不再互相锁定</b>，见下面那条改动</li>
     * </ul>
     *
     * <p>⚠️ <b>作者 2026-10-14 改动</b>：玩家掷出的球原先会锁定别的玩家，
     * 但追上去也<b>造不成伤害</b>（PvP 默认关、又没有阵营判定），表现就是
     * 「球追着人犯傻」。现在改成：<b>玩家掷出/射出时不把玩家当目标</b>；
     * <b>怪物持有球时照旧锁玩家</b> —— 那正是它存在的意义。</p>
     */
    private boolean isWisdomTarget(LivingEntity entity) {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        return BallWisdomHelper.isTarget(this, entity);
    }

    /**
     * <b>这只生物的「发光」是否属于【智慧】认的发光</b>（作者 2026-12-08）。
     *
     * <p>两种来源都算：</p>
     * <ul>
     *   <li>{@code hasGlowingTag()} —— 光灵箭、命令给的发光标记；</li>
     *   <li>{@code hasEffect(GLOWING)} —— 本模组【照明】刚挂上的那 40 刻。</li>
     * </ul>
     * <p>⚠️ 只判 {@code hasGlowingTag()} 是不够的：【照明】走的是 {@code addEffect}，
     * 刚挂上的那一瞬间 tag 还是 false —— 那就会漏判一整轮。</p>
     */
    private static boolean isWisdomGlowing(LivingEntity entity) {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        return BallWisdomHelper.isGlowing(entity);
    }

    /**
     * <b>【智慧】的选目标档位</b>（作者 2026-12-08 定的严格三档）。
     *
     * <ul>
     *   <li>{@code 2} —— 最高档：【照明】标成**敌对 / 有仇恨**的红光目标；</li>
     *   <li>{@code 1} —— 次高档：其它发光目标（光灵箭、【尖啸】、别的模组给的发光）；</li>
     *   <li>{@code 0} —— 普通不发光目标。</li>
     * </ul>
     *
     * <p>档位<b>严格优先</b>于距离：远处一只红光也会压过近处一堆白光。</p>
     */
    private static int wisdomTargetTier(LivingEntity entity) {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        return BallWisdomHelper.targetTier(entity);
    }

    /** 从球心到目标胸口有没有方块挡着 */
    private boolean hasClearPathTo(ServerLevel level, LivingEntity target) {
        // 方法体已迁到 BallWisdomHelper（作者 2026-12-20，纯搬家）
        return BallWisdomHelper.clearPathTo(this, level, target);
    }

    /**
     * 【熔融】状态的外观 —— <b>火焰粒子环绕 + 拖尾</b>（作者 2026-10-07 指定）。
     *
     * <p>判据和伤害那边同一条：{@code profile.hasMolten()} 且自身热量已经攒到
     * {@code moltenThreshold}（空心铁球是 120）。没到这个温度就是普通球，
     * 一旦到了它已经在发红发热，外面也得看得出来。</p>
     *
     * <p>两层观感：</p>
     * <ul>
     *   <li><b>环绕</b>：球身边随机方位上冒一点火，看起来像整颗球被火焰包着</li>
     *   <li><b>拖尾</b>：顺着速度反方向拖一串火，快飞时有明显的火线；
     *       再偶尔掺一缕烟，像烧红的铁在冒</li>
     * </ul>
     *
     * <p>隔刻发射即可 —— 逐刻发会把球糊成一团光斑，反而看不出是球。</p>
     */
    private void moltenParticlesTick() {
        // 方法体已迁到 BallHeatHelper（作者 2026-12-20，纯搬家）
        BallHeatHelper.moltenParticlesTick(this);
    }

    /**
     * 「探寻」每刻结算 —— 「雪球？（铁粒）」的特殊能力。
     *
     * <p>半径 7 的球形范围约 1419 格（立方体 15³ = 3375 格里一半以上是白读的），每刻全扫太贵，所以每
     * {@link BallProspecting#SCAN_INTERVAL} 刻才重新扫一次，中间的每刻沿用上次结果继续累加热量。</p>
     */
    private void prospectingTick() {
        // 方法体已迁到 BallHeatHelper（作者 2026-12-20，纯搬家）
        BallHeatHelper.prospectingTick(this);
    }

    /**
     * 给范围内的目标加热 —— <b>玩家与生物一视同仁</b>（作者指定），
     * 但<b>投掷者本人除外</b>：热量机制不该烧到使用者自己。
     *
     * <p>穿/持金属装备 → 每件每刻 +1（全套铁甲 4 点、再加把铁剑 5 点）；
     * 热量超过阈值就把目标点着，每刻续燃直到热量降回去。
     * 僵尸、骷髅戴着铁头盔一样会被烤。
     * 注意这里只负责「加热」，脱离检测后的自然消退在
     * {@code BallHeatHandler} 的实体 tick 事件里统一做 —— 否则球一消失热量就永远留着。</p>
     */
    private void heatNearbyEntities(ServerLevel serverLevel) {
        // 方法体已迁到 BallHeatHelper（作者 2026-12-20，纯搬家）
        BallHeatHelper.heatNearbyEntities(this, serverLevel);
    }

    /**
     * 「融化」：热量攒到阈值时球化掉（雪球类默认 200）。
     *
     * <p>作者指定：感应球积攒的热量到顶不是「炸开」而是<b>融化</b> ——
     * 毕竟是雪做的球。这里走雪片粒子 + 积雪破碎音，然后<b>必掉</b>
     * {@link BallProspecting#BURST_NUGGETS} 个铁粒（这是「探寻」能力本来就有的回报，
     * 保持不变），最后走常规碎裂流程收尾。</p>
     */
    private void melt(ServerLevel serverLevel) {
        // 方法体已迁到 BallHeatHelper（作者 2026-12-20，纯搬家）
        BallHeatHelper.melt(this, serverLevel);
    }

    /**
     * <b>【空气动力球】：标记这颗球会在静止后自己飞回来</b>（兼容包装）。
     *
     * <p>作者 2026-12-07 把回归改成「速度倍率」体系后，本方法保留只为不破坏既有调用点
     * （{@code FlailHeadEntity} / {@code BallAmmo} 等）：</p>
     * <ul>
     *   <li>{@code true}  ⇒ 基础回归速度抬到标准值 {@code 1.0}（取 max，不覆盖已有更高值）</li>
     *   <li>{@code false} ⇒ 基础速度与加成一起清零</li>
     * </ul>
     */
    public void setReturnToOwner(boolean value) {
        this.returnToOwner = value;
        if (value) {
            this.setBaseReturnSpeed(1.0D);
        } else {
            this.baseReturnSpeed = 0.0D;
            this.returnSpeedBonus = 0.0D;
        }
    }

    /**
     * <b>设基础回归速度倍率</b>（取 max，所以「空气动力球」与「忠诚」同时存在时不会叠加成 2.0）。
     *
     * @param base 目标基础速度；{@code <= 0} 视为调用方想清零，但不会低于已有值
     */
    public void setBaseReturnSpeed(double base) {
        if (base <= 0.0D) {
            return;   // 0 不是「设成不回归」的意思 —— 那要走 setReturnToOwner(false)
        }
        this.baseReturnSpeed = Math.max(this.baseReturnSpeed, base);
    }

    /**
     * <b>追加回归速度加成</b>（磁引手环 +0.25）。
     *
     * <p>可以多次调用累加，但判定「有没有戴手环」的那一侧（{@code MagneticBraceletItem}）
     * 已经保证单件只给一次 —— 这里不做去重，交给调用方控制语义。</p>
     */
    public void addReturnSpeedBonus(double bonus) {
        if (bonus <= 0.0D) {
            return;
        }
        // ⚠️ 关键：光有加成还不够 —— effectiveReturnSpeed() 要求 returnToOwner 为 true。
        //    磁引手环单独存在（没有【空气动力球】也没有【忠诚】）时正是这种情形：
        //    base 仍是 0、bonus 是 0.25，靠这一句把「回归」这件事打开。
        this.returnToOwner = true;
        this.returnSpeedBonus += bonus;
    }

    /**
     * <b>有效回归速度倍率</b> —— 整个回归体系唯一的真相来源。
     *
     * <p>= {@code returnToOwner ? baseReturnSpeed + returnSpeedBonus : 0}。</p>
     * <p>{@code 0} 表示不回归；{@code 0.25} 表示以标准速度的 1/4 回归；
     * {@code 1.25} 表示比标准更快。</p>
     *
     * <p>⚠️ {@code returnToOwner} 对<b>多重射击附属弹</b>也是 {@code true}（那是为了拿到
     * 区块票据 / 卡住兜底 / 水里替代落定这些回收体系的东西），但附属弹永远拿不到
     * {@code baseReturnSpeed > 0} —— 「不真的回家」由 {@code homingToOwner0()} 开头那条
     * {@code multishotSide} 判据负责，两条互不干扰。</p>
     */
    public double effectiveReturnSpeed() {
        if (!this.returnToOwner) {
            return 0.0D;
        }

        return Math.max(0.0D, this.baseReturnSpeed + this.returnSpeedBonus);
    }
    /**
     * <b>刷新「主动磁吸」标记</b>（作者 2026-12-15）—— 长按右键每刻对半径内的球调一次。
     *
     * <p>「第 {@code pullTick} 刻」是<b>每颗球各自独立</b>的：上一次拉动已经断了
     * （{@code gameTime > activePullUntilTick}）或者换了拉动者，计数就归零 ——
     * 于是松手再按，耐久会重新从「第 1 刻」开始扣。</p>
     *
     * @return 这一颗球本次连续吸引的刻数（首次调用返回 1，立刻触发首点耐久消耗）
     */
    public int refreshActiveMagneticPull(net.minecraft.world.entity.player.Player puller,
                                        long gameTime, double speed) {
        if (gameTime > this.activePullUntilTick
                || this.activePullerId == null
                || !puller.getUUID().equals(this.activePullerId)) {
            this.activePullTicks = 0;
        }
        this.activePullerId = puller.getUUID();
        this.activePullSpeed = speed;
        this.activePullUntilTick = gameTime + 2L;   // 2 刻宽限：长按是连续的，松手两刻后自动失效
        return ++this.activePullTicks;
    }

    /**
     * <b>此刻是否正被磁引手环「主动吸引」</b>（作者 2026-12-15）。
     *
     * <p>判据 = 有拉动者 + 标记还没过期。过期即「松手」，球会自己恢复重力下落。</p>
     */
    public boolean isActiveMagneticPulling() {
        return this.level() != null
                && this.level().getGameTime() <= this.activePullUntilTick
                && this.activePullerId != null;
    }

    /**
     * <b>是否正在「被动回归」路上</b>（作者 2026-12-15，供磁引手环判定用）——
     * 原本 {@code homingBack} 是 protected，根包里的 {@code MagneticBraceletItem} 读不到。
     */
    public boolean isHomingBack() {
        return this.homingBack;
    }

    /**
     * <b>回归超时上限</b>（刻）—— 慢速回归要按倍率放宽，否则会「飞到一半被判超时」。
     *
     * <p>作者 2026-12-07 修：原来只有 {@code BallPhysicsCore} 内部按倍率放宽，
     * 而 {@code BallProjectile.tickHomingReturn()} 仍硬编码 600 刻 ——
     * 0.25 倍速的球飞满 30 秒就被提前放弃，根本回不了家。
     * 现在两边统一走本方法，避免以后再各写一套。</p>
     *
     * <ul>
     *   <li>{@code effectiveReturnSpeed <= 0}（不回归）或 {@code >= 1.0}（标准/更快）
     *       ⇒ 原上限 {@link #RETURN_GIVE_UP_TICKS}（600 刻）</li>
     *   <li>{@code 0 < eff < 1.0} ⇒ {@code round(600 / eff)}（0.25 倍速给 2400 刻）</li>
     * </ul>
     */
    protected int returnGiveUpLimit() {
        double returnScale = this.effectiveReturnSpeed();
        if (returnScale <= 0.0D || returnScale >= 1.0D) {
            return RETURN_GIVE_UP_TICKS;
        }
        // ⚠️ 必须封顶（作者 2026-12-07 修）：magneticBraceletReturnBonus 若被调成极小正数
        //    （比如 1e-9），600 / 1e-9 会直接溢出 int —— round 之后变成负数或乱值，
        //    于是「超时上限」变成一个不可预期的数，球要么立刻放弃、要么永不放弃。
        //    封 6000 刻（5 分钟）足够任何合理倍率的最大距离需求。
        return Math.min(RETURN_GIVE_UP_MAX_TICKS, (int) Math.round(RETURN_GIVE_UP_TICKS / returnScale));
    }

    /** 标记这是多重射击复制出来的附属弹（落定即碎、碎裂无掉落、也不回家） */
    public void setMultishotSide(boolean value) {
        this.multishotSide = value;
        if (value) {
            this.returnToOwner = false;
        }
    }

    /** 这颗球有没有被认定成多重射击的附属弹 */
    public boolean isMultishotSide() {
        return this.multishotSide;
    }

    /** 发射器来源标记（持久化，屏蔽【忠诚】用，作者 2026-12-17） */
    public boolean isFromDispenser() {
        return this.fromDispenser;
    }

    public void setFromDispenser(boolean fromDispenser) {
        this.fromDispenser = fromDispenser;
    }

    /** 统一的【忠诚】判定：发射器来源的球一律失效（作者 2026-12-17） */
    public boolean isLoyaltyActive() {
        return BallDispenserBehavior.loyaltyActive(this.fromDispenser, this.profile().loyalty());
    }

    /**
     * 标记这颗球<b>静止后破碎</b>（作者 2026-10-07 指定，用于苦力怕用爆炸甩出来的球）。
     *
     * <p>为什么苦力怕的球要这样：它是被爆炸「打」出去的，速度快、方向由爆炸决定，
     * 落点基本是随机的 —— 让它静静躺在地上可捡，就成了「炸一次白送一颗球」。
     * 碎掉就干净了。</p>
     *
     * <p>与 {@link #setMultishotSide(boolean)} 走同一套落定判定，区别只在碎裂时的<b>掉落</b>：
     * 附属弹不掉材料，这颗照常掉（见 {@code burst()} 里那条 {@code !multishotSide} 判断）。</p>
     */
    public void setShatterOnSettle(boolean value) {
        this.shatterOnSettle = value;
    }

    /**
     * 静止后是否破碎 —— 见 {@link #setShatterOnSettle(boolean)}。
     *
     * <p>不收进 synched data：判定完全在服务端做。</p>
     */
    private boolean shatterOnSettle;

    /**
     * 「这一 tick 算过的」回归判定结果 —— {@code -1} 表示还没算过。
     *
     * <p>⚠️ 这个缓存是<b>性能关键</b>：{@code homingToOwner()} 在 tick 里被调用 5 次
     * （L1116/1149/1163/1170/1176），每次都查 owner 实体、算距离、挂区块票据。
     * 缓存之后一个 tick 只算一次。</p>
     */
    int homingCachedTick = -1;
    boolean homingCachedResult;

    /**
     * 【空气动力球】：把球朝主人方向推过去，像忠诚附魔的三叉戟那样。
     *
     * <p>作者指定的细节都落在这里：回归途中<b>照常结算伤害与耐久</b>
     * （因为位置更新仍然走正常的 {@code move()} 与命中回调，只是速度方向由这里定），
     * 到家时额外来 1 点物理伤害，然后进背包。</p>
     *
     * @return true 表示这一 tick 已经由回归逻辑接管，常规的静止处理应当让路
     */
    protected boolean homingToOwner() {
        // 方法体已迁到 BallReturnHelper（作者 2026-12-20，纯搬家）
        return BallReturnHelper.homingToOwner(this);
    }

    protected boolean homingToOwner0() {
        // 方法体已迁到 BallReturnHelper（作者 2026-12-20，纯搬家）
        return BallReturnHelper.homingToOwner0(this);
    }

    /**
     * 挑一条尽量不撞墙的回家方向（作者指定：<b>先找无任何障碍的路线，找不到才穿墙</b>）。
     *
     * <p>三步：</p>
     * <ol>
     *   <li>直线通 → 直接朝主人飞</li>
     *   <li>直线被挡 → 往主人上方逐格试探，找一个「球能直通」的抬头点绕过去
     *       （很贴近忠诚附魔那种「从上方绕回来」的观感）</li>
     *   <li>怎么绕都不通 → 硬飞，交给 {@link #chargeForPhasing()} 按穿墙次数扣耐久</li>
     * </ol>
     */
    private Vec3 chooseReturnDirection(LivingEntity owner, Vec3 toOwner) {
        // 方法体已迁到 BallReturnHelper（作者 2026-12-20，纯搬家）
        return BallReturnHelper.chooseReturnDirection(this, owner, toOwner);
    }

    /**
     * 两点之间有没有方块挡着。沿直线按 {@value #PATH_SAMPLE_STEP} 格采样，
     * 任一点落在有碰撞体积的方块里就算「不通」。
     */
    private boolean isPathClear(Vec3 from, Vec3 to) {
        // 方法体已迁到 BallReturnHelper（作者 2026-12-20，纯搬家）
        return BallReturnHelper.isPathClear(this, from, to);
    }

    /**
     * 穿墙记账 —— 作者指定：<b>每次穿墙消耗一点耐久</b>。
     *
     * <h2>「一次」怎么算</h2>
     * 按<b>连续实心段</b>计，不是按方块格数：
     * <ul>
     *   <li>一堵 1 格厚的实心墙 → 进入实心一次 → <b>扣 1 点</b></li>
     *   <li>一堵 3 格厚、连成一片的实心墙 → 全程都在实心里 → 仍然<b>只扣 1 点</b></li>
     *   <li>3 格厚但中间有空气夹层（实-空-实）→ 空气把它分成两段 → <b>扣 2 点</b></li>
     * </ul>
     * 所以判据是「从空气跨进实心」的那一下。
     *
     * <p>另外路径要<b>采样</b>：球回归时速度上限 {@link #RETURN_MAX_SPEED}（4.0 格/刻），只看落点会把整堵墙漏过去。</p>
     */
    private void chargeForPhasing() {
        // 方法体已迁到 BallReturnHelper（作者 2026-12-20，纯搬家）
        BallReturnHelper.chargeForPhasing(this);
    }

    /**
     * 这颗球造成的伤害<b>归属到投掷者本人</b>（作者指定：来源要是投掷者，不是球本身）。
     *
     * <p>原版的 {@code thrown(球, 投掷者)} 是「投射物伤害源」，来源仍挂在球这个实体上；
     * 换成 {@code playerAttack} / {@code mobAttack} 之后：</p>
     * <ul>
     *   <li>击杀归属正确 —— 算在投掷者头上，而不是「被球砸死」</li>
     *   <li>仇恨归属正确 —— 猪灵记恨的是扔球的人，不是那颗球</li>
     *   <li>各类「玩家击杀」「生物击杀」的判定与成就也才能正常触发</li>
     * </ul>
     */
    /**
     * 本球是否带【穿甲】—— <b>派生伤害的联动开关</b>。
     *
     * <p>【尖啸】之外，本模组还有几条伤害是<b>由球派生出去的东西</b>造成的：
     * 【尖刺】的滴水石锥、【招蜂引蝶】的蜜蜂、【引雷】的雷击。
     * 那些实体自己<b>拿不到「我是哪颗球派生的」</b>（球可能早被回收了），
     * 所以在生成时把这里的结果<b>打标</b>给它们；它们结算伤害时照着选类型。</p>
     *
     * <p>词条是读 {@code profile()} 的，而组合球的 profile 是<b>合成后</b>的 ——
     * 所以「组合球同时带【穿甲】与【尖刺】」时也自动生效，不需要额外接线。</p>
     */
    public boolean piercesArmor() {
        return this.traitFired(TRAIT_PIERCE);
    }

    public DamageSource damageFromOwner() {
        Entity owner = this.getOwner();
        int slot = ProjectileDamageLogic.damageTypeSlot(this.traitFired(TRAIT_PIERCE), this.profile().hasShock(),
                owner instanceof Player, owner instanceof LivingEntity);
        return switch (slot) {
            case 0 -> BallDamageTypes.truePhysical(this.level(), this, owner);
            case 1 -> this.damageSources().source(
                    net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT, this, owner);
            case 2 -> this.damageSources().source(
                    net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK, this, owner);
            case 3 -> this.damageSources().source(
                    net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK, this, owner);
            default -> this.damageSources().thrown(this, null);
        };
    }


    /**
     * 回到主人身边：先结算那一下伤害，再把球放进发射者的背包。
     */
    protected void deliverToOwner(ServerLevel level, LivingEntity owner) {
        // 方法体已迁到 BallReturnHelper（作者 2026-12-20，纯搬家）
        BallReturnHelper.deliverToOwner(this, level, owner);
    }

    /**
     * 【变形】：停在当前位置，把球本身换成方块。
     *
     * <h2>作者 2026-10-07 重新定的规格</h2>
     * <p>耐久耗尽时<b>随机变成组成该球的原材料之一</b>：</p>
     * <ul>
     *   <li>金球 → 金块（只有一种材质）</li>
     *   <li>「木-金-圆石-铁球」→ 木板 / 金块 / 圆石 / 铁块 <b>四者随机之一</b></li>
     * </ul>
     * <p>该位置放不下时（被方块占了 / 超出世界高度），同样<b>随机</b>退化成
     * 对应方块自己的物品形式 —— 不固定掉某一种。</p>
     *
     * <p>候选从 {@link BallMorph} 现算：普通球一种，组合球按组件的来源列表展开。
     * 这里不读 {@code profile.morphBlock()}，因为那个字段只能存一个方块，
     * 它现在的唯一职责是「表示这颗球有变形特质」。</p>
     */
    private void morphIntoBlock(ServerLevel level, Block block) {
        // 真正要变的那一个：从这颗球的全部材质里随机挑（普通球只有一个候选，等于不变）
        Block chosen = BallMorph.randomBlock(this.getItem(), this.getRandom());
        if (chosen == null) {
            chosen = block;   // 兜底：至少别什么都不做
        }

        BlockPos pos = this.blockPosition();
        BlockState target = chosen.defaultBlockState();

        if (level.isInWorldBounds(pos) && level.isLoaded(pos)
                && level.getBlockState(pos).canBeReplaced()
                && com.mcmodworkspace.rotationcraft.Config.allowMorphBlockPlacement()
                && com.mcmodworkspace.rotationcraft.ServerProtectionGuard.canPlaceOrModifyBlock(
                        level, pos, this.getOwner(), false)
                && level.setBlockAndUpdate(pos, target)) {
            // 原地变成方块
            level.playSound(null, pos, target.getSoundType().getPlaceSound(),
                    SoundSource.BLOCKS, 0.8F, 1.2F);
        } else {
            // 放不下（或超出建筑高度）→ 退化成掉落物（掉的就是随机挑中的那一种）
            this.spawnAtLocation(level, new ItemStack(chosen.asItem()), 0.1F);
        }
        this.discard();
    }

    /**
     * 碎裂：材质破坏音 + 粒子 + 按概率掉落材料 + 移除自身。
     *
     * <p>掉落概率与数量由 {@link BallBehavior.BallDrop} 配置 ——
     * 例如圆石球 60% 掉 1–2 个碎石、「雪球？」10% 掉 1 个碎石。</p>
     */
    protected void burst() {
        if (this.level().isClientSide()) {
            return;
        }
        if (this.airburstSilenced) {
            this.discard();
            return;
        }
        this.pendingWisdomOrbitTarget = null;
        this.pendingWisdomOrbitFreeReattack = false;
        this.rollTraitsOnce();

        // ===== 【头皮屑】破碎前拦截：喷射期间不碎；首次触发改为原地喷满 5 秒后再碎 =====
        if (this.isDandruffSpraying() && this.level() instanceof ServerLevel dandruffLevel
                && dandruffLevel.getGameTime() < this.dandruffSprayEndTick) {
            return;
        }
        if (this.level() instanceof ServerLevel stickSmokeLevel
                && this.tryAnchorStickSmoke(stickSmokeLevel, true)) {
            return;
        }
        BallBehavior.BallProfile dandruffProfile = this.profile();
        if (BasaltSmokeManager.shouldStartDandruffSpray(this.dandruffTriggered,
                dandruffProfile.hasFlag(BallBehavior.BallProfile.FLAG_DANDRUFF),
                this.traitFired(TRAIT_DANDRUFF), this.stickSilenced)
                && !this.isPhantomReplay()
                && this.level() instanceof ServerLevel smokeLevel) {
            this.dandruffTriggered = true;
            this.setDandruffSpraying(true);
            this.dandruffPendingBurst = true;
            this.dandruffAnchorPos = this.position();
            this.dandruffSprayEndTick = smokeLevel.getGameTime() + Config.basaltSmokeSprayTicks();
            this.setDeltaMovement(Vec3.ZERO);
            this.setRolling(false);
            this.setNoGravity(true);
            BasaltSmokeManager.startSpray(smokeLevel, this.position(), this, this.getId());
            return;
        }

        // 【尖刺】滴水石球：规格里的「破碎」那一档 —— 碎掉之前最后射一圈锥子。
        // 用球当时的最终速度当基准（速度接近 0 时 shootSpikes 内部会退化成竖直方向）。
        if (this.traitFired(TRAIT_SPIKE)
                && this.level() instanceof ServerLevel spikeLevel) {
            BallExtraTraits.shootSpikes(spikeLevel, this.position(),
                    this.getDeltaMovement(), this.getOwner(), this.piercesArmor());
        }

        BallBehavior.BallProfile profile = this.profile();

        // 【变形】：耐久耗尽不碎裂，而是停在原地变成方块
        // （随机变成自身材质之一；变不了就掉对应的掉落物 —— 见 morphIntoBlock）
        //
        // ⚠️ 多重射击的**附属弹不变形**（作者指定）：附属弹连掉落物都没有，
        //    会变成方块反而更奇怪。所以这里把它排除掉。
        // 【变形】本趟是否生效 —— 由 rollTraitsOnce() 在第一个 tick 掷定
        if (this.traitFired(TRAIT_MORPH)) {
            if (!this.multishotSide
                    && profile.morphBlock() != null
                    && this.level() instanceof ServerLevel serverLevel) {
                this.morphIntoBlock(serverLevel, profile.morphBlock());
                return;
            }
        }

        

        // 破碎音按每个球的音效配置取，音量由配置决定
        BallBehavior.BallSound sound = profile.sound();
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                sound.resolveBreakSound(), SoundSource.NEUTRAL, 0.8F * sound.volume(), 1.2F);

        if (!this.multishotSide && !this.phantomOwned && this.level() instanceof ServerLevel serverLevel) {
            // 掉落：<b>只走</b> {@code BallShatterDrops} —— 从该球自己的工作台配方里
            // 无放回抽原料（作者 2026-12-07 修「双倍掉落」刷资源漏洞）。
            //
            // ⚠️ 曾经这里还叠加跑过 {@code DiamondBallDrops} 与 {@code BallProfile.drops()}，
            //    那是「配方原料」+「逐球写死的概率表」两套一起生效 ——
            //    同一颗球碎了能拿到两份东西，等于刷资源漏洞。现在只保留前者。
            //
            // 组合球：仍按等权重抽一个来源部件，再拿那个来源去抽合成表
            // （作者指定：「各组成的原版掉落物按照相等的权重随机掉落其中一份」）。
            //
            // 多重射击的附属弹<b>不掉落</b> —— 作者指定：附属弹碎裂应该无掉落物。
            Item dropSource = this.comboSourceFor(profile);

            // ===== 主掉落：从合成表无放回抽原料（作者 2026-12-06）=====
            //
            // 概率：抽 2 件 30% / 抽 1 件 20% / 不掉 50%；
            // 无放回抽不同槽位 —— 所以潮汐球（配方里只有一个海洋之心槽位）抽 2 件时
            // 也只可能掉 1 个海洋之心，绝不会凭空多出第二个。
            if (this.traitFired(TRAIT_LOOSE)) {
            BallShatterDrops.roll(serverLevel, dropSource, this.random, this.position(), this);
        }

        }

        BallLightManager.clearForEntity(this);
        this.level().broadcastEntityEvent(this, (byte) 3);
        this.discard();
    }


    /**
     * 这一颗球碎裂时，掉落表按<b>哪个来源球</b>算。
     *
     * <p>普通球就是它自己；组合球是从它的组成里<b>等权重随机抽一个</b>
     * （作者指定：「各组成的原版掉落物按照相等的权重随机掉落其中一份」）。</p>
     *
     * <p>抽签只做一次、结果给调用方复用 —— 否则「先问掉落表、再问是不是钻石球」
     * 会抽两次，两次抽到的可能不是同一个来源，掉落就对不上了。</p>
     *
     * @return 来源球物品；组合球没有任何来源时返回 {@code null}
     */
    private Item comboSourceFor(BallBehavior.BallProfile profile) {
        if (this.getItem().getItem() != ModItems.COMBO_BALL.get()) {
            return this.getItem().getItem();
        }
        List<Integer> indexes = BallFragments.parseIndexes(
                this.getItem().getOrDefault(ModComponents.COMBO_SOURCES.get(), ""));
        if (indexes.isEmpty()) {
            return null;
        }
        int pick = indexes.get(this.random.nextInt(indexes.size()));
        List<Item> sources = BallFragments.sources();
        if (pick < 0 || pick >= sources.size()) {
            return null;
        }
        return sources.get(pick);
    }

    // ===== 隐藏血量 + 【导电】免雷 / 【透镜】免火（作者 2026-12-08）=====

    /**
     * <b>【导电】此刻是否"激活"</b> —— 只有激活的导电球才免疫雷电。
     *
     * <p>与 {@code BallConduction} 同口径：{@code tickCount == 0} 时词条还没掷骰，
     * 按激活处理（避免出手第一刻被雷劈时反而挨伤）。</p>
     */
    private boolean hasActiveConduction() {
        return this.profile().conduction()
                && (this.tickCount == 0 || this.traitFired(TRAIT_CONDUCTION));
    }

    /**
     * <b>【透镜】此刻是否"激活"</b> —— 只有激活的透镜球才免疫火焰。
     *
     * <p>客户端也走这条（客户端不跑掷骰，但 {@code profile} 本身够用）。</p>
     */
    private boolean hasActiveLens() {
        return this.profile().hasFlag(BallBehavior.BallProfile.FLAG_LENS)
                && (this.level().isClientSide() || this.tickCount == 0 || this.traitFired(TRAIT_LENS));
    }

    /**
     * 客户端侧的受击反馈。
     *
     * <p>原版 {@code Entity.hurtClient} 默认返回 false，于是左键打球在客户端**完全没有反馈**
     * （没有红闪、没有音效）。这里对非锤头球放行，让它按原版那套走。</p>
     *    @Override
    public boolean shouldBeSaved() {
        if (this.phantomOwned || this.isPhantomReplay() || this.multishotSide
                || this.getTags().contains("rc_phantom_split")) {
            return false;
        }
        return super.shouldBeSaved();
    }
/
    @Override
        public boolean hurtClient(net.minecraft.world.damagesource.DamageSource source) {
        if (this.phantomOwned || this.isPhantomReplay() || this.multishotSide
                || com.mcmodworkspace.rotationcraft.TimeInvertManager.isActiveInvertBall(this.getUUID())) {
            return false;
        }
        if (this instanceof FlailHeadEntity) {
            return super.hurtClient(source);
        }
        return !this.isInvulnerableToBase(source);
    }

    /**
     * 服务端受击 —— <b>实体状态球的隐藏血量就在这里扣</b>。
     *
     * <p>规矩（作者 2026-12-08 指定）：</p>
     * <ul>
     *   <li><b>不看伤害多少，单次严格只扣 1 点</b> —— 拿钻石剑砍和空手敲，对球来说一样；</li>
     *   <li>受击后有 {@value #HIDDEN_HP_HURT_GAP} 刻冷却，所以站在火里不会一秒烧没；</li>
     *   <li><b>不可恢复</b>：活着的时候绝不回血；</li>
     *   <li>扣到 0 → <b>变回掉落物</b>，<b>不碎裂</b>（不触发 {@code BallShatterDrops}）、<b>不变形</b>。</li>
     * </ul>
     *
     * <p>⚠️ <b>流星锤头完全不参与</b>：它的耐久走自己那套，被砍不该掉血。</p>
     */
    @Override
        public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (this.phantomOwned || this.isPhantomReplay() || this.multishotSide
                || com.mcmodworkspace.rotationcraft.TimeInvertManager.isActiveInvertBall(this.getUUID())) {
            return false;
        }
        if (this instanceof FlailHeadEntity) {
            return false;
        }
        if (!this.isAlive() || this.isRemoved() || this.isInvulnerableToBase(source) || amount <= 0.0F) {
            return false;
        }

        // ---- 【导电】免疫雷电（作者 2026-12-08）----
        // 闪电对球本来就会造成 5 点伤害 + 8 秒着火，导电球显然不该被雷劈伤。
        // 注意：被雷劈时那次「扣 1 点球耐久」是 BallConduction.onEntityJoin 干的，照常生效。
        if (this.hasActiveConduction()
                && (source.is(DamageTypeTags.IS_LIGHTNING)
                        || source.is(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT))) {
            return false;
        }
        // ---- 【透镜】免疫火焰（作者 2026-12-08）----
        if (this.hasActiveLens() && source.is(DamageTypeTags.IS_FIRE)) {
            return false;
        }
        if (this.profile().hasHeatResistant() && source.is(DamageTypeTags.IS_FIRE)) {
            return false;
        }

        if (this.hiddenHpHurtCooldown > 0) {
            return false;
        }
        if (this.hiddenHp < 0) {
            this.hiddenHp = Config.ballHiddenMaxHp();
        }

        // ---- 扣血：**无论伤害大小，一次只扣 1 点** ----
        this.hiddenHp = Math.max(0, this.hiddenHp - 1);
        this.hiddenHpHurtCooldown = HIDDEN_HP_HURT_GAP;
        this.markHurt();

        // ---- 左键 / 武器攻击的微小推力 ----
        Entity attacker = source.getEntity();
        if (attacker != null && this.hiddenHp > 0) {
            Vec3 push = this.hitPushDirection(attacker);
            double strength = Config.ballHitPushStrength();
            this.setDeltaMovement(
                    this.getDeltaMovement().x + push.x * strength,
                    this.getDeltaMovement().y + 0.08D,
                    this.getDeltaMovement().z + push.z * strength);
            if (this.isSettled()) {
                this.setSettled(false);   // 静止的球被打一下就滚起来
            }
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 0.4F, 1.8F);
        }

        // ---- 血量归零：变回掉落物（不是碎裂！）----
        if (this.hiddenHp <= 0) {
            if (this.ensureMinimumThrowDurabilityCost()) {
                return true;
            }
            ItemStack drop = this.getItem().copyWithCount(1);
            // 保留真实剩余耐久 —— 否则「打成掉落物再捡起来」等于白刷满耐久
            BallItem.applyToughness(drop, this.getToughness());
            this.spawnAtLocation(level, drop, 0.1F);
            // ⚠️ 走 discard 而不是碎裂路径：**不触发 BallShatterDrops、不触发【变形】**
            this.discard();
        }
        return true;
    }

    /**
     * 攻击者 → 球心的<b>水平</b>单位向量；两者几乎重合时退回攻击者的视线水平方向。
     *
     * <p>为什么不能用「球心 → 攻击者」：那样球会被**推向攻击者**，看起来像被吸过去。</p>
     */
    private Vec3 hitPushDirection(Entity attacker) {
        Vec3 away = new Vec3(this.getX() - attacker.getX(), 0.0D, this.getZ() - attacker.getZ());
        if (away.lengthSqr() < 1.0E-4D) {
            Vec3 look = attacker.getLookAngle();
            away = new Vec3(look.x, 0.0D, look.z);
            if (away.lengthSqr() < 1.0E-4D) {
                return Vec3.ZERO;
            }
        }
        return away.normalize();
    }

    /**
     * 【透镜】的火焰免疫 —— 覆写它之后，球在火 / 岩浆 / 烫脚方块里既不受伤也不显示着火动画。
     */
    @Override
    public boolean fireImmune() {
        return this.hasActiveLens() || this.profile().hasHeatResistant() || super.fireImmune();
    }

    /**
     * 被闪电劈中 —— 【导电】激活的球直接免掉。
     *
     * <p>原版 {@code Entity.thunderHit} 会给 5 点伤害 + 8 秒着火。导电球是「避雷针」，
     * 被劈本来就该只是把雷引过来，不该自己挨伤。</p>
     */
    @Override
    public void thunderHit(ServerLevel level, net.minecraft.world.entity.LightningBolt lightning) {
        if (this.hasActiveConduction()) {
            return;
        }
        super.thunderHit(level, lightning);
    }
}