package com.mcmodworkspace.rotationcraft;

/**
 * <b>【磁引手环】的耐久扣费节奏</b>（作者 2026-12-15）。
 *
 * <h2>为什么要单独成一个类</h2>
 * <p>这个判据本来放在 {@link MagneticBraceletItem} 里最省事，但它<b>必须能被单测覆盖</b> ——
 * 而 {@code MagneticBraceletItem} 继承 {@code Item}，类初始化会触发 {@code Item.<clinit>}
 * ⇒ 需要 MC Bootstrap（实测抛 {@code IllegalArgumentException: Not bootstrapped}，
 * 调用点在 {@code Item.<clinit>(Item.java:116)}）。</p>
 *
 * <p>所以把这个口径搬到这儿：<b>零 MC 依赖、零状态</b>，`gradle test` 直接可验。
 * {@link MagneticBraceletItem#shouldDrainDurabilityAtTick} 改读配置后转发到两参版本。</p>
 *
 * <h2>节奏（作者 2026-12-15 二次调整：20 刻 → 100 刻）</h2>
 * <p><b>第 1 刻立刻扣首点</b>（保底至少消耗 1 点 —— 不能白吸），
 * 之后<b>每满 100 刻（5 秒）</b>再扣 1 点：</p>
 * <ul>
 *   <li>吸引 0.1 ~ 5.0 秒（第 1 ~ 100 刻）→ 扣 1 点</li>
 *   <li>吸引 5.05 ~ 10.0 秒（第 101 ~ 200 刻）→ 扣 2 点</li>
 *   <li>吸引 10.05 ~ 15.0 秒（第 201 ~ 300 刻）→ 扣 3 点</li>
 * </ul>
 *
 * <p>间隔本身可由配置 {@code misc.magneticBraceletDrainIntervalTicks} 调整（默认 100）；
 * 单参 {@link #shouldDrainAtTick(int)} 用默认 {@link #INTERVAL_TICKS}，供单测/默认口径使用。</p>
 *
 * <p>被动吸引（球自己回归）与主动吸引（长按右键）共用这个节奏；
 * 多颗球并发时各自独立计时、分别扣费（每颗球有自己的 {@code pullTick} 序列）。</p>
 */
public final class MagneticBraceletDrain {

    /** 默认两次扣费之间的间隔（刻）—— 100 刻 = 5 秒（作者 2026-12-15 调整） */
    public static final int INTERVAL_TICKS = 100;

    private MagneticBraceletDrain() {
    }

    /**
     * <b>持续吸引的第 {@code pullTick} 刻是否应扣 1 点耐久</b>（用默认间隔 {@link #INTERVAL_TICKS}）。
     *
     * @param pullTick 从 1 起计的连续吸引刻数
     * @return {@code true} 表示这一刻要扣 1 点耐久
     */
    public static boolean shouldDrainAtTick(int pullTick) {
        return shouldDrainAtTick(pullTick, INTERVAL_TICKS);
    }

    /**
     * <b>持续吸引的第 {@code pullTick} 刻是否应扣 1 点耐久</b>（可指定间隔）。
     *
     * @param pullTick      从 1 起计的连续吸引刻数
     * @param intervalTicks 两次扣费之间的间隔（刻）；&lt; 1 时按 1 处理（安全兜底）
     * @return {@code true} 表示这一刻要扣 1 点耐久
     */
    public static boolean shouldDrainAtTick(int pullTick, int intervalTicks) {
        int step = Math.max(1, intervalTicks);
        return pullTick >= 1 && (pullTick - 1) % step == 0;
    }
}
