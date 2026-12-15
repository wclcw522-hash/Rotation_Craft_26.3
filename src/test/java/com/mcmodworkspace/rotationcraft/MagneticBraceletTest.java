package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <b>【磁引手环】耐久扣费节奏</b>（作者 2026-12-15）。
 *
 * <p>口径（作者 2026-12-15 二次调整：20 刻 → <b>100 刻 = 5 秒</b>）：
 * <b>第 1 刻立刻扣首点</b>（保底至少消耗 1 点 —— 不能白吸），
 * 之后<b>每满 100 刻（5 秒）</b>再扣 1 点。</p>
 *
 * <p>被动吸引（球自己回归）与主动吸引（长按右键）共用这个节奏；
 * 多颗球并发时各自独立计时、分别扣费。</p>
 */
class MagneticBraceletTest {

    @Test
    @DisplayName("第 1 刻立刻扣首点")
    void firstTickDrains() {
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(1));
    }

    @Test
    @DisplayName("第 2..100 刻不扣")
    void middleTicksDoNotDrain() {
        for (int t = 2; t <= 100; t++) {
            assertFalse(MagneticBraceletDrain.shouldDrainAtTick(t),
                    "第 " + t + " 刻不该扣耐久");
        }
    }

    @Test
    @DisplayName("第 101 刻再扣一次（满 5 秒）")
    void hundredFirstTickDrains() {
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(101));
    }

    @Test
    @DisplayName("扣费点 = 1, 101, 201 …（每 100 刻一次）")
    void drainPointsInFirstThreeHundredTicks() {
        StringBuilder hits = new StringBuilder();
        int count = 0;
        for (int t = 1; t <= 300; t++) {
            if (MagneticBraceletDrain.shouldDrainAtTick(t)) {
                if (count > 0) {
                    hits.append(", ");
                }
                hits.append(t);
                count++;
            }
        }
        assertEquals("1, 101, 201", hits.toString());
        assertEquals(3, count, "1..300 刻应当只扣 3 次（第 1、101、201 刻）");
    }

    @Test
    @DisplayName("0 刻与负数不扣")
    void nonPositiveTicksDoNotDrain() {
        assertFalse(MagneticBraceletDrain.shouldDrainAtTick(0));
        assertFalse(MagneticBraceletDrain.shouldDrainAtTick(-1));
        assertFalse(MagneticBraceletDrain.shouldDrainAtTick(-100));
    }

    @Test
    @DisplayName("累计扣费：0.2 秒（4 刻）=1 点、5.0 秒（100 刻）=1 点")
    void shortPullsDrainExactlyOnce() {
        assertEquals(1, countDrains(4), "吸引 0.2 秒应扣 1 点");
        assertEquals(1, countDrains(100), "吸引 5.0 秒应扣 1 点");
    }

    @Test
    @DisplayName("累计扣费：5.05 秒（101 刻）=2 点、10 秒（200 刻）=2 点、12.5 秒（250 刻）=3 点")
    void longerPullsDrainMore() {
        assertEquals(2, countDrains(101), "吸引 5.05 秒应扣 2 点");
        assertEquals(2, countDrains(200), "吸引 10.0 秒应扣 2 点");
        assertEquals(3, countDrains(250), "吸引 12.5 秒应扣 3 点");
    }

    @Test
    @DisplayName("长按 60 秒 = 12 点，不溢出")
    void longPullIsStable() {
        // 60 秒 = 1200 刻 → 第 1, 101, ..., 1101 刻 → 12 次
        assertEquals(12, countDrains(1200));
    }

    @Test
    @DisplayName("自定义 intervalTicks：每 10 刻扣一次")
    void customInterval() {
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(1, 10));
        assertFalse(MagneticBraceletDrain.shouldDrainAtTick(2, 10));
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(11, 10));
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(21, 10));
    }

    @Test
    @DisplayName("intervalTicks <= 0 时按 1 处理（每刻都扣，不除零）")
    void nonPositiveIntervalFallsBackToOne() {
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(1, 0));
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(2, 0));
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(3, 0));
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(1, -5));
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(2, -5));
        // 负数刻数仍然不扣
        assertFalse(MagneticBraceletDrain.shouldDrainAtTick(0, 0));
        assertFalse(MagneticBraceletDrain.shouldDrainAtTick(-1, -5));
    }

    /** 模拟「连续吸引 1..ticks 刻」总共扣了几点（用默认间隔 100） */
    private static int countDrains(int ticks) {
        int n = 0;
        for (int t = 1; t <= ticks; t++) {
            if (MagneticBraceletDrain.shouldDrainAtTick(t)) {
                n++;
            }
        }
        return n;
    }
}
