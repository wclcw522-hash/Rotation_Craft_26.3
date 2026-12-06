package com.mcmodworkspace.rotationcraft.client.compat;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * <b>外部「整理背包」模组的合并接口</b>（作者 2026-12-06 指定的可扩展架构）。
 *
 * <h2>它解决什么</h2>
 * <p>很多玩家会装 Inventory Profiles Next / Quark / Inventory Sorter 这类整理模组，
 * 它们和本模组的「整理球堆」都会抢同一个按键（默认都是 {@code R}）。
 * 如果各干各的，就会出现：</p>
 * <ul>
 *   <li>按一次键、两个模组同时发包 → 服务端两个整理流程**并发改同一批槽位**，
 *       球的错位 / 消失 / 复制就是这么来的；</li>
 *   <li>或者本模组把按键吃掉（{@code setCanceled}），外部整理干脆不工作。</li>
 * </ul>
 *
 * <h2>合并策略</h2>
 * <p>外部模组优先：<b>绝不拦它的按键</b>，让它照常排完背包；
 * 本模组只<b>延迟几刻</b>再整理球堆 —— 那时外部模组的槽位交换包已经全部落地。
 * 详细时序见 {@link BallTidyCompat}。</p>
 *
 * <h2>怎么加新模组</h2>
 * <p>实现这个接口，然后在 {@link BallTidyCompat#register} 里注册即可 ——
 * 本模组的按键逻辑不用改一行。</p>
 */
public interface ExternalSortProvider {

    /** 目标模组的 modId（只用于日志与去重） */
    String modId();

    /** 目标模组是否已加载且桥接可用 */
    boolean isAvailable();

    /**
     * 这次键盘按键是不是「外部模组的整理背包键」。
     *
     * @return true = 已由外部模组接手，本模组应当延迟合并而不是立即发包
     */
    boolean handlesContainerKeyPress(AbstractContainerScreen<?> screen, int keyCode, int scanCode, int modifiers);

    /** 外部模组若改绑到鼠标键，同样要能识别 */
    boolean handlesContainerMousePress(AbstractContainerScreen<?> screen, int button);

    /**
     * 本模组自己的整理键是否与外部整理键**重合**。
     *
     * <p>重合时说明玩家没单独改绑 —— 那一次按键已经由外部模组接手，
     * 本模组不该再立即发一次包（否则就是同一次按键整理两遍）。</p>
     */
    boolean isExternalKeySameAs(KeyMapping ownKey);

    /**
     * 外部整理已触发 —— 安排一次<b>延迟的</b>整理球堆。
     *
     * <p>⚠️ 实现里不要立即发包：外部模组的槽位交换是分多个 {@code ContainerClicker}
     * 包发出去的，立即发会并发踩踏。</p>
     */
    void onExternalSortTriggered(AbstractContainerScreen<?> screen);
}
