package com.mcmodworkspace.rotationcraft.entity;

import com.mcmodworkspace.rotationcraft.BallAmmo;
import com.mcmodworkspace.rotationcraft.BallBehavior;
import com.mcmodworkspace.rotationcraft.GhostBlockManager;
import com.mcmodworkspace.rotationcraft.TimeInvertLogic;
import com.mcmodworkspace.rotationcraft.TimeRecordBuffer;
import com.mcmodworkspace.rotationcraft.TimeInvertManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * <b>时空虚影</b>（作者 2026-12-18，1.2.3.58 改为「完整顺流帧列表 + 单向游标 + 到头停驻」模型）。
 *
 * <p>{@code frames} 始终按录制时间 旧→新 排列。红虚影倒放、蓝虚影倒放；退出逆流时红虚影
 * 调 {@link #switchToForward()} 改成正放。到头一律原地停驻（{@link #isHoldingAtEnd()}），
 * 由 {@code TimeInvertManager} 按 {@code sessionId} 统一判定同步消散。</p>
 *
 * <p>弹射物：每刻按当前帧绝对刻 {@code recordTick} 在 {@code projectiles} 中查找该刻位置，
 * 在真实弹射物所在位置分裂出虚影球/箭，并沿原轨迹逐刻回放（不再沿速度反方向乱射）。</p>
 */
public class TimePhantomEntity extends Entity {

    private static final EntityDataAccessor<Boolean> IS_RED =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> OWNER =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<ItemStack> MAIN_HAND =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> OFF_HAND =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Byte> POSE_FLAGS =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> SWING_TICK =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BODY_YAW =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEAD_YAW =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SWING_PROGRESS =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> USE_TICKS =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> HEAD_ITEM =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> CHEST_ITEM =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> LEGS_ITEM =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> FEET_ITEM =
            SynchedEntityData.defineId(TimePhantomEntity.class, EntityDataSerializers.ITEM_STACK);

    private final List<TimeRecordBuffer.Frame> frames = new ArrayList<>();
    private final List<TimeRecordBuffer.Action> actions = new ArrayList<>();
    private final List<TimeRecordBuffer.RecordedProjectile> projectiles = new ArrayList<>();
    private final Map<TimeRecordBuffer.RecordedProjectile, Entity> activeSplitProjectiles = new HashMap<>();
    private final Map<UUID, it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap> activeArrowHitCooldowns = new HashMap<>();
    private int currentFrameIdx = 0;
    private int playDir = -1;
    private boolean holdingAtEnd = false;
    private UUID ownerId;
    private UUID sessionId;

    /** 服务端：动作触发的挥手剩余刻数 */
    private int actionSwingRemaining = 0;

    // 客户端平滑动画字段
    private float clientWalkPos;
    private float clientPrevWalkPos;
    private float clientWalkSpeed;
    private float clientPrevWalkSpeed;
    private float clientBodyYaw;
    private float clientPrevBodyYaw;
    private float clientHeadYaw;
    private float clientPrevHeadYaw;
    private float clientSwing;
    private float clientPrevSwing;
    private float clientSwim;
    private float clientPrevSwim;
    private boolean clientAnimInitialized;

    public TimePhantomEntity(EntityType<? extends TimePhantomEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setGlowingTag(true);
    }

    public void initSnapshot(UUID ownerId, UUID sessionId, List<TimeRecordBuffer.Frame> framesOldestFirst,
                             List<TimeRecordBuffer.Action> actions,
                             List<TimeRecordBuffer.RecordedProjectile> projectiles, boolean red) {
        this.ownerId = ownerId;
        this.sessionId = sessionId;
        this.frames.clear();
        this.frames.addAll(framesOldestFirst);
        this.actions.clear();
        this.actions.addAll(actions);
        this.projectiles.clear();
        if (projectiles != null) {
            this.projectiles.addAll(projectiles);
        }
        this.playDir = -1;
        this.currentFrameIdx = framesOldestFirst.isEmpty() ? 0 : framesOldestFirst.size() - 1;
        this.holdingAtEnd = false;
        this.entityData.set(IS_RED, red);
        this.entityData.set(OWNER, ownerId == null ? "" : ownerId.toString());
        this.setGlowingTag(true);
        if (!framesOldestFirst.isEmpty()) {
            TimeRecordBuffer.Frame f = framesOldestFirst.get(this.currentFrameIdx);
            this.setPos(f.x, f.y, f.z);
            this.setYRot(f.yaw);
            this.setXRot(f.pitch);
            this.yRotO = f.yaw;
            this.xRotO = f.pitch;
            applySyncedFrame(f);
        }
    }

    private void applySyncedFrame(TimeRecordBuffer.Frame f) {
        this.entityData.set(MAIN_HAND, f.mainHand.copy());
        this.entityData.set(OFF_HAND, f.offHand.copy());
        this.entityData.set(BODY_YAW, f.bodyYaw);
        this.entityData.set(HEAD_YAW, f.headYaw);
        this.entityData.set(USE_TICKS, f.useTicks);
        this.setInvisible(f.invisible);
        this.setSharedFlagOnFire(f.onFire);
        this.entityData.set(HEAD_ITEM, f.head.copy());
        this.entityData.set(CHEST_ITEM, f.chest.copy());
        this.entityData.set(LEGS_ITEM, f.legs.copy());
        this.entityData.set(FEET_ITEM, f.feet.copy());
        int flags = 0;
        if (f.crouching) {
            flags |= 1;
        }
        if (f.sprinting) {
            flags |= 2;
        }
        if (f.fallFlying) {
            flags |= 4;
        }
        if (f.swimming) {
            flags |= 8;
        }
        if (f.usingItem) {
            flags |= 16;
        }
        if (f.useOffhand) {
            flags |= 32;
        }
        if (f.swingOffhand) {
            flags |= 64;
        }
        if (this.playDir < 0) {
            flags |= 128;
        }
        this.entityData.set(POSE_FLAGS, (byte) flags);
        float sw = Math.max(f.swingProgress,
                TimeInvertLogic.phantomActionSwingProgress(this.actionSwingRemaining, 6));
        this.entityData.set(SWING_PROGRESS, Math.max(0.0F, Math.min(1.0F, sw)));
    }

    public boolean isRed() {
        return this.entityData.get(IS_RED);
    }

    @Override
    public int getTeamColor() {
        return this.isRed() ? 0xFFFF2424 : 0xFF249CFF;
    }

    public UUID getOwnerId() {
        if (ownerId != null) {
            return ownerId;
        }
        String s = this.entityData.get(OWNER);
        if (s == null || s.isEmpty()) {
            return null;
        }
        try {
            ownerId = UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            ownerId = null;
        }
        return ownerId;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public boolean isHoldingAtEnd() {
        return holdingAtEnd;
    }

    public boolean isReversePlaying() {
        return this.playDir < 0;
    }

    public ItemStack getMainHandSynced() {
        return this.entityData.get(MAIN_HAND);
    }

    public ItemStack getOffHandSynced() {
        return this.entityData.get(OFF_HAND);
    }

    public ItemStack getHeadSynced() {
        return this.entityData.get(HEAD_ITEM);
    }

    public ItemStack getChestSynced() {
        return this.entityData.get(CHEST_ITEM);
    }

    public ItemStack getLegsSynced() {
        return this.entityData.get(LEGS_ITEM);
    }

    public ItemStack getFeetSynced() {
        return this.entityData.get(FEET_ITEM);
    }

    public byte getPoseFlagsSynced() {
        return this.entityData.get(POSE_FLAGS);
    }

    public int getSwingTick() {
        return this.entityData.get(SWING_TICK);
    }

    public int getUseTicksSynced() {
        return this.entityData.get(USE_TICKS);
    }

    public float getPrevBodyYaw() {
        return this.clientPrevBodyYaw;
    }

    public float getCurBodyYaw() {
        return this.clientBodyYaw;
    }

    public float getPrevHeadYaw() {
        return this.clientPrevHeadYaw;
    }

    public float getCurHeadYaw() {
        return this.clientHeadYaw;
    }

    public float getPrevWalkPos() {
        return this.clientPrevWalkPos;
    }

    public float getCurWalkPos() {
        return this.clientWalkPos;
    }

    public float getPrevWalkSpeed() {
        return this.clientPrevWalkSpeed;
    }

    public float getCurWalkSpeed() {
        return this.clientWalkSpeed;
    }

    public float getPrevSwingProgress() {
        return this.clientPrevSwing;
    }

    public float getCurSwingProgress() {
        return this.clientSwing;
    }

    public float getPrevSwimAmount() {
        return this.clientPrevSwim;
    }

    public float getCurSwimAmount() {
        return this.clientSwim;
    }

    /**
     * 切换到正向播放：从当前游标处逐帧向 {@code frames.size()-1} 回放。
     * 无论当前是倒放中途还是已停驻在尽头，都按此规则处理。
     */
    public void switchToForward() {
        this.playDir = 1;
        this.holdingAtEnd = false;
        this.activeArrowHitCooldowns.clear();
        for (Entity e : this.activeSplitProjectiles.values()) {
            if (e instanceof BallPhysicsCore ball) {
                ball.resetPhantomReplayState();
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(IS_RED, false);
        builder.define(OWNER, "");
        builder.define(MAIN_HAND, ItemStack.EMPTY);
        builder.define(OFF_HAND, ItemStack.EMPTY);
        builder.define(POSE_FLAGS, (byte) 0);
        builder.define(SWING_TICK, 0);
        builder.define(BODY_YAW, 0.0F);
        builder.define(HEAD_YAW, 0.0F);
        builder.define(SWING_PROGRESS, 0.0F);
        builder.define(USE_TICKS, 0);
        builder.define(HEAD_ITEM, ItemStack.EMPTY);
        builder.define(CHEST_ITEM, ItemStack.EMPTY);
        builder.define(LEGS_ITEM, ItemStack.EMPTY);
        builder.define(FEET_ITEM, ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            clientTickAnim();
            return;
        }
        TimeInvertManager.runInPhantomReplay(this::tickServer);
    }

    private void tickServer() {
        if (this.frames.isEmpty()) {
            this.discard();
            return;
        }
        if (this.holdingAtEnd) {
            // 已到当前方向尽头：原地定格停驻，等同一 session 的虚影一起消散
            this.entityData.set(SWING_PROGRESS, 0.0F);
            return;
        }
        int idx = Math.max(0, Math.min(this.frames.size() - 1, this.currentFrameIdx));
        TimeRecordBuffer.Frame f = this.frames.get(idx);

        // 1) 应用当前帧姿势
        this.setPos(f.x, f.y, f.z);
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
        this.setYRot(f.yaw);
        this.setXRot(f.pitch);
        if (this.level() instanceof ServerLevel serverLevel) {
            // 2) 触发本帧绝对刻上的动作（先结算伤害，再同步动画）
            java.util.Set<UUID> meleeHitThisTick = new java.util.HashSet<>();
            for (TimeRecordBuffer.Action a : this.actions) {
                if (a.recordTick == f.recordTick) {
                    applyAction(serverLevel, a, meleeHitThisTick);
                }
            }
            // 3) 弹射物分裂 / 沿录制的精确轨迹逐刻回放
            processProjectiles(serverLevel, f.recordTick);
        }
        applySyncedFrame(f);

        // 4) 游标单向推进（到头 → 停驻，不循环、不提前自毁）
        int[] step = TimeInvertLogic.advancePhantom(this.currentFrameIdx, this.playDir, this.frames.size());
        this.currentFrameIdx = step[0];
        if (step[1] == 1) {
            this.holdingAtEnd = true;
            this.setDeltaMovement(Vec3.ZERO);
        } else {
            TimeRecordBuffer.Frame nf = this.frames.get(this.currentFrameIdx);
            this.setDeltaMovement(nf.vx, nf.vy, nf.vz);
        }
        if (this.actionSwingRemaining > 0) {
            this.actionSwingRemaining--;
        }
    }

    private void clientTickAnim() {
        this.clientPrevWalkPos = this.clientWalkPos;
        this.clientPrevWalkSpeed = this.clientWalkSpeed;
        this.clientPrevBodyYaw = this.clientBodyYaw;
        this.clientPrevHeadYaw = this.clientHeadYaw;
        this.clientPrevSwing = this.clientSwing;
        this.clientPrevSwim = this.clientSwim;

        float bodyYaw = this.entityData.get(BODY_YAW);
        float headYaw = this.entityData.get(HEAD_YAW);
        if (!this.clientAnimInitialized) {
            this.clientBodyYaw = bodyYaw;
            this.clientHeadYaw = headYaw;
            this.clientPrevBodyYaw = bodyYaw;
            this.clientPrevHeadYaw = headYaw;
            this.clientAnimInitialized = true;
        }
        this.clientBodyYaw += Mth.wrapDegrees(bodyYaw - this.clientBodyYaw) * 0.5F;
        this.clientHeadYaw += Mth.wrapDegrees(headYaw - this.clientHeadYaw) * 0.5F;
        double dist = Math.hypot(this.getX() - this.xo, this.getZ() - this.zo);
        float targetSpeed = TimeInvertLogic.phantomWalkSpeed(dist);
        this.clientWalkSpeed += (targetSpeed - this.clientWalkSpeed) * 0.5F;
        boolean reverse = (this.entityData.get(POSE_FLAGS) & 0x80) != 0;
        this.clientWalkPos += (reverse ? -1.0F : 1.0F) * this.clientWalkSpeed * 0.75F;
        float targetSwing = this.entityData.get(SWING_PROGRESS);
        this.clientSwing += (targetSwing - this.clientSwing) * 0.5F;
        boolean swimming = (this.entityData.get(POSE_FLAGS) & 8) != 0;
        float targetSwim = swimming ? 1.0F : 0.0F;
        this.clientSwim += (targetSwim - this.clientSwim) * 0.25F;
    }

    private void applyAction(ServerLevel level, TimeRecordBuffer.Action a, java.util.Set<UUID> meleeHitThisTick) {
        if (a == null) {
            return;
        }
        this.actionSwingRemaining = 6;
        if (a.kind == TimeRecordBuffer.Action.KIND_INDIRECT_DAMAGE) {
            doIndirectDamage(level, a, meleeHitThisTick);
            return;
        }
        if (a.kind == TimeRecordBuffer.Action.KIND_ATTACK) {
            this.entityData.set(SWING_TICK, this.tickCount);
            doAttack(level, a, meleeHitThisTick);
            return;
        }
        if (a.kind == TimeRecordBuffer.Action.KIND_THROW) {
            // 弹射物改由 processProjectiles 按精确轨迹驱动，这里只挥手
            this.entityData.set(SWING_TICK, this.tickCount);
            return;
        }
        if (a.pos == null) {
            return;
        }
        BlockPos pos = a.pos;
        if (a.kind == TimeRecordBuffer.Action.KIND_BREAK
                || a.kind == TimeRecordBuffer.Action.KIND_PLACE) {
            this.entityData.set(SWING_TICK, this.tickCount);
            boolean placeGhost = TimeInvertLogic.blockReplayShouldPlaceGhost(
                    a.kind == TimeRecordBuffer.Action.KIND_BREAK, this.playDir < 0);
            if (placeGhost) {
                if (a.state != null) {
                    GhostBlockManager.placeGhost(level, pos, a.state);
                }
            } else {
                GhostBlockManager.replayBreak(level, pos);
            }
        }
    }

    private void doAttack(ServerLevel level, TimeRecordBuffer.Action a, java.util.Set<UUID> meleeHitThisTick) {
        ServerPlayer owner = this.ownerId == null ? null
                : level.getServer().getPlayerList().getPlayer(this.ownerId);
        int kind = a.damageKind;
        DamageSource src;
        if (a.damageTypeHolder != null) {
            src = new DamageSource(a.damageTypeHolder, this, owner != null ? owner : this);
        } else if (kind == TimeInvertLogic.DMG_SPEAR) {
            src = level.damageSources().source(DamageTypes.SPEAR, this, owner != null ? owner : this);
        } else if (kind == TimeInvertLogic.DMG_MACE_SMASH) {
            src = level.damageSources().source(DamageTypes.MACE_SMASH, this, owner != null ? owner : this);
        } else {
            src = level.damageSources().source(DamageTypes.PLAYER_ATTACK, this, owner != null ? owner : this);
        }
        double reach = Math.max(3.0D, a.reach);
        float dmg = TimeInvertLogic.phantomMeleeDamage(a.damage, 1.0F);
        AABB searchBox = this.getBoundingBox().inflate(reach + 1.5D)
                .minmax(new AABB(a.x, a.y, a.z, a.x, a.y, a.z).inflate(1.5D));
        Vec3 eye = this.getEyePosition();
        Vec3 look = this.getLookAngle();
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, searchBox,
                e -> BallPhysicsCore.isValidPhantomTarget(e, owner)
                        && (meleeHitThisTick == null || !meleeHitThisTick.contains(e.getUUID())))) {
            if (a.targetEntityId != null && e.getUUID().equals(a.targetEntityId)) {
                best = e;
                bestScore = -1.0D;
                break;
            }
            double eyeDistSq = e.getBoundingBox().distanceToSqr(eye);
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dot = to.lengthSqr() < 1.0E-4D ? 1.0D : to.normalize().dot(look);
            double recDistSq = e.getBoundingBox().getCenter().distanceToSqr(a.x, a.y, a.z);
            if (!TimeInvertLogic.phantomMeleeHitsTarget(eyeDistSq, reach, dot, recDistSq)) {
                continue;
            }
            double score = eyeDistSq - dot * 2.0D;
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        if (best == null) {
            return;
        }
        Vec3 preVel = best.getDeltaMovement();
        boolean hurt = com.mcmodworkspace.rotationcraft.PhantomIFrameTracker
                .hurtWithIndependentIFrames(level, best, this.getUUID(), src, dmg);
        if (!hurt) {
            return;
        }
        if (meleeHitThisTick != null) {
            meleeHitThisTick.add(best.getUUID());
        }
        float kb = a.sprintingAttack ? 1.0F : 0.4F;
        if (!a.stack.isEmpty()) {
            kb = Math.max(0.4F, EnchantmentHelper.modifyKnockback(level, a.stack, best, src, kb));
        }
        if (this.playDir < 0) {
            best.setDeltaMovement(preVel);
            best.knockback(Math.max(0.4D, kb * 0.5D),
                    best.getX() - this.getX(), best.getZ() - this.getZ(), src, 0.0F);
            best.syncVelocity = true;
        } else {
            best.knockback(kb * 0.5D, this.getX() - best.getX(),
                    this.getZ() - best.getZ(), src, 0.0F);
        }
        if (!a.stack.isEmpty()) {
            EnchantmentHelper.doPostAttackEffectsWithItemSource(level, best, src, a.stack);
        }
        if (kind == TimeInvertLogic.DMG_SPEAR) {
            level.playSound(null, best.getX(), best.getY(), best.getZ(),
                    SoundEvents.SPEAR_HIT.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        } else if (kind == TimeInvertLogic.DMG_MACE_SMASH) {
            level.playSound(null, best.getX(), best.getY(), best.getZ(),
                    best.onGround() ? SoundEvents.MACE_SMASH_GROUND : SoundEvents.MACE_SMASH_GROUND_HEAVY,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
        } else {
            level.playSound(null, best.getX(), best.getY(), best.getZ(),
                    a.critical ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        if (a.critical) {
            level.sendParticles(ParticleTypes.CRIT, best.getX(),
                    best.getY() + best.getBbHeight() * 0.5D, best.getZ(),
                    10, 0.3D, 0.3D, 0.3D, 0.1D);
        }
    }
    private void doIndirectDamage(ServerLevel level, TimeRecordBuffer.Action a, java.util.Set<UUID> hitThisTick) {
        ServerPlayer owner = this.ownerId == null ? null
                : level.getServer().getPlayerList().getPlayer(this.ownerId);
        LivingEntity target = null;
        if (a.targetEntityId != null) {
            Entity e = level.getEntity(a.targetEntityId);
            if (e instanceof LivingEntity le && BallPhysicsCore.isValidPhantomTarget(le, owner)) {
                target = le;
            }
        }
        if (target == null) {
            AABB box = new AABB(a.x, a.y, a.z, a.x, a.y, a.z).inflate(3.0D);
            double bestD = Double.MAX_VALUE;
            for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> BallPhysicsCore.isValidPhantomTarget(e, owner))) {
                double d = le.position().distanceToSqr(a.x, a.y, a.z);
                if (d < bestD) {
                    bestD = d;
                    target = le;
                }
            }
        }
        if (target == null) {
            return;
        }
        if (owner != null && target.getUUID().equals(owner.getUUID())) {
            return;
        }
        if (hitThisTick != null && !hitThisTick.add(target.getUUID())) {
            return;
        }
        DamageSource src = a.damageTypeHolder != null
                ? new DamageSource(a.damageTypeHolder, this, owner != null ? owner : this)
                : level.damageSources().generic();
        float dmg = TimeInvertLogic.phantomMeleeDamage(a.damage, 1.0F);
        Vec3 preVel = target.getDeltaMovement();
        boolean hurt = com.mcmodworkspace.rotationcraft.PhantomIFrameTracker
                .hurtWithIndependentIFrames(level, target, com.mcmodworkspace.rotationcraft.PhantomIFrameTracker.deriveSubChannel(this.getUUID(), "indirect"), src, dmg);
        if (!hurt) {
            return;
        }
        if (this.playDir < 0) {
            target.setDeltaMovement(preVel);
            target.knockback(0.3D, target.getX() - this.getX(), target.getZ() - this.getZ(), src, 0.0F);
            target.syncVelocity = true;
        }
    }

    // ============================================================
    //  弹射物：分裂虚影 + 沿录制精确轨迹回放
    // ============================================================

    private void processProjectiles(ServerLevel level, int curTick) {
        for (TimeRecordBuffer.RecordedProjectile p : this.projectiles) {
            int idx = TimeInvertLogic.projectileIndex(curTick, p.startRecordTick, p.endRecordTick);
            Entity active = this.activeSplitProjectiles.get(p);
            if (idx >= 0) {
                if (idx >= p.positions.size()) {
                    continue;
                }
                double[] pos = p.positions.get(idx);
                Vec3 target = new Vec3(pos[0], pos[1], pos[2]);
                boolean first = active == null;
                if (first) {
                    active = spawnSplitProjectile(level, p, target);
                    if (active != null) {
                        this.activeSplitProjectiles.put(p, active);
                    }
                }
                if (active == null) {
                    continue;
                }
                List<TimeRecordBuffer.RecordedProjectile.RecordedHit> tickHits = new java.util.ArrayList<>();
                List<TimeRecordBuffer.RecordedProjectile.RecordedImpact> tickImpacts = new java.util.ArrayList<>();
                boolean includeTail = first && this.playDir < 0 && curTick == p.endRecordTick;
                for (TimeRecordBuffer.RecordedProjectile.RecordedHit h : p.hitEvents) {
                    if (h.recordTick == curTick || (includeTail && h.recordTick >= curTick)) {
                        tickHits.add(h);
                    }
                }
                for (TimeRecordBuffer.RecordedProjectile.RecordedImpact im : p.impacts) {
                    if (im.recordTick == curTick || (includeTail && im.recordTick >= curTick)) {
                        tickImpacts.add(im);
                    }
                }
                boolean endpoint = curTick == p.endRecordTick;
                if (active instanceof BallPhysicsCore ball) {
                    ball.stepPhantomReplay(level, target, this.playDir < 0, first, tickHits, tickImpacts, endpoint);
                } else if (active instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow) {
                    stepPhantomArrow(level, arrow, p, curTick, target, this.playDir < 0, first, tickHits, tickImpacts);
                } else {
                    stepPhantomGenericProjectile(level, active, p, curTick, target,
                            this.playDir < 0, first, tickHits, tickImpacts);
                }
            } else if (active != null) {
                if (curTick < p.startRecordTick) {
                    this.entityData.set(SWING_TICK, this.tickCount);
                    this.actionSwingRemaining = 6;
                }
                UUID arrowId = active.getUUID();
                active.discard();
                this.activeSplitProjectiles.remove(p);
                this.activeArrowHitCooldowns.remove(arrowId);
            }
        }
    }
    private Entity spawnSplitProjectile(ServerLevel level, TimeRecordBuffer.RecordedProjectile p, Vec3 pos) {
        ServerPlayer owner = this.ownerId == null ? null
                : level.getServer().getPlayerList().getPlayer(this.ownerId);
        int kind = p.projKind;
        boolean isBall = kind == TimeRecordBuffer.RecordedProjectile.PROJ_BALL
                || (p.stack != null && !p.stack.isEmpty() && BallAmmo.isBall(p.stack));
        if (isBall) {
            if (owner == null) {
                return null;
            }
            BallBehavior.BallProfile profile = BallBehavior.profileFor(p.stack);
            BallProjectile ball = new BallProjectile(level, owner, p.stack.copyWithCount(1));
            ball.setPhantomOwned(true);
            ball.setPhantomReplay(true);
            ball.setDamage(p.baseDamage > 0.0F ? p.baseDamage : profile.damage());
            ball.setWeight(profile.weight());
            ball.setBounce(profile.bounce());
            ball.setToughness(profile.toughness());
            int pierce = profile.penetration();
            if (pierce > 0) {
                ball.setPierceLevel(pierce);
            }
            ball.setPhantomFallbackSpeed(p.peakSpeed > 0.05D ? p.peakSpeed : profile.physicalVelocity());
            if (p.firedTraits != 0) {
                ball.copyFiredTraitsFrom(p.firedTraits);
            }
            if (p.peakHeat > 0.0F) {
                ball.setHeatValue(p.peakHeat);
            }
            ball.resetPhantomReplayState();
            ball.setPhantomRecordedHitCount(p.hitEvents.size());
            ball.addTag("rc_phantom_proj"); ball.addTag("rc_phantom_split");
            ball.noPhysics = true;
            ball.setNoGravity(true);
            ball.setPos(pos.x, pos.y, pos.z);
            ball.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(ball);
            return ball;
        }
        if (kind == TimeRecordBuffer.RecordedProjectile.PROJ_ARROW || p.isArrow) {
            ItemStack arrowStack = p.stack.isEmpty()
                    ? new ItemStack(net.minecraft.world.item.Items.ARROW) : p.stack.copyWithCount(1);
            net.minecraft.world.entity.projectile.arrow.Arrow arrow = owner != null
                    ? new net.minecraft.world.entity.projectile.arrow.Arrow(level, owner, arrowStack, null)
                    : new net.minecraft.world.entity.projectile.arrow.Arrow(level, pos.x, pos.y, pos.z, arrowStack, null);
            arrow.addTag("rc_phantom_arrow");
            arrow.addTag("rc_phantom_proj"); arrow.addTag("rc_phantom_split");
            arrow.noPhysics = true;
            arrow.setNoGravity(true);
            arrow.pickup = net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup.DISALLOWED;
            arrow.setPos(pos.x, pos.y, pos.z);
            arrow.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(arrow);
            return arrow;
        }
        // 通用弹射物（药水 / 风弹 / 雪球 / 烟花 / 第三方模组弹射物）用 ItemDisplay 作稳定展示载体
        // （原版 Snowball.tick() 碰撞后会提前 discard，导致虚影半途丢失展示）
        net.minecraft.world.entity.Display.ItemDisplay carrier =
                new net.minecraft.world.entity.Display.ItemDisplay(
                        net.minecraft.world.entity.EntityTypes.ITEM_DISPLAY, level);
        ItemStack shown;
        if (p.stack != null && !p.stack.isEmpty()) {
            shown = p.stack.copyWithCount(1);
        } else if (kind == TimeRecordBuffer.RecordedProjectile.PROJ_WIND_CHARGE) {
            shown = new ItemStack(net.minecraft.world.item.Items.WIND_CHARGE);
        } else if (kind == TimeRecordBuffer.RecordedProjectile.PROJ_POTION) {
            shown = new ItemStack(net.minecraft.world.item.Items.SPLASH_POTION);
        } else {
            shown = new ItemStack(net.minecraft.world.item.Items.SNOWBALL);
        }
        net.minecraft.world.entity.SlotAccess slot = carrier.getSlot(0);
        if (slot != null) {
            slot.set(shown);
        }
        // 严禁加 MobBallDisplay.TAG（避免被怪物头顶展示清理逻辑误删），只加虚影标签
        carrier.addTag("rc_phantom_proj"); carrier.addTag("rc_phantom_split");
        carrier.setTransformation(new com.mojang.math.Transformation(
                null, null, new org.joml.Vector3f(0.65F, 0.65F, 0.65F), null));
        carrier.setGlowingTag(true);
        carrier.setPos(pos.x, pos.y, pos.z);
        level.addFreshEntity(carrier);
        return carrier;
    }

    private void stepPhantomArrow(ServerLevel level, net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow,
                                  TimeRecordBuffer.RecordedProjectile p, int curTick, Vec3 nextPos,
                                  boolean backstab, boolean allowZeroStepHit,
                                  List<TimeRecordBuffer.RecordedProjectile.RecordedHit> tickHits,
                                  List<TimeRecordBuffer.RecordedProjectile.RecordedImpact> tickImpacts) {
        Vec3 prevPos = arrow.position();
        Vec3 delta = nextPos.subtract(prevPos);
        double stepSpeed = delta.length();
        arrow.setDeltaMovement(delta);
        arrow.setPos(nextPos.x, nextPos.y, nextPos.z);
        if (stepSpeed > 1.0E-4D) {
            float yaw = (float) (Math.atan2(delta.z, delta.x) * 180.0D / Math.PI) - 90.0F;
            float pitch = (float) -(Math.atan2(delta.y, Math.sqrt(delta.x * delta.x + delta.z * delta.z)) * 180.0D / Math.PI);
            arrow.setYRot(yaw);
            arrow.setXRot(pitch);
        }
        if (backstab) {
            arrow.addTag("rc_phantom_arrow_backstab");
            arrow.addTag("rc_phantom_proj_backstab");
        } else {
            arrow.removeTag("rc_phantom_arrow_backstab");
            arrow.removeTag("rc_phantom_proj_backstab");
        }
        if (!TimeInvertLogic.phantomShouldSweep(stepSpeed, allowZeroStepHit)
                && (tickHits == null || tickHits.isEmpty())
                && (tickImpacts == null || tickImpacts.isEmpty())) {
            return;
        }
        UUID owner = this.ownerId;
        ServerPlayer ownerPlayer = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        java.util.Set<UUID> hitTargetsThisStep = new java.util.HashSet<>();
        if (tickHits != null) {
            for (TimeRecordBuffer.RecordedProjectile.RecordedHit h : tickHits) {
                if (h == null || h.targetId == null) {
                    continue;
                }
                Entity e = level.getEntity(h.targetId);
                if (!(e instanceof LivingEntity target) || !BallPhysicsCore.isValidPhantomTarget(target, ownerPlayer)) {
                    continue;
                }
                double d2 = Math.min(target.position().distanceToSqr(arrow.position()),
                        target.position().distanceToSqr(h.x, h.y, h.z));
                if (!TimeInvertLogic.isRecordedTargetWithinRange(d2, 6.0D)) {
                    continue;
                }
                hitTargetsThisStep.add(target.getUUID());
                applyArrowHit(level, target, arrow, h.damage, h.damageType, ownerPlayer, backstab, delta);
            }
        }
        if (tickImpacts != null) {
            for (TimeRecordBuffer.RecordedProjectile.RecordedImpact im : tickImpacts) {
                if (im != null && !im.entityHit) {
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                            im.x, im.y, im.z, 4, 0.1D, 0.1D, 0.1D, 0.02D);
                }
            }
        }
        double hitRadius = 0.45D;
        AABB sweep = new AABB(prevPos, nextPos).inflate(hitRadius + 0.5D);
        it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap cd = this.activeArrowHitCooldowns
                .computeIfAbsent(arrow.getUUID(), k -> new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap());
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, sweep,
                e -> BallPhysicsCore.isValidPhantomTarget(e, ownerPlayer))) {
            if (hitTargetsThisStep.contains(target.getUUID())) {
                continue;
            }
            AABB expanded = target.getBoundingBox().inflate(hitRadius);
            boolean hit = expanded.contains(prevPos) || expanded.contains(nextPos)
                    || expanded.clip(prevPos, nextPos).isPresent();
            if (!hit) {
                continue;
            }
            int until = cd.getOrDefault(target.getId(), 0);
            if (arrow.tickCount < until) {
                continue;
            }
            cd.put(target.getId(), arrow.tickCount + 10);
            float dmg = p.recordedMaxDamage > 0.0F
                    ? Math.max(p.recordedMaxDamage, TimeInvertLogic.phantomArrowDamage(p.baseDamage, stepSpeed, p.peakSpeed))
                    : TimeInvertLogic.phantomArrowDamage(p.baseDamage, stepSpeed, p.peakSpeed);
            applyArrowHit(level, target, arrow, dmg, null, ownerPlayer, backstab, delta);
        }
    }
    private void applyArrowHit(ServerLevel level, LivingEntity target,
                               net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow,
                               float dmg,
                               net.minecraft.core.Holder<net.minecraft.world.damagesource.DamageType> type,
                               ServerPlayer ownerPlayer, boolean backstab, Vec3 delta) {
        Vec3 preVel = target.getDeltaMovement();
        int preHurt = target.hurtTime;
        DamageSource src;
        if (type != null) {
            src = new DamageSource(type, arrow, ownerPlayer != null ? ownerPlayer : arrow);
        } else {
            src = level.damageSources().arrow(arrow, ownerPlayer != null ? ownerPlayer : arrow);
        }
        com.mcmodworkspace.rotationcraft.PhantomIFrameTracker
                .hurtWithIndependentIFrames(level, target, arrow.getUUID(), src, dmg);
        if (backstab && target.isAlive() && !target.isRemoved()
                && (target.hurtTime > preHurt || !target.getDeltaMovement().equals(preVel))) {
            double sign = TimeInvertLogic.knockbackDirectionSign(true);
            target.setDeltaMovement(preVel);
            target.knockback(0.35D, sign * delta.x, sign * delta.z, src, 0.0F);
            target.syncVelocity = true;
        }
    }

    private void stepPhantomGenericProjectile(ServerLevel level, Entity carrier,
                                              TimeRecordBuffer.RecordedProjectile p, int curTick,
                                              Vec3 nextPos, boolean backstab, boolean allowZeroStepHit,
                                              List<TimeRecordBuffer.RecordedProjectile.RecordedHit> tickHits,
                                              List<TimeRecordBuffer.RecordedProjectile.RecordedImpact> tickImpacts) {
        Vec3 prevPos = carrier.position();
        Vec3 delta = nextPos.subtract(prevPos);
        carrier.setDeltaMovement(delta);
        carrier.setPos(nextPos.x, nextPos.y, nextPos.z);
        if (backstab) {
            carrier.addTag("rc_phantom_proj_backstab");
        } else {
            carrier.removeTag("rc_phantom_proj_backstab");
        }
        UUID owner = this.ownerId;
        ServerPlayer gpOwner1 = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        java.util.Set<UUID> hitTargetsThisStep = new java.util.HashSet<>();
        if (tickHits != null) {
            for (TimeRecordBuffer.RecordedProjectile.RecordedHit h : tickHits) {
                if (h == null || h.targetId == null) {
                    continue;
                }
                Entity e = level.getEntity(h.targetId);
                if (!(e instanceof LivingEntity target) || !BallPhysicsCore.isValidPhantomTarget(target, gpOwner1)) {
                    continue;
                }
                double d2 = Math.min(target.position().distanceToSqr(carrier.position()),
                        target.position().distanceToSqr(h.x, h.y, h.z));
                if (!TimeInvertLogic.isRecordedTargetWithinRange(d2, 6.0D)) {
                    continue;
                }
                hitTargetsThisStep.add(target.getUUID());
                applyGenericHit(level, target, h.damage, h.damageType, backstab, delta, carrier.getUUID());
            }
        }
        if (tickImpacts != null) {
            for (TimeRecordBuffer.RecordedProjectile.RecordedImpact im : tickImpacts) {
                if (im != null) {
                    echoProjectileImpactFx(level, p, new Vec3(im.x, im.y, im.z), delta);
                }
            }
        }
        if (p.recordedMaxDamage > 0.0F
                && TimeInvertLogic.phantomShouldSweep(delta.length(), allowZeroStepHit)) {
            double hitRadius = 0.45D;
            AABB sweep = new AABB(prevPos, nextPos).inflate(hitRadius + 0.5D);
            it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap cd = this.activeArrowHitCooldowns
                    .computeIfAbsent(carrier.getUUID(), k -> new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap());
            ServerPlayer gpOwner2 = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, sweep,
                    e -> BallPhysicsCore.isValidPhantomTarget(e, gpOwner2))) {
                if (hitTargetsThisStep.contains(target.getUUID())) {
                    continue;
                }
                AABB expanded = target.getBoundingBox().inflate(hitRadius);
                boolean hit = expanded.contains(prevPos) || expanded.contains(nextPos)
                        || expanded.clip(prevPos, nextPos).isPresent();
                if (!hit) {
                    continue;
                }
                int until = cd.getOrDefault(target.getId(), 0);
                if (carrier.tickCount < until) {
                    continue;
                }
                cd.put(target.getId(), carrier.tickCount + 10);
                applyGenericHit(level, target, p.recordedMaxDamage, null, backstab, delta, carrier.getUUID());
            }
        }
    }
    private void applyGenericHit(ServerLevel level, LivingEntity target, float dmg,
            net.minecraft.core.Holder<net.minecraft.world.damagesource.DamageType> type,
            boolean backstab, Vec3 delta, java.util.UUID carrierId) {
        ServerPlayer ownerPlayer = this.ownerId == null ? null
                : level.getServer().getPlayerList().getPlayer(this.ownerId);
        DamageSource src = type != null
                ? new DamageSource(type, this, ownerPlayer != null ? ownerPlayer : this)
                : level.damageSources().thrown(this, ownerPlayer != null ? ownerPlayer : this);
        Vec3 preVel = target.getDeltaMovement();
        int preHurt = target.hurtTime;
        com.mcmodworkspace.rotationcraft.PhantomIFrameTracker
                .hurtWithIndependentIFrames(level, target, carrierId, src, TimeInvertLogic.phantomMeleeDamage(dmg, 1.0F));
        if (backstab && target.isAlive() && !target.isRemoved()
                && (target.hurtTime > preHurt || !target.getDeltaMovement().equals(preVel))) {
            double sign = TimeInvertLogic.knockbackDirectionSign(true);
            target.setDeltaMovement(preVel);
            target.knockback(0.25D, sign * delta.x, sign * delta.z, src, 0.0F);
            target.syncVelocity = true;
        }
    }

    private void echoProjectileImpactFx(ServerLevel level, TimeRecordBuffer.RecordedProjectile p,
                                        Vec3 pos, Vec3 delta) {
        if (p.projKind == TimeRecordBuffer.RecordedProjectile.PROJ_WIND_CHARGE) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.GUST,
                    pos.x, pos.y, pos.z, 12, 0.3D, 0.3D, 0.3D, 0.05D);
            UUID owner = this.ownerId;
            for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(pos, pos).inflate(3.0D),
                    e -> e.isAlive() && (owner == null || !e.getUUID().equals(owner)))) {
                le.push(delta.x * 0.4D, 0.2D, delta.z * 0.4D);
            }
        } else if (p.projKind == TimeRecordBuffer.RecordedProjectile.PROJ_POTION) {
            var contents = p.stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
            if (contents != null) {
                UUID owner = this.ownerId;
                for (var inst : contents.getAllEffects()) {
                    for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(pos, pos).inflate(4.0D),
                            e -> e.isAlive() && (owner == null || !e.getUUID().equals(owner)))) {
                        le.addEffect(new net.minecraft.world.effect.MobEffectInstance(inst));
                    }
                }
            }
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                    pos.x, pos.y, pos.z, 20, 0.4D, 0.4D, 0.4D, 0.1D);
        }
    }
        private static final java.util.Queue<Entity> DEFERRED_DISCARD =
            new java.util.concurrent.ConcurrentLinkedQueue<>();

    public static void scheduleDeferredDiscard(Entity e) {
        if (e != null) {
            DEFERRED_DISCARD.add(e);
        }
    }

    public static void drainDeferredDiscard() {
        Entity e;
        while ((e = DEFERRED_DISCARD.poll()) != null) {
            try {
                if (e.isAlive()) {
                    e.discard();
                }
            } catch (RuntimeException ignored) {
            }
        }
    }

    public static void clearDeferredDiscard() {
        DEFERRED_DISCARD.clear();
    }

    private void discardSplitProjectiles() {
        for (Entity e : this.activeSplitProjectiles.values()) {
            if (e != null) {
                scheduleDeferredDiscard(e);
            }
        }
        this.activeSplitProjectiles.clear();
        this.activeArrowHitCooldowns.clear();
    }
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        discardSplitProjectiles();
        super.remove(reason);
    }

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
        return distanceSqr < 128.0D * 128.0D;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
