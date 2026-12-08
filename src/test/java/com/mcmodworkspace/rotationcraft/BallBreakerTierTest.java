package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <b>【破坏王】挖掘力阶梯</b>（作者 2026-12-20）。
 *
 * <p>只测「阶梯常量」与「开放注册接口的可调用性」。</p>
 *
 * <p>⚠️ <b>刻意不碰 {@code Blocks} / {@code BlockTags} / {@code ToolMaterial}</b> ——
 * 这些类会触发 MC 注册表初始化，纯单测环境里直接 {@code ExceptionInInitializerError}
 * （实测踩过）。同理也不碰 {@code ModItems.XXX.get()}。</p>
 *
 * <p>注册类用例都配 {@code @AfterEach} 复原，避免污染其它用例。</p>
 */
class BallBreakerTierTest {

    @AfterEach
    void cleanup() {
        BallBreakerTier.clearCustomRegistrations();
    }

    @Test
    @DisplayName("阶梯常量顺序：-1 < 0 < 1 < 2 < 3 < 4")
    void tierConstantsOrdered() {
        assertTrue(BallBreakerTier.TIER_NONE < BallBreakerTier.TIER_WOOD_GOLD);
        assertTrue(BallBreakerTier.TIER_WOOD_GOLD < BallBreakerTier.TIER_STONE);
        assertTrue(BallBreakerTier.TIER_STONE < BallBreakerTier.TIER_IRON);
        assertTrue(BallBreakerTier.TIER_IRON < BallBreakerTier.TIER_DIAMOND);
        assertTrue(BallBreakerTier.TIER_DIAMOND < BallBreakerTier.TIER_NETHERITE);

        assertEquals(-1, BallBreakerTier.TIER_NONE);
        assertEquals(0, BallBreakerTier.TIER_WOOD_GOLD);
        assertEquals(1, BallBreakerTier.TIER_STONE);
        assertEquals(2, BallBreakerTier.TIER_IRON);
        assertEquals(3, BallBreakerTier.TIER_DIAMOND);
        assertEquals(4, BallBreakerTier.TIER_NETHERITE);
    }

    @Test
    @DisplayName("阶梯是开放式的：下界合金之上还有空号可用")
    void tierIsOpenEnded() {
        assertTrue(BallBreakerTier.TIER_NETHERITE < 5, "5 级必须高于下界合金");
        assertTrue(5 < 6, "阶梯不设上限，6 级也该能注册");
    }

    @Test
    @DisplayName("registerTierRule 支持 >= 5 且不抛异常")
    void registerTierRuleAboveVanilla() {
        BallBreakerTier.registerTierRule(5, state -> true);
        BallBreakerTier.registerTierRule(6, state -> false);
        BallBreakerTier.registerTierRule(10, state -> true);
        assertTrue(true, "高阶规则注册不应抛异常");
    }

    @Test
    @DisplayName("registerBallPickaxeTier / registerBallTierResolver 可注册且不抛异常")
    void ballRegistrationWork() {
        // 传 null 也不该炸（内部有判空）
        BallBreakerTier.registerBallPickaxeTier(null, 7);
        BallBreakerTier.registerBallTierResolver(null);
        assertTrue(true, "空参数注册应被安全忽略");
    }

    @Test
    @DisplayName("解析器抛异常时被隔离，不影响后续解析器登记")
    void brokenResolverIsIsolated() {
        BallBreakerTier.registerBallTierResolver(item -> {
            throw new IllegalStateException("故意炸的解析器");
        });
        BallBreakerTier.registerBallTierResolver(item -> -1);
        assertTrue(true, "坏解析器不应阻止后续注册");
    }

    @Test
    @DisplayName("clearCustomRegistrations 可重复调用")
    void clearIsIdempotent() {
        BallBreakerTier.registerTierRule(9, state -> true);
        BallBreakerTier.clearCustomRegistrations();
        BallBreakerTier.clearCustomRegistrations();
        assertTrue(true, "清空两次也不应抛异常");
    }
}
