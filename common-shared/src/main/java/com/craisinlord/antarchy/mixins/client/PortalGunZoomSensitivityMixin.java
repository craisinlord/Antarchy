package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.PortalGunZoomClientState;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public abstract class PortalGunZoomSensitivityMixin {
    @ModifyExpressionValue(
            method = "turnPlayer",
            at = @At(value = "INVOKE", target = "Ljava/lang/Double;doubleValue()D", ordinal = 0, remap = false)
    )
    private double antarchy$scaleSensitivityWhileZoomed(double sensitivity) {
        return PortalGunZoomClientState.applySensitivity(sensitivity);
    }
}
