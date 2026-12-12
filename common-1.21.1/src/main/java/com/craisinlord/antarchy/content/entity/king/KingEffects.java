package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.shake.CameraShakeSync;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

final class KingEffects {
    private static final float SHAKE_RADIUS = 64.0F;

    private final KingFight fight;

    KingEffects(KingFight fight) {
        this.fight = fight;
    }

    private KingEntity boss() {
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
        int count = Mth.ceil(radius * 5.0D);
        for (int i = 0; i < count; i++) {
            double angle = Mth.TWO_PI * i / count;
            Vec3 point = at.add(Math.sin(angle) * radius, 0.15D * this.fight.up(), Math.cos(angle) * radius);
            this.level().sendParticles(this.particle(ParticleTypes.CAMPFIRE_COSY_SMOKE), point.x, point.y, point.z, 0,
                    Math.sin(angle) * 0.4D, 0.05D * this.fight.up(), Math.cos(angle) * 0.4D, 0.12D);
        }
        this.puff(ParticleTypes.EXPLOSION, at, Math.max(1, (int) (radius / 2.0D)), radius * 0.35D, 0.0D);
    }

    void bolt(Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(this.level());
        if (bolt != null) {
            bolt.moveTo(at.x, at.y, at.z);
            bolt.setVisualOnly(true);
            this.level().addFreshEntity(bolt);
        }
    }

    void sparks(Vec3 at, int count, double spread) {
        this.puff(ParticleTypes.ELECTRIC_SPARK, at, count, spread, 0.25D);
        this.puff(ParticleTypes.END_ROD, at, count / 3 + 1, spread * 0.6D, 0.05D);
    }

    void flames(Vec3 at, int count, double spread) {
        this.puff(ParticleTypes.FLAME, at, count, spread, 0.03D);
        this.puff(ParticleTypes.SMOKE, at, count / 2 + 1, spread, 0.02D);
    }

    void frost(Vec3 at, int count, double spread) {
        this.puff(ParticleTypes.SNOWFLAKE, at, count, spread, 0.05D);
        this.puff(ParticleTypes.ITEM_SNOWBALL, at, count / 2 + 1, spread, 0.1D);
    }

    void smoke(Vec3 at) {
        this.puff(ParticleTypes.LARGE_SMOKE, at, 6, 0.4D, 0.02D);
    }
}
