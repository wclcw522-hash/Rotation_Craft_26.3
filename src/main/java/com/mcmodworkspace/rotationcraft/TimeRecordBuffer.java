package com.mcmodworkspace.rotationcraft;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * <b>【逆流】的 140 刻环形录制缓冲</b>（7 秒）。
 *
 * <p>只要玩家背包 / 副手 / 收纳袋里持有逆流球（或逆流流星锤），
 * 服务端每刻把「位置 + 朝向 + 速度 + 姿态 + 手持物」记进这个 ring buffer。
 * 每条记录带 <b>绝对刻 {@code recordTick}</b>，窗口满后仍能精确对齐动作与弹射物。</p>
 */
public final class TimeRecordBuffer {

    /** 7 秒 = 140 刻 */
    public static final int CAPACITY = 140;

    /** 一帧玩家快照 */
    public static final class Frame {
        /** 严格递增的绝对刻（由 {@link #record} 自动赋值） */
        public int recordTick;
        public int tick;
        public double x;
        public double y;
        public double z;
        public float yaw;
        public float pitch;
        public double vx;
        public double vy;
        public double vz;
        public boolean onGround;
        public boolean fallFlying;
        public boolean sprinting;
        public boolean crouching;
        public ItemStack mainHand = ItemStack.EMPTY;
        public ItemStack offHand = ItemStack.EMPTY;
        public float bodyYaw;
        public float headYaw;
        public boolean swinging;
        public float swingProgress;
        public boolean swingOffhand;
        public boolean usingItem;
        public boolean useOffhand;
        public int useTicks;
        public boolean swimming;
        public boolean onFire;
        public boolean invisible;
        public ItemStack head = ItemStack.EMPTY;
        public ItemStack chest = ItemStack.EMPTY;
        public ItemStack legs = ItemStack.EMPTY;
        public ItemStack feet = ItemStack.EMPTY;

        public Frame copy() {
            Frame f = new Frame();
            f.recordTick = this.recordTick;
            f.tick = this.tick;
            f.x = this.x;
            f.y = this.y;
            f.z = this.z;
            f.yaw = this.yaw;
            f.pitch = this.pitch;
            f.vx = this.vx;
            f.vy = this.vy;
            f.vz = this.vz;
            f.onGround = this.onGround;
            f.fallFlying = this.fallFlying;
            f.sprinting = this.sprinting;
            f.crouching = this.crouching;
            f.mainHand = this.mainHand.copy();
            f.offHand = this.offHand.copy();
            f.bodyYaw = this.bodyYaw;
            f.headYaw = this.headYaw;
            f.swinging = this.swinging;
            f.swingProgress = this.swingProgress;
            f.swingOffhand = this.swingOffhand;
            f.usingItem = this.usingItem;
            f.useOffhand = this.useOffhand;
            f.useTicks = this.useTicks;
            f.swimming = this.swimming;
            f.onFire = this.onFire;
            f.invisible = this.invisible;
            f.head = this.head.copy();
            f.chest = this.chest.copy();
            f.legs = this.legs.copy();
            f.feet = this.feet.copy();
            return f;
        }
    }

    /** 一次「动作」记录（录制到的攻击 / 破坏 / 放置 / 投掷） */
    public static final class Action {
        public static final int KIND_ATTACK = 0;
        public static final int KIND_BREAK = 1;
        public static final int KIND_PLACE = 2;
        public static final int KIND_THROW = 3;
        public static final int KIND_INDIRECT_DAMAGE = 4;

        public int frameIndex;
        public int tick;
        /** 动作发生的绝对刻（与 {@link Frame#recordTick} 同一时间轴） */
        public int recordTick = -1;
        public int kind;
        public BlockPos pos;
        public BlockState state;
        public ItemStack stack = ItemStack.EMPTY;
        /** 目标 / 发射点（攻击目标坐标、投掷物初始位置） */
        public double x, y, z;
        /** 初始速度（投掷物录制） */
        public double vx, vy, vz;
        public float yaw;
        /** 近战真实入参伤害（护甲前） */
        public float damage = 0.0F;
        /** 玩家实际交互距离（至少 3.0） */
        public float reach = 3.0F;
        public boolean critical;
        public boolean sprintingAttack;
        public UUID targetEntityId;
        public int damageKind = TimeInvertLogic.DMG_PLAYER_ATTACK;
        public net.minecraft.core.Holder<net.minecraft.world.damagesource.DamageType> damageTypeHolder;

