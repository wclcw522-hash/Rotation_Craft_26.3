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

    private static BallHopperHelper.SlotView looseDamagedSlot(boolean sameCluster) {
        return new BallHopperHelper.SlotView(false, false, false, 1, 64,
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
    @DisplayName("受损球：同球种同档位依次合并为球堆，第 3 颗继续塞进同一球堆；不同档/球种分槽")
    void damagedMergeIntoCluster() {
        // 第 2 颗到达：槽 0 是「同球种同档位的散球」→ 封成球堆（CLUSTER_FROM_LOOSE）
        List<BallHopperHelper.SlotView> second = List.of(looseDamagedSlot(true), emptySlot(true));
        BallHopperHelper.Plan p1 = BallHopperHelper.planInsert(second, true, true);
        assertEquals(BallHopperHelper.InsertAction.CLUSTER_FROM_LOOSE, p1.action());
        assertEquals(0, p1.index());

        // 第 3 颗到达：槽 0 已是未满且匹配的球堆 → 直接塞进同一球堆（CLUSTER_ADD）
        List<BallHopperHelper.SlotView> third = List.of(clusterSlot(true, true), emptySlot(true));
        BallHopperHelper.Plan p2 = BallHopperHelper.planInsert(third, true, true);
        assertEquals(BallHopperHelper.InsertAction.CLUSTER_ADD, p2.action());
        assertEquals(0, p2.index());

        // 不同档位或不同球种：散球不匹配 → 不合并，放进另一个空槽
        List<BallHopperHelper.SlotView> different = List.of(looseDamagedSlot(false), emptySlot(true));
        BallHopperHelper.Plan p3 = BallHopperHelper.planInsert(different, true, true);
        assertEquals(BallHopperHelper.InsertAction.FILL_EMPTY, p3.action());
        assertEquals(1, p3.index());

        // 球堆已满 → 不塞它；找空槽
        List<BallHopperHelper.SlotView> fullCluster = List.of(clusterSlot(false, true), emptySlot(true));
        BallHopperHelper.Plan p4 = BallHopperHelper.planInsert(fullCluster, true, true);
        assertEquals(BallHopperHelper.InsertAction.FILL_EMPTY, p4.action());
        assertEquals(1, p4.index());
    }

    @Test
    @DisplayName("mergeCluster == false 时不自动封壳（不合并散球成球堆），只兜底空槽")
    void mergeClusterOffDoesNotCluster() {
        List<BallHopperHelper.SlotView> slots = List.of(clusterSlot(true, true), looseDamagedSlot(true), emptySlot(true));
        BallHopperHelper.Plan plan = BallHopperHelper.planInsert(slots, true, false);
        assertEquals(BallHopperHelper.InsertAction.FILL_EMPTY, plan.action());
        assertEquals(2, plan.index(), "mergeCluster=false 时必须跳过球堆与散球合并，直接进空槽");

        // 没有任何空槽 → null（放不下不吞球）
        List<BallHopperHelper.SlotView> noRoom = List.of(clusterSlot(true, true), looseDamagedSlot(true));
        assertNull(BallHopperHelper.planInsert(noRoom, true, false));
    }
}