package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 漏斗 / 漏斗矿车自动收集实体球 —— 插入算法纯逻辑单测（作者 2026-12-17）。
 *
 * <p>MC 侧的 ItemStack 无法在纯单测里构造（ExceptionInInitializerError），
 * 因此把插入决策抽成 {@link BallHopperHelper.SlotView} + {@link BallHopperHelper.planInsert}，
 * 这里直接喂槽位视图来钉死行为；真实容器行为（ItemStack 组件比较等）由 insertBallIntoContainer 对接。</p>
 */
class BallHopperLogicTest {

    private static BallHopperHelper.SlotView emptySlot(boolean canPlace) {
        return new BallHopperHelper.SlotView(true, canPlace, false, 0, 0,
                false, false, false, false, false);
    }

    private static BallHopperHelper.SlotView sameSlot(int count, int maxStack) {
        return new BallHopperHelper.SlotView(false, false, true, count, maxStack,
                false, false, false, false, false);
    }

    private static BallHopperHelper.SlotView otherSlot() {
        return new BallHopperHelper.SlotView(false, false, false, 5, 64,
                false, false, false, false, false);
    }

    private static BallHopperHelper.SlotView clusterSlot(boolean hasRoom, boolean matches) {
        return new BallHopperHelper.SlotView(false, false, false, 1, 1,
                true, hasRoom, matches, false, false);
    }

    private static BallHopperHelper.SlotView looseDamagedSlot(int count, boolean sameCluster) {
        return new BallHopperHelper.SlotView(false, false, false, count, 64,
                false, false, false, true, sameCluster);
    }

    @Test
    @DisplayName("满耐久球：优先堆叠进已有同种球槽位；放不下返回 null（绝不吞球）")
    void fullDurabilityStackFirst() {
        List<BallHopperHelper.SlotView> slots = List.of(
                otherSlot(),
                sameSlot(3, 64),
                emptySlot(true));
        BallHopperHelper.Plan plan = BallHopperHelper.planInsert(slots, false, true);
        assertEquals(BallHopperHelper.InsertAction.GROW_SAME, plan.action());
        assertEquals(1, plan.index());

        // 同组件槽已满 → 改用空槽
        List<BallHopperHelper.SlotView> full = List.of(sameSlot(64, 64), emptySlot(true));
        BallHopperHelper.Plan p2 = BallHopperHelper.planInsert(full, false, true);
        assertEquals(BallHopperHelper.InsertAction.FILL_EMPTY, p2.action());
        assertEquals(1, p2.index());

        // 容器塞满杂物、无同种槽、无可用空槽 → null（分类器占位不匹配）
        List<BallHopperHelper.SlotView> occupied = List.of(otherSlot(), otherSlot(), otherSlot());
        assertNull(BallHopperHelper.planInsert(occupied, false, true), "放不下必须返回 null，绝不吞球");

        // 空槽 canPlace=false（例如被 canPlaceItem 拒绝）也不得放入
        List<BallHopperHelper.SlotView> rejected = List.of(emptySlot(false));
        assertNull(BallHopperHelper.planInsert(rejected, false, true));
    }

    @Test
    @DisplayName("受损球进空漏斗：直接 FILL_EMPTY_CLUSTER 封成球堆（后续同档走 CLUSTER_ADD）")
    void damagedIntoEmptySlotSealsCluster() {
        List<BallHopperHelper.SlotView> slots = List.of(emptySlot(true), emptySlot(true));
        BallHopperHelper.Plan plan = BallHopperHelper.planInsert(slots, true, true);
        assertEquals(BallHopperHelper.InsertAction.FILL_EMPTY_CLUSTER, plan.action());
        assertEquals(0, plan.index());

        // 第一颗进空槽后变成 1 颗球堆；第二颗到达时直接走 CLUSTER_ADD（不叠成裸球）
        List<BallHopperHelper.SlotView> after = List.of(clusterSlot(true, true));
        BallHopperHelper.Plan second = BallHopperHelper.planInsert(after, true, true);
        assertEquals(BallHopperHelper.InsertAction.CLUSTER_ADD, second.action());
        assertEquals(0, second.index());
    }

