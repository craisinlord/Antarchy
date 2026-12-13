package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.shake.CameraShakeSync;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class QueenEffects {
    private static final float SHAKE_RADIUS = 64.0F;
    private static final double RING_POINTS_PER_BLOCK = 4.0D;
    private static final int RING_POINTS_MIN = 8;
    private static final int RING_POINTS_MAX = 48;

    private final QueenFight fight;

    QueenEffects(QueenFight fight) {
        this.fight = fight;
    }

    private QueenEntity boss() {
        return this.fight.boss();
    }

    private ServerLevel level() {
        return this.fight.level();
    }

    void sound(SoundEvent sound, Vec3 at, float volume, float pitch) {
        this.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    void shake(float strength, int ticks) {
        CameraShakeSync.sendNearby(this.level(), this.boss().position(), strength, ticks, SHAKE_RADIUS);
    }

    ParticleOptions particle(ParticleOptions normal) {
        return GlimmerEchoes.particle(this.boss(), normal);
    }

    void puff(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        this.level().sendParticles(this.particle(particle), at.x, at.y, at.z, count, spread, spread * 0.4D, spread, speed);
    }

    void crash(Vec3 at, double radius) {
        int count = Mth.clamp(Mth.ceil(radius * RING_POINTS_PER_BLOCK), RING_POINTS_MIN, RING_POINTS_MAX);
        for (int i = 0; i < count; i++) {
            double angle = Mth.TWO_PI * i / count;
            Vec3 point = at.add(Math.sin(angle) * radius, 0.15D * this.fight.up(), Math.cos(angle) * radius);
            this.level().sendParticles(this.particle(ParticleTypes.CAMPFIRE_COSY_SMOKE), point.x, point.y, point.z, 0,
                    Math.sin(angle) * 0.4D, 0.05D * this.fight.up(), Math.cos(angle) * 0.4D, 0.12D);
        }
        this.puff(ParticleTypes.EXPLOSION, at, Math.max(1, (int) (radius / 2.0D)), radius * 0.35D, 0.0D);
    }

    void burst(Vec3 at, double radius) {
        this.puff(ParticleTypes.EXPLOSION_EMITTER, at, 1, 0.0D, 0.0D);
        this.puff(ParticleTypes.CRIT, at, Mth.ceil(radius * 8.0D), radius * 0.4D, 0.6D);
        this.puff(ParticleTypes.LARGE_SMOKE, at, Mth.ceil(radius * 4.0D), radius * 0.3D, 0.05D);
    }

    void smoke(Vec3 at) {
        this.puff(ParticleTypes.LARGE_SMOKE, at, 6, 0.4D, 0.02D);
    }
}
