package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <b>【电击x】弹射闪电链的数学铁律</b>（作者 2026-12-20）。
 *
 * <p>只测纯函数与切球逻辑 —— 实体索敌那部分要 MC 世界，跑不了纯单测。
 * 但最容易写错的两件事（衰减序列、两档优先级）都在这里被钉死了。</p>
 */
class BallShockChainTest {

    @BeforeAll
    static void bootstrap() {
        TestConfigBootstrap.ensureLoaded();
    }

    // ===== 衰减序列 =====

    @Test
    @DisplayName("伤害逐跳 ×0.5：10 → 5 → 2.5 → 1.25")
    void decayHalves() {
        float[] seq = BallShockChain.decaySeries(10.0F, 0.5F, 4);
        assertEquals(4, seq.length);
        assertEquals(5.0F, seq[0], 1.0E-5F);
        assertEquals(2.5F, seq[1], 1.0E-5F);
        assertEquals(1.25F, seq[2], 1.0E-5F);
        assertEquals(0.625F, seq[3], 1.0E-5F);
    }

    @Test
    @DisplayName("衰减到 1e-4 以下就截断，不会无限弹")
    void decayStopsAtTiny() {
        // 1.0 × 0.5^k：k=14 时约 6.1e-5 < 1e-4，应当在第 14 跳前截断
        float[] seq = BallShockChain.decaySeries(1.0F, 0.5F, 100);
        assertTrue(seq.length < 100, "必须截断，实际长度 " + seq.length);
        assertTrue(seq.length > 0, "至少要有第一跳");
        float last = seq[seq.length - 1];
        assertTrue(last > 1.0E-4F, "最后一跳应仍高于阈值，实际 " + last);
        assertTrue(last * 0.5F <= 1.0E-4F, "再跳一次就该低于阈值了");
    }

    @Test
    @DisplayName("decay = 0 时第一跳就是 0，直接返回空序列")
    void zeroDecayYieldsNothing() {
        assertEquals(0, BallShockChain.decaySeries(10.0F, 0.0F, 5).length);
    }

    @Test
    @DisplayName("count = 0 或初始伤害为 0 时没有弹射")
    void noChainWhenNothingToDo() {
        assertEquals(0, BallShockChain.decaySeries(10.0F, 0.5F, 0).length);
        assertEquals(0, BallShockChain.decaySeries(0.0F, 0.5F, 5).length);
    }

    @Test
    @DisplayName("decay = 1.0 时每跳等量（配置允许到 2.0）")
    void decayOfOneKeepsDamage() {
        float[] seq = BallShockChain.decaySeries(3.0F, 1.0F, 3);
        assertEquals(3, seq.length);
        for (float v : seq) {
            assertEquals(3.0F, v, 1.0E-6F);
        }
    }

    // ===== 两档优先级 =====

    @Test
    @DisplayName("未命中的目标优先，即使已命中的更近")
    void prefersUnhitEvenIfFarther() {
        boolean[] hit = {true, false};
        double[] dist = {0.5D, 2.0D};   // 0 号很近但已打过，1 号远但没打过
        assertEquals(1, BallShockChain.pickIndex(hit, dist),
                "第一档（未命中）必须压过距离");
    }

    @Test
    @DisplayName("全部已命中过时，降级选最近的那个")
    void fallsBackToNearestWhenAllHit() {
        boolean[] hit = {true, true, true};
        double[] dist = {3.0D, 1.0D, 2.0D};
        assertEquals(1, BallShockChain.pickIndex(hit, dist));
    }

    @Test
    @DisplayName("未命中里选最近的")
    void picksNearestAmongUnhit() {
        boolean[] hit = {false, false, true};
        double[] dist = {2.5D, 1.0D, 0.2D};
        assertEquals(1, BallShockChain.pickIndex(hit, dist));
    }

    @Test
    @DisplayName("没有候选时返回 -1")
    void returnsMinusOneWhenEmpty() {
        assertEquals(-1, BallShockChain.pickIndex(new boolean[0], new double[0]));
        assertEquals(-1, BallShockChain.pickIndex(null, null));
        assertEquals(-1, BallShockChain.pickIndex(new boolean[]{true}, new double[]{1.0D, 2.0D}),
                "长度不一致视为无效输入");
    }

    // ===== 【电击N】切球 / 合成 =====

    /** 造一个只有 shock 的碎片 */
    private static BallFragments.Fragment shockFragment(double shock) {
        // 顺序：toughness, sense, melt, molten, magnet, transmute,
        //       morph, magnetic, glint, wisdom, kindness, conduction,
        //       thunder, shock, penetration, flags, breaker,
        //       transpose, tidalSurge, loyalty, bee, nurture, snowball, stick
        return new BallFragments.Fragment(0, 0, 0, 0, 0, 0,
                false, false, false, 0, false, false,
                false, shock, 0, 0, 0,
                false, false, false, 0, 0, 0, 0, 0, 0);
    }

    @Test
    @DisplayName("切开按份数均分并保留小数：4 → 2 → 1（不取整）")
    void scaledKeepsFraction() {
        assertEquals(2.0D, shockFragment(4.0D).scaled(0.5D).shock(), 1.0E-9D);
        assertEquals(1.0D, shockFragment(4.0D).scaled(0.25D).shock(), 1.0E-9D);
        // 1 份四分之一是 0.25 —— **必须保留**，不能 floor 成 0，
        // 否则「份数 > 0」的激活判定会失败，组合球永远拿不到它
        assertEquals(0.25D, shockFragment(1.0D).scaled(0.25D).shock(), 1.0E-9D);
    }

    @Test
    @DisplayName("二合一：两份相加，取整后 2+2=4")
    void pairAdds() {
        BallFragments.Fragment sum = BallFragments.combinePair(
                shockFragment(2.0D), shockFragment(2.0D));
        assertEquals(4.0D, sum.shock(), 1.0E-9D);
    }

    @Test
    @DisplayName("四合一：四份各 1 相加取整 = 4")
    void quadAddsAndFloors() {
        BallFragments.Fragment sum = BallFragments.combineQuad(
                shockFragment(1.0D), shockFragment(1.0D), shockFragment(1.0D), shockFragment(1.0D));
        assertEquals(4.0D, sum.shock(), 1.0E-9D);
    }

    @Test
    @DisplayName("四合一：带小数的和会向上取整（1.5×4=6 保留，0.4×4=1.6 → 2）")
    void quadCeilsFraction() {
        BallFragments.Fragment six = BallFragments.combineQuad(
                shockFragment(1.5D), shockFragment(1.5D), shockFragment(1.5D), shockFragment(1.5D));
        assertEquals(6.0D, six.shock(), 1.0E-9D);

        BallFragments.Fragment two = BallFragments.combineQuad(
                shockFragment(0.4D), shockFragment(0.4D), shockFragment(0.4D), shockFragment(0.4D));
        assertEquals(2.0D, two.shock(), 1.0E-9D, "1.6 应向上取整为 2");

        BallFragments.Fragment one = BallFragments.combineQuad(
                shockFragment(0.25D), shockFragment(0.0D), shockFragment(0.0D), shockFragment(0.0D));
        assertEquals(1.0D, one.shock(), 1.0E-9D, "单份 0.25 向上取整为 1");
    }

    @Test
    @DisplayName("四合一：一份都没有时 shock 归 0")
    void quadWithoutAnyShockIsZero() {
        BallFragments.Fragment zero = BallFragments.combineQuad(
                shockFragment(0), shockFragment(0), shockFragment(0), shockFragment(0));
        assertEquals(0.0D, zero.shock(), 1.0E-9D);
    }
}
