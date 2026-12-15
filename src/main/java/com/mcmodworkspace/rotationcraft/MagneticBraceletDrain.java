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
 * {@link MagneticBraceletItem#shouldDrainDurabilityAtTick} 保留为一行转发（对外 API 不变）。</p>
 *
 * <h2>节奏</h2>
 * <p><b>第 1 刻立刻扣首点</b>（保底至少消耗 1 点 —— 不能白吸），之后<b>每满 20 刻（1 秒）</b>再扣 1 点：</p>
 * <ul>
 *   <li>吸引 0.2 秒（4 刻）→ 扣 1 点</li>
 *   <li>吸引 1.0 秒（20 刻）→ 扣 1 点</li>
 *   <li>吸引 1.05 秒（21 刻）→ 扣 2 点</li>
 *   <li>吸引 2.5 秒（50 刻）→ 扣 3 点</li>
 * </ul>
 *
 * <p>被动吸引（球自己回归）与主动吸引（长按右键）共用这个节奏；
 * 多颗球并发时各自独立计时、分别扣费（每颗球有自己的 {@code pullTick} 序列）。</p>
 */
public final class MagneticBraceletDrain {

    /** 两次扣费之间的间隔（刻）—— 20 刻 = 1 秒 */
    public static final int INTERVAL_TICKS = 20;

    private MagneticBraceletDrain() {
    }

    /**
     * <b>持续吸引的第 {@code pullTick} 刻是否应扣 1 点耐久</b>。
     *
     * @param pullTick 从 1 起计的连续吸引刻数
     * @return {@code true} 表示这一刻要扣 1 点耐久
     */
    public static boolean shouldDrainAtTick(int pullTick) {
        return pullTick >= 1 && (pullTick - 1) % INTERVAL_TICKS == 0;
    }
}
