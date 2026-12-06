package com.mcmodworkspace.rotationcraft.client.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import com.mcmodworkspace.rotationcraft.RotationCraft;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.fml.ModList;

/**
 * <b>Inventory Profiles Next（IPN）的整理键适配</b>（作者 2026-12-06 指定）。
 *
 * <h2>零硬依赖</h2>
 * <p>{@code build.gradle} 里<b>没有</b> IPN 依赖：本类只靠 {@link ModList#isLoaded} 探测 +
 * 反射调用。没装 IPN 时 {@link #isAvailable()} 返回 false，一行反射都不会执行，
 * 不会出现 {@code NoClassDefFoundError}。</p>
 *
 * <h2>核实过的真实类名与方法（从测试端的 jar 里 javap 出来的，不是猜的）</h2>
 * <pre>
 * IPN  jar: InventoryProfilesNext-neoforge-26.2-2.3.8.jar
 *   org.anti_ad.mc.ipnext.config.Hotkeys
 *     public static final Hotkeys INSTANCE
 *     public final ConfigHotkey getSORT_INVENTORY()
 *     public final ConfigHotkey getSORT_INVENTORY_IN_COLUMNS()
 *     public final ConfigHotkey getSORT_INVENTORY_IN_ROWS()
 *
 * libIPN jar: libIPN-neoforge-26.2-6.9.0.jar
 *   org.anti_ad.mc.common.config.options.ConfigHotkey
 *     public final MainKeybind getMainKeybind()
 *     public final List&lt;AlternativeKeybind&gt; getAlternativeKeybinds()
 *   org.anti_ad.mc.common.input.IKeybind
 *     public abstract List&lt;Integer&gt; getKeyCodes()
 * </pre>
 *
 * <p>{@code MainKeybind} / {@code AlternativeKeybind} 都实现 {@code IKeybind}，
 * 所以拿到 {@code getKeyCodes()} 就能比对键码（与 GLFW keyCode 同一套）。</p>
 *
 * <h2>合并策略</h2>
 * <p><b>绝不拦 IPN 的按键</b> —— 让它照常排背包；本模组只登记一次延迟整理，
 * 几刻后再发包（见 {@link BallTidyCompat}）。这样两边的槽位交换包不会互相穿插。</p>
 */
public final class IpnSortProvider implements ExternalSortProvider {

    private static final String MOD_ID = "inventoryprofilesnext";

    /** 反射句柄缓存（首次调用时解析一次，之后零查找） */
    private static boolean resolved;
    private static boolean resolveFailed;
    private static Object hotkeysInstance;
    private static Method getSortInventory;
    private static Method getSortInColumns;
    private static Method getSortInRows;
    private static Method getMainKeybind;
    private static Method getAlternativeKeybinds;
    private static Method getKeyCodes;

    @Override
    public String modId() {
        return MOD_ID;
    }

    @Override
    public boolean isAvailable() {
        if (!ModList.get().isLoaded(MOD_ID)) {
            return false;
        }
        resolve();
        return !resolveFailed && hotkeysInstance != null;
    }

    /** 解析反射句柄（只做一次） */
    private static synchronized void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        try {
            Class<?> hotkeysClass = Class.forName("org.anti_ad.mc.ipnext.config.Hotkeys");
            Field instanceField = hotkeysClass.getField("INSTANCE");
            hotkeysInstance = instanceField.get(null);

            getSortInventory = hotkeysClass.getMethod("getSORT_INVENTORY");
            getSortInColumns = hotkeysClass.getMethod("getSORT_INVENTORY_IN_COLUMNS");
            getSortInRows = hotkeysClass.getMethod("getSORT_INVENTORY_IN_ROWS");

            Class<?> configHotkeyClass = Class.forName("org.anti_ad.mc.common.config.options.ConfigHotkey");
            getMainKeybind = configHotkeyClass.getMethod("getMainKeybind");
            getAlternativeKeybinds = configHotkeyClass.getMethod("getAlternativeKeybinds");

            Class<?> iKeybindClass = Class.forName("org.anti_ad.mc.common.input.IKeybind");
            getKeyCodes = iKeybindClass.getMethod("getKeyCodes");

            RotationCraft.LOGGER.info("[tidy] 已解析 Inventory Profiles Next 的整理按键（反射，无硬依赖）");
        } catch (Throwable t) {
            resolveFailed = true;
            RotationCraft.LOGGER.warn("[tidy] 解析 IPN 整理按键失败，将退回独立按键：{}", t.toString());
        }
    }

    /** 取 IPN 三个「整理背包」热键上绑定的全部键码 */
    private static List<Integer> ipnKeyCodes() {
        resolve();
        List<Integer> codes = new ArrayList<>();
        if (resolveFailed || hotkeysInstance == null) {
            return codes;
        }
        for (Method getter : new Method[] { getSortInventory, getSortInColumns, getSortInRows }) {
            if (getter == null) {
                continue;
            }
            try {
                Object configHotkey = getter.invoke(hotkeysInstance);
                if (configHotkey == null) {
                    continue;
                }
                Object main = getMainKeybind.invoke(configHotkey);
                addCodes(codes, main);
                @SuppressWarnings("unchecked")
                List<Object> alternatives = (List<Object>) getAlternativeKeybinds.invoke(configHotkey);
                if (alternatives != null) {
                    for (Object alternative : alternatives) {
                        addCodes(codes, alternative);
                    }
                }
            } catch (Throwable ignored) {
                // 某一项解析失败不影响其它项
            }
        }
        return codes;
    }

    @SuppressWarnings("unchecked")
