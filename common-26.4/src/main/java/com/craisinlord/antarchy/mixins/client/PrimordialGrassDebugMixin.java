package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.renderer.PrimordialGrassRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
public abstract class PrimordialGrassDebugMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void antarchy$grassDebugLine(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.debugEntries.isOverlayVisible()) {
            return;
        }

        List<String> lines = new ArrayList<>();
        PrimordialGrassRenderer.addDebugLines(lines);
        int y = graphics.guiHeight() - 10 * lines.size() - 2;
        for (String line : lines) {
            graphics.text(minecraft.font, line, 2, y, 0xFFE0E0E0, true);
            y += 10;
        }
    }
}