        public Action copy() {
            Action a = new Action();
            a.frameIndex = this.frameIndex;
            a.tick = this.tick;
            a.recordTick = this.recordTick;
            a.kind = this.kind;
            a.pos = this.pos == null ? null : this.pos.immutable();
            a.state = this.state;
            a.stack = this.stack.copy();
            a.x = this.x;
            a.y = this.y;
            a.z = this.z;
            a.vx = this.vx;
            a.vy = this.vy;
            a.vz = this.vz;
            a.yaw = this.yaw;
            a.damage = this.damage;
            a.reach = this.reach;
            a.critical = this.critical;
            a.sprintingAttack = this.sprintingAttack;
            a.targetEntityId = this.targetEntityId;
            a.damageKind = this.damageKind;
            a.damageTypeHolder = this.damageTypeHolder;
            return a;
        }
    }

    /** 一发真实弹射物（球 / 原版箭）的逐刻轨迹录制 */
    public static final class RecordedProjectile {
        public static final int PROJ_BALL = 0;
        public static final int PROJ_ARROW = 1;
        public static final int PROJ_POTION = 2;
        public static final int PROJ_WIND_CHARGE = 3;
        public static final int PROJ_GENERIC = 4;

        public static final class RecordedHit {
            public int recordTick;
            public UUID targetId;
            public double x, y, z;
            public float damage;
            public net.minecraft.core.Holder<net.minecraft.world.damagesource.DamageType> damageType;

            public RecordedHit copy() {
                RecordedHit h = new RecordedHit();
                h.recordTick = this.recordTick;
                h.targetId = this.targetId;
                h.x = this.x;
                h.y = this.y;
                h.z = this.z;
                h.damage = this.damage;
                h.damageType = this.damageType;
                return h;
            }
        }

        public static final class RecordedImpact {
            public int recordTick;
            public double x, y, z;
            public boolean entityHit;
            public UUID targetId;

            public RecordedImpact copy() {
                RecordedImpact i = new RecordedImpact();
                i.recordTick = this.recordTick;
                i.x = this.x;
                i.y = this.y;
                i.z = this.z;
                i.entityHit = this.entityHit;
                i.targetId = this.targetId;
                return i;
            }
        }

        public UUID realEntityId;
        /** 空栈表示原版箭，非空表示本模组球 */
        public ItemStack stack = ItemStack.EMPTY;
        public boolean isArrow;
        public int startRecordTick;
        public int endRecordTick = Integer.MIN_VALUE;
        /** 面板基础伤害（球取 getDamage / 箭取默认 2.0） */
        public float baseDamage = 0.0F;
        /** 录制期间的最高速度（用于虚影回放的速度回落） */
        public double peakSpeed = 0.0D;
        /** 真实撞击点（ProjectileImpactEvent 写入） */
        public double[] lastImpactPos = null;
        public int lastImpactTick = Integer.MIN_VALUE;
        public int projKind = PROJ_GENERIC;
        public int firedTraits = 0;
        public float peakHeat = 0.0F;
        public float recordedMaxDamage = 0.0F;
        public final List<RecordedHit> hitEvents = new ArrayList<>();
        public final List<RecordedImpact> impacts = new ArrayList<>();
        /** 每刻精确 {x, y, z}；下标 = recordTick - startRecordTick */
        public final List<double[]> positions = new ArrayList<>();

        public RecordedProjectile copy() {
            RecordedProjectile p = new RecordedProjectile();
            p.realEntityId = this.realEntityId;
            p.stack = this.stack.copy();
            p.isArrow = this.isArrow;
            p.startRecordTick = this.startRecordTick;
            p.endRecordTick = this.endRecordTick;
            p.baseDamage = this.baseDamage;
            p.peakSpeed = this.peakSpeed;
            p.lastImpactPos = this.lastImpactPos == null ? null
                    : new double[]{this.lastImpactPos[0], this.lastImpactPos[1], this.lastImpactPos[2]};
            p.lastImpactTick = this.lastImpactTick;
            p.projKind = this.projKind;
            p.firedTraits = this.firedTraits;
            p.peakHeat = this.peakHeat;
            p.recordedMaxDamage = this.recordedMaxDamage;
            for (RecordedHit h : this.hitEvents) {
                p.hitEvents.add(h.copy());
            }
            for (RecordedImpact im : this.impacts) {
                p.impacts.add(im.copy());
            }
            for (double[] pos : this.positions) {
                p.positions.add(new double[]{pos[0], pos[1], pos[2]});
            }
            return p;
        }
    }

    private final Frame[] frames = new Frame[CAPACITY];
    private final List<Action> actions = new ArrayList<>();
    private final List<RecordedProjectile> projectiles = new ArrayList<>();
    private int head = 0;
    private int size = 0;
    private int totalRecorded = 0;