    @Test
    @DisplayName("两颗精确耐久完全相同的受损球：不叠成 count==2 裸球，走 CLUSTER_FROM_LOOSE 封成 size==2 球堆")
    void identicalDamagedBallsNeverGrowBareStack() {
        // 槽 0 是同组件的裸受损球（sameComponents=true），同时满足球堆匹配
        BallHopperHelper.SlotView loose = new BallHopperHelper.SlotView(false, false, true, 1, 64,
                false, false, false, true, true);
        List<BallHopperHelper.SlotView> slots = List.of(loose, emptySlot(true));
        BallHopperHelper.Plan plan = BallHopperHelper.planInsert(slots, true, true);
        assertEquals(BallHopperHelper.InsertAction.CLUSTER_FROM_LOOSE, plan.action(),
                "受损球 + mergeCluster 时绝不走 GROW_SAME（否则裸球 count==2 永久锁死球堆合并）");
        assertEquals(0, plan.index());
    }

    @Test
    @DisplayName("槽内已有 count==3 的同档裸受损球：新球到达时全量合并（CLUSTER_FROM_LOOSE，最终 size==4）")
    void existingLooseStackMergesAllIntoCluster() {
        List<BallHopperHelper.SlotView> slots = List.of(looseDamagedSlot(3, true), emptySlot(true));
        BallHopperHelper.Plan plan = BallHopperHelper.planInsert(slots, true, true);
        assertEquals(BallHopperHelper.InsertAction.CLUSTER_FROM_LOOSE, plan.action());
        assertEquals(0, plan.index());
    }

    @Test
    @DisplayName("受损球：不同档/球种不合并、球堆已满或满 64 颗时改封新槽")
    void damagedMergeIntoClusterPriority() {
        // 第 3 颗到达：槽 0 已是未满且匹配的球堆 → 直接塞进同一球堆（CLUSTER_ADD）
        List<BallHopperHelper.SlotView> third = List.of(clusterSlot(true, true), emptySlot(true));
        BallHopperHelper.Plan p2 = BallHopperHelper.planInsert(third, true, true);
        assertEquals(BallHopperHelper.InsertAction.CLUSTER_ADD, p2.action());
        assertEquals(0, p2.index());

        // 不同档位或不同球种：散球不匹配 → 不合并，放进另一个空槽（直接封壳）
        List<BallHopperHelper.SlotView> different = List.of(looseDamagedSlot(1, false), emptySlot(true));
        BallHopperHelper.Plan p3 = BallHopperHelper.planInsert(different, true, true);
        assertEquals(BallHopperHelper.InsertAction.FILL_EMPTY_CLUSTER, p3.action());
        assertEquals(1, p3.index());

        // 球堆已满 → 不塞它；找空槽（直接封壳）
        List<BallHopperHelper.SlotView> fullCluster = List.of(clusterSlot(false, true), emptySlot(true));
        BallHopperHelper.Plan p4 = BallHopperHelper.planInsert(fullCluster, true, true);
        assertEquals(BallHopperHelper.InsertAction.FILL_EMPTY_CLUSTER, p4.action());
        assertEquals(1, p4.index());

        // 槽内裸球 63 颗 + 新球 = 64 → 仍可 CLUSTER_FROM_LOOSE（slotCount+1 <= 64）
        List<BallHopperHelper.SlotView> nearlyFull = List.of(looseDamagedSlot(63, true), emptySlot(true));
        BallHopperHelper.Plan p5 = BallHopperHelper.planInsert(nearlyFull, true, true);
        assertEquals(BallHopperHelper.InsertAction.CLUSTER_FROM_LOOSE, p5.action());
        assertEquals(0, p5.index());

        // 槽内裸球 64 颗 → looseDamagedBall=false（slotCount+1 > 64）→ 跳过并封新槽
        List<BallHopperHelper.SlotView> fullLoose = List.of(looseDamagedSlot(64, false), emptySlot(true));
        BallHopperHelper.Plan p6 = BallHopperHelper.planInsert(fullLoose, true, true);
        assertEquals(BallHopperHelper.InsertAction.FILL_EMPTY_CLUSTER, p6.action());
        assertEquals(1, p6.index());
    }

