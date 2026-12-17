package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaStorm;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
public abstract class AntzillaStormCloudsMixin {
    private static final int STORM_CLOUDS = ARGB.colorFromFloat(1.0F, 0.18F, 0.24F, 0.15F);

    @Shadow
    @Nullable
    private ClientLevel level;

    @Shadow
    @Final
    private LevelRenderState levelRenderState;

    @Inject(method = "extract", at = @At("TAIL"))
    private void antarchy$antzillaStormClouds(DeltaTracker deltaTracker, Camera camera, float partialTick, CallbackInfo ci) {
        if (this.level == null) {
            return;
        }
        float storm = AntzillaStorm.felt(this.level, camera.position(), partialTick);
        if (storm > 0.0F) {
            int color = this.levelRenderState.cloudColor;
            this.levelRenderState.cloudColor = ARGB.srgbLerp(storm, color, ARGB.color(ARGB.alpha(color), STORM_CLOUDS));
        }
    }
}
