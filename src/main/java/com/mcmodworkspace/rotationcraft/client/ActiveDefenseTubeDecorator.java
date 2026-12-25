package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.ActiveDefenseBallTubeItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.IItemDecorator;

/** 主动防御球筒右下角弹药组数（1 组 = 1 球 + 1 火药）。 */
public final class ActiveDefenseTubeDecorator implements IItemDecorator {

    private static final int DECORATION_WIDTH = 16;
    private static final int DECORATION_HEIGHT = 18;
    public static final ActiveDefenseTubeDecorator INSTANCE = new ActiveDefenseTubeDecorator();

    public static boolean isWithinViewport(int x, int y, int width, int height) {
        return x >= 0 && y >= 0
                && x + DECORATION_WIDTH <= width
                && y + DECORATION_HEIGHT <= height;
    }

    private ActiveDefenseTubeDecorator() {
    }

    @Override
    public boolean render(GuiGraphicsExtractor guiGraphics, Font font, ItemStack stack, int x, int y) {
        if (!(stack.getItem() instanceof ActiveDefenseBallTubeItem)) {
            return false;
        }
        final var window = net.minecraft.client.Minecraft.getInstance().getWindow();
        if (!isWithinViewport(x, y, window.getGuiScaledWidth(), window.getGuiScaledHeight())) {
            return false;
        }
        int pairs = ActiveDefenseBallTubeItem.ammoPairsOf(stack);
        String amount = String.valueOf(pairs);
        int color = pairs > 0 ? 0xFFFFFFFF : 0xFFAAAAAA;
        guiGraphics.text(font, amount, x + 19 - 2 - font.width(amount), y + 6 + 3, color, true);
        return false;
    }
}
