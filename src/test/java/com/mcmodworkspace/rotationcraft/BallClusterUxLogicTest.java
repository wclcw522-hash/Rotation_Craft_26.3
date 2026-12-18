package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 球堆整理槽位优先级 + 容器取放/点击自动合并规划 —— 纯逻辑单测（作者 2026-12-18）。
 */
class BallClusterUxLogicTest {

    // ============================================================
    //  BallClusterTidy.tidyTargetSlotOrder
    // ============================================================

    @Test
    @DisplayName("整理槽位优先级：前 27 位恒为 9..35；后 9 位恰好覆盖 0..8 无重复无遗漏")
    void tidyTargetSlotOrderBaseShape() {
        for (int selected : new int[]{0, 4, 8, -1}) {
            int[] order = BallClusterTidy.tidyTargetSlotOrder(selected);
            assertEquals(36, order.length);
            for (int i = 0; i < 27; i++) {
                assertEquals(9 + i, order[i], "前 27 位必须恒为 9..35（selected=" + selected + "）");
            }
            boolean[] seen = new boolean[9];
            for (int i = 27; i < 36; i++) {
                int v = order[i];
                assertTrue(v >= 0 && v <= 8, "后 9 位只能来自快捷栏 0..8");
                assertTrue(!seen[v], "后 9 位不得重复");
                seen[v] = true;
            }
            for (int v = 0; v <= 8; v++) {
                assertTrue(seen[v], "后 9 位必须覆盖 0..8 每个值（缺 " + v + "）");
            }
        }
    }

    @Test
    @DisplayName("整理槽位优先级：selected ∈ [0..8] 时下标 35 恒等于 selected")
    void tidyTargetSlotOrderSelectedLast() {
        for (int selected : new int[]{0, 4, 8}) {
            int[] order = BallClusterTidy.tidyTargetSlotOrder(selected);
            assertEquals(selected, order[35], "当前主手格必须排在最后一位（selected=" + selected + "）");
        }
        // selected 不在 0..8（-1）：快捷栏按 0..8 升序排在 27..35
        int[] order = BallClusterTidy.tidyTargetSlotOrder(-1);
        for (int h = 0; h <= 8; h++) {
            assertEquals(h, order[27 + h]);
        }
    }

    // ============================================================
    //  BallClusterMenuHelper.planCursorMerge
    // ============================================================

    @Test
    @DisplayName("光标合并规划：左键全并 / 左键满 64 留余 / 右键只 1 颗 / 已满不动")
    void planCursorMerge() {
        // 左键全并：carried=10, target=20 → moved=10, carried=0, target=30
        BallClusterMenuHelper.CursorMergePlan all = BallClusterMenuHelper.planCursorMerge(10, 20, 64, false);
        assertEquals(10, all.moveCount());
        assertEquals(0, all.newCarriedCount());
        assertEquals(30, all.newTargetCount());

        // 左键超 64 溢出留余：carried=10, target=60 → moved=4, carried=6, target=64
        BallClusterMenuHelper.CursorMergePlan overflow = BallClusterMenuHelper.planCursorMerge(10, 60, 64, false);
        assertEquals(4, overflow.moveCount());
        assertEquals(6, overflow.newCarriedCount());
        assertEquals(64, overflow.newTargetCount());

        // 右键只放 1 颗：carried=10, target=20 → moved=1, carried=9, target=21
        BallClusterMenuHelper.CursorMergePlan right = BallClusterMenuHelper.planCursorMerge(10, 20, 64, true);
        assertEquals(1, right.moveCount());
        assertEquals(9, right.newCarriedCount());
        assertEquals(21, right.newTargetCount());

        // 目标已满 64：moved=0，总球数守恒
        BallClusterMenuHelper.CursorMergePlan full = BallClusterMenuHelper.planCursorMerge(10, 64, 64, false);
        assertEquals(0, full.moveCount());
        assertEquals(10, full.newCarriedCount());
        assertEquals(64, full.newTargetCount());
        assertEquals(74, full.newCarriedCount() + full.newTargetCount());

        // 光标空 / 目标空 → 不合并
        assertEquals(0, BallClusterMenuHelper.planCursorMerge(0, 20, 64, false).moveCount());
        assertEquals(0, BallClusterMenuHelper.planCursorMerge(10, 0, 64, false).moveCount());
    }

    // ============================================================
    //  BallClusterMenuHelper.planQuickMoveMerges
    // ============================================================

    @Test
    @DisplayName("快速转移规划：单球堆完全吸收 / 跨多球堆吸收并留余 / 无空位守恒")
    void planQuickMoveMerges() {
        // 单球堆完全吸收：src=5, rooms=[60] → remaining=0, steps=[(0,5)]
        BallClusterMenuHelper.QuickMovePlan absorb = BallClusterMenuHelper.planQuickMoveMerges(
                5, new int[]{0}, new int[]{60});
        assertEquals(0, absorb.remainingSrcCount());
        assertEquals(1, absorb.steps().size());
        assertEquals(0, absorb.steps().get(0).targetSlotIndex());
        assertEquals(5, absorb.steps().get(0).moveCount());

        // 跨多球堆吸收并留余：src=10, rooms=[3, 4] → remaining=3, steps=[(0,3),(1,4)]
        BallClusterMenuHelper.QuickMovePlan split = BallClusterMenuHelper.planQuickMoveMerges(
                10, new int[]{4, 7}, new int[]{3, 4});
        assertEquals(3, split.remainingSrcCount());
        assertEquals(2, split.steps().size());
        assertEquals(4, split.steps().get(0).targetSlotIndex());
        assertEquals(3, split.steps().get(0).moveCount());
        assertEquals(7, split.steps().get(1).targetSlotIndex());
        assertEquals(4, split.steps().get(1).moveCount());

        // 无空位时 remaining == src，总球数严格守恒
        BallClusterMenuHelper.QuickMovePlan none = BallClusterMenuHelper.planQuickMoveMerges(
                12, new int[]{1, 2}, new int[]{0, 0});
        assertEquals(12, none.remainingSrcCount());
        assertTrue(none.steps().isEmpty());
        assertEquals(12, none.remainingSrcCount() + sumMoved(none.steps()));

        // 守恒检验：剩余 + 已移 == src
        for (BallClusterMenuHelper.QuickMovePlan p : List.of(absorb, split, none)) {
            int moved = 0;
            for (BallClusterMenuHelper.QuickMoveStep s : p.steps()) {
                moved += s.moveCount();
            }
            int src = p == absorb ? 5 : (p == split ? 10 : 12);
            assertEquals(src, moved + p.remainingSrcCount(), "球总数必须严格守恒");
        }
    }

    private static int sumMoved(List<BallClusterMenuHelper.QuickMoveStep> steps) {
        int moved = 0;
        for (BallClusterMenuHelper.QuickMoveStep s : steps) {
            moved += s.moveCount();
        }
        return moved;
    }
}