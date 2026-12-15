package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <b>【磁引手环】耐久扣费节奏</b>（作者 2026-12-15）。
 *
 * <p>口径：<b>第 1 刻立刻扣首点</b>（保底至少消耗 1 点 —— 不能白吸），
 * 之后<b>每满 20 刻（1 秒）</b>再扣 1 点。</p>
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
    @DisplayName("第 2..20 刻不扣")
    void middleTicksDoNotDrain() {
        for (int t = 2; t <= 20; t++) {
            assertFalse(MagneticBraceletDrain.shouldDrainAtTick(t),
                    "第 " + t + " 刻不该扣耐久");
        }
    }

    @Test
    @DisplayName("第 21 刻再扣一次（满 1 秒）")
    void twentyFirstTickDrains() {
        assertTrue(MagneticBraceletDrain.shouldDrainAtTick(21));
    }

    @Test
    @DisplayName("扣费点 = 1, 21, 41, 61 …（每 20 刻一次）")
    void drainPointsInFirstSixtyTicks() {
        StringBuilder hits = new StringBuilder();
        int count = 0;
        for (int t = 1; t <= 60; t++) {
            if (MagneticBraceletDrain.shouldDrainAtTick(t)) {
                if (count > 0) {
                    hits.append(", ");
                }
                hits.append(t);
                count++;
            }
        }
        assertEquals("1, 21, 41", hits.toString());
        assertEquals(3, count, "1..60 刻应当只扣 3 次（第 1、21、41 刻）");
    }

    @Test
    @DisplayName("0 刻与负数不扣")
    void nonPositiveTicksDoNotDrain() {
        assertFalse(MagneticBraceletDrain.shouldDrainAtTick(0));
        assertFalse(MagneticBraceletDrain.shouldDrainAtTick(-1));
        assertFalse(MagneticBraceletDrain.shouldDrainAtTick(-100));
    }

    @Test
    @DisplayName("累计扣费：0.2 秒（4 刻）=1 点、1.0 秒（20 刻）=1 点")
    void shortPullsDrainExactlyOnce() {
        assertEquals(1, countDrains(4), "吸引 0.2 秒应扣 1 点");
        assertEquals(1, countDrains(20), "吸引 1.0 秒应扣 1 点");
    }

    @Test
    @DisplayName("累计扣费：1.05 秒（21 刻）=2 点、2 秒（40 刻）=2 点、2.5 秒（50 刻）=3 点")
    void longerPullsDrainMore() {
        assertEquals(2, countDrains(21), "吸引 1.05 秒应扣 2 点");
        assertEquals(2, countDrains(40), "吸引 2.0 秒应扣 2 点");
        assertEquals(3, countDrains(50), "吸引 2.5 秒应扣 3 点");
    }

    @Test
    @DisplayName("长按 60 秒也不会炸（只扣 60 点，不溢出）")
    void longPullIsStable() {
        // 60 秒 = 1200 刻 → 第 1, 21, 41, ..., 1181 刻 → 60 次
        assertEquals(60, countDrains(1200));
    }

    /** 模拟「连续吸引 1..ticks 刻」总共扣了几点 */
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
