package com.craisinlord.antarchy.content.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public final class ScreenTexture {
    private ScreenTexture() {
    }

    public static void draw(GuiGraphicsExtractor guiGraphics, Identifier texture, int x, int y, int width, int height, float alpha) {
        drawSlice(guiGraphics, texture, x, y, width, height, 0, 1, 1, alpha);
    }

    public static void drawSlice(GuiGraphicsExtractor guiGraphics, Identifier texture, int x, int y, int width, int height,
                                 int u, int uSpan, int textureWidth, float alpha) {
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, 0.0F, width, height, uSpan, 1, textureWidth, 1,
                ARGB.white(alpha));
    }
}