/**
     * 是不是一个合法的<b>键盘</b>键码。
     *
     * <p>GLFW 的键盘键码为正（{@code GLFW_KEY_*} 从 32 到 GLFW_KEY_LAST）；
     * 鼠标键在 libIPN 里是负数。两者混用会让「中键」被当成键盘键误匹配，
     * 所以从 IPN 读回来的键码必须先过这一道。</p>
     */
    private static boolean isValidKeyboardCode(int code) {
        // GLFW_KEY_LAST 在 26.3 的编译 classpath 上不可用，直接用它固定的数值 348
        return code > 0 && code <= 348;
    }

    private static void addCodes(List<Integer> out, Object keybind) {
        if (keybind == null) {
            return;
        }
        try {
            Object codes = getKeyCodes.invoke(keybind);
            if (codes instanceof List<?> list) {
                for (Object code : list) {
                    if (code instanceof Integer value && isValidKeyboardCode(value) && !out.contains(value)) {
                        out.add(value);
                    }
                }
            }
        } catch (Throwable ignored) {
            // 忽略这一条
        }
    }

    @Override
    public boolean handlesContainerKeyPress(AbstractContainerScreen<?> screen,
                                            int keyCode, int scanCode, int modifiers) {
        // ⚠️ 先做范围防护（作者 2026-12-06）：libIPN 的 getKeyCodes() 里可能混进鼠标键码
        //    （GLFW 鼠标键是 -1 起的负数 / 高于 GLFW_KEY_LAST），那和键盘键码不是一个体系，
        //    混着比会把「中键」误判成某个键盘键。这里只接受合法键盘键码。
        if (!isValidKeyboardCode(keyCode)) {
            return false;
        }
        if (!isAvailable()) {
            return false;
        }
        // 修饰键按下不算（Shift/Ctrl 单按不该触发整理）
        if (keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT
                || keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT
                || keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_LCONTROL
                || keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_RCONTROL
                || keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_LALT
                || keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_RALT) {
            return false;
        }
        return ipnKeyCodes().contains(keyCode);
    }

    @Override
    public boolean handlesContainerMousePress(AbstractContainerScreen<?> screen, int button) {
        // IPN 的整理键是本模组的 KeyMapping 类型，默认只支持键盘；鼠标改绑由它自己处理。
        // 这里保守返回 false —— 不猜，避免误拦玩家的鼠标操作。
        return false;
    }

    @Override
    public boolean isExternalKeySameAs(KeyMapping ownKey) {
        if (!isAvailable() || ownKey == null) {
            return false;
        }
        com.mojang.blaze3d.platform.InputConstants.Key bound = ownKey.getKey();
        if (bound.getType() != com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD) {
            return false;   // 本模组键被改成鼠标键 → 与 IPN 的键盘键不可能重合
        }
        return ipnKeyCodes().contains(bound.getValue());
    }

    @Override
    public void onExternalSortTriggered(AbstractContainerScreen<?> screen) {
        // 只登记「延迟整理」，绝不立即发包 —— 那时 IPN 的槽位交换包还没落地
        BallTidyCompat.scheduleDelayedTidy();
    }
}
