package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaStorm;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class AntzillaStormSkyMixin {
    private static final Vector3fc STORM_SKY = new Vector3f(0.10F, 0.17F, 0.08F);

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void antarchy$antzillaStormSky(ClientLevel level, float partialTick, Camera camera, SkyRenderState state, CallbackInfo ci) {
        if (state.skybox != DimensionType.Skybox.OVERWORLD) {
            return;
        }
        float storm = AntzillaStorm.felt(level, camera.position(), partialTick);
        if (storm > 0.0F) {
            state.skyColor = ARGB.srgbLerp(storm, state.skyColor, STORM_SKY);
        }
    }
}