    /** 写一帧；满了自动覆盖最旧的一帧。recordTick 由本方法统一赋值 */
    public void record(Frame frame) {
        if (frame == null) {
            return;
        }
        if (frame.recordTick <= 0) {
            frame.recordTick = size == 0 ? totalRecorded : maxTick() + 1;
        }
        frames[head] = frame;
        head = TimeInvertLogic.ringIndex(head, 1, CAPACITY);
        if (size < CAPACITY) {
            size++;
        }
        totalRecorded++;
    }

    public void addAction(Action action) {
        if (action == null) {
            return;
        }
        if (action.recordTick < 0) {
            action.recordTick = size > 0 ? maxTick() : 0;
        }
        action.tick = totalRecorded;
        actions.add(action);
        if (size > 0) {
            int lo = minTick();
            actions.removeIf(a -> a.recordTick < lo);
        }
        while (actions.size() > CAPACITY * 4) {
            actions.remove(0);
        }
    }

    public void addProjectile(RecordedProjectile rp) {
        if (rp != null) {
            projectiles.add(rp);
        }
        pruneExpiredProjectiles();
    }

    private void pruneExpiredProjectiles() {
        if (size > 0) {
            int lo = minTick();
            projectiles.removeIf(rp -> rp.endRecordTick != Integer.MIN_VALUE
                    && TimeInvertLogic.isProjectileExpired(rp.endRecordTick, lo));
        }
        while (projectiles.size() > 64) {
            projectiles.remove(0);
        }
    }

    public List<RecordedProjectile> rawProjectiles() {
        return projectiles;
    }

    public int size() {
        return size;
    }

    public int totalRecorded() {
        return totalRecorded;
    }

    /** 当前仍留在窗口里的最早绝对刻 */
    public int minTick() {
        Frame f = oldest(0);
        return f == null ? totalRecorded : f.recordTick;
    }

    /** 当前窗口里最新绝对刻 */
    public int maxTick() {
        Frame f = oldest(size - 1);
        return f == null ? totalRecorded - 1 : f.recordTick;
    }

    /** {@code index 0} = 最旧帧 */
    public Frame oldest(int index) {
        if (index < 0 || index >= size) {
            return null;
        }
        int start = TimeInvertLogic.ringIndex(head, -size, CAPACITY);
        return frames[TimeInvertLogic.ringIndex(start, index, CAPACITY)];
    }

