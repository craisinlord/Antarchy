package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.SpiracleHaze;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FogRenderer.class, priority = 1100)
public abstract class SpiracleHazeFogMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void antarchy$spiracleHaze(Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker, float darkenWorldAmount,
                                       ClientLevel level, boolean shouldCreateBossFog, CallbackInfoReturnable<FogData> cir) {
        if (camera.getFogType() == FogType.NONE) {
            SpiracleHaze.apply(camera, cir.getReturnValue());
        }
    }
}
