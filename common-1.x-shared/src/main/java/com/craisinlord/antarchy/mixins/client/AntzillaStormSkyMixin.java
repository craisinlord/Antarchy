package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaStorm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class AntzillaStormSkyMixin {
    private static final Vec3 STORM_SKY = new Vec3(0.10D, 0.17D, 0.08D);
    private static final Vec3 STORM_CLOUDS = new Vec3(0.18D, 0.24D, 0.15D);

    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void antarchy$antzillaStormSky(Vec3 position, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        float storm = AntzillaStorm.felt((ClientLevel) (Object) this, position, partialTick);
        if (storm > 0.0F) {
            cir.setReturnValue(cir.getReturnValue().lerp(STORM_SKY, storm));
        }
    }

    @Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
    private void antarchy$antzillaStormClouds(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameRenderer == null) {
            return;
        }
        float storm = AntzillaStorm.felt((ClientLevel) (Object) this, minecraft.gameRenderer.getMainCamera().getPosition(), partialTick);
        if (storm > 0.0F) {
            cir.setReturnValue(cir.getReturnValue().lerp(STORM_CLOUDS, storm));
        }
    }
}
