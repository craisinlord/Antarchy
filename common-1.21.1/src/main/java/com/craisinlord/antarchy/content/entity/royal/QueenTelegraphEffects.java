package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class QueenTelegraphEffects {
    private final QueenEntity queen;

    QueenTelegraphEffects(QueenEntity queen) {
        this.queen = queen;
    }

    void spawnQueenTelegraphSpokes(ServerLevel level, Vec3 center, double radius) {
        int spokes = 10;
        int segments = 6;
        for (int spoke = 0; spoke < spokes; spoke++) {
            double angle = Mth.TWO_PI * spoke / spokes;
            for (int segment = 1; segment <= segments; segment++) {
                double distance = radius * segment / segments;
                level.sendParticles(this.queen.royalParticle(ParticleTypes.CRIT),
                        center.x + Math.cos(angle) * distance, center.y,
                        center.z + Math.sin(angle) * distance,
                        1, 0.08D, 0.02D, 0.08D, 0.0D);
            }
        }
        level.sendParticles(this.queen.royalParticle(ParticleTypes.LARGE_SMOKE), center.x, center.y, center.z,
                3, 0.7D, 0.05D, 0.7D, 0.015D);
    }

    void spawnBlackHoleFunnel(ServerLevel level, Vec3 center, double fieldRadius, double progress) {
        double rotation = this.queen.tickCount * 0.35D;
        GravityDirection gravity = GravityApi.getGravityDirection(this.queen);
        for (int tier = 0; tier < 4; tier++) {
            double tierProgress = tier / 3.0D;
            double radius = Mth.lerp(progress, fieldRadius * (0.25D + tierProgress * 0.5D), 0.7D);
            double localY = -1.5D + tierProgress * 4.5D;
            for (int point = 0; point < 10; point++) {
                double angle = rotation + tier * 0.65D + Mth.TWO_PI * point / 10.0D;
                Vec3 particlePos = center.add(GravityRotationUtil.vecPlayerToWorld(
                        Math.cos(angle) * radius, localY, Math.sin(angle) * radius, gravity));
                level.sendParticles(this.queen.royalParticle(ParticleTypes.REVERSE_PORTAL),
                        particlePos.x, particlePos.y, particlePos.z,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    void spawnMomentumLockCage(ServerLevel level, double progress) {
        double halfHeight = Mth.lerp(progress, 1.5D, 6.0D);
        double centerY = this.queen.getY(0.45D);
        for (int pillar = 0; pillar < 8; pillar++) {
            double angle = Mth.TWO_PI * pillar / 8.0D;
            double x = this.queen.getX() + Math.cos(angle) * QueenEntity.MOMENTUM_LOCK_RADIUS;
            double z = this.queen.getZ() + Math.sin(angle) * QueenEntity.MOMENTUM_LOCK_RADIUS;
            for (int segment = 0; segment < 7; segment++) {
                double y = centerY - halfHeight + segment * halfHeight / 3.0D;
                level.sendParticles(this.queen.royalParticle(ParticleTypes.END_ROD), x, y, z,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    void spawnMomentumTargetCage(ServerLevel level, LivingEntity living) {
        double centerY = living.getY(0.5D);
        double halfHeight = living.getBbHeight() * 0.7D + 0.6D;
        for (int corner = 0; corner < 4; corner++) {
            double angle = Math.PI / 4.0D + Math.PI / 2.0D * corner;
            double x = living.getX() + Math.cos(angle) * 0.9D;
            double z = living.getZ() + Math.sin(angle) * 0.9D;
            for (int segment = -1; segment <= 1; segment++) {
                level.sendParticles(this.queen.royalParticle(ParticleTypes.END_ROD), x,
                        centerY + segment * halfHeight, z,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    void spawnAccelerationHelix(ServerLevel level, double progress) {
        double rotation = this.queen.tickCount * Mth.lerp(progress, 0.24D, 0.62D);
        double radius = Mth.lerp(progress, 2.8D, 0.75D);
        GravityDirection gravity = GravityApi.getGravityDirection(this.queen);
        for (int strand = 0; strand < 2; strand++) {
            for (int segment = 0; segment < 9; segment++) {
                double heightProgress = segment / 8.0D;
                double angle = rotation + strand * Math.PI + heightProgress * Mth.TWO_PI * 1.5D;
                double localY = 0.4D + heightProgress * (this.queen.getBbHeight() + 2.0D);
                Vec3 particlePos = this.queen.position().add(GravityRotationUtil.vecPlayerToWorld(
                        Math.cos(angle) * radius, localY, Math.sin(angle) * radius, gravity));
                level.sendParticles(this.queen.royalParticle(AntarchyObjects.LUCID_BOLT_IMPACT_SMALL.get()),
                        particlePos.x, particlePos.y, particlePos.z,
                        1, 0.02D, 0.02D, 0.02D, 0.0D);
                if (segment % 2 == 0) {
                    level.sendParticles(this.queen.royalParticle(QueenEntity.ACCEL_DUST), particlePos.x, particlePos.y, particlePos.z,
                            1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    <T extends ParticleOptions> void spawnQueenTelegraphRing(
            ServerLevel level, Vec3 center, double radius, int count, T particle) {
        for (int index = 0; index < count; index++) {
            double angle = Mth.TWO_PI * index / count;
            level.sendParticles(this.queen.royalParticle(particle),
                    center.x + Math.cos(angle) * radius, center.y,
                    center.z + Math.sin(angle) * radius,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    void playQueenTelegraphBeat(ServerLevel level, int remainingTicks, int duration, float basePitch) {
        if (remainingTicks == duration || remainingTicks == duration / 2
                || remainingTicks == 8 || remainingTicks == 3) {
            float progress = 1.0F - remainingTicks / (float) duration;
            level.playSound(null, this.queen.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                    SoundSource.HOSTILE, 2.0F, basePitch + progress * 0.7F);
        }
    }
}
