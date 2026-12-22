package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.entity.player.Inventory;

import com.mcmodworkspace.rotationcraft.entity.BallProjectile;
import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import com.mcmodworkspace.rotationcraft.entity.TimePhantomEntity;
import com.mcmodworkspace.rotationcraft.network.RecallInvertPayload;
import com.mcmodworkspace.rotationcraft.network.SyncInvertStatePayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <b>【逆流】服务端状态机</b>（作者 2026-12-18）：触发 / 领域 / 蓝白 CD / 录制 / 倒卷 / 迷失踢出 / 虚影与湮灭。
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class TimeInvertManager {

    public enum Source { HAND, CROSSBOW, FLAIL }

    private static final class State {
        UUID playerId;
        UUID ballId;
        UUID sessionId;
        Vec3 center;
        double radius;
        long startTick;
        int durationTicks;
        Source source;
        int sourceSlot = -1;
        boolean stopped;
        boolean anchorPlaced;
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
        final List<double[]> trace = new ArrayList<>();
        final List<TimeRecordBuffer.Frame> frames = new ArrayList<>();
        final List<TimeRecordBuffer.Action> actions = new ArrayList<>();
        final List<TimeRecordBuffer.RecordedProjectile> projectiles = new ArrayList<>();
        final List<TimeRecordBuffer.RecordedProjectile.RecordedImpact> impacts = new ArrayList<>();
        double peakSpeed;
        ItemStack recallItem = ItemStack.EMPTY;
    }

    private static final class Recall {
        UUID playerId;
        UUID ballId;
        List<double[]> path;
        long startTick;
        int durationTicks;
        ItemStack item = ItemStack.EMPTY;
        Source source;
        int slot = -1;
        double peakSpeed;
        double lastProgress;
        boolean firstTick = true;
        final List<TimeRecordBuffer.RecordedProjectile.RecordedImpact> impacts = new ArrayList<>();
        int impactCursor = 0;
        final Set<Integer> firedImpacts = java.util.concurrent.ConcurrentHashMap.newKeySet();
    }

    private static final Map<UUID, State> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, Recall> RECALLS = new ConcurrentHashMap<>();
    private static final Map<UUID, TimeRecordBuffer> RECORDS = new ConcurrentHashMap<>();
    private static final Set<UUID> LOST = ConcurrentHashMap.newKeySet();
    /** 待消散批次：会话 id → (过期刻, 所属维度) —— 按维度隔离，防止跨维度误删 */
    private record PendingSession(long expireTick, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {
    }
    private static final Map<UUID, PendingSession> PENDING_SESSIONS = new ConcurrentHashMap<>();
    /** sessionId → 该批次下所有虚影实体 UUID */
    private static final Map<UUID, Set<UUID>> SESSION_PHANTOMS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> PENDING_LOST_KICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ANNIHILATION_GRACE_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, LostPunishment> LOST_PUNISHMENTS = new ConcurrentHashMap<>();

    /** 非踢出迷失惩罚：倒计时 60 刻，期间旁观者模式 + 每 4 刻随机传送，结束传回原点并恢复模式 */
    private static final class LostPunishment {
        ResourceKey<Level> originDimension;
        Vec3 originPos;
        float originYRot;
        float originXRot;
        GameType previousGameMode;
        long startTick;
        long endTick;
        long lastTpTick;
        int lastSubtitleSec = -1;
    }

    /** `dismissed` 全局开关：true=迷失后 2 刻踢出（默认），false=不踢出、3 秒旁观惩罚 */
    private static volatile boolean lostDismissEnabled = true;

    private static final ThreadLocal<Integer> REPLAY_DEPTH = ThreadLocal.withInitial(() -> 0);

    /** 虚影/倒卷回放期间为 true —— 此时触发的一切伤害/事件都不得再被录制 */
    public static boolean isReplayingPhantomEffect() {
        return REPLAY_DEPTH.get() > 0;
    }

    public static void runInPhantomReplay(Runnable action) {
        REPLAY_DEPTH.set(REPLAY_DEPTH.get() + 1);
        try {
            action.run();
        } finally {
            int next = REPLAY_DEPTH.get() - 1;
            if (next <= 0) {
                REPLAY_DEPTH.remove();
            } else {
                REPLAY_DEPTH.set(next);
            }
        }
    }

    private TimeInvertManager() {
    }

    // ============================================================
    //  对外查询
    // ============================================================

    public static boolean isInverting(net.minecraft.world.entity.player.Player player) {
        return player instanceof ServerPlayer sp && ACTIVE.containsKey(sp.getUUID());
    }

    public static boolean isLostDismissEnabled() {
        return lostDismissEnabled;
    }

    public static void setLostDismissEnabled(boolean enabled) {
        lostDismissEnabled = enabled;
    }

    public static void resetLostDismissEnabled() {
        lostDismissEnabled = true;
    }

    /** 玩家是否处于逆流相关状态（正在逆流，或处于非踢出迷失惩罚中） */
    public static boolean isPlayerInverting(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        UUID id = player.getUUID();
        return ACTIVE.containsKey(id) || LOST_PUNISHMENTS.containsKey(id);
    }

    /** 该 UUID 的球是否是当前某个玩家正在逆流中的那颗球 */
    public static boolean isActiveInvertBall(UUID ballId) {
        if (ballId == null) {
            return false;
        }
        for (State st : ACTIVE.values()) {
            if (ballId.equals(st.ballId)) {
                return true;
            }
        }
        for (Recall rc : RECALLS.values()) {
            if (ballId.equals(rc.ballId)) {
                return true;
            }
        }
        return false;
    }

    /** 该球是否正是该玩家当前逆流中的那颗（只有主人才允许右键退出逆流） */
    public static boolean isActiveInvertBallOf(ServerPlayer player, UUID ballId) {
        if (player == null || ballId == null) {
            return false;
        }
        State st = ACTIVE.get(player.getUUID());
        return st != null && ballId.equals(st.ballId);
    }

    /** 供 ServerGamePacketListenerImplMixin 使用：是否要改写本次退服公屏播报 */
    public static boolean consumeLostFlag(ServerPlayer player) {
        return player != null && LOST.remove(player.getUUID());
    }

    private static boolean isInvertHolding(ItemStack s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        try {
            if (FlailItem.isFlail(s)) {
                return FlailItem.profileOf(s).hasFlag(BallBehavior.BallProfile.FLAG_INVERT);
            }
            return BallBehavior.profileFor(s).hasFlag(BallBehavior.BallProfile.FLAG_INVERT);
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean holdsInvertBall(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (isInvertHolding(inv.getItem(i))) {
                return true;
            }
        }
        for (ItemStack s : BallPouchHelper.allBalls(p)) {
            if (isInvertHolding(s)) {
                return true;
            }
        }
        return false;
    }

    private static int findSlot(ServerPlayer player, ItemStack stack) {
        if (stack != null && !stack.isEmpty() && player.getOffhandItem() == stack) {
            return Inventory.SLOT_OFFHAND;
        }
        var inv = player.getInventory();
        if (stack != null && !stack.isEmpty()) {
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (inv.getItem(i) == stack) {
                    return i;
                }
            }
        }
        return inv.getSelectedSlot();
    }

    private static BallProjectile findBall(ServerLevel level, UUID id) {
        if (id == null) {
            return null;
        }
        Entity e = level.getEntity(id);
        return e instanceof BallProjectile bp ? bp : null;
    }

    // ============================================================
    //  触发
    // ============================================================

    /**
     * 逆流球离手（手扔 / 弩射 / 流星锤）时触发逆流领域。
     * 发射器（fromDispenser、无主人）从不调用这里 —— 它保持普通球行为。
     */
    public static void onInvertBallReleased(ServerPlayer player, BallProjectile ball,
                                            Source source, ItemStack sourceStack) {
        if (player == null || ball == null || player.level().isClientSide()) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            return;
        }
        if (LOST_PUNISHMENTS.containsKey(player.getUUID())) {
            return;
        }
        if (ball.getOwner() == null) {
            return;
        }
        ItemStack stack = sourceStack == null ? ItemStack.EMPTY : sourceStack;
        int slot = findSlot(player, stack);
        int duration = Config.invertDurationTicks();

        // ① 触发槽位那件具体物品打上「蓝色 CD 槽」标记（独立组 invert_active，永不吃白色 CD）
        var inv = player.getInventory();
        ItemStack activeSlotStack = slot == Inventory.SLOT_OFFHAND ? player.getOffhandItem()
                : (slot >= 0 && slot < inv.getContainerSize() ? inv.getItem(slot) : ItemStack.EMPTY);
        if (!activeSlotStack.isEmpty() && isInvertHolding(activeSlotStack)) {
            activeSlotStack.set(ModComponents.INVERT_ACTIVE_SLOT.get(), Boolean.TRUE);
        }

        // ①a 其余所有未标记的逆流物品进白色 CD（各自独立组，不连坐普通同 ID 物品）
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            addWhiteCdIfInvert(player, s, duration);
        }
        addWhiteCdIfInvert(player, player.getOffhandItem(), duration);

        // ①b 收纳袋里的逆流球也进白色 CD
        for (ItemStack s : BallPouchHelper.allBalls(player)) {
            addWhiteCdIfInvert(player, s, duration);
        }

        // ② 手扔最后一颗 → 原地放时空锚
        if (source == Source.HAND && !stack.isEmpty() && stack.getCount() <= 1
                && slot >= 0 && slot < inv.getContainerSize() && inv.getItem(slot) == stack) {
            ItemStack anchor = new ItemStack(ModItems.INVERT_ANCHOR.get());
            anchor.set(ModComponents.INVERT_ANCHOR_UUID.get(), player.getUUID().toString());
            inv.setItem(slot, anchor);
        }

        // ③ 状态
        State st = new State();
        st.playerId = player.getUUID();
        st.ballId = ball.getUUID();
        st.sessionId = UUID.randomUUID();
        st.center = player.position();
        st.radius = Config.invertDomainRadius();
        st.startTick = level.getGameTime();
        st.durationTicks = duration;
        st.source = source;
        st.sourceSlot = slot;
        st.anchorPlaced = source == Source.HAND;
        st.dimension = level.dimension();
        st.recallItem = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        st.trace.add(new double[]{ball.getX(), ball.getY(), ball.getZ()});
        st.peakSpeed = Math.max(ball.getDeltaMovement().length(),
                BallBehavior.profileFor(stack).physicalVelocity());
        ACTIVE.put(player.getUUID(), st);

        // ④ 同步客户端 + 正虚影（红）：逆流前录制（顺流帧列表，倒放由虚影自身游标驱动）
        sendState(player, true, st.center, st.radius, slot, duration, duration);
        TimeRecordBuffer rec = RECORDS.get(player.getUUID());
        if (rec != null && (rec.size() == 0 || rec.maxTick() < (int) level.getGameTime())) {
            rec.record(captureFrame(player));
        }
        if (rec != null && rec.size() > 0) {
            spawnPhantom(player, st.sessionId, rec.snapshotOldestFirst(),
                    rec.actionsInWindow(), rec.projectilesInWindow(), true);
        }
        // 跨边界「在途弹射物」无缝接力：仍存活飞行的旧弹射物续接进逆流状态
        TimeRecordBuffer recNow = RECORDS.get(player.getUUID());
        if (recNow != null) {
            int nowTick = (int) level.getGameTime();
            for (TimeRecordBuffer.RecordedProjectile rp : recNow.rawProjectiles()) {
                if (rp.realEntityId == null || rp.realEntityId.equals(ball.getUUID())) {
                    continue;
                }
                Entity e = level.getEntity(rp.realEntityId);
                if (e == null || e.isRemoved() || !e.isAlive()) {
                    continue;
                }
                if (e instanceof BallPhysicsCore bp && bp.isSettled()) {
                    continue;
                }
                TimeRecordBuffer.RecordedProjectile copy = new TimeRecordBuffer.RecordedProjectile();
                copy.realEntityId = rp.realEntityId;
                copy.stack = rp.stack.copy();
                copy.isArrow = rp.isArrow;
                copy.projKind = rp.projKind;
                copy.baseDamage = rp.baseDamage;
                copy.peakSpeed = rp.peakSpeed;
                copy.firedTraits = rp.firedTraits;
                copy.peakHeat = rp.peakHeat;
                copy.recordedMaxDamage = rp.recordedMaxDamage;
                copy.startRecordTick = nowTick;
                copy.endRecordTick = nowTick;
                copy.positions.add(new double[]{e.getX(), e.getY(), e.getZ()});
                st.projectiles.add(copy);
            }
        }
        ANNIHILATION_GRACE_UNTIL.put(player.getUUID(),
                level.getGameTime() + Config.invertPhantomCollisionDelayTicks());
    }

    // ============================================================
    //  每刻
    // ============================================================

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.level().isClientSide() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        UUID id = player.getUUID();
        long now = level.getGameTime();

        Long kickAt = PENDING_LOST_KICK.get(id);
        if (kickAt != null) {
            if (now >= kickAt) {
                PENDING_LOST_KICK.remove(id);
                LOST.add(id);
                player.connection.disconnect(Component.translatable("message.rotation_craft.lost"));
            }
            return;
        }

        LostPunishment lostPunishment = LOST_PUNISHMENTS.get(id);
        if (lostPunishment != null) {
            if (now < lostPunishment.endTick) {
                tickLostPunishment(player, level, lostPunishment, now);
                return;
            }
            finishLostPunishment(player, lostPunishment);
            return;
        }

        State st = ACTIVE.get(id);
        // 录制（携带逆流球且不在逆流中时）—— 逆流期绝不污染 RECORDS
        if (st == null && holdsInvertBall(player)) {
            TimeRecordBuffer rec = RECORDS.computeIfAbsent(id, k -> new TimeRecordBuffer());
            rec.record(captureFrame(player));
            rec.advanceProjectiles(level);
        } else if (st == null && !RECALLS.containsKey(id) && !holdsInvertBall(player)) {
            RECORDS.remove(id);   // 退出逆流球后背包已无残留球：清理静态缓存
        }

        // 全时段虚影触碰湮灭检测（不在逆流中也生效）
        if (player.isAlive() && !player.isDeadOrDying() && !player.isSpectator()) {
            for (TimePhantomEntity phantom : level.getEntitiesOfClass(TimePhantomEntity.class,
                    player.getBoundingBox().inflate(2.0D),
                    e -> e.isAlive() && player.getUUID().equals(e.getOwnerId()))) {
                long graceUntil = ANNIHILATION_GRACE_UNTIL.getOrDefault(id, 0L);
                if (TimeInvertLogic.isAnnihilationGraceActive(now, graceUntil, phantom.tickCount,
                        Config.invertPhantomCollisionDelayTicks())) {
                    continue;
                }
                if (phantom.getBoundingBox().intersects(player.getBoundingBox())) {
                    annihilate(player);
                    return;
                }
            }
        }


        // 逆流中
        if (st != null) {
            if (st.dimension != null && !st.dimension.equals(level.dimension())) {
                abortInvertSilently(player);
                return;
            }
            if (TimeInvertLogic.isOutOfDomain(player.getX(), player.getY(), player.getZ(),
                    st.center.x, st.center.y, st.center.z, st.radius)
                    || now - st.startTick > st.durationTicks) {
                lost(player, st);
                return;
            }
            BallProjectile ball = findBall(level, st.ballId);
            if (ball != null && !ball.isRemoved()) {
                if (!st.stopped && TimeInvertLogic.isProjectileOutsideDomain(
                        ball.getX(), ball.getY(), ball.getZ(),
                        st.center.x, st.center.y, st.center.z, st.radius)) {
                    st.stopped = true;
                    ball.setDeltaMovement(Vec3.ZERO);
                    ball.setNoGravity(true);
                }
                for (net.minecraft.world.phys.Vec3 sp : ball.consumeShriekPathPoints()) {
                    if (st.trace.size() >= 512) {
                        break;
                    }
                    double[] last = st.trace.isEmpty() ? null : st.trace.get(st.trace.size() - 1);
                    if (last == null || (last[0] - sp.x) * (last[0] - sp.x)
                            + (last[1] - sp.y) * (last[1] - sp.y)
                            + (last[2] - sp.z) * (last[2] - sp.z) > 1.0E-6D) {
                        st.trace.add(new double[]{sp.x, sp.y, sp.z});
                    }
                }
                st.peakSpeed = Math.max(st.peakSpeed, ball.getDeltaMovement().length());
                {
                    double bx = ball.getX(), by = ball.getY(), bz = ball.getZ();
                    double[] last = st.trace.isEmpty() ? null : st.trace.get(st.trace.size() - 1);
                    if (st.trace.size() < 2 || last == null
                            || (last[0] - bx) * (last[0] - bx) + (last[1] - by) * (last[1] - by)
                            + (last[2] - bz) * (last[2] - bz) > 1.0E-9D) {
                        if (st.trace.size() < 512) {
                            st.trace.add(new double[]{bx, by, bz});
                        }
                    }
                }
                if (TimeInvertLogic.canSelfPickup(now - st.startTick, st.source == Source.FLAIL)
                && ball.position().distanceToSqr(player.position()) < 2.25D) {
                    exitInvert(player);
                    return;
                }
            }
            advanceStateProjectiles(level, st);
            st.frames.add(captureFrame(player).copy());
            return;
        }

        // 倒卷回收
        Recall rc = RECALLS.get(id);
        if (rc != null) {
            tickRecall(player, level, rc, now);
        }
    }

    @SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        net.minecraft.server.MinecraftServer srv = event.getServer();
        long now = srv.overworld() != null ? srv.overworld().getGameTime() : 0L;
        tickPendingSessions(srv, now);
        TimePhantomEntity.drainDeferredDiscard();
    }

    private static void tickPendingSessions(net.minecraft.server.MinecraftServer server, long now) {
        if (PENDING_SESSIONS.isEmpty()) {
            return;
        }
        for (UUID sid : new ArrayList<>(PENDING_SESSIONS.keySet())) {
            PendingSession ps = PENDING_SESSIONS.get(sid);
            if (ps == null) {
                PENDING_SESSIONS.remove(sid);
                continue;
            }
            ServerLevel dimLevel = server.getLevel(ps.dimension());
            if (dimLevel == null) {
                PENDING_SESSIONS.remove(sid);
                SESSION_PHANTOMS.remove(sid);
                continue;
            }
            boolean forced = now > ps.expireTick();
            Set<UUID> ids = SESSION_PHANTOMS.getOrDefault(sid, Set.of());
            boolean anyAlive = false;
            boolean allHolding = true;
            List<TimePhantomEntity> alive = new ArrayList<>();
            for (UUID eid : ids) {
                Entity e = dimLevel.getEntity(eid);
                if (e instanceof TimePhantomEntity ph && ph.isAlive()) {
                    anyAlive = true;
                    alive.add(ph);
                    if (!ph.isHoldingAtEnd()) {
                        allHolding = false;
                    }
                }
            }
            if (forced || !anyAlive || allHolding) {
                for (TimePhantomEntity ph : alive) {
                    ph.discard();
                }
                PENDING_SESSIONS.remove(sid);
                SESSION_PHANTOMS.remove(sid);
            }
        }
    }

    private static void tickRecall(ServerPlayer player, ServerLevel level, Recall rc, long now) {
        runInPhantomReplay(() -> {
            double progress = rc.durationTicks <= 0 ? 1.0D
                    : Math.min(1.0D, (double) (now - rc.startTick) / rc.durationTicks);
            BallProjectile ball = findBall(level, rc.ballId);
            if (ball != null && !ball.isRemoved()) {
                ball.noPhysics = true;
                ball.setNoGravity(true);
                double prev = Math.max(0.0D, Math.min(1.0D, rc.lastProgress));
                List<double[]> pts = TimeInvertLogic.sampleRecallSegmentPoints(rc.path, prev, progress);
                int i = 0;
                for (double[] pt : pts) {
                    Vec3 target = new Vec3(pt[0], pt[1], pt[2]);
                    boolean first = rc.firstTick && i == 0;
                    List<TimeRecordBuffer.RecordedProjectile.RecordedImpact> tickImpacts = new ArrayList<>();
                    for (int ii = 0; ii < rc.impacts.size(); ii++) {
                        if (rc.firedImpacts.contains(ii)) {
                            continue;
                        }
                        var im = rc.impacts.get(ii);
                        if (target.distanceToSqr(im.x, im.y, im.z) <= 4.0D) {
                            tickImpacts.add(im);
                            rc.firedImpacts.add(ii);
                            rc.impactCursor = Math.max(rc.impactCursor, ii + 1);
                        }
                    }
                    boolean endpoint = progress >= 1.0D && i == pts.size() - 1;
                    ball.stepPhantomReplay(level, target, true, first, null, tickImpacts, endpoint);
                    rc.firstTick = false;
                    i++;
                }
                if (pts.isEmpty()) {
                    double[] pos = TimeInvertLogic.sampleRecallPosition(rc.path, progress);
                    if (pos != null) {
                        ball.setPos(pos[0], pos[1], pos[2]);
                    }
                }
                rc.lastProgress = progress;
            }
            if (progress >= 1.0D) {
                RECALLS.remove(player.getUUID());
                if (ball != null) {
                    ball.discard();
                }
                giveBack(player, rc);
            }
        });
    }
    private static void giveBack(ServerPlayer player, Recall rc) {
        var inv = player.getInventory();
        ItemStack item = rc.item.isEmpty() ? new ItemStack(ModItems.INVERT_BALL.get()) : rc.item.copyWithCount(1);
        if (rc.source == Source.FLAIL) {
            // 严禁 inv.add 复制流星锤：原锤仍在背包，只需清掉投掷态标记恢复持锤贴图
            clearFlailInvertState(player);
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
            player.getInventory().setChanged();
            return;
        }
        if (rc.source == Source.CROSSBOW) {
            ItemStack crossbow = rc.slot >= 0 && rc.slot < inv.getContainerSize()
                    ? inv.getItem(rc.slot) : ItemStack.EMPTY;
            if (crossbow.isEmpty() || !(crossbow.getItem() instanceof CrossbowItem)) {
                crossbow = ItemStack.EMPTY;
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack s = inv.getItem(i);
                    if (!s.isEmpty() && s.getItem() instanceof CrossbowItem) {
                        crossbow = s;
                        break;
                    }
                }
            }
            if (!crossbow.isEmpty()) {
                crossbow.set(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES,
                        ChargedProjectiles.ofNonEmpty(List.of(item)));
            } else {
                inv.add(item);
            }
            return;
        }
        if (rc.slot >= 0 && rc.slot < inv.getContainerSize() && inv.getItem(rc.slot).isEmpty()) {
            inv.setItem(rc.slot, item);
        } else {
            inv.add(item);
        }
    }

    // ============================================================
    //  退出 / 迷失 / 湮灭
    // ============================================================

    /** 退出逆流：清锚点 / 蓝 CD / 白 CD、开始倒卷、生成蓝色逆虚影 */
    public static void exitInvert(ServerPlayer player) {
        State st = ACTIVE.remove(player.getUUID());
        if (st == null) {
            return;
        }
        if (player.level() instanceof ServerLevel graceLevel) {
            ANNIHILATION_GRACE_UNTIL.put(player.getUUID(),
                    graceLevel.getGameTime() + Config.invertPhantomCollisionDelayTicks());
        }
        removeAnchor(player, st);
        // 先剥掉蓝色 CD 槽标记（让刚用完的逆流流星锤回归 invert_flail 组）
        clearActiveSlotMarkers(player);
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (isInvertHolding(s)) {
                player.getCooldowns().addCooldown(s, Config.invertCooldownTicks());
            }
        }
        ItemStack offStack = player.getOffhandItem();
        if (isInvertHolding(offStack)) {
            player.getCooldowns().addCooldown(offStack, Config.invertCooldownTicks());
        }
        sendState(player, false, Vec3.ZERO, 0.0D, -1, 0, 0);

        // 白色 CD 也覆盖收纳袋里的逆流球
        for (ItemStack s : BallPouchHelper.allBalls(player)) {
            if (isInvertHolding(s)) {
                player.getCooldowns().addCooldown(s, Config.invertCooldownTicks());
            }
        }

        // 蓝色逆虚影：与红虚影共享 sessionId，使用顺流帧列表（倒放由虚影自身游标驱动）
        if (player.level() instanceof ServerLevel curLevel
                && (st.frames.isEmpty()
                        || st.frames.get(st.frames.size() - 1).recordTick < (int) curLevel.getGameTime())) {
            st.frames.add(captureFrame(player).copy());
        }
        spawnPhantom(player, st.sessionId, st.frames, st.actions, st.projectiles, false);

        // 红色正虚影切换为正向播放余下录像
        if (player.level() instanceof ServerLevel level) {
            for (TimePhantomEntity ph : level.getEntitiesOfClass(TimePhantomEntity.class,
                    new net.minecraft.world.phys.AABB(st.center, st.center).inflate(st.radius + 16.0D),
                    e -> e.isAlive() && player.getUUID().equals(e.getOwnerId()) && e.isRed())) {
                ph.switchToForward();
            }
            // 登记待消散批次（400 刻安全兜底）
            long expire = level.getGameTime() + 400L;
            PENDING_SESSIONS.put(st.sessionId, new PendingSession(expire, level.dimension()));
            tickPendingSessions(level.getServer(), level.getGameTime());
        }

        if (!st.trace.isEmpty()) {
            Recall rc = new Recall();
            rc.playerId = player.getUUID();
            rc.ballId = st.ballId;
            rc.path = new ArrayList<>(st.trace);
            rc.startTick = player.level().getGameTime();
            rc.durationTicks = Config.invertRecallDurationTicks();
            rc.item = st.recallItem;
            rc.source = st.source;
            rc.slot = st.sourceSlot;
            rc.peakSpeed = st.peakSpeed;
            rc.lastProgress = 0.0D;
            rc.firstTick = true;
            for (TimeRecordBuffer.RecordedProjectile.RecordedImpact im : st.impacts) {
                rc.impacts.add(im.copy());
            }
            RECALLS.put(player.getUUID(), rc);
            if (player.level() instanceof ServerLevel level) {
                BallProjectile ball = findBall(level, st.ballId);
                double[] endPt = rc.path.get(rc.path.size() - 1);
                boolean needsRebuild = false;
                if (ball == null) {
                    ItemStack ballStack = FlailItem.isFlail(rc.item)
                            ? FlailItem.ballOfReadOnly(rc.item) : rc.item;
                    if (ballStack == null || ballStack.isEmpty()) {
                        ballStack = new ItemStack(ModItems.INVERT_BALL.get());
                    }
                    BallBehavior.BallProfile prof = BallBehavior.profileFor(ballStack);
                    ball = new BallProjectile(level, player, ballStack.copyWithCount(1));
                    ball.setDamage(prof.damage());
                    ball.setWeight(prof.weight());
                    ball.setBounce(prof.bounce());
                    ball.setToughness(prof.toughness());
                    if (prof.penetration() > 0) {
                        ball.setPierceLevel(prof.penetration());
                    }
                    needsRebuild = true;
                }
                // 先完成全部状态打标，再决定是否入世界
                ball.setSettled(false);
                ball.setPhantomOwned(true);
                ball.setPhantomReplay(true);
                ball.setPhantomFallbackSpeed(rc.peakSpeed > 0.05D ? rc.peakSpeed
                        : BallBehavior.profileFor(rc.item).physicalVelocity());
                ball.resetPhantomReplayState();
                int entityImpactCount = 0;
                for (TimeRecordBuffer.RecordedProjectile.RecordedImpact im : st.impacts) {
                    if (im != null && im.entityHit) {
                        entityImpactCount++;
                    }
                }
                ball.setPhantomRecordedHitCount(entityImpactCount);
                ball.addTag("rc_phantom_proj");
                ball.noPhysics = true;
                ball.setNoGravity(true);
                ball.setDeltaMovement(Vec3.ZERO);
                ball.setPos(endPt[0], endPt[1], endPt[2]);
                if (needsRebuild) {
                    final BallProjectile finalBall = ball;
                    runInPhantomReplay(() -> level.addFreshEntity(finalBall));
                    rc.ballId = finalBall.getUUID();
                }
            }
            PacketDistributor.sendToPlayer(player, new RecallInvertPayload(rc.durationTicks));
    } else if (st.source == Source.FLAIL) {
        discardBall(player, st.ballId);
        clearFlailInvertState(player);
    }
    }
    private static void lost(ServerPlayer player, State st) {
        abortInvertSilently(player, false);
        sendState(player, false, Vec3.ZERO, 0.0D, -2, 0, 0);
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (level.getServer() != null ? LostDismissData.isEnabled(level) : isLostDismissEnabled()) {
            PENDING_LOST_KICK.put(player.getUUID(), level.getGameTime() + 2L);
            return;
        }

        // ===== 非踢出迷失惩罚：旁观者 3 秒 + 每 0.2 秒随机传送，结束后传回原地 =====
        long now = level.getGameTime();
        LostPunishment p = LOST_PUNISHMENTS.get(player.getUUID());
        if (p == null) {
            p = new LostPunishment();
            p.originDimension = level.dimension();
            p.originPos = player.position();
            p.originYRot = player.getYRot();
            p.originXRot = player.getXRot();
            p.previousGameMode = player.gameMode.getGameModeForPlayer();
            p.startTick = now;
            p.endTick = now + TimeInvertLogic.LOST_PUNISH_DURATION_TICKS;
            p.lastTpTick = now;
            p.lastSubtitleSec = -1;
            LOST_PUNISHMENTS.put(player.getUUID(), p);
        }

        player.setGameMode(GameType.SPECTATOR);
        if (player.connection != null) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 70, 5));
            player.connection.send(new ClientboundSetTitleTextPacket(
                    Component.translatable("message.rotation_craft.lost")));
            sendLostSubtitle(player, p, now);
        } else {
            p.lastSubtitleSec = TimeInvertLogic.lostPunishRemainSeconds(p.endTick, now);
        }
    }

    /** 迷失惩罚期间：每秒刷新倒计时副标题，并每 4 刻随机传送一次（不显示传送信息） */
    private static void tickLostPunishment(ServerPlayer player, ServerLevel level,
                                           LostPunishment p, long now) {
        sendLostSubtitle(player, p, now);
        if (!TimeInvertLogic.shouldLostPunishTeleport(now, p.lastTpTick)) {
            return;
        }
        p.lastTpTick = now;
        ServerLevel originLevel = level.getServer() == null ? null
                : level.getServer().getLevel(p.originDimension);
        if (originLevel == null) {
            originLevel = level;
        }
        var random = originLevel.getRandom();
        double[] offset = TimeInvertLogic.lostPunishOffset(
                random.nextDouble(), random.nextDouble(), random.nextDouble());
        double tx = p.originPos.x + offset[0];
        double ty = p.originPos.y + offset[1];
        double tz = p.originPos.z + offset[2];
        var border = originLevel.getWorldBorder();
        double[] pos = TimeInvertLogic.clipLostPunishPosition(tx, ty, tz,
                originLevel.getMinY(), originLevel.getMaxY(),
                border.getMinX(), border.getMaxX(), border.getMinZ(), border.getMaxZ());
        player.teleportTo(originLevel, pos[0], pos[1], pos[2], Set.of(),
                player.getYRot(), player.getXRot(), false);
    }

    private static void sendLostSubtitle(ServerPlayer player, LostPunishment p, long now) {
        int remainSec = TimeInvertLogic.lostPunishRemainSeconds(p.endTick, now);
        if (remainSec == p.lastSubtitleSec) {
            return;
        }
        p.lastSubtitleSec = remainSec;
        if (player.connection != null) {
            player.connection.send(new ClientboundSetSubtitleTextPacket(
                    Component.literal(String.valueOf(remainSec))));
        }
    }

    /** 结束迷失惩罚：传回原维度原点与原朝向、清速度/摔落距离、恢复原游戏模式、清空标题 */
    private static void finishLostPunishment(ServerPlayer player, LostPunishment p) {
        if (player == null || p == null) {
            return;
        }
        LOST_PUNISHMENTS.remove(player.getUUID(), p);
        ServerLevel originLevel = player.level().getServer() == null ? null
                : player.level().getServer().getLevel(p.originDimension);
        if (originLevel != null && p.originPos != null) {
            player.teleportTo(originLevel, p.originPos.x, p.originPos.y, p.originPos.z, Set.of(),
                    p.originYRot, p.originXRot, false);
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        player.setGameMode(p.previousGameMode != null ? p.previousGameMode : GameType.SURVIVAL);
        if (player.connection != null) {
            player.connection.send(new ClientboundClearTitlesPacket(true));
        }
    }

    /**
     * 静默中止逆流（不生成蓝色逆虚影）：只做彻底清理。
     * 用于湮灭 / 正常死亡 / 登出 / 迷失等「不再播放虚影」的路径。
     */
    public static void abortInvertSilently(ServerPlayer player) {
        abortInvertSilently(player, true);
    }

    public static void abortInvertSilently(ServerPlayer player, boolean notifyClient) {
        if (player == null) {
            return;
        }
        UUID id = player.getUUID();
        State st = ACTIVE.remove(id);
        boolean flailSource = false;
        if (st != null) {
            discardBall(player, st.ballId);
            flailSource = st.source == Source.FLAIL;
            if (st.sessionId != null) {
                PENDING_SESSIONS.remove(st.sessionId);
                SESSION_PHANTOMS.remove(st.sessionId);
            }
        }
        Recall rc = RECALLS.remove(id);
        if (rc != null) {
            discardBall(player, rc.ballId);
            flailSource = flailSource || rc.source == Source.FLAIL;
        }
        clearActiveSlotMarkers(player);
        if (flailSource) {
            clearFlailInvertState(player);
        }
        RECORDS.remove(id);
        PENDING_LOST_KICK.remove(id);
        ANNIHILATION_GRACE_UNTIL.remove(id);
        removeAllAnchors(player);
        if (player.level() instanceof ServerLevel level) {
            for (TimePhantomEntity ph : level.getEntitiesOfClass(TimePhantomEntity.class,
                    player.getBoundingBox().inflate(300.0D),
                    e -> e.isAlive() && id.equals(e.getOwnerId()))) {
                ph.discard();
            }
        }
        if (notifyClient) {
            clearInvertCooldowns(player);
            sendState(player, false, Vec3.ZERO, 0.0D, -1, 0, 0);
        }
    }

    /** 扫全背包清掉所有时空锚（玩家可能挪动过锚点位置） */
    private static void removeAllAnchors(ServerPlayer player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.getItem() == ModItems.INVERT_ANCHOR.get()) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    /** 未带蓝色 CD 槽标记的逆流物品才进白色 CD */
    private static void addWhiteCdIfInvert(ServerPlayer player, ItemStack s, int duration) {
        if (s == null || s.isEmpty() || !isInvertHolding(s)) {
            return;
        }
        if (Boolean.TRUE.equals(s.get(ModComponents.INVERT_ACTIVE_SLOT.get()))) {
            return;
        }
        player.getCooldowns().addCooldown(s, duration);
    }

    /** 剥离背包 / 副手 / 光标上所有蓝色 CD 槽标记 */
    private static void clearActiveSlotMarkers(ServerPlayer player) {
        if (player == null) {
            return;
        }
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && Boolean.TRUE.equals(s.get(ModComponents.INVERT_ACTIVE_SLOT.get()))) {
                s.remove(ModComponents.INVERT_ACTIVE_SLOT.get());
            }
        }
        ItemStack off = player.getOffhandItem();
        if (!off.isEmpty() && Boolean.TRUE.equals(off.get(ModComponents.INVERT_ACTIVE_SLOT.get()))) {
            off.remove(ModComponents.INVERT_ACTIVE_SLOT.get());
        }
        if (player.containerMenu != null) {
            ItemStack carried = player.containerMenu.getCarried();
            if (!carried.isEmpty() && Boolean.TRUE.equals(carried.get(ModComponents.INVERT_ACTIVE_SLOT.get()))) {
                carried.remove(ModComponents.INVERT_ACTIVE_SLOT.get());
            }
        }
    }

    /** 清理玩家背包与副手所有逆流流星锤的投掷 / 回收状态与蓝色 CD 槽标记 */
    private static void clearFlailInvertState(ServerPlayer player) {
        if (player == null) {
            return;
        }
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            cleanFlailItemState(inv.getItem(i));
        }
        cleanFlailItemState(player.getOffhandItem());
    }

    private static void cleanFlailItemState(ItemStack s) {
        if (s == null || s.isEmpty()) {
            return;
        }
        if (!FlailItem.isFlail(s) || !FlailItem.profileOf(s).hasFlag(BallBehavior.BallProfile.FLAG_INVERT)) {
            return;
        }
        FlailItem.setCasting(s, false);
        FlailItem.markRetrieving(s, false);
        FlailItem.markRecovered(s, false);
        if (Boolean.TRUE.equals(s.get(ModComponents.INVERT_ACTIVE_SLOT.get()))) {
            s.remove(ModComponents.INVERT_ACTIVE_SLOT.get());
        }
    }

    /** 清理玩家背包与收纳袋里逆流球的冷却 */
    private static void clearInvertCooldowns(ServerPlayer player) {
        var cds = player.getCooldowns();
        cds.removeCooldown(CooldownGroups.INVERT_ACTIVE);
        cds.removeCooldown(CooldownGroups.INVERT_FLAIL);
        cds.removeCooldown(CooldownGroups.INVERT_COMBO);
        cds.removeCooldown(CooldownGroups.INVERT_CLUSTER);
        var invertBallId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(ModItems.INVERT_BALL.get());
        if (invertBallId != null) {
            cds.removeCooldown(invertBallId);
        }
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (isInvertHolding(s)) {
                cds.removeCooldown(cds.getCooldownGroup(s));
            }
        }
        for (ItemStack s : BallPouchHelper.allBalls(player)) {
            if (isInvertHolding(s)) {
                cds.removeCooldown(cds.getCooldownGroup(s));
            }
        }
    }

    private static void annihilate(ServerPlayer player) {
        if (player.isDeadOrDying() || !player.isAlive()) {
            return;
        }
        if (player.hasEffect(ModEffects.IMMORTAL)) {
            return;
        }
        abortInvertSilently(player);
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        player.setData(ModAttachments.ANNIHILATED.get(), true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.PLAYER_ANNIHILATE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.PORTAL, player.getX(),
                player.getY() + player.getBbHeight() * 0.5D, player.getZ(),
                80, 0.45D, player.getBbHeight() * 0.45D, 0.45D, 0.3D);
        player.hurtServer(level, BallDamageTypes.annihilation(level), Float.MAX_VALUE);
        if (player.isAlive()) {
            player.kill(level);
        }
    }

    private static void discardBall(ServerPlayer player, UUID ballId) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BallProjectile ball = findBall(level, ballId);
        if (ball != null) {
            ball.discard();
        }
    }

    private static void removeAnchor(ServerPlayer player, State st) {
        removeAllAnchors(player);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            UUID id = sp.getUUID();
            ACTIVE.remove(id);
            RECALLS.remove(id);
            LOST.remove(id);
            PENDING_LOST_KICK.remove(id);
            ANNIHILATION_GRACE_UNTIL.remove(id);
            LOST_PUNISHMENTS.remove(id);
            removeAllAnchors(sp);
            clearActiveSlotMarkers(sp);
            sendState(sp, false, Vec3.ZERO, 0.0D, -1, 0, 0);
            sp.setData(ModAttachments.ANNIHILATED.get(), false);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setData(ModAttachments.ANNIHILATED.get(), false);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            // 注意：这里绝不能清 LOST —— 退服播报的事件监听稍后要读它
            abortInvertSilently(sp, false);
            clearActiveSlotMarkers(sp);
            LostPunishment p = LOST_PUNISHMENTS.get(sp.getUUID());
            if (p != null) {
                finishLostPunishment(sp, p);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            RECORDS.remove(sp.getUUID());
            // 此时 sp.level() 已切到目标维度：清理旧维度残留必须用 event.getFrom()
            ServerLevel fromLevel = sp.level().getServer() == null ? null
                    : sp.level().getServer().getLevel(event.getFrom());
            if (ACTIVE.containsKey(sp.getUUID()) || RECALLS.containsKey(sp.getUUID())) {
                abortInvertSilently(sp);
            }
            if (fromLevel != null) {
                for (TimePhantomEntity ph : fromLevel.getEntitiesOfClass(TimePhantomEntity.class,
                        new net.minecraft.world.phys.AABB(-3.0E7D, -3.0E7D, -3.0E7D,
                                3.0E7D, 3.0E7D, 3.0E7D),
                        e -> sp.getUUID().equals(e.getOwnerId()))) {
                    if (ph.isAlive()) {
                        ph.discard();
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        for (UUID id : new ArrayList<>(LOST_PUNISHMENTS.keySet())) {
            LostPunishment p = LOST_PUNISHMENTS.get(id);
            ServerPlayer sp = event.getServer().getPlayerList().getPlayer(id);
            if (p != null && sp != null) {
                finishLostPunishment(sp, p);
            }
        }
        LOST_PUNISHMENTS.clear();
        ACTIVE.clear();
        RECALLS.clear();
        RECORDS.clear();
        LOST.clear();
        PENDING_SESSIONS.clear();
        SESSION_PHANTOMS.clear();
        PENDING_LOST_KICK.clear();
        ANNIHILATION_GRACE_UNTIL.clear();
        com.mcmodworkspace.rotationcraft.PhantomIFrameTracker.clear();
        TimePhantomEntity.clearDeferredDiscard();
    }

    private static void sendState(ServerPlayer player, boolean active, Vec3 center,
                                  double radius, int blueSlot, int blueTicks, int blueTotal) {
        PacketDistributor.sendToPlayer(player, new SyncInvertStatePayload(
                active, center.x, center.y, center.z, radius, blueSlot, blueTicks, blueTotal));
    }

    // ============================================================
    //  动作录制（破坏 / 放置 / 挥砍 / 投掷）+ 弹射物轨迹录制
    // ============================================================

    private static void recordAction(ServerPlayer player, TimeRecordBuffer.Action action) {
        if (player == null || action == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        UUID id = player.getUUID();
        State st = ACTIVE.get(id);
        if (st != null) {
            TimeRecordBuffer.Action copy = action.copy();
            copy.recordTick = (int) level.getGameTime();
            st.actions.add(copy);
            if (st.actions.size() > 560) {
                st.actions.remove(0);
            }
            return;
        }
        if (!holdsInvertBall(player)) {
            return;
        }
        TimeRecordBuffer rec = RECORDS.computeIfAbsent(id, k -> new TimeRecordBuffer());
        TimeRecordBuffer.Action copy = action.copy();
        copy.recordTick = (int) level.getGameTime();
        rec.addAction(copy);
    }

    /** 供投掷 / 发射入口调用：记录一次 KIND_THROW 动作 */
    public static void recordThrowAction(ServerPlayer player, ItemStack stack,
                                         double x, double y, double z,
                                         double vx, double vy, double vz, float yaw) {
        if (player == null) {
            return;
        }
        TimeRecordBuffer.Action a = new TimeRecordBuffer.Action();
        a.kind = TimeRecordBuffer.Action.KIND_THROW;
        a.stack = stack == null ? ItemStack.EMPTY : stack.copyWithCount(1);
        a.x = x;
        a.y = y;
        a.z = z;
        a.vx = vx;
        a.vy = vy;
        a.vz = vz;
        a.yaw = yaw;
        recordAction(player, a);
    }

    private static void initProjectileMetrics(TimeRecordBuffer.RecordedProjectile rp, Entity entity, ItemStack stack) {
        if (entity instanceof BallPhysicsCore bp) {
            float dmg = bp.getDamage() > 0.0F ? bp.getDamage()
                    : BallBehavior.profileFor(stack).damage();
            rp.baseDamage = dmg;
            double profileVel = stack != null && !stack.isEmpty()
                    ? BallBehavior.profileFor(stack).physicalVelocity() : 0.0D;
            rp.peakSpeed = Math.max(bp.getDeltaMovement().length(), profileVel);
            rp.firedTraits = bp.getFiredTraitsBits();
            rp.peakHeat = bp.getHeatValue();
        } else if (entity instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow) {
            // MC 26.3 的 AbstractArrow 没有公开 getBaseDamage()，原版基础伤害为 2.0
            rp.baseDamage = 2.0F;
            rp.peakSpeed = arrow.getDeltaMovement().length();
        } else {
            if (stack != null && !stack.isEmpty()) {
                rp.baseDamage = BallBehavior.profileFor(stack).damage();
            }
            rp.peakSpeed = entity.getDeltaMovement().length();
        }
    }

    private static TimeRecordBuffer.RecordedProjectile buildRecordedProjectile(ServerLevel level, Entity entity,
                                                                              ItemStack stack, boolean isArrow) {
        TimeRecordBuffer.RecordedProjectile rp = new TimeRecordBuffer.RecordedProjectile();
        rp.realEntityId = entity.getUUID();
        rp.stack = stack == null ? ItemStack.EMPTY : stack.copyWithCount(1);
        rp.isArrow = isArrow;
        rp.projKind = classifyProjectileKind(entity, isArrow);
        rp.startRecordTick = (int) level.getGameTime();
        rp.endRecordTick = rp.startRecordTick;
        initProjectileMetrics(rp, entity, stack);
        rp.positions.add(new double[]{entity.getX(), entity.getY(), entity.getZ()});
        return rp;
    }

    /**
     * 登记一发真实弹射物（球 / 原版箭 / 药水 / 风弹 / 第三方模组弹射物）的逐刻轨迹录制。
     * 录制落入当前状态：逆流期写入 {@code st.projectiles}；否则写入普通录制缓冲。
     */
    public static void trackProjectile(ServerPlayer player, Entity entity, ItemStack stack, boolean isArrow) {
        if (player == null || entity == null) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (entity instanceof BallPhysicsCore bp && bp.isPhantomOwned()) {
            return;
        }
        if (entity.entityTags().contains("rc_phantom_proj")) {
            return;
        }
        UUID id = player.getUUID();
        State st = ACTIVE.get(id);
        if (findRecordedProjectile(st, RECORDS.get(id), entity.getUUID()) != null) {
            return;   // 同一发弹射物只录一份（手扔 / 弩射可能被多处入口调用）
        }
        if (st == null && stack != null && !stack.isEmpty() && isInvertHolding(stack)) {
            return;
        }
        if (st == null && !holdsInvertBall(player)) {
            return;
        }
        if (st != null) {
            st.projectiles.add(buildRecordedProjectile(level, entity, stack, isArrow));
            return;
        }
        TimeRecordBuffer rec = RECORDS.computeIfAbsent(id, k -> new TimeRecordBuffer());
        rec.addProjectile(buildRecordedProjectile(level, entity, stack, isArrow));
    }
    /** 逆流期弹射物轨迹逐刻推进 */
    private static void advanceStateProjectiles(ServerLevel level, State st) {
        if (st.projectiles.isEmpty()) {
            return;
        }
        int cur = (int) level.getGameTime();
        for (TimeRecordBuffer.RecordedProjectile rp : st.projectiles) {
            if (rp.realEntityId == null || cur < rp.startRecordTick) {
                continue;
            }
            Entity e = level.getEntity(rp.realEntityId);
            if (e == null || e.isRemoved()) {
                continue;
            }
            rp.peakSpeed = Math.max(rp.peakSpeed, e.getDeltaMovement().length());
            if (e instanceof BallPhysicsCore bp) {
                int bits = bp.getFiredTraitsBits();
                if (bits != 0) {
                    rp.firedTraits = bits;
                }
                rp.peakHeat = Math.max(rp.peakHeat, bp.getHeatValue());
                if (bp.getDamage() > 0.0F) {
                    rp.baseDamage = Math.max(rp.baseDamage, bp.getDamage());
                }
            }
            while (rp.positions.size() < cur - rp.startRecordTick + 1) {
                rp.positions.add(new double[]{e.getX(), e.getY(), e.getZ()});
            }
            rp.endRecordTick = Math.max(rp.endRecordTick, cur);
            if (e instanceof BallPhysicsCore bp) {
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
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreakBlock(BreakBlockEvent event) {
        if (isReplayingPhantomEffect()) {
            return;
        }
        if (!(event.getPlayer() instanceof ServerPlayer sp)) {
            return;
        }
        TimeRecordBuffer.Action a = new TimeRecordBuffer.Action();
        a.kind = TimeRecordBuffer.Action.KIND_BREAK;
        a.pos = event.getPos();
        a.state = event.getState();
        recordAction(sp, a);
    }

    @SubscribeEvent
    public static void onMultiPlaceBlock(BlockEvent.EntityMultiPlaceEvent event) {
        if (isReplayingPhantomEffect()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        for (var snap : event.getReplacedBlockSnapshots()) {
            if (snap == null || snap.getPos() == null) {
                continue;
            }
            TimeRecordBuffer.Action a = new TimeRecordBuffer.Action();
            a.kind = TimeRecordBuffer.Action.KIND_PLACE;
            a.pos = snap.getPos();
            a.state = sp.level().getBlockState(snap.getPos());
            recordAction(sp, a);
        }
    }

    @SubscribeEvent
    public static void onPlaceBlock(BlockEvent.EntityPlaceEvent event) {
        if (isReplayingPhantomEffect()) {
            return;
        }
        if (event instanceof BlockEvent.EntityMultiPlaceEvent) {
            return;   // 多格放置由 onMultiPlaceBlock 统一记录全部快照
        }
        if (!(event.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        TimeRecordBuffer.Action a = new TimeRecordBuffer.Action();
        a.kind = TimeRecordBuffer.Action.KIND_PLACE;
        a.pos = event.getPos();
        a.state = event.getPlacedBlock();
        recordAction(sp, a);
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (isReplayingPhantomEffect()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        Entity target = event.getTarget();
        if (target == null) {
            return;
        }
        TimeRecordBuffer.Action a = new TimeRecordBuffer.Action();
        a.kind = TimeRecordBuffer.Action.KIND_ATTACK;
        a.stack = sp.getMainHandItem().copy();
        a.targetEntityId = target.getUUID();
        net.minecraft.world.phys.Vec3 center = target.getBoundingBox().getCenter();
        a.x = center.x;
        a.y = center.y;
        a.z = center.z;
        a.yaw = sp.getYRot();
        a.reach = (float) Math.max(3.0D, Math.max(sp.entityInteractionRange(),
                sp.getAttackRangeWith(a.stack).effectiveMaxRange(sp)));

        float base = (float) sp.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float withEnch = base;
        if (sp.level() instanceof ServerLevel sl) {
            DamageSource previewSrc = sl.damageSources().playerAttack(sp);
            withEnch = EnchantmentHelper.modifyDamage(sl, a.stack, target, previewSrc, base);
        }
        float scale = sp.getAttackStrengthScale(0.5F);
        boolean crit = scale > 0.9F && sp.fallDistance > 0.0D && !sp.onGround()
                && !sp.onClimbable() && !sp.isInWater() && !sp.isPassenger() && !sp.isSprinting();
        float baseScaled = base * (0.2F + scale * scale * 0.8F);
        float bonusScaled = Math.max(0.0F, withEnch - base) * scale;
        float est = (baseScaled + bonusScaled) * (crit ? 1.5F : 1.0F);
        a.damage = Math.max(1.0F, est);
        a.damageKind = TimeInvertLogic.DMG_PLAYER_ATTACK;
        a.critical = crit;
        a.sprintingAttack = sp.isSprinting();
        recordAction(sp, a);
    }

    private static TimeRecordBuffer.RecordedProjectile findRecordedProjectile(State st, TimeRecordBuffer rec,
                                                                              UUID entityId) {
        if (entityId == null) {
            return null;
        }
        if (st != null) {
            for (TimeRecordBuffer.RecordedProjectile rp : st.projectiles) {
                if (entityId.equals(rp.realEntityId)) {
                    return rp;
                }
            }
        }
        if (rec != null) {
            for (TimeRecordBuffer.RecordedProjectile rp : rec.rawProjectiles()) {
                if (entityId.equals(rp.realEntityId)) {
                    return rp;
                }
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (isReplayingPhantomEffect()) {
            return;
        }
        DamageSource src = event.getSource();
        if (!(src.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim == sp) {
            return;
        }
        Entity direct = src.getDirectEntity();
        if (direct instanceof TimePhantomEntity) {
            return;
        }
        if (direct instanceof BallPhysicsCore bp && bp.isPhantomOwned()) {
            return;
        }
        if (direct != null && direct.entityTags().contains("rc_phantom_proj")) {
            return;
        }
        float realAmt = event.getAmount();
        if (realAmt <= 0.0F) {
            return;
        }
        UUID targetId = victim.getUUID();
        State st = ACTIVE.get(sp.getUUID());
        TimeRecordBuffer rec = RECORDS.get(sp.getUUID());

        // 分支 B：弹射物命中 → 记入该弹射物的 hitEvents
        if (direct instanceof net.minecraft.world.entity.projectile.Projectile proj) {
            TimeRecordBuffer.RecordedProjectile rp = findRecordedProjectile(st, rec, proj.getUUID());
            if (rp != null) {
                if (rp.hitEvents.size() < 64) {
                    TimeRecordBuffer.RecordedProjectile.RecordedHit h =
                            new TimeRecordBuffer.RecordedProjectile.RecordedHit();
                    h.recordTick = (int) level.getGameTime();
                    h.targetId = targetId;
                    net.minecraft.world.phys.Vec3 c = victim.getBoundingBox().getCenter();
                    h.x = c.x;
                    h.y = c.y;
                    h.z = c.z;
                    h.damage = realAmt;
                    h.damageType = src.typeHolder();
                    rp.hitEvents.add(h);
                }
                rp.recordedMaxDamage = Math.max(rp.recordedMaxDamage, realAmt);
            }
            return;
        }

        // 分支 A：direct == sp 直接攻击
        if (direct == sp) {
            int kind = TimeInvertLogic.classifyMeleeDamageKind(
                    src.is(DamageTypes.PLAYER_ATTACK), src.is(DamageTypes.SPEAR),
                    src.is(DamageTypes.MACE_SMASH));
            if (kind < 0) {
                kind = TimeInvertLogic.DMG_PLAYER_ATTACK;
            }
            if (st != null) {
                int cur = (int) level.getGameTime();
                for (int i = st.actions.size() - 1; i >= 0; i--) {
                    TimeRecordBuffer.Action a = st.actions.get(i);
                    if (a.kind != TimeRecordBuffer.Action.KIND_ATTACK) {
                        continue;
                    }
                    if (Math.abs(a.recordTick - cur) > 2) {
                        continue;
                    }
                    if (!targetId.equals(a.targetEntityId)) {
                        continue;
                    }
                    a.damage = realAmt;
                    a.damageKind = kind;
                    a.damageTypeHolder = src.typeHolder();
                    return;
                }
            } else if (rec != null) {
                if (rec.updateLatestAttackDamage(targetId, rec.maxTick(), realAmt, kind)) {
                    rec.setLatestAttackDamageType(targetId, rec.maxTick(), src.typeHolder());
                    return;
                }
            }
            ItemStack weapon = sp.isUsingItem() && !sp.getUseItem().isEmpty()
                    ? sp.getUseItem().copy() : sp.getMainHandItem().copy();
            TimeRecordBuffer.Action a = new TimeRecordBuffer.Action();
            a.kind = TimeRecordBuffer.Action.KIND_ATTACK;
            a.stack = weapon;
            a.targetEntityId = targetId;
            net.minecraft.world.phys.Vec3 center = victim.getBoundingBox().getCenter();
            a.x = center.x;
            a.y = center.y;
            a.z = center.z;
            a.yaw = sp.getYRot();
            a.reach = (float) Math.max(3.0D, Math.max(sp.entityInteractionRange(),
                    sp.getAttackRangeWith(weapon).effectiveMaxRange(sp)));
            a.damage = realAmt;
            a.damageKind = kind;
            a.damageTypeHolder = src.typeHolder();
            a.sprintingAttack = sp.isSprinting();
            recordAction(sp, a);
            return;
        }

        // 分支 C：间接 / AOE / 法术 / 爆炸 / 召唤物伤害
        if (direct instanceof BallPhysicsCore) {
            return;   // 本模组球自身附带伤害：回放时会完整重放，不重复记
        }
        TimeRecordBuffer.Action a = new TimeRecordBuffer.Action();
        a.kind = TimeRecordBuffer.Action.KIND_INDIRECT_DAMAGE;
        a.targetEntityId = targetId;
        net.minecraft.world.phys.Vec3 center = victim.getBoundingBox().getCenter();
        a.x = center.x;
        a.y = center.y;
        a.z = center.z;
        a.damage = realAmt;
        a.damageTypeHolder = src.typeHolder();
        a.stack = sp.getMainHandItem().copy();
        a.yaw = sp.getYRot();
        recordAction(sp, a);
    }

    private static ItemStack projectileDisplayStack(net.minecraft.world.entity.projectile.Projectile proj) {
        if (proj instanceof BallPhysicsCore bp) {
            ItemStack s = bp.getItem();
            return s == null ? ItemStack.EMPTY : s.copy();
        }
        if (proj instanceof net.minecraft.world.entity.projectile.ItemSupplier is) {
            ItemStack s = is.getItem();
            return s == null ? ItemStack.EMPTY : s.copy();
        }
        if (proj instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow) {
            ItemStack s = arrow.getPickupItemStackOrigin();
            return s == null ? ItemStack.EMPTY : s.copy();
        }
        return ItemStack.EMPTY;
    }

    private static int classifyProjectileKind(Entity entity, boolean isArrow) {
        if (entity instanceof BallPhysicsCore) {
            return TimeRecordBuffer.RecordedProjectile.PROJ_BALL;
        }
        if (entity instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow) {
            return TimeRecordBuffer.RecordedProjectile.PROJ_ARROW;
        }
        if (entity instanceof net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion) {
            return TimeRecordBuffer.RecordedProjectile.PROJ_POTION;
        }
        if (entity instanceof net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge) {
            return TimeRecordBuffer.RecordedProjectile.PROJ_WIND_CHARGE;
        }
        return isArrow ? TimeRecordBuffer.RecordedProjectile.PROJ_ARROW
                : TimeRecordBuffer.RecordedProjectile.PROJ_GENERIC;
    }

    @SubscribeEvent
    public static void onPhantomSplitJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) {
            return;
        }
        Entity splitEntity = event.getEntity();
        if (!splitEntity.entityTags().contains("rc_phantom_split")) {
            return;
        }
        // 重启后游离的孤儿分裂实体：附近没有活跃所属虚影 → 自动清理
        if (sl.getEntitiesOfClass(TimePhantomEntity.class,
                splitEntity.getBoundingBox().inflate(96.0D),
                TimePhantomEntity::isAlive).isEmpty()) {
            splitEntity.discard();
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (isReplayingPhantomEffect()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel) || event.loadedFromDisk()) {
            return;
        }
        if (!(event.getEntity() instanceof net.minecraft.world.entity.projectile.Projectile proj)) {
            return;
        }
        if (!(proj.getOwner() instanceof ServerPlayer sp)) {
            return;
        }
        if (proj.entityTags().contains("rc_phantom_proj")) {
            return;
        }
        if (proj instanceof BallPhysicsCore bp && bp.isPhantomOwned()) {
            return;
        }
        if (proj instanceof com.mcmodworkspace.rotationcraft.entity.DripstoneShard) {
            return;
        }
        ItemStack stack = projectileDisplayStack(proj);
        State st = ACTIVE.get(sp.getUUID());
        if (st == null && !stack.isEmpty() && isInvertHolding(stack)) {
            return;   // 逆流球走 State.trace + tickRecall，绝不误录进红虚影 RECORDS
        }
        if (findRecordedProjectile(st, RECORDS.get(sp.getUUID()), proj.getUUID()) != null) {
            return;   // 已登记过的同一实体，去重
        }
        recordThrowAction(sp, stack,
                proj.getX(), proj.getY(), proj.getZ(),
                proj.getDeltaMovement().x, proj.getDeltaMovement().y, proj.getDeltaMovement().z,
                proj.getYRot());
        trackProjectile(sp, proj, stack,
                proj instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow);
    }

    @SubscribeEvent
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        if (event.getDamageSource().getDirectEntity() instanceof BallPhysicsCore bp
                && bp.isPhantomBackstab()) {
            event.setBlocked(false);
            event.setBlockedDamage(0.0F);
            return;
        }
        if (event.getDamageSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow
                && arrow.entityTags().contains("rc_phantom_arrow_backstab")) {
            event.setBlocked(false);
            event.setBlockedDamage(0.0F);
            return;
        }
        if (event.getDamageSource().getDirectEntity() instanceof TimePhantomEntity ph
                && ph.isReversePlaying()) {
            event.setBlocked(false);
            event.setBlockedDamage(0.0F);
            return;
        }
        if (event.getDamageSource().getDirectEntity() instanceof Entity e
                && e.entityTags().contains("rc_phantom_proj_backstab")) {
            event.setBlocked(false);
            event.setBlockedDamage(0.0F);
        }
    }

    @SubscribeEvent
    public static void onProjectileImpact(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
        if (isReplayingPhantomEffect()) {
            return;
        }
        if (!(event.getProjectile() instanceof net.minecraft.world.entity.projectile.Projectile proj)) {
            return;
        }
        if (!(proj.level() instanceof ServerLevel level)) {
            return;
        }
        if (proj instanceof BallPhysicsCore bp && bp.isPhantomOwned()) {
            return;
        }
        if (proj.entityTags().contains("rc_phantom_proj")) {
            return;
        }
        if (!(proj.getOwner() instanceof ServerPlayer sp)) {
            return;
        }
        net.minecraft.world.phys.HitResult hit = event.getRayTraceResult();
        Vec3 hitLoc = hit != null ? hit.getLocation() : proj.position();
        boolean entityHit = hit instanceof net.minecraft.world.phys.EntityHitResult;
        UUID hitTargetId = entityHit
                ? ((net.minecraft.world.phys.EntityHitResult) hit).getEntity().getUUID() : null;
        State st = ACTIVE.get(sp.getUUID());
        TimeRecordBuffer rec = RECORDS.get(sp.getUUID());
        List<TimeRecordBuffer.RecordedProjectile> candidates = new ArrayList<>();
        if (st != null) {
            candidates.addAll(st.projectiles);
        }
        if (rec != null) {
            candidates.addAll(rec.rawProjectiles());
        }
        for (TimeRecordBuffer.RecordedProjectile rp : candidates) {
            if (rp.realEntityId == null || !rp.realEntityId.equals(proj.getUUID())) {
                continue;
            }
            boolean inState = st != null && st.projectiles.contains(rp);
            int curTick = inState ? (int) level.getGameTime()
                    : Math.max(rp.endRecordTick, rec == null ? rp.endRecordTick : rec.maxTick());
            if (curTick <= rp.startRecordTick && rp.positions.size() == 1) {
                curTick = rp.startRecordTick + 1;
            }
            rp.peakSpeed = Math.max(rp.peakSpeed, proj.getDeltaMovement().length());
            double[] last = rp.positions.isEmpty()
                    ? new double[]{hitLoc.x, hitLoc.y, hitLoc.z}
                    : rp.positions.get(rp.positions.size() - 1);
            int need = curTick - rp.startRecordTick + 1;
            while (rp.positions.size() < need) {
                rp.positions.add(new double[]{last[0], last[1], last[2]});
            }
            int idx = curTick - rp.startRecordTick;
            if (idx >= 0) {
                while (rp.positions.size() <= idx) {
                    rp.positions.add(new double[]{last[0], last[1], last[2]});
                }
                rp.positions.set(idx, new double[]{hitLoc.x, hitLoc.y, hitLoc.z});
            }
            rp.endRecordTick = Math.max(rp.endRecordTick, curTick);
            rp.lastImpactPos = new double[]{hitLoc.x, hitLoc.y, hitLoc.z};
            rp.lastImpactTick = curTick;
            if (rp.impacts.size() < 32) {
                TimeRecordBuffer.RecordedProjectile.RecordedImpact im =
                        new TimeRecordBuffer.RecordedProjectile.RecordedImpact();
                im.recordTick = curTick;
                im.x = hitLoc.x;
                im.y = hitLoc.y;
                im.z = hitLoc.z;
                im.entityHit = entityHit;
                im.targetId = hitTargetId;
                rp.impacts.add(im);
            }
        }
        // 逆流球自身的撞击点：按撞击体 UUID 判定，记录进 st.trace 与 st.impacts
        if (st != null && proj.getUUID().equals(st.ballId)) {
            int cur = (int) level.getGameTime();
            if (st.trace.size() < 512) {
                st.trace.add(new double[]{hitLoc.x, hitLoc.y, hitLoc.z});
            }
            if (st.impacts.size() < 32) {
                TimeRecordBuffer.RecordedProjectile.RecordedImpact im =
                        new TimeRecordBuffer.RecordedProjectile.RecordedImpact();
                im.recordTick = cur;
                im.x = hitLoc.x;
                im.y = hitLoc.y;
                im.z = hitLoc.z;
                im.entityHit = entityHit;
                im.targetId = hitTargetId;
                st.impacts.add(im);
            }
        }
    }
    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer sp && ACTIVE.containsKey(sp.getUUID())) {
            event.setCanceled(true);
            ItemStack dropped = event.getEntity().getItem();
            if (!dropped.isEmpty()) {
                sp.getInventory().add(dropped.copy());
            }
            event.getEntity().discard();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp
                && (ACTIVE.containsKey(sp.getUUID()) || RECALLS.containsKey(sp.getUUID()))) {
            // 死亡时只静默清理，不再生成蓝色逆虚影
            abortInvertSilently(sp);
        }
    }

    // ============================================================
    //  右键蓝色 CD 槽（含副手 40）
    // ============================================================

    public static boolean isBlueCdClick(ServerPlayer sp, InteractionHand hand) {
        if (sp == null || hand == null) {
            return false;
        }
        State st = ACTIVE.get(sp.getUUID());
        if (st == null) {
            return false;
        }
        ItemStack held = sp.getItemInHand(hand);
        if (!held.isEmpty() && Boolean.TRUE.equals(held.get(ModComponents.INVERT_ACTIVE_SLOT.get()))) {
            return true;
        }
        if (st.source == Source.FLAIL && isInvertHolding(held)) {
            return true;
        }
        if (st.sourceSlot < 0) {
            return false;
        }
        if (hand == InteractionHand.MAIN_HAND) {
            return sp.getInventory().getSelectedSlot() == st.sourceSlot;
        }
        return hand == InteractionHand.OFF_HAND && st.sourceSlot == 40;
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer sp && isBlueCdClick(sp, event.getHand())) {
            exitInvert(sp);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }


    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer sp && isBlueCdClick(sp, event.getHand())) {
            exitInvert(sp);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer sp && isBlueCdClick(sp, event.getHand())) {
            exitInvert(sp);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        if (event.getEntity() instanceof ServerPlayer sp && isBlueCdClick(sp, event.getHand())) {
            exitInvert(sp);
        }
    }

    // ============================================================
    //  录制 & 虚影
    // ============================================================

    private static TimeRecordBuffer.Frame captureFrame(ServerPlayer p) {
        TimeRecordBuffer.Frame f = new TimeRecordBuffer.Frame();
        f.tick = p.tickCount;
        f.recordTick = (int) p.level().getGameTime();
        f.x = p.getX();
        f.y = p.getY();
        f.z = p.getZ();
        f.yaw = p.getYRot();
        f.pitch = p.getXRot();
        Vec3 v = p.getDeltaMovement();
        f.vx = v.x;
        f.vy = v.y;
        f.vz = v.z;
        f.onGround = p.onGround();
        f.fallFlying = p.isFallFlying();
        f.sprinting = p.isSprinting();
        f.crouching = p.isCrouching();
        f.mainHand = p.getMainHandItem().copy();
        f.offHand = p.getOffhandItem().copy();
        f.bodyYaw = p.yBodyRot;
        f.headYaw = p.getYHeadRot();
        f.swinging = p.isSwinging();
        f.swingProgress = p.isSwinging() ? p.getSwingAnimation(1.0F) : 0.0F;
        net.minecraft.world.entity.LivingEntity.SwingDescription sd = p.getCurrentSwing();
        f.swingOffhand = sd != null && sd.hand() == InteractionHand.OFF_HAND;
        f.usingItem = p.isUsingItem();
        f.useOffhand = p.getUsedItemHand() == InteractionHand.OFF_HAND;
        f.useTicks = p.isUsingItem() ? p.getTicksUsingItem() : 0;
        f.swimming = p.isVisuallySwimming();
        f.onFire = p.isOnFire();
        f.invisible = p.isInvisible();
        f.head = p.getItemBySlot(EquipmentSlot.HEAD).copy();
        f.chest = p.getItemBySlot(EquipmentSlot.CHEST).copy();
        f.legs = p.getItemBySlot(EquipmentSlot.LEGS).copy();
        f.feet = p.getItemBySlot(EquipmentSlot.FEET).copy();
        return f;
    }

    private static void spawnPhantom(ServerPlayer player, UUID sessionId,
                                     List<TimeRecordBuffer.Frame> framesOldestFirst,
                                     List<TimeRecordBuffer.Action> actions,
                                     List<TimeRecordBuffer.RecordedProjectile> projectiles,
                                     boolean red) {
        if (framesOldestFirst.isEmpty() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        TimePhantomEntity ph = new TimePhantomEntity(ModEntities.TIME_PHANTOM.get(), level);
        ph.initSnapshot(player.getUUID(), sessionId, framesOldestFirst, actions, projectiles, red);
        level.addFreshEntity(ph);
        if (sessionId != null) {
            SESSION_PHANTOMS.computeIfAbsent(sessionId, k -> ConcurrentHashMap.newKeySet())
                    .add(ph.getUUID());
        }
    }
}
