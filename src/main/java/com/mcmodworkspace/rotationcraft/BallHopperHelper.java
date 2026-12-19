package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallProjectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.vehicle.minecart.MinecartHopper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>漏斗与漏斗矿车自动收集实体球</b>（作者 2026-12-17，生电向 · 零 Mixin）。
 *
 * <p>由实体球在服务端 tick 末段主动检测「脚下 / 正下方的漏斗与漏斗矿车」——
 * 基地大量漏斗时不必每刻全图扫实体，且完全走原版方块/实体 API，100% 兼容 Lithium / Carpet 等生电优化模组。</p>
 *
 * <p><b>铁律</b>：放不进去绝不吞球；耐久与组件 100% 完整保留；兼容原版 5 格漏斗分类器。</p>
 */
public final class BallHopperHelper {

    private BallHopperHelper() {
    }

    // ============================================================
    //  1. 哪些实体球允许被漏斗吸走
    // ============================================================

    /** 真正停稳多少刻后才开始吸入判定（0.25 秒，作者 2026-12-17：杜绝砸上去当帧秒吸） */
    public static final int SETTLED_GRACE_TICKS = 5;

    /** 纯逻辑：按「是否仅静止 / 是否已停稳 / 停稳刻数 / 速度平方」决定能否吸入（供单测） */
    public static boolean shouldSuckBySettleState(boolean onlySettled, boolean settled, int settledTicks, double speedSqr) {
        if (onlySettled) {
            return settled && settledTicks >= SETTLED_GRACE_TICKS;
        }
        return settled || speedSqr <= 0.25D;
    }
    /** 判断这颗实体球是否允许被漏斗 / 漏斗矿车吸走（作者 2026-12-17 暴力版） */
    public static boolean canBeSucked(BallProjectile ball) {
        if (ball == null || !Config.hopperEnabled()) {
            return false;
        }
        if (!(ball.level() instanceof ServerLevel)) {
            return false;
        }
        if (!ball.isAlive() || ball.isRemoved()) {
            return false;
        }
        if (ball.isMultishotSide()) {
            return false;   // 严禁吸入多重射击附属弹（杜绝刷球）
        }
        if (ball.isPhantomOwned() || com.mcmodworkspace.rotationcraft.TimeInvertManager.isActiveInvertBall(ball.getUUID())) {
            return false;   // 虚影弹射物 / 逆流中的球：漏斗不得吸走
        }
        if (ball.isHomingBack() || ball.isActiveMagneticPulling() || ball.isStickActive()) {
            return false;   // 回归中 / 主动磁吸中 / 粘附吸附中
        }
        if (ball.tickCount < 4) {
            return false;   // 防发射瞬间被脚底漏斗秒吸
        }
        // 默认（onlySettled=true）：停稳满 SETTLED_GRACE_TICKS 刻后才开始判定；false 时允许慢速滚动
        if (Config.hopperOnlySettled()) {
            return ball.isFullySettled(SETTLED_GRACE_TICKS);
        }
        return ball.isSettled() || ball.getDeltaMovement().lengthSqr() <= 0.25D;
    }

    // ============================================================
    //  2. 检测漏斗方块与漏斗矿车
    // ============================================================

    /** 实体球服务端 tick 末段调用：命中并成功收入则返回 true（球已被 discard） */
    public static boolean tryCollect(BallProjectile ball) {
        if (!canBeSucked(ball)) {
            return false;
        }
        if (!(ball.level() instanceof ServerLevel level)) {
            return false;
        }
        AABB bb = ball.getBoundingBox();

        // ① 方块漏斗：遍历球体碰撞箱覆盖的格子（1~4 格，O(1)），消除边缘 / 跨格 / 贴面漏吸
        BlockPos scanMin = BlockPos.containing(
                Mth.floor(bb.minX), Mth.floor(bb.minY - 1.05D), Mth.floor(bb.minZ));
        BlockPos scanMax = BlockPos.containing(
                Mth.floor(bb.maxX), Mth.floor(bb.maxY), Mth.floor(bb.maxZ));
        for (BlockPos pos : BlockPos.betweenClosed(scanMin, scanMax)) {
            if (tryBlockHopper(level, ball, bb, pos)) {
                return true;
            }
        }

        // ② 漏斗矿车：每刻检（场上球 ≤ 50，零负担）；搜索盒向下完整覆盖 1.6 格，隔实心方块也能吸
        AABB search = new AABB(
                bb.minX - 0.35D, bb.minY - 1.60D, bb.minZ - 0.35D,
                bb.maxX + 0.35D, bb.maxY + 0.25D, bb.maxZ + 0.35D);
        for (MinecartHopper cart : level.getEntitiesOfClass(MinecartHopper.class, search, MinecartHopper::isAlive)) {
            if (!cart.isEnabled()) {
                continue;   // 激活铁轨锁住的漏斗矿车绝不吸球
            }
            AABB suckBox = cart.getSuckAabb().move(
                    cart.getLevelX() - 0.5D, cart.getLevelY() - 0.5D, cart.getLevelZ() - 0.5D);
            boolean hit = suckBox.inflate(0.05D).intersects(bb)
                    || cart.getBoundingBox().inflate(0.25D, 0.15D, 0.25D).intersects(bb);
            if (!hit) {
                continue;
            }
            if (tryInsert(level, ball, cart)) {
                return true;
            }
        }
        return false;
    }

