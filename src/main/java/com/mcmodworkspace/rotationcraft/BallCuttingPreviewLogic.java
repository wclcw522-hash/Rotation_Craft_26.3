package com.mcmodworkspace.rotationcraft;

/** 切石机球切片预览纯逻辑（不依赖 Minecraft 注册表，供单测直接调用）。 */
public final class BallCuttingPreviewLogic {
    private BallCuttingPreviewLogic() {
    }

    public static boolean shouldKeepCuttingOption(boolean canCutBall, boolean isCombo, boolean isHalfOption) {
        if (!canCutBall) {
            return false;
        }
        return !(isCombo && isHalfOption);
    }

    public static int previewOptionCount(boolean isCombo, int templateCount) {
        return isCombo ? 1 : Math.max(1, templateCount);
    }
}