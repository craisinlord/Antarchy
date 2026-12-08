package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.AlexsCavesFog;
import com.craisinlord.antarchy.content.client.ThoraxisEventClient;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class ThoraxisFogMixin {
    @Shadow private static float fogRed;
    @Shadow private static float fogGreen;
    @Shadow private static float fogBlue;

    private static final ResourceLocation THORAXIS_DIMENSION =
            Antarchy.id("thoraxis");
    private static final float FOG_RED = 0.18F;
    private static final float FOG_GREEN = 0.02F;
    private static final float FOG_BLUE = 0.02F;

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void modifyThoraxisFogColor(
            Camera camera,
            float partialTick,
            ClientLevel level,
            int renderDistance,
            float darkenWorldAmount,
            CallbackInfo ci) {
        if (!isThoraxis() || camera.getFluidInCamera() != FogType.NONE) {
            return;
        }

        float caves = AlexsCavesFog.amount(level, camera);
        fogRed = Mth.lerp(caves, FOG_RED, fogRed);
        fogGreen = Mth.lerp(caves, FOG_GREEN, fogGreen);
        fogBlue = Mth.lerp(caves, FOG_BLUE, fogBlue);
        float[] eventColor = ThoraxisEventClient.fogColor(fogRed, fogGreen, fogBlue, partialTick);
        if (eventColor != null) {
            fogRed = eventColor[0];
            fogGreen = eventColor[1];
            fogBlue = eventColor[2];
        }
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0F);
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void modifyThoraxisFog(
            Camera camera,
            FogRenderer.FogMode fogMode,
            float renderDistance,
            boolean isFoggy,
            float partialTick,
            CallbackInfo ci) {
        if (!isThoraxis() || camera.getFluidInCamera() != FogType.NONE) {
            return;
        }

        RenderSystem.setShaderFogStart(0.5F);
        RenderSystem.setShaderFogEnd((float) ThoraxisEventClient.fogEnd(Math.max(renderDistance, 1024.0F), partialTick));
        RenderSystem.setShaderFogShape(FogShape.SPHERE);
    }

    private static boolean isThoraxis() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension().location().equals(THORAXIS_DIMENSION);
    }
}
