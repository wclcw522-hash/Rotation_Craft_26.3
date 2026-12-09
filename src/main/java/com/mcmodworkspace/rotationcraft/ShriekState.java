package com.mcmodworkspace.rotationcraft;

/**
 * <b>【尖啸】的纯状态判据</b>（作者 2026-12-09 热修）。
 *
 * <h2>为什么要单独成一个类</h2>
 * <p>这个判据只有一个表达式，本来放在 {@code BallPhysicsCore} 里最省事。但它<b>必须能被单测覆盖</b> ——
 * 而 {@code BallPhysicsCore} 继承自 {@code Entity}（间接继承 {@code AttachmentHolder}），
 * 类初始化就要 FML Loader，纯单测里连静态方法都调不了
 * （实测抛 {@code IllegalStateException: There is no current FML Loader}）。</p>
 *
 * <p>所以把这个口径搬到这儿：<b>零 MC 依赖、零状态</b>，`gradle test` 直接可验。</p>
 *
 * <h2>那个 bug</h2>
 * <p>{@code shriekDone} 原本只在 {@code shriekLand()} 里置位。而【粘附】掷中且被挡住时，
 * {@code BallExtraTraits.shriek()} 直接 {@code return 1} 早退、<b>不调 {@code shriekLand()}</b> ——
 * 于是 {@code shriekDone} 永远是 false，主 tick 每刻都判「尖啸还在生效」⇒
 * <b>每刻重算整条几何射线（无限尖啸）</b>，且 {@code effectiveSpeed()} 一直返回 256（粘附期间异常增伤）。</p>
 *
 * <p>修复方式是在 {@code ballTickPre()} 里 {@code shriek()} 返回后<b>无条件</b>置 {@code shriekDone = true}；
 * 这个类只负责把「生效 / 不生效」的口径写死在一处，免得以后再散落。</p>
 */
public final class ShriekState {

    private ShriekState() {
    }

    /**
     * <b>尖啸轨迹是否还在生效</b>。
     *
     * <p>判据：<b>已经触发过、且还没收尾</b>。</p>
     *
     * @param fired 本趟是否触发过【尖啸】（{@code shriekFired}）
     * @param done  本趟是否已经收尾（{@code shriekDone}）
     * @return 只有 {@code (true, false)} 这一格为 {@code true}
     */
    public static boolean isPathActive(boolean fired, boolean done) {
        return fired && !done;
    }
}