        private static boolean tryBlockHopper(ServerLevel level, BallProjectile ball, AABB bb, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof HopperBlock)) {
            return false;
        }
        if (!state.getValue(HopperBlock.ENABLED)) {
            return false;   // 红石锁住的漏斗绝不吸球
        }
        if (!(level.getBlockEntity(pos) instanceof HopperBlockEntity hopper)) {
            return false;
        }
        // 收集盒校验：严格按原版 SUCK_AABB（< 1 格的方块顶部透吸，完整方块顶部不透吸）
        if (!bb.move(-pos.getX(), -pos.getY(), -pos.getZ())
                .intersects(hopper.getSuckAabb())) {
            return false;
        }
        return tryInsert(level, ball, hopper);
    }

    /** 构造标准单颗物品栈 → 尝试写入容器 → 成功才 discard 球实体（放不进去绝不吞球） */
    private static boolean tryInsert(ServerLevel level, BallProjectile ball, Container container) {
        ItemStack singleBall = ball.getItem().copyWithCount(1);
        BallItem.stripIntangible(singleBall);
        BallItem.applyToughness(singleBall, ball.getToughness());
        singleBall.remove(ModComponents.PIGLIN_IGNORED.get());
        if (!insertBallIntoContainer(container, singleBall, Config.hopperMergeCluster())) {
            return false;
        }
        ball.discard();
        return true;
    }

    // ============================================================
    //  3. 球安全写入容器（纯决策 + MC 应用两层）
    // ============================================================

    /** 插入动作（纯逻辑） */
    public enum InsertAction {
        /** 与已有同组件槽位叠加（满耐久 / 无耐久球，或 mergeCluster == false） */
        GROW_SAME,
        /** 放进空槽（裸球：满耐久 / 无耐久球，或 mergeCluster == false） */
        FILL_EMPTY,
        /** 塞进已有同球种同档位且未满的球堆 */
        CLUSTER_ADD,
        /** 把同槽全部同球种同档位的裸受损球与该球封成新球堆 */
        CLUSTER_FROM_LOOSE,
        /** 空槽直接封成球堆（受损球第一颗进漏斗即为球堆形态） */
        FILL_EMPTY_CLUSTER
    }

    /** 一个槽位的纯逻辑快照（供 {@link #planInsert} 决策；MC 侧由 {@link #insertBallIntoContainer} 构造） */
    public record SlotView(
            boolean empty,
            boolean canPlace,
            boolean sameComponents,
            int count,
            int maxStack,
            boolean cluster,
            boolean clusterHasRoom,
            boolean clusterMatches,
            boolean looseDamagedBall,
            boolean looseClusterMatches) {
    }

    /** 插入计划：动作 + 槽位下标；无解返回 null */
    public record Plan(InsertAction action, int index) {
    }

    /**
     * 纯逻辑：决定把单颗球放到哪个槽位、做什么动作（作者 2026-12-17）；
     * 受损球 + mergeCluster 时绝不走 GROW_SAME（杜绝两颗同耐久受损球先叠成裸球而永久锁死球堆合并）。
     */
    public static Plan planInsert(List<SlotView> slots, boolean clustered, boolean mergeCluster) {
        if (slots == null || slots.isEmpty()) {
            return null;
        }
        if (!clustered) {
            // 满耐久 / 无耐久球：① 同组件未满槽 → ② 空槽
            for (int i = 0; i < slots.size(); i++) {
                SlotView s = slots.get(i);
                if (!s.empty() && s.sameComponents() && s.count() < s.maxStack()) {
                    return new Plan(InsertAction.GROW_SAME, i);
                }
            }
            for (int i = 0; i < slots.size(); i++) {
                SlotView s = slots.get(i);
                if (s.empty() && s.canPlace()) {
                    return new Plan(InsertAction.FILL_EMPTY, i);
                }
            }
            return null;
        }
        // 受损球
        if (mergeCluster) {
            // ① 优先塞入已有同球种同档位且未满的球堆
            for (int i = 0; i < slots.size(); i++) {
                SlotView s = slots.get(i);
                if (s.cluster() && s.clusterHasRoom() && s.clusterMatches()) {
                    return new Plan(InsertAction.CLUSTER_ADD, i);
                }
            }
            // ② 其次：把同槽全部同球种同档位的裸受损球（任意数量，合计 ≤ 64）与该球封成新球堆
            for (int i = 0; i < slots.size(); i++) {
                SlotView s = slots.get(i);
                if (s.looseDamagedBall() && s.looseClusterMatches()) {
                    return new Plan(InsertAction.CLUSTER_FROM_LOOSE, i);
                }
            }
            // ③ 最后：空槽直接封壳（第一颗受损球进漏斗即为球堆形态，后续直接走 ① 合并）
            for (int i = 0; i < slots.size(); i++) {
                SlotView s = slots.get(i);
                if (s.empty() && s.canPlace()) {
                    return new Plan(InsertAction.FILL_EMPTY_CLUSTER, i);
                }
            }
            return null;
        }
        // mergeCluster == false：只找同组件未满槽叠加，不自动封壳
        for (int i = 0; i < slots.size(); i++) {
            SlotView s = slots.get(i);
            if (!s.empty() && s.sameComponents() && s.count() < s.maxStack()) {
                return new Plan(InsertAction.GROW_SAME, i);
            }
        }
        for (int i = 0; i < slots.size(); i++) {
            SlotView s = slots.get(i);
            if (s.empty() && s.canPlace()) {
                return new Plan(InsertAction.FILL_EMPTY, i);
            }
        }
        return null;
    }

    /**
     * 把单颗球安全写入容器（漏斗 / 漏斗矿车）。
     *
     * @param singleBall   已构造好的标准单颗球栈（stripIntangible + applyToughness + 清 PIGLIN_IGNORED）
     * @param mergeCluster 受损球是否自动合并为同球种同档位球堆
     * @return true = 已写入；false = 容器放不下（<b>绝不吞球</b>，调用方不得 discard 球实体）
     */
    public static boolean insertBallIntoContainer(Container container, ItemStack singleBall, boolean mergeCluster) {
        if (container == null || singleBall == null || singleBall.isEmpty()) {
            return false;
        }
        int size = container.getContainerSize();
        boolean clustered = BallClusterTier.of(singleBall).isClustered();

        List<SlotView> views = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ItemStack slot = container.getItem(i);
            boolean empty = slot.isEmpty();
            boolean canPlace = empty && container.canPlaceItem(i, singleBall);
            boolean same = !empty && ItemStack.isSameItemSameComponents(slot, singleBall);
            int count = empty ? 0 : slot.getCount();
            int maxStack = empty ? 0 : Math.min(slot.getMaxStackSize(), container.getMaxStackSize());
            boolean cluster = !empty && BallClusterItem.isCluster(slot);
            BallClusterContents contents = cluster ? BallClusterItem.contents(slot) : null;
            boolean clusterHasRoom = contents != null && contents.hasRoom();
            boolean clusterMatches = clusterHasRoom && contents.matches(singleBall);
            boolean loose = false;
            boolean looseMatches = false;
            if (mergeCluster && !empty && !cluster && clustered
                    && BallAmmo.isBall(slot)
                    && BallClusterTier.of(slot).isClustered()
                    && slot.getCount() + 1 <= BallClusterContents.MAX_BALLS) {
                loose = true;
                ItemStack probe = BallClusterItem.clusterize(slot.copyWithCount(1));
                looseMatches = BallClusterItem.contents(probe).matches(singleBall);
            }
            views.add(new SlotView(empty, canPlace, same, count, maxStack,
                    cluster, clusterHasRoom, clusterMatches, loose, looseMatches));
        }

        Plan plan = planInsert(views, clustered, mergeCluster);
        if (plan == null) {
            return false;
        }
        int idx = plan.index();
        switch (plan.action()) {
            case GROW_SAME -> {
                ItemStack slot = container.getItem(idx);
                slot.grow(1);
                container.setChanged();
                return true;
            }
            case FILL_EMPTY -> {
                container.setItem(idx, singleBall.copyWithCount(1));
                container.setChanged();
                return true;
            }
            case CLUSTER_ADD -> {
                ItemStack slot = container.getItem(idx);
                BallClusterContents c = BallClusterItem.contents(slot);
                BallClusterItem.setContents(slot, c.withAdded(singleBall));
                container.setItem(idx, slot);   // 显式写回（作者 2026-12-18）
                container.setChanged();
                return true;
            }
            case CLUSTER_FROM_LOOSE -> {
                // clusterize(singleBall) 已包含新吸入的 1 颗 singleBall，再合并该槽原有裸受损球（slot）即可，
                // 严禁重复 withAdded(singleBall) 导致刷球（作者 2026-12-17）
                ItemStack slot = container.getItem(idx);
                ItemStack cluster = BallClusterItem.clusterize(singleBall.copyWithCount(1));
                BallClusterContents c = BallClusterItem.contents(cluster).withAdded(slot);
                BallClusterItem.setContents(cluster, c);
                container.setItem(idx, cluster);
                container.setChanged();
                return true;
            }
            case FILL_EMPTY_CLUSTER -> {
                container.setItem(idx, BallClusterItem.clusterize(singleBall.copyWithCount(1)));
                container.setChanged();
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    // ============================================================
    //  4. 全链路漏斗球堆原子合并（作者 2026-12-18）
    // ============================================================

    /** 目标槽位快照（纯逻辑，供 planAtomicClusterTransfer 决策） */
    public record ClusterDestSlot(int slotIndex, boolean empty, boolean canPlace, boolean matchingCluster,
                                  int clusterRoom, boolean matchingLoose, int looseCount) {
    }

    public enum TransferStepKind { MERGE_INTO_CLUSTER, MERGE_WITH_LOOSE, PLACE_NEW_CLUSTER }

    public record TransferStep(TransferStepKind kind, int slotIndex, int takeCount) {
    }

    /**
     * 纯逻辑：对含 {@code incomingBalls} 颗球的球堆做<b>全有或全无（All-or-Nothing）</b>原子转移规划。
     *
     * @return 计划步骤；装不下 / 没有任何可合并目标（纯进空槽交给原版 addItem）→ {@code null}
     */
    @Nullable
    public static List<TransferStep> planAtomicClusterTransfer(int incomingBalls, List<ClusterDestSlot> slots) {
        if (incomingBalls <= 0 || slots == null || slots.isEmpty()) {
            return null;
        }
        int remaining = incomingBalls;
        List<TransferStep> steps = new ArrayList<>();

        // ① 填进已有匹配未满球堆
        for (ClusterDestSlot s : slots) {
            if (remaining <= 0) {
                break;
            }
            if (s.matchingCluster() && s.clusterRoom() > 0) {
                int take = Math.min(remaining, s.clusterRoom());
                steps.add(new TransferStep(TransferStepKind.MERGE_INTO_CLUSTER, s.slotIndex(), take));
                remaining -= take;
            }
        }
        // ② 与目标容器内裸受损球合并成球堆
        for (ClusterDestSlot s : slots) {
            if (remaining <= 0) {
                break;
            }
            if (s.matchingLoose() && s.looseCount() > 0 && s.looseCount() < BallClusterContents.MAX_BALLS) {
                int take = Math.min(remaining, BallClusterContents.MAX_BALLS - s.looseCount());
                if (take > 0) {
                    steps.add(new TransferStep(TransferStepKind.MERGE_WITH_LOOSE, s.slotIndex(), take));
                    remaining -= take;
                }
            }
        }
        // ③ 空槽（剩余 <= MAX_BALLS 才放；否则算装不下）
        if (remaining > 0 && remaining <= BallClusterContents.MAX_BALLS) {
            for (ClusterDestSlot s : slots) {
                if (s.empty() && s.canPlace()) {
                    steps.add(new TransferStep(TransferStepKind.PLACE_NEW_CLUSTER, s.slotIndex(), remaining));
                    remaining = 0;
                    break;
                }
            }
        }
        if (remaining > 0) {
            return null;
        }
        // 没有任何合并步（纯进空槽）→ 交还原版 addItem（保留原版空漏斗冷却等行为）
        boolean hasMerge = false;
        for (TransferStep step : steps) {
            if (step.kind() == TransferStepKind.MERGE_INTO_CLUSTER || step.kind() == TransferStepKind.MERGE_WITH_LOOSE) {
                hasMerge = true;
                break;
            }
        }
        return hasMerge ? steps : null;
    }

    /** 这个容器允许槽位里有没有「未满的球堆」（供 isFullContainer 别误判为满） */
    public static boolean hasNonFullCluster(Container container, @Nullable Direction direction) {
        if (!Config.hopperMergeCluster() || container == null) {
            return false;
        }
        for (int i : allowedSlots(container, direction)) {
            ItemStack slot = container.getItem(i);
            if (!slot.isEmpty() && BallClusterItem.isCluster(slot) && BallClusterItem.contents(slot).hasRoom()) {
                return true;
            }
        }
        return false;
    }

    private static int[] allowedSlots(Container container, @Nullable Direction direction) {
        if (direction != null && container instanceof WorldlyContainer wc) {
            return wc.getSlotsForFace(direction);
        }
        int n = container.getContainerSize();
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            out[i] = i;
        }
        return out;
    }

    /** 面权限校验：严格复刻原版 dest.canPlaceItem + WorldlyContainer.canPlaceItemThroughFace 口径 */
    private static boolean canInsertIntoSlot(Container dest, ItemStack probeStack, int slot, @Nullable Direction dir) {
        if (!dest.canPlaceItem(slot, probeStack)) {
            return false;
        }
        if (dest instanceof WorldlyContainer wc && dir != null) {
            return wc.canPlaceItemThroughFace(slot, probeStack, dir);
        }
        return true;
    }

    /**
     * 漏斗传输合并入口（供 HopperBlockEntityMixin 调用）。
     *
     * @return {@code null} = 不接管（交给原版 addItem）；非 null = Mixin 立刻 setReturnValue
     */
    @Nullable
    public static ItemStack tryMergeHopperTransfer(@Nullable Container source, Container destination,
                                                   ItemStack stack, @Nullable Direction direction) {
        if (destination == null || stack == null || stack.isEmpty() || !Config.hopperMergeCluster()) {
            return null;
        }
        int[] allowed = allowedSlots(destination, direction);

        // ===== 分支 A：整堆球堆原子转移 =====
        if (BallClusterItem.isCluster(stack)) {
            BallClusterContents incoming = BallClusterItem.contents(stack);
            if (incoming.isEmpty()) {
                return null;
            }
            List<ClusterDestSlot> views = new ArrayList<>(allowed.length);
            for (int slotIdx : allowed) {
                ItemStack destSlot = destination.getItem(slotIdx);
                boolean empty = destSlot.isEmpty();
                boolean canPlace = empty && canInsertIntoSlot(destination, stack, slotIdx, direction);
                boolean matchingCluster = false;
                int clusterRoom = 0;
                boolean matchingLoose = false;
                int looseCount = 0;
                if (!empty && canInsertIntoSlot(destination, stack, slotIdx, direction)) {
                    if (BallClusterItem.isCluster(destSlot)) {
                        BallClusterContents dc = BallClusterItem.contents(destSlot);
                        clusterRoom = dc.remainingRoom();
                        matchingCluster = dc.hasRoom() && dc.matchesCluster(incoming);
                    } else if (BallAmmo.isBall(destSlot)
                            && BallClusterTier.of(destSlot).isClustered()
                            && destSlot.getCount() < BallClusterContents.MAX_BALLS
                            && incoming.matches(destSlot)) {
                        matchingLoose = true;
                        looseCount = destSlot.getCount();
                    }
                }
                views.add(new ClusterDestSlot(slotIdx, empty, canPlace, matchingCluster, clusterRoom,
                        matchingLoose, looseCount));
            }
            List<TransferStep> plan = planAtomicClusterTransfer(incoming.size(), views);
            if (plan == null) {
                return null;
            }
            int cursor = 0;
            for (TransferStep step : plan) {
                switch (step.kind()) {
                    case MERGE_INTO_CLUSTER -> {
                        ItemStack destSlot = destination.getItem(step.slotIndex());
                        BallClusterContents merged = BallClusterItem.contents(destSlot)
                                .withMergedSlice(incoming, cursor, step.takeCount());
                        BallClusterItem.setContents(destSlot, merged);
                        destination.setItem(step.slotIndex(), destSlot);
                        cursor += step.takeCount();
                    }
                    case MERGE_WITH_LOOSE -> {
                        ItemStack destSlot = destination.getItem(step.slotIndex());
                        BallClusterContents part = incoming.slice(cursor, step.takeCount());
                        BallClusterContents base = part.withAdded(destSlot);
                        if (base.size() != part.size() + destSlot.getCount()) {
                            // 切片后档位可能变化（tier 由最低耐久派生）→ 零分配数组归并兜底，保证颗数守恒
                            BallClusterContents loose = BallClusterContents.EMPTY.withAdded(destSlot);
                            base = part.withMergedSlice(loose, 0, loose.size());
                        }
                        ItemStack newShell = new ItemStack(ModItems.BALL_CLUSTER.get());
                        BallClusterItem.setContents(newShell, base);
                        destination.setItem(step.slotIndex(), newShell);
                        cursor += step.takeCount();
                    }
                    case PLACE_NEW_CLUSTER -> {
                        BallClusterContents part = incoming.slice(cursor, step.takeCount());
                        ItemStack newShell = new ItemStack(ModItems.BALL_CLUSTER.get());
                        BallClusterItem.setContents(newShell, part);
                        destination.setItem(step.slotIndex(), newShell);
                        cursor += step.takeCount();
                    }
                }
            }
            destination.setChanged();
            return ItemStack.EMPTY;
        }

        // ===== 分支 B：受损裸球逐颗移入（并入球堆 → 与裸受损球合并 → 空槽封壳） =====
        if (BallAmmo.isBall(stack) && BallClusterTier.of(stack).isClustered()) {
            int moved = 0;
            while (!stack.isEmpty()) {
                ItemStack single = stack.copyWithCount(1);
                boolean placed = false;
                // ① 匹配未满球堆
                for (int slotIdx : allowed) {
                    ItemStack destSlot = destination.getItem(slotIdx);
                    if (destSlot.isEmpty() || !BallClusterItem.isCluster(destSlot)) {
                        continue;
                    }
                    BallClusterContents dc = BallClusterItem.contents(destSlot);
                    if (!dc.hasRoom() || !dc.matches(single)) {
                        continue;
                    }
                    if (!canInsertIntoSlot(destination, single, slotIdx, direction)) {
                        continue;
                    }
                    BallClusterItem.setContents(destSlot, dc.withAdded(single));
                    destination.setItem(slotIdx, destSlot);
                    placed = true;
                    break;
                }
                // ② 与匹配裸受损球合并为球堆
                if (!placed) {
                    for (int slotIdx : allowed) {
                        ItemStack destSlot = destination.getItem(slotIdx);
                        if (destSlot.isEmpty() || BallClusterItem.isCluster(destSlot)) {
                            continue;
                        }
                        if (!BallAmmo.isBall(destSlot) || !BallClusterTier.of(destSlot).isClustered()) {
                            continue;
                        }
                        if (destSlot.getCount() >= BallClusterContents.MAX_BALLS) {
                            continue;
                        }
                        if (!canInsertIntoSlot(destination, single, slotIdx, direction)) {
                            continue;
                        }
                        BallClusterContents base = BallClusterContents.EMPTY.withAdded(single).withAdded(destSlot);
                        if (base.size() != 1 + destSlot.getCount()) {
                            continue;   // 档位 / 模板不匹配
                        }
                        ItemStack newShell = new ItemStack(ModItems.BALL_CLUSTER.get());
                        BallClusterItem.setContents(newShell, base);
                        destination.setItem(slotIdx, newShell);
                        placed = true;
                        break;
                    }
                }
                // ③ 空槽直接封壳
                if (!placed) {
                    for (int slotIdx : allowed) {
                        ItemStack destSlot = destination.getItem(slotIdx);
                        if (!destSlot.isEmpty()) {
                            continue;
                        }
                        if (!canInsertIntoSlot(destination, single, slotIdx, direction)) {
                            continue;
                        }
                        ItemStack shell = BallClusterItem.clusterize(single);
                        if (!BallClusterItem.isCluster(shell)) {
                            continue;
                        }
                        destination.setItem(slotIdx, shell);
                        placed = true;
                        break;
                    }
                }
                if (!placed) {
                    break;
                }
                stack.shrink(1);
                moved++;
            }
            if (moved <= 0) {
                return null;
            }
            destination.setChanged();
            return stack.isEmpty() ? ItemStack.EMPTY : stack;
        }
        return null;
    }
}