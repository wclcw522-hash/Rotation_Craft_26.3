package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <b>【粘附】+【尖啸】每刻无限尖啸 —— 回归测试</b>（作者 2026-12-09 热修）。
 *
 * <h2>那个 bug 的完整链条</h2>
 * <ol>
 *   <li>{@code BallExtraTraits.shriek()} 在【粘附】掷中且被挡住时直接 {@code return 1} 早退，
 *       <b>不调 {@code shriekLand()}</b>；</li>
 *   <li>而 {@code shriekDone = true} 原本<b>只在 {@code shriekLand()} 里</b>置位 ⇒ 早退那一趟它永远是 false；</li>
 *   <li>于是 {@code shriekPathActive() = shriekFired && !shriekDone} <b>恒为真</b>；</li>
 *   <li>主 tick 每刻都判「尖啸还在生效」⇒ 每刻重算整条几何射线 ⇒ <b>无限尖啸</b>；
 *       同时 {@code effectiveSpeed()} 一直返回 256 ⇒ 粘附期间<b>异常增伤</b>。</li>
 * </ol>
 *
 * <h2>为什么测的是 {@link ShriekState} 而不是 {@code BallPhysicsCore}</h2>
 * <p>{@code BallPhysicsCore} 继承 {@code Entity}（间接继承 {@code AttachmentHolder}），
 * 类初始化要 FML Loader —— 纯单测里连静态方法都调不了
 * （实测抛 {@code IllegalStateException: There is no current FML Loader}）。
 * 所以那个口径被搬到了零依赖的 {@link ShriekState}。</p>
 */
class BallStickShriekRegressionTest {

    @Test
    @DisplayName("fired=true 且 done=true ⇒ 轨迹不生效（热修的核心）")
    void firedAndDoneIsInactive() {
        assertFalse(ShriekState.isPathActive(true, true),
                "尖啸已收尾就必须判为不生效 —— 否则每刻重算，就是那个无限尖啸的 bug");
    }

    @Test
    @DisplayName("fired=false ⇒ 无论 done 如何都不生效")
    void notFiredIsAlwaysInactive() {
        assertFalse(ShriekState.isPathActive(false, false));
        assertFalse(ShriekState.isPathActive(false, true));
    }

    @Test
    @DisplayName("fired=true 且 done=false ⇒ 生效（几何射线还在算的那一段时间）")
    void firedAndNotDoneIsActive() {
        assertTrue(ShriekState.isPathActive(true, false),
                "shriek() 执行期间必须是生效的，否则它内部读到的 effectiveSpeed 就不会是 256");
    }

    @Test
    @DisplayName("真值表完整：只有 (true,false) 这一格为真")
    void fullTruthTable() {
        // 4 种组合逐个点名，避免以后有人改动口径却没有测试挡住
        assertFalse(ShriekState.isPathActive(false, false), "(false,false)");
        assertTrue(ShriekState.isPathActive(true, false), "(true,false)");
        assertFalse(ShriekState.isPathActive(false, true), "(false,true)");
        assertFalse(ShriekState.isPathActive(true, true), "(true,true)");
    }

    @Test
    @DisplayName("「置位 done 之后就不再生效」—— 模拟 ballTickPre 的强制置位")
    void settingDoneStopsFurtherTicks() {
        boolean fired = true;
        boolean done = false;
        // shriek() 执行期间：生效
        assertTrue(ShriekState.isPathActive(fired, done));
        // ballTickPre 返回后无条件置位 ⇒ 从下一刻起不再生效
        done = true;
        for (int tick = 0; tick < 100; tick++) {
            assertFalse(ShriekState.isPathActive(fired, done),
                    "第 " + tick + " 刻不该再重算尖啸");
        }
    }
}
