package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 球堆内核（模板 + 升序 int[] 耐久数组）—— 纯 int[] 核心算法单测（作者 2026-12-18）。
 */
class BallClusterArrayLogicTest {

    @Test
    @DisplayName("insertSorted：空数组 / 头部 / 中间 / 尾部 / 批量重复 / 满 64 截断")
    void insertSorted() {
        assertArrayEquals(new int[]{5}, BallClusterContents.insertSorted(new int[0], 5, 1, BallClusterContents.MAX_BALLS),
                "空数组插入");
        assertArrayEquals(new int[]{0, 1, 9}, BallClusterContents.insertSorted(new int[]{1, 9}, 0, 1, 64), "头部插入");
        assertArrayEquals(new int[]{1, 5, 9}, BallClusterContents.insertSorted(new int[]{1, 9}, 5, 1, 64), "中间插入");
        assertArrayEquals(new int[]{1, 9, 20}, BallClusterContents.insertSorted(new int[]{1, 9}, 20, 1, 64), "尾部插入");
        assertArrayEquals(new int[]{3, 3, 3, 3, 3, 4}, BallClusterContents.insertSorted(new int[]{4}, 3, 5, 64),
                "重复插入 min(repeatCount, 容量余量)");

        // 达到 MAX_BALLS 时精确截断不越界
        int[] small = BallClusterContents.insertSorted(new int[]{1, 2}, 0, 100, 5);
        assertArrayEquals(new int[]{0, 0, 0, 1, 2}, small, "maxLen=5 只插 3 个 0");
        assertEquals(5, small.length);

        // 已满 64：一个都插不进去，原样返回
        int[] full = new int[64];
        for (int i = 0; i < 64; i++) {
            full[i] = i;
        }
        assertSame(full, BallClusterContents.insertSorted(full, 100, 1, 64), "已满时原样返回同一数组");
        assertEquals(64, full.length);
    }

    @Test
    @DisplayName("mergeSorted：升序归并、长度守恒、from/count 子区间、maxLen 截断")
    void mergeSorted() {
        assertArrayEquals(new int[]{1, 2, 3, 4},
                BallClusterContents.mergeSorted(new int[]{1, 3}, new int[]{2, 4}, 0, 2, 64));
        assertArrayEquals(new int[]{1, 3, 20, 30},
                BallClusterContents.mergeSorted(new int[]{1, 3}, new int[]{10, 20, 30, 40}, 1, 2, 64),
                "只取 b[1..3) 子区间");
        int[] merged = BallClusterContents.mergeSorted(new int[]{1, 5, 9}, new int[]{2, 3, 4}, 0, 3, 64);
        assertArrayEquals(new int[]{1, 2, 3, 4, 5, 9}, merged);
        assertEquals(6, merged.length);
        // maxLen 截断（保留最小的 maxLen 个）
        assertArrayEquals(new int[]{1, 2, 3, 5},
                BallClusterContents.mergeSorted(new int[]{5, 6}, new int[]{1, 2, 3}, 0, 3, 4));
        // from/count 越界自动夹取
        assertArrayEquals(new int[]{1, 2}, BallClusterContents.mergeSorted(new int[]{1, 2}, new int[]{9}, 5, 5, 64));
        assertEquals(0, BallClusterContents.mergeSorted(new int[0], new int[0], 0, 0, 64).length);
    }

    @Test
    @DisplayName("dropLeading / sliceArray：正常切分、越界/全切返回空数组")
    void dropAndSlice() {
        assertArrayEquals(new int[]{3, 4}, BallClusterContents.dropLeading(new int[]{1, 2, 3, 4}, 2));
        assertArrayEquals(new int[]{1, 2}, BallClusterContents.dropLeading(new int[]{1, 2}, 0), "n=0 原样复制");
        assertEquals(0, BallClusterContents.dropLeading(new int[]{1, 2}, 99).length, "全切/越界 → 空");
        assertEquals(0, BallClusterContents.dropLeading(new int[0], 3).length);

        assertArrayEquals(new int[]{2, 3}, BallClusterContents.sliceArray(new int[]{1, 2, 3, 4}, 1, 2));
        assertArrayEquals(new int[]{2}, BallClusterContents.sliceArray(new int[]{1, 2}, 1, 99), "count 超界自动夹取");
        assertEquals(0, BallClusterContents.sliceArray(new int[]{1, 2}, 5, 2).length, "from 越界 → 空");
        assertEquals(0, BallClusterContents.sliceArray(new int[]{1, 2}, 1, 0).length, "count=0 → 空");
        assertEquals(0, BallClusterContents.sliceArray(new int[0], 0, 1).length);
    }

    @Test
    @DisplayName("leadingGroupSize：空数组 0、单个最小 1、多颗相同最小、全相同")
    void leadingGroupSize() {
        assertEquals(0, BallClusterContents.leadingGroupSize(new int[0]));
        assertEquals(1, BallClusterContents.leadingGroupSize(new int[]{5, 6, 7}));
        assertEquals(3, BallClusterContents.leadingGroupSize(new int[]{5, 5, 5, 6, 7}));
        assertEquals(4, BallClusterContents.leadingGroupSize(new int[]{5, 5, 5, 5}));
    }

    @Test
    @DisplayName("高速连发装填模拟：连续 64 次 dropLeading(arr, 1) 每次长度减 1、始终升序、64 次后清空")
    void sixtyFourDropLeadingSimulation() {
        int[] arr = new int[BallClusterContents.MAX_BALLS];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = i * 3;
        }
        for (int step = 0; step < 64; step++) {
            assertEquals(64 - step, arr.length, "第 " + step + " 次前长度应为 " + (64 - step));
            for (int i = 1; i < arr.length; i++) {
                assertTrue(arr[i - 1] <= arr[i], "必须始终升序");
            }
            arr = BallClusterContents.dropLeading(arr, 1);
        }
        assertEquals(0, arr.length, "64 次后必须清空");
    }
}