    /** 旧 → 新 的全部帧（副本） */
    public List<Frame> snapshotOldestFirst() {
        List<Frame> out = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            Frame f = oldest(i);
            if (f != null) {
                out.add(f.copy());
            }
        }
        return out;
    }

    /** 新 → 旧 的全部帧（副本） */
    public List<Frame> snapshotNewestFirst() {
        List<Frame> out = new ArrayList<>(size);
        for (int i = size - 1; i >= 0; i--) {
            Frame f = oldest(i);
            if (f != null) {
                out.add(f.copy());
            }
        }
        return out;
    }

    public List<Action> actionsCopy() {
        List<Action> out = new ArrayList<>(actions.size());
        for (Action a : actions) {
            out.add(a.copy());
        }
        return out;
    }

    /** 只保留落在当前窗口 [minTick, maxTick] 里的动作（过期动作已滑出 140 刻） */
    public List<Action> actionsInWindow() {
        int lo = minTick();
        int hi = maxTick();
        List<Action> out = new ArrayList<>();
        for (Action a : actions) {
            if (TimeInvertLogic.actionInWindow(a.recordTick, lo, hi)) {
                out.add(a.copy());
            }
        }
        return out;
    }

    /** 把弹射物轨迹裁剪到当前窗口 [minTick, maxTick] 内 */
    public List<RecordedProjectile> projectilesInWindow() {
        int lo = minTick();
        int hi = maxTick();
        List<RecordedProjectile> out = new ArrayList<>();
        for (RecordedProjectile rp : projectiles) {
            if (rp.startRecordTick > hi) {
                continue;
            }
            int start = Math.max(rp.startRecordTick, lo);
            int end = Math.min(rp.endRecordTick, hi);
            if (start > end) {
                continue;
            }
            RecordedProjectile copy = new RecordedProjectile();
            copy.realEntityId = rp.realEntityId;
            copy.stack = rp.stack.copy();
            copy.isArrow = rp.isArrow;
            copy.startRecordTick = start;
            copy.endRecordTick = end;
            copy.baseDamage = rp.baseDamage;
            copy.peakSpeed = rp.peakSpeed;
            copy.lastImpactPos = rp.lastImpactPos == null ? null
                    : new double[]{rp.lastImpactPos[0], rp.lastImpactPos[1], rp.lastImpactPos[2]};
            copy.lastImpactTick = rp.lastImpactTick;
            copy.projKind = rp.projKind;
            copy.firedTraits = rp.firedTraits;
            copy.peakHeat = rp.peakHeat;
            copy.recordedMaxDamage = rp.recordedMaxDamage;
            for (RecordedProjectile.RecordedHit h : rp.hitEvents) {
                copy.hitEvents.add(h.copy());
            }
            for (RecordedProjectile.RecordedImpact im : rp.impacts) {
                copy.impacts.add(im.copy());
            }
            for (int t = start; t <= end; t++) {
                int idx = t - rp.startRecordTick;
                if (idx >= 0 && idx < rp.positions.size()) {
                    double[] pos = rp.positions.get(idx);
                    copy.positions.add(new double[]{pos[0], pos[1], pos[2]});
                } else {
                    copy.positions.add(new double[]{0, 0, 0});
                }
            }
            out.add(copy);
        }
        return out;
    }

    /** 每刻调用：给所有仍在世界里的被追踪弹射物追加当前位置 */
    public void advanceProjectiles(ServerLevel level) {
        if (projectiles.isEmpty() || size == 0) {
            return;
        }
        int mt = maxTick();
        int gt = (int) level.getGameTime();
        int t = (size > 0 && Math.abs(gt - mt) <= 20) ? gt : mt;
        for (RecordedProjectile rp : projectiles) {
            if (rp.realEntityId == null || t < rp.startRecordTick) {
                continue;
            }
            Entity e = level.getEntity(rp.realEntityId);
            if (e == null || e.isRemoved()) {
                continue;   // 实体已消失：保留已有轨迹，不再追加
            }
            rp.peakSpeed = Math.max(rp.peakSpeed, e.getDeltaMovement().length());
            while (rp.positions.size() < t - rp.startRecordTick + 1) {
                rp.positions.add(new double[]{e.getX(), e.getY(), e.getZ()});
            }
            rp.endRecordTick = Math.max(rp.endRecordTick, t);
            if (e instanceof com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore bp) {
                int bits = bp.getFiredTraitsBits();
                if (bits != 0) {
                    rp.firedTraits = bits;
                }
                rp.peakHeat = Math.max(rp.peakHeat, bp.getHeatValue());
                if (bp.getDamage() > 0.0F) {
                    rp.baseDamage = Math.max(rp.baseDamage, bp.getDamage());
                }
                List<net.minecraft.world.phys.Vec3> extra = bp.consumeShriekPathPoints();
                if (extra != null && !extra.isEmpty()) {
                    int added = 0;
                    for (net.minecraft.world.phys.Vec3 v : extra) {
                        if (added >= 10) {
                            break;
                        }
                        rp.positions.add(new double[]{v.x, v.y, v.z});
                        added++;
                    }
                    rp.endRecordTick = Math.max(rp.endRecordTick, rp.startRecordTick + rp.positions.size() - 1);
                }
            }
        }
        pruneExpiredProjectiles();
    }

    /**
     * 用护甲前的真实入参伤害回填最近一条近战动作（优先匹配目标 UUID，允许 2 刻误差）。
     */
    public boolean updateLatestAttackDamage(UUID targetId, int curTick, float damage) {
        return updateLatestAttackDamage(targetId, curTick, damage, TimeInvertLogic.DMG_PLAYER_ATTACK);
    }

    /**
     * 按目标 UUID 严格匹配（同刻差 <= 2 刻）回填真实入参伤害与伤害类型；
     * 未找到匹配返回 false，由调用方新建动作。
     */
    public boolean updateLatestAttackDamage(UUID targetId, int curTick, float damage, int damageKind) {
        for (int i = actions.size() - 1; i >= 0; i--) {
            Action a = actions.get(i);
            if (a.kind != Action.KIND_ATTACK) {
                continue;
            }
            if (Math.abs(a.recordTick - curTick) > 2) {
                continue;
            }
            if (targetId != null && !targetId.equals(a.targetEntityId)) {
                continue;
            }
            a.damage = damage;
            a.damageKind = damageKind;
            return true;
        }
        return false;
    }
    /** 给最近一条匹配目标的攻击动作补写真实伤害类型 Holder */
    public boolean setLatestAttackDamageType(UUID targetId, int curTick,
                                             net.minecraft.core.Holder<net.minecraft.world.damagesource.DamageType> holder) {
        for (int i = actions.size() - 1; i >= 0; i--) {
            Action a = actions.get(i);
            if (a.kind != Action.KIND_ATTACK) {
                continue;
            }
            if (Math.abs(a.recordTick - curTick) > 2) {
                continue;
            }
            if (targetId != null && !targetId.equals(a.targetEntityId)) {
                continue;
            }
            a.damageTypeHolder = holder;
            return true;
        }
        return false;
    }

    public void clear() {
        for (int i = 0; i < CAPACITY; i++) {
            frames[i] = null;
        }
        actions.clear();
        projectiles.clear();
        head = 0;
        size = 0;
        totalRecorded = 0;
    }
}
