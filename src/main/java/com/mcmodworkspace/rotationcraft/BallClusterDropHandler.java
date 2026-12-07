package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.Config;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <b>球堆被扔出去之后，落地物拆成一颗颗球</b>（作者 2026-11-02：
 * 「球堆用任何方式扔出去之后，自动将掉落物的部分变成球」）。
 *
 * <h2>为什么要拆</h2>
 * <p>球堆的图标是「一个壳 + 里面那颗球的贴图」，扔在地上看着就是一颗球加个角标 ——
 * 但它实际上是一个装着 N 颗球的壳。作者要的是：<b>扔出去之后就当散球用</b>，
 * 谁捡到都是散球，不再有「地上躺着一个壳」这种形态。</p>
 *
 * <h2>⚠️ 为什么不在 {@code EntityJoinLevelEvent} 里直接拆</h2>
 * <p>那个事件会在原版遍历区块实体列表的过程中触发（典型是
 * {@code PersistentEntitySectionManager.updateChunkStatus}）。在里面
 * {@code addFreshEntity} / {@code discard} 别的实体 = 在遍历中途改列表，
 * 直接抛 {@code ConcurrentModificationException}，<b>整个世界的 tick 会崩</b>。
 * 这是本工程已经踩过的坑（见 AGENTS）。</p>
 *
 * <p>所以这里只**登记 UUID**，真正拆的动作挪到 {@link ServerTickEvent.Post} ——
 * 那时不在任何实体遍历里，改列表是安全的。</p>
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallClusterDropHandler {

    /** 待拆的掉落物 UUID（事件里只登记，tick 里再动手） */
    private static final Set<UUID> PENDING = ConcurrentHashMap.newKeySet();

    private BallClusterDropHandler() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof ItemEntity item)) {
            return;
        }
        if (!(item.level() instanceof ServerLevel)) {
            return;
        }
        ItemStack stack = item.getItem();
        if (!BallClusterItem.isCluster(stack)) {
            return;
        }
        if (BallClusterItem.contents(stack).isEmpty()) {
            return;   // 空壳不拆（本来就该消失）
        }
        // ⚠️ 只在服务端登记；客户端那份由同步包刷回来
        PENDING.add(item.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        // 拷一份再遍历 —— 循环里会改 PENDING
        List<UUID> batch = new ArrayList<>(PENDING);
        PENDING.clear();

        for (UUID id : batch) {
            ServerLevel level = event.getServer().overworld();
            // 逐个维度找这个实体（掉落物可能在任何维度）
            for (ServerLevel world : event.getServer().getAllLevels()) {
                var entity = world.getEntity(id);
                if (entity instanceof ItemEntity item && item.isAlive()) {
                    scatter(world, item);
                    level = null;
                    break;
                }
            }
        }
    }

    /**
     * <b>球堆拾取延迟</b>（tick）。40 = 2 秒。
     *
     * <p>作者 2026-11-02：「这两种情况现在还会因为物品状态变化，导致扔出后被立即回收」。</p>
     *
     * <p>根因：拆散出来的每颗球都是「用过的球」（带 {@code TOUGHNESS_LEFT} 组件），
     * 而 {@code BallPickupHandler} 会在 {@code ItemEntityPickupEvent.Pre} 里把它们
     * <b>自动套壳塞回玩家背包</b>。原来的 {@code setDefaultPickUpDelay()} 只有 10 tick，
     * 玩家还站在旁边 ⇒ 半秒后就被吸回去，看起来就是「扔出去立刻被回收」。
     * 给 2 秒，玩家能看见它们散在地上。</p>
     */
    private static final int DROP_PICKUP_DELAY = 40;

    /**
     * 各堆掉落物之间额外的<b>水平位置抖动</b>（格）。
     *
     * <p>为什么还需要它：所有堆都生成在壳的同一个坐标上、带同一个初速，
     * 原版 {@link ItemEntity#mergeWithNeighbors} 会把「距离近 + 同物品 + 同组件 +
     * 可堆叠」的合并成一个计数栈 —— 同档位的球组件恰好一致，于是分好的堆会重新并回去。
     * 给一点点抖动就足够让它们在合并判定半径之外。</p>
     *
     * <p>0.015 格 ≈ 0.24 像素，肉眼完全看不出偏移，但足以拉开合并距离。</p>
     */
    private static final double JITTER_HORIZONTAL = 0.015D;

    /** 竖直方向的抖动（格）。刻意比水平更小，免得看起来像在上下弹。 */
    private static final double JITTER_VERTICAL = 0.01D;

    /**
     * 把一个球堆掉落物拆成若干堆散球。
     *
     * <h2>作者 2026-12-05 定的新行为</h2>
     * <p>原来的做法是「按黄金角把每颗球摆在壳周围一圈、再给一个向四周辐射的速度」——
     * 而球堆刚生成还在玩家身边，于是<b>整堆球绕着玩家 360° 炸开撒了一圈</b>，
     * 完全不像原版扔一整组物品那样朝前方聚成一堆飞出去。</p>
     *
     * <p>现在改成：</p>
     * <ol>
     *   <li><b>先合并</b> —— 取出来的单颗球按「物品 + 全部数据组件」完全相同
     *       （{@link ItemStack#isSameItemSameComponents}）并成合法堆叠，
     *       每栈不超过 {@link ItemStack#getMaxStackSize()}。20 颗同耐久球
     *       出来是 <b>1 个 count=20 的栈</b>，不是 20 个实体互相挤飞；</li>
     *   <li><b>继承原抛掷速度</b> —— 每个栈完整拿壳的
     *       {@link ItemEntity#getDeltaMovement()}，只叠 {@link #JITTER_HORIZONTAL}
     *       / {@link #JITTER_VERTICAL} 量级的随机抖动，
     *       于是整堆球沿着玩家丢出的方向一起飞出去、自然聚在落点；</li>
     *   <li><b>位置只用微小抖动</b> —— 基准点是壳自己的坐标，偏移量由
     *       {@link Config#clusterScatterRadius()} 控制（默认 0.05 格），
     *       不再是 0.6 格的大圈；</li>
     *   <li>丢出者归属用 {@link ItemEntity#setThrower(Entity)} 带过去，
     *       原版那套「谁扔的」判据（伤害/统计/拾取归属）继续成立。</li>
     * </ol>
     */
    private static void scatter(ServerLevel level, ItemEntity shellEntity) {
        ItemStack shell = shellEntity.getItem().copy();
        if (!BallClusterItem.isCluster(shell) || BallClusterItem.contents(shell).isEmpty()) {
            return;
        }

        // ===== ① 取出并合并 =====
        List<ItemStack> merged = new ArrayList<>();
        // 上限保护：球堆最多 MAX_BALLS 颗，多给一点余量防止意外死循环
        for (int guard = 0; guard < BallClusterContents.MAX_BALLS + 1; guard++) {
            ItemStack one = BallClusterItem.takeOne(shell);
            if (one.isEmpty()) {
                break;
            }
            mergeInto(merged, one);
        }
        if (merged.isEmpty()) {
            return;
        }

        // ===== ② 继承壳的抛掷状态 =====
        Vec3 baseVel = shellEntity.getDeltaMovement();
        Entity thrower = shellEntity.getOwner();
        // 位置微扰半径：配置项控制，负数按 0 处理（Config 那边下限已经是 0，这里只是兜底）
        double spread = Math.max(0.0D, Config.clusterScatterRadius());

        for (ItemStack stack : merged) {
            double dx = (level.getRandom().nextDouble() - 0.5D) * 2.0D * spread;
            double dz = (level.getRandom().nextDouble() - 0.5D) * 2.0D * spread;

            ItemEntity drop = new ItemEntity(level,
                    shellEntity.getX() + dx,
                    shellEntity.getY(),
                    shellEntity.getZ() + dz,
                    stack);
            // 完整继承 baseVel，只叠极轻抖动 —— 整堆球朝同一个方向飞
            drop.setDeltaMovement(
                    baseVel.x + (level.getRandom().nextDouble() - 0.5D) * 2.0D * JITTER_HORIZONTAL,
                    baseVel.y + (level.getRandom().nextDouble() - 0.5D) * 2.0D * JITTER_VERTICAL,
                    baseVel.z + (level.getRandom().nextDouble() - 0.5D) * 2.0D * JITTER_HORIZONTAL);
            // 2 秒内不许被拾取 —— 否则会被 BallPickupHandler 立即套壳收走
            drop.setPickUpDelay(Config.clusterDropPickupDelay());
            if (thrower != null) {
                // 26.2 的 ItemEntity 有 setThrower(Entity)：保留「谁丢的」
                drop.setThrower(thrower);
            }
            level.addFreshEntity(drop);
        }

        shellEntity.discard();   // 原来那个壳不要了
    }

    /**
     * 把一颗球并进「合并结果」列表。
     *
     * <p>判据与 MC 的堆叠判定同一条 —— {@link ItemStack#isSameItemSameComponents}：
     * 同物品 + 全部数据组件一致（耐久、组合来源……）才并；
     * 组件不同的各占一栈。每栈不超过 {@link ItemStack#getMaxStackSize()}。</p>
     */
    private static void mergeInto(List<ItemStack> merged, ItemStack one) {
        int remaining = one.getCount();
        if (remaining <= 0) {
            return;
        }
        // 先往已有的同款栈里填
        for (ItemStack slot : merged) {
            if (remaining <= 0) {
                break;
            }
            if (!ItemStack.isSameItemSameComponents(slot, one)) {
                continue;
            }
            int room = slot.getMaxStackSize() - slot.getCount();
            if (room <= 0) {
                continue;
            }
            int move = Math.min(room, remaining);
            slot.grow(move);
            remaining -= move;
        }
        // 还剩下的开新栈（受单栈上限约束）
        while (remaining > 0) {
            ItemStack fresh = one.copy();
            int put = Math.min(remaining, fresh.getMaxStackSize());
            fresh.setCount(put);
            merged.add(fresh);
            remaining -= put;
        }
    }

    /** 数据包重载 / 服务器停止时清运行时缓存（作者 2026-12-07 补） */
    public static void clearRuntimeCaches() {
        PENDING.clear();
    }

}
