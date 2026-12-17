package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class SpiracleHazeFogMixin {
    @Unique
    private static float antarchy$hazeDensity;
    @Unique
    private static float antarchy$hazeStink;
    @Unique
    private static long antarchy$hazeSampledAt = Long.MIN_VALUE;

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void antarchy$spiracleHaze(Camera camera, FogRenderer.FogMode mode, float renderDistance, boolean thickFog, float partialTick, CallbackInfo ci) {
        Entity viewer = camera.getEntity();
        if (viewer == null || camera.getFluidInCamera() != FogType.NONE) {
            return;
        }
        long now = viewer.level().getGameTime();
        if (now != antarchy$hazeSampledAt) {
            antarchy$hazeSampledAt = now;
            antarchy$sample(viewer, camera.getPosition());
        }
        float density = antarchy$hazeDensity;
        if (density <= 0.01F) {
            return;
        }
        float start = RenderSystem.getShaderFogStart();
        float end = RenderSystem.getShaderFogEnd();
        float hazeEnd = Mth.lerp(density, end, 7.0F);
        RenderSystem.setShaderFogStart(Math.min(Mth.lerp(density, start, 0.0F), hazeEnd * 0.5F));
        RenderSystem.setShaderFogEnd(hazeEnd);
        RenderSystem.setShaderFogShape(FogShape.SPHERE);
        float[] color = RenderSystem.getShaderFogColor();
        float stink = antarchy$hazeStink;
        float red = Mth.lerp(stink, 0.52F, 0.34F);
        float green = Mth.lerp(stink, 0.52F, 0.45F);
        float blue = Mth.lerp(stink, 0.55F, 0.17F);
        RenderSystem.setShaderFogColor(
                Mth.lerp(density, color[0], red),
                Mth.lerp(density, color[1], green),
                Mth.lerp(density, color[2], blue),
                color[3]);
    }

    @Unique
    private static void antarchy$sample(Entity viewer, Vec3 eye) {
        ParticleType<?> stinkType = AntarchyObjects.STINKY_GAS.get();
        ParticleType<?> fogType = AntarchyObjects.SPIRACLE_FOG.get();
        float target = 0.0F;
        float stink = antarchy$hazeStink;
        for (AreaEffectCloud cloud : viewer.level().getEntitiesOfClass(AreaEffectCloud.class, new AABB(eye, eye).inflate(6.0D))) {
            ParticleType<?> type = cloud.getParticle().getType();
            boolean isStink = type == stinkType;
            if (!isStink && type != fogType) {
                continue;
            }
            double dx = eye.x - cloud.getX();
            double dz = eye.z - cloud.getZ();
            double dy = eye.y - cloud.getY();
            if (dy < -1.5D || dy > 3.5D) {
                continue;
            }
            float radius = cloud.getRadius() + 1.5F;
            float inside = (float) Mth.clamp(1.0D - Math.sqrt(dx * dx + dz * dz) / radius, 0.0D, 1.0D);
            float strength = Mth.clamp(inside * 1.6F, 0.0F, 1.0F);
            if (strength > target) {
                target = strength;
                stink = isStink ? 1.0F : 0.0F;
            }
        }
        antarchy$hazeStink = stink;
        float speed = target > antarchy$hazeDensity ? 0.12F : 0.05F;
        antarchy$hazeDensity += (target - antarchy$hazeDensity) * speed;
    }
}
