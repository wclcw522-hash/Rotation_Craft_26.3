package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 【逆流】非踢出迷失惩罚纯逻辑：开关默认值、3 秒倒计时、4 刻传送间隔、偏移与裁剪边界。 */
class TimeInvertLostPunishTest {

    @AfterEach
    void resetSwitch() {
        TimeInvertManager.resetLostDismissEnabled();
    }

    @Test
    @DisplayName("dismissed 开关：默认 true，可切换 false/true，reset 回到 true")
    void dismissedSwitch() {
        TimeInvertManager.resetLostDismissEnabled();
        assertTrue(TimeInvertManager.isLostDismissEnabled());
        TimeInvertManager.setLostDismissEnabled(false);
        assertFalse(TimeInvertManager.isLostDismissEnabled());
        TimeInvertManager.setLostDismissEnabled(true);
        assertTrue(TimeInvertManager.isLostDismissEnabled());
        TimeInvertManager.setLostDismissEnabled(false);
        TimeInvertManager.resetLostDismissEnabled();
        assertTrue(TimeInvertManager.isLostDismissEnabled());
    }

    @Test
    @DisplayName("倒计时：3 秒 = 60 刻，剩余秒数向上取整（3 → 2 → 1 → 0）")
    void countdown() {
        long start = 1000L;
        long end = start + TimeInvertLogic.LOST_PUNISH_DURATION_TICKS;
        assertEquals(60L, end - start);
        assertEquals(3, TimeInvertLogic.lostPunishRemainSeconds(end, start));
        assertEquals(3, TimeInvertLogic.lostPunishRemainSeconds(end, start + 19));
        assertEquals(2, TimeInvertLogic.lostPunishRemainSeconds(end, start + 20));
        assertEquals(2, TimeInvertLogic.lostPunishRemainSeconds(end, start + 39));
        assertEquals(1, TimeInvertLogic.lostPunishRemainSeconds(end, start + 40));
        assertEquals(1, TimeInvertLogic.lostPunishRemainSeconds(end, end - 1));
        assertEquals(0, TimeInvertLogic.lostPunishRemainSeconds(end, end));
        assertEquals(0, TimeInvertLogic.lostPunishRemainSeconds(end, end + 5));
    }

    @Test
    @DisplayName("传送间隔：每 4 刻（0.2 秒）触发一次")
    void teleportInterval() {
        assertFalse(TimeInvertLogic.shouldLostPunishTeleport(100L, 100L));
        assertFalse(TimeInvertLogic.shouldLostPunishTeleport(103L, 100L));
        assertTrue(TimeInvertLogic.shouldLostPunishTeleport(104L, 100L));
        assertTrue(TimeInvertLogic.shouldLostPunishTeleport(105L, 100L));
    }

    @Test
    @DisplayName("随机偏移边界：±300 / ±80 / ±300，中间值 0")
    void offsetBounds() {
        double[] min = TimeInvertLogic.lostPunishOffset(0.0D, 0.0D, 0.0D);
        assertEquals(-300.0D, min[0], 1.0E-9D);
        assertEquals(-80.0D, min[1], 1.0E-9D);
        assertEquals(-300.0D, min[2], 1.0E-9D);
        double[] mid = TimeInvertLogic.lostPunishOffset(0.5D, 0.5D, 0.5D);
        assertEquals(0.0D, mid[0], 1.0E-9D);
        assertEquals(0.0D, mid[1], 1.0E-9D);
        assertEquals(0.0D, mid[2], 1.0E-9D);
        double[] max = TimeInvertLogic.lostPunishOffset(1.0D, 1.0D, 1.0D);
        assertEquals(300.0D, max[0], 1.0E-9D);
        assertEquals(80.0D, max[1], 1.0E-9D);
        assertEquals(300.0D, max[2], 1.0E-9D);
    }

    @Test
    @DisplayName("坐标裁剪：Y 夹在 [minY+1, maxY-2]，X/Z 夹在世界边界内")
    void clipBounds() {
        double[] high = TimeInvertLogic.clipLostPunishPosition(
                5000.0D, 9999.0D, -5000.0D,
                -64, 320, -100.0D, 100.0D, -200.0D, 200.0D);
        assertEquals(100.0D, high[0], 1.0E-9D);
        assertEquals(318.0D, high[1], 1.0E-9D);
        assertEquals(-200.0D, high[2], 1.0E-9D);

        double[] low = TimeInvertLogic.clipLostPunishPosition(
                -9999.0D, -9999.0D, 9999.0D,
                -64, 320, -100.0D, 100.0D, -200.0D, 200.0D);
        assertEquals(-100.0D, low[0], 1.0E-9D);
        assertEquals(-63.0D, low[1], 1.0E-9D);
        assertEquals(200.0D, low[2], 1.0E-9D);

        double[] inside = TimeInvertLogic.clipLostPunishPosition(
                12.0D, 64.0D, -7.0D,
                -64, 320, -100.0D, 100.0D, -200.0D, 200.0D);
        assertEquals(12.0D, inside[0], 1.0E-9D);
        assertEquals(64.0D, inside[1], 1.0E-9D);
        assertEquals(-7.0D, inside[2], 1.0E-9D);
    }
    @Test
    @DisplayName("世界级 dismissed 数据：新世界默认 true，可切换并标记脏数据")
    void worldSavedDismissData() {
        LostDismissData data = new LostDismissData();
        assertTrue(data.isEnabled());
        data.setEnabled(false);
        assertFalse(data.isEnabled());
        data.setEnabled(true);
        assertTrue(data.isEnabled());
    }
}