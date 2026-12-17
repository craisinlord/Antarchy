package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.AntarchyObjects;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SpiracleHaze {
    private static final float THICKEST_END = 7.0F;

    private static float density;
    private static float stink;
    private static long sampledAt = Long.MIN_VALUE;

    private SpiracleHaze() {
    }

    public static void apply(Camera camera, FogData fog) {
        Entity viewer = camera.entity();
        if (viewer == null) {
            return;
        }
        long now = viewer.level().getGameTime();
        if (now != sampledAt) {
            sampledAt = now;
            sample(viewer, camera.position());
        }
        if (density <= 0.01F) {
            return;
        }
        boolean open = fog.environmentalEnd > fog.renderDistanceEnd;
        float start = open ? fog.renderDistanceStart : fog.environmentalStart;
        float end = open ? fog.renderDistanceEnd : fog.environmentalEnd;
        float hazeEnd = Mth.lerp(density, end, THICKEST_END);
        fog.environmentalStart = Math.min(Mth.lerp(density, start, 0.0F), hazeEnd * 0.5F);
        fog.environmentalEnd = hazeEnd;
        fog.skyEnd = Mth.lerp(density, fog.skyEnd, THICKEST_END);
        fog.cloudEnd = Mth.lerp(density, fog.cloudEnd, THICKEST_END);
        fog.color.set(
                Mth.lerp(density, fog.color.x, Mth.lerp(stink, 0.52F, 0.34F)),
                Mth.lerp(density, fog.color.y, Mth.lerp(stink, 0.52F, 0.45F)),
                Mth.lerp(density, fog.color.z, Mth.lerp(stink, 0.55F, 0.17F)),
                fog.color.w);
    }

    private static void sample(Entity viewer, Vec3 eye) {
        ParticleType<?> stinkType = AntarchyObjects.STINKY_GAS.get();
        ParticleType<?> fogType = AntarchyObjects.SPIRACLE_FOG.get();
        float target = 0.0F;
        float targetStink = stink;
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
            float inside = (float) Math.clamp(1.0D - Math.sqrt(dx * dx + dz * dz) / radius, 0.0D, 1.0D);
            float strength = Math.clamp(inside * 1.6F, 0.0F, 1.0F);
            if (strength > target) {
                target = strength;
                targetStink = isStink ? 1.0F : 0.0F;
            }
        }
        stink = targetStink;
        density += (target - density) * (target > density ? 0.12F : 0.05F);
    }
}
