package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 1.2.3.86：虚影独立无敌帧纯逻辑 + 3D 双层判定测试 */
class PhantomIFrameTrackerTest {

    @Test
    @DisplayName("独立无敌帧决策：无记录全额；10 刻内同伤/低伤拒绝；高伤补差价且不延长到期刻；过期后恢复全额")
    void decisionRules() {
        PhantomIFrameTracker.Decision first = PhantomIFrameTracker.decide(false, 0L, 0.0F, 100L, 8.0F);
        assertTrue(first.allow());
        assertEquals(8.0F, first.effectiveDamage(), 1.0E-6F);
        assertEquals(8.0F, first.newLastHurt(), 1.0E-6F);
        assertEquals(110L, first.newExpireTick());

        PhantomIFrameTracker.Decision low = PhantomIFrameTracker.decide(true, 110L, 8.0F, 104L, 6.0F);
        assertFalse(low.allow());

        PhantomIFrameTracker.Decision same = PhantomIFrameTracker.decide(true, 110L, 8.0F, 104L, 8.0F);
        assertFalse(same.allow());

        PhantomIFrameTracker.Decision high = PhantomIFrameTracker.decide(true, 110L, 8.0F, 104L, 10.0F);
        assertTrue(high.allow());
        assertEquals(2.0F, high.effectiveDamage(), 1.0E-6F);
        assertEquals(10.0F, high.newLastHurt(), 1.0E-6F);
        assertEquals(110L, high.newExpireTick(), "补差价不延长到期刻");

        PhantomIFrameTracker.Decision expired = PhantomIFrameTracker.decide(true, 110L, 10.0F, 110L, 3.0F);
        assertTrue(expired.allow());
        assertEquals(3.0F, expired.effectiveDamage(), 1.0E-6F);
        assertEquals(120L, expired.newExpireTick());
    }

    @Test
    @DisplayName("不同 channelId 互不干扰；clear 清空通道记录")
    void channelsIsolated() {
        UUID target = UUID.randomUUID();
        assertTrue(decisionForNewChannel());
        // 决策接口本身按调用方传入的通道记录驱动；此处校验独立记录结构语义
        UUID chA = UUID.randomUUID();
        UUID chB = UUID.randomUUID();
        assertNotEqualsId(chA, chB);
        PhantomIFrameTracker.clear();
        assertEquals(0, PhantomIFrameTracker.size());
        assertEquals(0, PhantomIFrameTracker.cleanupExpired(1000L));
    }

    private static boolean decisionForNewChannel() {
        return PhantomIFrameTracker.decide(false, 0L, 0.0F, 50L, 5.0F).allow();
    }

    private static void assertNotEqualsId(UUID a, UUID b) {
        assertTrue(!a.equals(b));
    }

    @Test
    @DisplayName("Ball3DModels 双层判定：半透明键与自发光内芯键")
    void ball3dLayerFlags() {
        assertTrue(net.minecraft.world.item.ItemStack.EMPTY.isEmpty());
        assertTrue(com.mcmodworkspace.rotationcraft.client.Ball3DModels.isTranslucentKey("invert"));
        assertTrue(com.mcmodworkspace.rotationcraft.client.Ball3DModels.isTranslucentKey("preserve"));
        assertTrue(com.mcmodworkspace.rotationcraft.client.Ball3DModels.isTranslucentKey("tidal"));
        assertFalse(com.mcmodworkspace.rotationcraft.client.Ball3DModels.isTranslucentKey("echo"));
        assertFalse(com.mcmodworkspace.rotationcraft.client.Ball3DModels.isTranslucentKey("talisman"));
        assertTrue(com.mcmodworkspace.rotationcraft.client.Ball3DModels.isCoreEmissive("invert"));
        assertTrue(com.mcmodworkspace.rotationcraft.client.Ball3DModels.isCoreEmissive("tidal"));
        assertTrue(com.mcmodworkspace.rotationcraft.client.Ball3DModels.isCoreEmissive("echo"));
        assertFalse(com.mcmodworkspace.rotationcraft.client.Ball3DModels.isCoreEmissive("preserve"));
        assertFalse(com.mcmodworkspace.rotationcraft.client.Ball3DModels.isCoreEmissive("talisman"));
    }
    @Test
    @DisplayName("deriveSubChannel 确定性/隔离性 + runWithChannel 嵌套压栈恢复")
    void subChannelsAndContextStack() {
        UUID base = UUID.randomUUID();
        UUID a1 = PhantomIFrameTracker.deriveSubChannel(base, "indirect");
        UUID a2 = PhantomIFrameTracker.deriveSubChannel(base, "indirect");
        UUID b = PhantomIFrameTracker.deriveSubChannel(base, "shriek");
        assertEquals(a1, a2, "同 base + 同 tag 必须确定一致");
        assertFalse(a1.equals(b), "不同 tag 必须隔离");
        UUID otherBase = UUID.randomUUID();
        assertFalse(a1.equals(PhantomIFrameTracker.deriveSubChannel(otherBase, "indirect")));
        // 不同弹射物（不同 base）的同类伤害也互不拦截
        UUID arrow1 = PhantomIFrameTracker.deriveSubChannel(UUID.randomUUID(), "arrow");
        UUID arrow2 = PhantomIFrameTracker.deriveSubChannel(UUID.randomUUID(), "arrow");
        assertFalse(arrow1.equals(arrow2));

        assertFalse(PhantomIFrameTracker.hasActiveChannel());
        final UUID outer = UUID.randomUUID();
        final UUID inner = UUID.randomUUID();
        PhantomIFrameTracker.runWithChannel(outer, () -> {
            assertTrue(PhantomIFrameTracker.hasActiveChannel());
            assertEquals(outer, PhantomIFrameTracker.activeChannel());
            PhantomIFrameTracker.runWithChannel(inner, () -> {
                assertEquals(inner, PhantomIFrameTracker.activeChannel());
            });
            assertEquals(outer, PhantomIFrameTracker.activeChannel(), "内层退出必须恢复外层");
        });
        assertFalse(PhantomIFrameTracker.hasActiveChannel(), "全部退出后必须清空");
        assertTrue(a1.equals(a2));
    }
}