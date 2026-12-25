package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.ActiveDefenseTubeMenu;
import com.mcmodworkspace.rotationcraft.RotationCraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** 主动防御球筒界面：上行空槽画球轮廓，下行空槽画火药轮廓。 */
public class ActiveDefenseTubeScreen extends AbstractContainerScreen<ActiveDefenseTubeMenu> {

    private static final int CONTAINER_ROWS = 2;
    private static final int TOP_HEIGHT = CONTAINER_ROWS * 18 + 17;
    private static final int PLAYER_HEIGHT = 96;
    private static final int GUI_HEIGHT = 114 + CONTAINER_ROWS * 18;
    private static final Identifier BACKGROUND =
            Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final Identifier SLOT_BALL =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "textures/gui/slot_ball.png");
    private static final Identifier SLOT_GUNPOWDER =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "textures/gui/slot_gunpowder.png");

    public ActiveDefenseTubeScreen(ActiveDefenseTubeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, GUI_HEIGHT);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND,
                this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, TOP_HEIGHT, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND,
                this.leftPos, this.topPos + TOP_HEIGHT, 0.0F, 126.0F,
                this.imageWidth, PLAYER_HEIGHT, 256, 256);

        int barrels = this.menu.barrels();
        if (barrels < 9) {
            graphics.fill(this.leftPos + 7, this.topPos + 17,
                    this.leftPos + 169, this.topPos + 53, 0xFFC6C6C6);
            for (int i = 0; i < barrels * 2; i++) {
                Slot slot = this.menu.slots.get(i);
                graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND,
                        this.leftPos + slot.x - 1, this.topPos + slot.y - 1,
                        7.0F, 17.0F, 18, 18, 256, 256);
            }
        }

        for (int i = 0; i < barrels * 2; i++) {
            Slot slot = this.menu.slots.get(i);
            if (!slot.getItem().isEmpty()) {
                continue;
            }
            Identifier icon = i < barrels ? SLOT_BALL : SLOT_GUNPOWDER;
            graphics.blit(RenderPipelines.GUI_TEXTURED, icon,
                    this.leftPos + slot.x, this.topPos + slot.y,
                    0.0F, 0.0F, 16, 16, 16, 16);
        }
    }
}