    @Test
    @DisplayName("mergeCluster == false 时不自动封壳（不合并散球成球堆），只兜底空槽")
    void mergeClusterOffDoesNotCluster() {
        List<BallHopperHelper.SlotView> slots = List.of(clusterSlot(true, true), looseDamagedSlot(1, true), emptySlot(true));
        BallHopperHelper.Plan plan = BallHopperHelper.planInsert(slots, true, false);
        assertEquals(BallHopperHelper.InsertAction.FILL_EMPTY, plan.action());
        assertEquals(2, plan.index(), "mergeCluster=false 时必须跳过球堆与散球合并，直接进空槽（裸球）");

        // 没有任何空槽 → null（放不下不吞球）
        List<BallHopperHelper.SlotView> noRoom = List.of(clusterSlot(true, true), looseDamagedSlot(1, true));
        assertNull(BallHopperHelper.planInsert(noRoom, true, false));

        // mergeCluster=false 下同组件裸球仍可叠加
        List<BallHopperHelper.SlotView> same = List.of(sameSlot(2, 64));
        BallHopperHelper.Plan p2 = BallHopperHelper.planInsert(same, true, false);
        assertEquals(BallHopperHelper.InsertAction.GROW_SAME, p2.action());
    }
    @Test
    @DisplayName("静止宽限 SETTLED_GRACE_TICKS == 5：停稳不足 5 刻即使已 settled 也不吸")
    void settledGraceTicks() {
        assertEquals(5, BallHopperHelper.SETTLED_GRACE_TICKS);
        // onlySettled = true
        org.junit.jupiter.api.Assertions.assertFalse(
                BallHopperHelper.shouldSuckBySettleState(true, true, 0, 0.0D), "刚停稳 0 刻 → 不吸");
        org.junit.jupiter.api.Assertions.assertFalse(
                BallHopperHelper.shouldSuckBySettleState(true, true, 4, 0.0D), "停稳 4 刻 → 仍不吸");
        org.junit.jupiter.api.Assertions.assertTrue(
                BallHopperHelper.shouldSuckBySettleState(true, true, 5, 0.0D), "停稳满 5 刻 → 吸");
        org.junit.jupiter.api.Assertions.assertFalse(
                BallHopperHelper.shouldSuckBySettleState(true, false, 10, 0.0D), "未静止 → 不吸");
        // onlySettled = false：允许慢速滚动（速度平方 <= 0.25）
        org.junit.jupiter.api.Assertions.assertTrue(
                BallHopperHelper.shouldSuckBySettleState(false, false, 0, 0.25D), "0.25 上限内 → 吸");
        org.junit.jupiter.api.Assertions.assertFalse(
                BallHopperHelper.shouldSuckBySettleState(false, false, 0, 0.26D), "超过 0.25 → 不吸");
        org.junit.jupiter.api.Assertions.assertTrue(
                BallHopperHelper.shouldSuckBySettleState(false, true, 0, 5.0D), "已静止 → 吸");
    }
    // ============================================================
    //  球堆跨容器原子转移规划（作者 2026-12-18）
    // ============================================================

    private static BallHopperHelper.ClusterDestSlot destSlot(int slot, boolean empty, boolean canPlace,
                                                              boolean matchingCluster, int clusterRoom,
                                                              boolean matchingLoose, int looseCount) {
        return new BallHopperHelper.ClusterDestSlot(slot, empty, canPlace, matchingCluster, clusterRoom,
                matchingLoose, looseCount);
    }

    @Test
    @DisplayName("原子转移：单目标未满球堆直接合并（MERGE_INTO_CLUSTER）")
    void atomicMergeIntoOneCluster() {
        List<BallHopperHelper.TransferStep> plan = BallHopperHelper.planAtomicClusterTransfer(5,
                List.of(destSlot(0, false, false, true, 10, false, 0)));
        assertEquals(1, plan.size());
        assertEquals(BallHopperHelper.TransferStepKind.MERGE_INTO_CLUSTER, plan.get(0).kind());
        assertEquals(0, plan.get(0).slotIndex());
        assertEquals(5, plan.get(0).takeCount());
    }

