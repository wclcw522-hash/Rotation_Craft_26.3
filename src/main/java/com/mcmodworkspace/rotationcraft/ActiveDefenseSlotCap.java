package com.mcmodworkspace.rotationcraft;

/** 主动防御容量纯计算（不依赖 Minecraft 注册表，供 JUnit 直接测）。 */
public final class ActiveDefenseSlotCap {
    private ActiveDefenseSlotCap() {
    }

    public static int computeSlotCap(int baseMaxPerSlot, boolean hasMultishot) {
        int base = Math.max(1, baseMaxPerSlot);
        int scaled = hasMultishot ? base * 3 : base;
        return Math.min(64, scaled);
    }
}