package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 1.2.3.80：区块票据配额状态机与热量数据淘汰纯逻辑测试 */
class BallChunkTicketManagerTest {

    @Test
    @DisplayName("单玩家配额：同一 owner 最多持有的票据数受 perPlayer 限制")
    void perPlayerQuota() {
        BallChunkTicketManager.QuotaState state = new BallChunkTicketManager.QuotaState();
        UUID owner = UUID.randomUUID();
        UUID ball1 = UUID.randomUUID();
        UUID ball2 = UUID.randomUUID();
        UUID ball3 = UUID.randomUUID();
        assertTrue(state.canClaim(ball1, owner, 2, 32));
        state.put(ball1, new BallChunkTicketManager.Ticket(owner, 0, 0));
        assertTrue(state.canClaim(ball2, owner, 2, 32));
        state.put(ball2, new BallChunkTicketManager.Ticket(owner, 1, 0));
        assertFalse(state.canClaim(ball3, owner, 2, 32));
        // 释放一个后可再申请
        state.remove(ball1);
        assertTrue(state.canClaim(ball3, owner, 2, 32));
        // 不同 owner 互不影响
        assertTrue(state.canClaim(ball3, UUID.randomUUID(), 2, 32));
    }

    @Test
    @DisplayName("单维度配额与跨区块切换：旧票据释放后腾出名额，canClaim 不把自己算入占用")
    void perLevelQuotaAndSwitch() {
        BallChunkTicketManager.QuotaState state = new BallChunkTicketManager.QuotaState();
        UUID b1 = UUID.randomUUID();
        UUID b2 = UUID.randomUUID();
        UUID b3 = UUID.randomUUID();
        state.put(b1, new BallChunkTicketManager.Ticket(null, 0, 0));
        state.put(b2, new BallChunkTicketManager.Ticket(null, 1, 0));
        assertFalse(state.canClaim(b3, null, 4, 2));
        // 已有票据的球切换区块：自身旧票据不计入
        assertTrue(state.canClaim(b1, null, 4, 2));
        state.remove(b2);
        assertTrue(state.canClaim(b3, null, 4, 2));
    }

    @Test
    @DisplayName("重复释放幂等：remove 第二次返回 null，尺寸不为负")
    void idempotentRelease() {
        BallChunkTicketManager.QuotaState state = new BallChunkTicketManager.QuotaState();
        UUID ball = UUID.randomUUID();
        state.put(ball, new BallChunkTicketManager.Ticket(null, 3, 4));
        assertEquals(1, state.size());
        assertEquals(3, state.remove(ball).chunkX());
        assertEquals(0, state.size());
        assertNull(state.remove(ball));
        assertEquals(0, state.size());
    }

    @Test
    @DisplayName("停服全清：clear 后登记表为空且可重新申请")
    void clearAll() {
        BallChunkTicketManager.QuotaState state = new BallChunkTicketManager.QuotaState();
        state.put(UUID.randomUUID(), new BallChunkTicketManager.Ticket(null, 0, 0));
        state.put(UUID.randomUUID(), new BallChunkTicketManager.Ticket(null, 0, 1));
        state.clear();
        assertTrue(state.isEmpty());
        assertTrue(state.canClaim(UUID.randomUUID(), null, 1, 1));
    }

    @Test
    @DisplayName("ProspectingHeatData 条目上限：findOldestKey 选出 tick 最小条目")
    void oldestEntryEviction() {
        Map<Long, Long> ticks = new HashMap<>();
        ticks.put(10L, 500L);
        ticks.put(20L, 100L);
        ticks.put(30L, 300L);
        assertEquals(20L, ProspectingHeatData.findOldestKey(ticks));
        ticks.remove(20L);
        assertEquals(30L, ProspectingHeatData.findOldestKey(ticks));
        ticks.clear();
        assertNull(ProspectingHeatData.findOldestKey(ticks));
        assertEquals(16384, ProspectingHeatData.MAX_ENTRIES);
    }
}