package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaStorm;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class AntzillaStormFogMixin {
    @Shadow private static float fogRed;
    @Shadow private static float fogGreen;
    @Shadow private static float fogBlue;

    private static final float STORM_RED = 0.09F;
    private static final float STORM_GREEN = 0.15F;
    private static final float STORM_BLUE = 0.07F;

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void antarchy$antzillaStormFog(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                                  float darkenWorldAmount, CallbackInfo ci) {
        if (camera.getFluidInCamera() != FogType.NONE) {
            return;
        }
        float storm = AntzillaStorm.felt(level, camera.getPosition(), partialTick);
        if (storm <= 0.0F) {
            return;
        }
        fogRed = Mth.lerp(storm, fogRed, STORM_RED);
        fogGreen = Mth.lerp(storm, fogGreen, STORM_GREEN);
        fogBlue = Mth.lerp(storm, fogBlue, STORM_BLUE);
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0F);
    }
}
