package com.craisinlord.antarchy.content.client.screen;

import net.minecraft.client.gui.GuiPipeline;

import com.craisinlord.antarchy.content.entity.DorrieEntity;
import com.craisinlord.antarchy.content.menu.DorrieInventoryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class DorrieInventoryScreen extends AbstractContainerScreen<DorrieInventoryMenu> {
    private static final Identifier HORSE_INVENTORY_TEXTURE =
            Identifier.withDefaultNamespace("textures/gui/container/horse.png");
    private static final Identifier CHEST_SLOTS_SPRITE =
            Identifier.withDefaultNamespace("container/horse/chest_slots");

    private static final int CHEST_SLOTS_TEX_WIDTH = 90;
    private static final int CHEST_SLOTS_TEX_HEIGHT = 54;

    public DorrieInventoryScreen(DorrieInventoryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 166);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics) {
        super.extractBackground(guiGraphics);
        int left = this.leftPos;
        int top = this.topPos;

        guiGraphics.blit(GuiPipeline.TEXTURED, HORSE_INVENTORY_TEXTURE, left, top, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);

        int storageWidth = DorrieInventoryMenu.STORAGE_COLUMNS * 18;
        guiGraphics.blitSprite(GuiPipeline.TEXTURED, CHEST_SLOTS_SPRITE, CHEST_SLOTS_TEX_WIDTH, CHEST_SLOTS_TEX_HEIGHT, 0, 0,
                left + 79, top + 17, storageWidth, CHEST_SLOTS_TEX_HEIGHT);
        guiGraphics.blitSprite(GuiPipeline.TEXTURED, CHEST_SLOTS_SPRITE, CHEST_SLOTS_TEX_WIDTH, CHEST_SLOTS_TEX_HEIGHT, 0, 0,
                left + 7, top + 17, 18, 18);

        DorrieEntity dorrie = this.menu.dorrie();
        if (dorrie != null) {
            EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
                    guiGraphics,
                    left + 8,
                    top + 18,
                    left + 71,
                    top + 70,
                    24,
                    0.25F,
                    dorrie
            );
        }
    }

}
