package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.entity.royal.RoyalTuning;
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
        this.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, RoyalTuning.loud(volume), pitch);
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
        double up = this.fight.upAt(at);
        float scale = (float) Math.clamp(radius * 0.11D, 0.4D, 1.3D);
        BossVfx.play(this.level(), BossVfx.QUEEN_BURST, at.add(0.0D, 0.3D * up, 0.0D), scale * 1.4F, up < 0.0D);
        BossVfx.play(this.level(), BossVfx.QUEEN_STOMP_DUST, at, scale, up < 0.0D);
        if (this.fight.cage() != null) {
            BossVfx.play(this.level(), BossVfx.QUEEN_DUST, new Vec3(at.x, -up, at.z), scale, up > 0.0D);
        }
    }

    void dust(Vec3 at, float scale) {
        BossVfx.play(this.level(), BossVfx.QUEEN_DUST, at, scale, this.fight.upAt(at) < 0.0D);
    }

    void step(Vec3 at) {
        BossVfx.play(this.level(), BossVfx.QUEEN_STEP, at, 0.6F, this.fight.upAt(at) < 0.0D);
    }

    void burst(Vec3 at, double radius) {
        BossVfx.play(this.level(), BossVfx.QUEEN_BURST, at, (float) Math.clamp(radius * 0.35D, 0.6D, 1.6D), this.fight.upAt(at) < 0.0D);
        this.puff(ParticleTypes.CRIT, at, Mth.ceil(radius * 4.0D), radius * 0.4D, 0.6D);
    }

    void roar() {
        for (QueenHead head : new QueenHead[]{QueenHead.CENTER, QueenHead.LEFT, QueenHead.RIGHT}) {
            if (!this.boss().broken(head)) {
                Vec3 mouth = this.fight.throat(head);
                Vec3 way = this.fight.lookOf(head);
                BossVfx.face(this.level(), BossVfx.QUEEN_ROAR, mouth, way, 1.0F);
                this.fight.strike(QueenScreech.strike(this.fight, mouth, way));
                return;
            }
        }
    }

    void charge(QueenHead head, Vec3 at) {
        String timeline = switch (head.law()) {
            case GRAVITY -> BossVfx.QUEEN_CHARGE_GRAVITY;
            case SPACE -> BossVfx.QUEEN_CHARGE_SPACE;
            case TIME -> BossVfx.QUEEN_CHARGE_TIME;
        };
        BossVfx.play(this.level(), timeline, at, 1.0F);
    }

    void smoke(Vec3 at) {
        this.puff(ParticleTypes.LARGE_SMOKE, at, 6, 0.4D, 0.02D);
    }
}
