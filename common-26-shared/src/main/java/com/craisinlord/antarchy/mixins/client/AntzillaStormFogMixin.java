package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaStorm;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class AntzillaStormFogMixin {
    private static final float STORM_RED = 0.09F;
    private static final float STORM_GREEN = 0.15F;
    private static final float STORM_BLUE = 0.07F;

    @Shadow
    protected abstract FogType getFogType(Camera camera);

    @Inject(method = "computeFogColor", at = @At("TAIL"))
    private void antarchy$antzillaStormFog(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                           float darkenWorldAmount, Vector4f color, CallbackInfo ci) {
        if (this.getFogType(camera) != FogType.ATMOSPHERIC) {
            return;
        }
        float storm = AntzillaStorm.felt(level, camera.position(), partialTick);
        if (storm <= 0.0F) {
            return;
        }
        color.set(Mth.lerp(storm, color.x, STORM_RED), Mth.lerp(storm, color.y, STORM_GREEN),
                Mth.lerp(storm, color.z, STORM_BLUE), color.w);
    }
}
