package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.boss.BossEffects;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class ToreterrorEffects {
    private static final double BIG_BOMB = 4.0D;
    private static final double LANE_AIM = 20.0D;
    private static final int TRAIL_TICKS = 10;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private final ToreterrorEntity boss;

    ToreterrorEffects(ToreterrorEntity boss) {
        this.boss = boss;
    }

    void puff(Vec3 at, double radius, int count) {
        this.emit(ParticleTypes.CLOUD, at, count, radius * 0.3D, radius * 0.25D, 0.05D);
        this.emit(ParticleTypes.SPLASH, at, count * 3, radius * 0.45D, radius * 0.35D, 0.2D);
        this.emit(ParticleTypes.BUBBLE_POP, at, count, radius * 0.4D, radius * 0.3D, 0.06D);
    }

    void land(Vec3 at, double size) {
        BossVfx.play(this.boss, BossVfx.GROUND_IMPACT, at, (float) Mth.clamp(size * 0.17D, 0.4D, 0.6D));
    }

    void dust(Vec3 at, double size) {
        BossVfx.play(this.boss, BossVfx.DUST_SMALL, at, size < 2.0D ? 0.4F : 0.45F);
    }

    void bombLand(Vec3 at, double radius) {
        if (radius > BIG_BOMB) {
            BossVfx.play(this.boss, BossVfx.WATER_EXPLOSION, at, 1.0F);
        } else {
            BossVfx.play(this.boss, BossVfx.CANNON_IMPACT, at, 0.9F);
        }
    }

    void sprayLand(Vec3 at) {
        BossVfx.play(this.boss, BossVfx.CANNON_SPLASH, at, 0.55F);
    }

    void boltEnd(Vec3 at) {
        BossVfx.play(this.boss, BossVfx.CANNON_IMPACT, at, 1.4F);
    }

    void launch(Vec3 at) {
        BossVfx.play(this.boss, BossVfx.WATER_EXPLOSION, at, 0.8F);
    }

    void mortarJet(Vec3 muzzle, boolean big) {
        BossVfx.aim(this.boss, BossVfx.CANNON_JET, muzzle, UP, big ? 1.3F : 0.8F);
    }

    void cannonJet(Vec3 muzzle, Vec3 direction) {
        BossVfx.aim(this.boss, BossVfx.CANNON_JET, muzzle, direction.scale(LANE_AIM).add(0.0D, -1.0D, 0.0D), 1.2F);
    }

    void barrelBlast(Vec3 at) {
        BossVfx.play(this.boss, BossVfx.WATER_EXPLOSION_AIR, at, 0.45F);
    }

    void slide(Vec3 at) {
        if (this.boss.tickCount % TRAIL_TICKS == 0) {
            BossVfx.play(this.boss, BossVfx.RICOCHET_TRAIL, at, 0.9F);
        }
    }

    void jumpWave(Vec3 center, double reach) {
        BossVfx.play(this.boss, reach > 20.0D ? BossVfx.MASSIVE_WAVE : BossVfx.MEDIUM_WAVE, center, 1.0F);
    }

    void shellSpin(Vec3 center) {
        BossVfx.play(this.boss, BossVfx.SHELL_SPIN, center, 1.0F);
    }

    void geyser(Vec3 at, boolean full) {
        BossVfx.play(this.boss, full ? BossVfx.GEYSER : BossVfx.GEYSER_CHEAP, at, 1.0F);
    }

    void kettle(Vec3 at) {
        this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.4D, 0.0D), 2, 0.9D, 0.1D, 0.05D);
        this.emit(ParticleTypes.BUBBLE_POP, at.add(0.0D, 0.5D, 0.0D), 4, 0.9D, 0.25D, 0.02D);
    }

    void exhaust(Vec3 at) {
        this.emit(ParticleTypes.CLOUD, at, 8, 0.5D, 0.8D, 0.03D);
        this.emit(ParticleTypes.SPLASH, at, 24, 0.6D, 1.0D, 0.1D);
    }

    void cough(Vec3 at, Vec3 direction) {
        for (int i = 0; i < 4; i++) {
            this.push(ParticleTypes.CLOUD, at, direction.scale(0.08D + i * 0.05D).add(0.0D, 0.03D, 0.0D));
        }
        this.emit(ParticleTypes.SPLASH, at, 18, 0.4D, 0.3D, 0.1D);
    }

    void skim(Vec3 at) {
        this.emit(ParticleTypes.SPLASH, at.add(0.0D, 0.35D, 0.0D), 14, 1.1D, 0.2D, 0.1D);
    }

    private void push(ParticleOptions particle, Vec3 at, Vec3 motion) {
        this.send(particle, at, 0, motion.x, motion.y, motion.z, 1.0D);
    }

    private void emit(ParticleOptions particle, Vec3 at, int count, double spread, double height, double speed) {
        this.send(particle, at, count, spread, height, spread, speed);
    }

    private void send(ParticleOptions particle, Vec3 at, int count, double dx, double dy, double dz, double speed) {
        BossEffects.send(this.boss, particle, true, true, at, count, dx, dy, dz, speed);
    }
}
