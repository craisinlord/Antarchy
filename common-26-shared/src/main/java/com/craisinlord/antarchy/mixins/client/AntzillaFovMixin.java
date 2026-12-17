package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.AntzillaScreenEffects;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Camera.class)
public abstract class AntzillaFovMixin {
    @ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
    private float antarchy$antzillaFov(float fov, float partialTick) {
        return (float) AntzillaScreenEffects.applyFov(fov, partialTick);
    }
}
