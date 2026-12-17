package com.craisinlord.antarchy.content.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class ScreenTexture {
    private ScreenTexture() {
    }

    public static void draw(GuiGraphics guiGraphics, ResourceLocation texture, int x, int y, int width, int height, float alpha) {
        drawSlice(guiGraphics, texture, x, y, width, height, 0, 1, 1, alpha);
    }

    public static void drawSlice(GuiGraphics guiGraphics, ResourceLocation texture, int x, int y, int width, int height,
                                 int u, int uSpan, int textureWidth, float alpha) {
        guiGraphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, alpha);
        guiGraphics.blit(texture, x, y, width, height, u, 0.0F, uSpan, 1, textureWidth, 1);
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}
