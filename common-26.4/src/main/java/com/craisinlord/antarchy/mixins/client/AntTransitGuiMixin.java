package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.renderer.AntTransitOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class AntTransitGuiMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void antarchy$descentOverlay(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        AntTransitOverlay.render(graphics, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }
}
