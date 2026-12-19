package com.craisinlord.antarchy.content.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public final class ScreenSprite {
    private ScreenSprite() {
    }

    public static void draw(GuiGraphicsExtractor guiGraphics, TextureAtlasSprite sprite, int x, int y, int width, int height, int color) {
        guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, color);
    }
}