    @Test
    @DisplayName("原子转移：跨 2 个未满球堆拆分填满（62 + 2 / 余下进第 2 个球堆）")
    void atomicSplitAcrossTwoClusters() {
        List<BallHopperHelper.ClusterDestSlot> slots = List.of(
                destSlot(0, false, false, true, 62, false, 0),
                destSlot(1, false, false, true, 10, false, 0));
        List<BallHopperHelper.TransferStep> plan = BallHopperHelper.planAtomicClusterTransfer(64, slots);
        assertEquals(2, plan.size());
        assertEquals(BallHopperHelper.TransferStepKind.MERGE_INTO_CLUSTER, plan.get(0).kind());
        assertEquals(0, plan.get(0).slotIndex());
        assertEquals(62, plan.get(0).takeCount());
        assertEquals(BallHopperHelper.TransferStepKind.MERGE_INTO_CLUSTER, plan.get(1).kind());
        assertEquals(1, plan.get(1).slotIndex());
        assertEquals(2, plan.get(1).takeCount());

        // 65 颗（超出单堆上限的边界输入）：62 + 3
        List<BallHopperHelper.TransferStep> plan2 = BallHopperHelper.planAtomicClusterTransfer(65, slots);
        assertEquals(2, plan2.size());
        assertEquals(62, plan2.get(0).takeCount());
        assertEquals(3, plan2.get(1).takeCount());
    }

    @Test
    @DisplayName("原子转移：填满已有球堆 + 余下进空槽（MERGE_INTO_CLUSTER + PLACE_NEW_CLUSTER）")
    void atomicMergeThenEmptySlot() {
        List<BallHopperHelper.TransferStep> plan = BallHopperHelper.planAtomicClusterTransfer(10,
                List.of(destSlot(0, false, false, true, 6, false, 0),
                        destSlot(1, true, true, false, 0, false, 0)));
        assertEquals(2, plan.size());
        assertEquals(BallHopperHelper.TransferStepKind.MERGE_INTO_CLUSTER, plan.get(0).kind());
        assertEquals(0, plan.get(0).slotIndex());
        assertEquals(6, plan.get(0).takeCount());
        assertEquals(BallHopperHelper.TransferStepKind.PLACE_NEW_CLUSTER, plan.get(1).kind());
        assertEquals(1, plan.get(1).slotIndex());
        assertEquals(4, plan.get(1).takeCount());
    }

    @Test
    @DisplayName("原子转移：装不下返回 null（全有或全无，防原版回滚刷球）")
    void atomicRejectsWhenNotEnoughRoom() {
        // 只有 3 个空位、总共 10 颗 → 装不下 → null
        assertNull(BallHopperHelper.planAtomicClusterTransfer(10,
                List.of(destSlot(0, false, false, true, 3, false, 0))));
        // 球堆已满 + 无空槽 → null
        assertNull(BallHopperHelper.planAtomicClusterTransfer(4,
                List.of(destSlot(0, false, false, true, 0, false, 0))));
        // incoming <= 0 → null
        assertNull(BallHopperHelper.planAtomicClusterTransfer(0,
                List.of(destSlot(0, false, false, true, 10, false, 0))));
    }

    @Test
    @DisplayName("原子转移：与目标裸受损球合并（MERGE_WITH_LOOSE）")
    void atomicMergeWithLoose() {
        List<BallHopperHelper.TransferStep> plan = BallHopperHelper.planAtomicClusterTransfer(5,
                List.of(destSlot(0, false, false, false, 0, true, 10)));
        assertEquals(1, plan.size());
        assertEquals(BallHopperHelper.TransferStepKind.MERGE_WITH_LOOSE, plan.get(0).kind());
        assertEquals(0, plan.get(0).slotIndex());
        assertEquals(5, plan.get(0).takeCount());

        // 裸球 62 颗只能再装 2 颗，余 3 无处可去 → 原子拒绝
        assertNull(BallHopperHelper.planAtomicClusterTransfer(5,
                List.of(destSlot(0, false, false, false, 0, true, 62))));
        // 裸球满 64 不算匹配目标
        assertNull(BallHopperHelper.planAtomicClusterTransfer(1,
                List.of(destSlot(0, false, false, false, 0, true, 64))));
    }

    @Test
    @DisplayName("原子转移：无合并目标、仅能进空槽时返回 null（交还原版 addItem）")
    void atomicReturnsNullWhenOnlyEmptySlot() {
        assertNull(BallHopperHelper.planAtomicClusterTransfer(5,
                List.of(destSlot(0, true, true, false, 0, false, 0))));
    }
}