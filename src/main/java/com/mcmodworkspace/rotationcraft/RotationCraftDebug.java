package com.mcmodworkspace.rotationcraft;

/** 调试模式：开启后所有「已携带且生效」的词条触发概率变为 100%（供 /rotation_craft debug 控制）。 */
public final class RotationCraftDebug {

    private RotationCraftDebug() {
    }

    private static volatile boolean debugMode = false;

    public static boolean isDebugMode() {
        return debugMode;
    }

    public static void setDebugMode(boolean enabled) {
        debugMode = enabled;
    }

    public static void reset() {
        debugMode = false;
    }

    /**
     * 仅对「已携带且生效（chance > 0）」的词条生效：
     * debugMode 开启时返回 1.0（100% 触发）；未携带 / 被互斥压掉 / 未激活的组合专属词条（chance <= 0）仍返回 0.0。
     */
    public static double effectiveTraitChance(double chance, boolean debug) {
        if (chance <= 0.0D) {
            return 0.0D;
        }
        return debug ? 1.0D : chance;
    }
}
