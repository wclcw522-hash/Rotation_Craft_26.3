package com.mcmodworkspace.rotationcraft.client.compat;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.mcmodworkspace.rotationcraft.RotationCraft;
import com.mcmodworkspace.rotationcraft.network.TidyBallsPayload;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * <b>「整理球堆」与外部整理模组的合并桥接层</b>（作者 2026-12-06 指定）。
 *
 * <h2>为什么要合并，而不是各按各的</h2>
 * <p>整理背包本质上是一串<b>槽位交换包</b>。两个模组同时整理同一批槽位时，
 * 服务端会看到两套互相穿插的点击序列 —— 球的错位 / 消失 / 复制就是这么来的
 * （这也是本模组 {@code BallClusterTidy} 这轮要加守恒校验的原因之一）。</p>
 *
 * <h2>时序（关键）</h2>
 * <pre>
 * 玩家按下 R
 *   ├─ 外部模组（如 IPN）：立即开始，通过 ContainerClicker 陆续发槽位交换包
 *   └─ 本模组：**不拦按键**，只登记「待整理」，等 PENDING_DELAY_TICKS 刻后再发包
 * 几刻后外部模组那批包已全部落地 → 本模组再整理球堆
 * </pre>
 *
 * <p>延迟用 {@code ClientTickEvent.Post} 推，不用 sleep / 定时器 —— 它在客户端主线程上，
 * 与原版发包节奏同一套。</p>
 *
 * <h2>防抖</h2>
 * <p>同一小段时间里连按多次（或键盘 + 鼠标同时命中）只合并成一次整理，
 * 免得排队发好几个包。</p>
 */
public final class BallTidyCompat {

    /**
     * 延迟多少刻再整理（作者指定 3~4 刻）。
     *
     * <p>取 4：外部模组一个 tick 内发的槽位交换包通常 1~3 刻就全部落地，
     * 留一刻余量最稳。</p>
     */
    private static final int PENDING_DELAY_TICKS = 4;

    private static final List<ExternalSortProvider> PROVIDERS = new CopyOnWriteArrayList<>();

    /** 已注册的提供者里第一个「可用」的（缓存，避免每次按键都扫一遍） */
    private static ExternalSortProvider activeProvider;

    /** 还剩几刻执行延迟整理；0 = 没有待办 */
    private static int pendingTicks;

    private BallTidyCompat() {
    }

    /** 注册一个外部整理模组适配器（可多次调用，后注册的排在后面） */
    public static void register(ExternalSortProvider provider) {
        if (provider == null) {
            return;
        }
        PROVIDERS.add(provider);
        refreshActive();
    }

    /** 重新探测哪个提供者可用（模组加载完成后调一次即可，运行期不再变） */
    public static void refreshActive() {
        ExternalSortProvider found = null;
        for (ExternalSortProvider provider : PROVIDERS) {
            if (provider.isAvailable()) {
                found = provider;
                break;
            }
        }
        activeProvider = found;
        if (found != null) {
            RotationCraft.LOGGER.info("[tidy] 检测到 {}，已将整理球堆合并至其整理背包按键", found.modId());
        }
    }

    /** 当前生效的外部提供者（没有就是 null） */
    public static ExternalSortProvider active() {
        return activeProvider;
    }

    /**
     * 这次键盘按键是否已由外部模组接手。
     *
     * @return true = 外部模组会处理，本模组应走「延迟合并」而不是「立即发包」
     */
    public static boolean isHandledByExternal(AbstractContainerScreen<?> screen,
                                              int keyCode, int scanCode, int modifiers) {
        ExternalSortProvider provider = activeProvider;
        return provider != null && provider.handlesContainerKeyPress(screen, keyCode, scanCode, modifiers);
    }

    /** 鼠标键版本 */
    public static boolean isHandledByExternalMouse(AbstractContainerScreen<?> screen, int button) {
        ExternalSortProvider provider = activeProvider;
        return provider != null && provider.handlesContainerMousePress(screen, button);
    }

    /** 本模组自己的整理键是否与外部整理键重合（重合就别再发一次） */
    public static boolean isSameAsExternalKey(KeyMapping ownKey) {
        ExternalSortProvider provider = activeProvider;
        return provider != null && provider.isExternalKeySameAs(ownKey);
    }

    /**
     * 外部整理已触发 —— 安排一次延迟整理。
     *
     * <p>重复调用只合并成一次（防抖）。</p>
     */
    public static void scheduleDelayedTidy() {
        pendingTicks = PENDING_DELAY_TICKS;
    }

    /**
     * 每客户端刻推一次延迟计时（挂在 {@code ClientTickEvent.Post} 上）。
     */
    public static void tickPending() {
        if (pendingTicks <= 0) {
            return;
        }
        pendingTicks--;
        if (pendingTicks > 0) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        // 真正发包的时刻：这时外部模组那批槽位交换包已经全部落地
        ClientPacketDistributor.sendToServer(TidyBallsPayload.INSTANCE);
        RotationCraft.LOGGER.debug("[tidy] 外部整理后的延迟整理球堆已发出");
    }

    /** 是否有待执行的延迟整理（给界面关闭时清理用） */
    public static boolean hasPending() {
        return pendingTicks > 0;
    }

    /** 取消待执行的整理（比如界面已经关了） */
    public static void cancelPending() {
        pendingTicks = 0;
    }
}
