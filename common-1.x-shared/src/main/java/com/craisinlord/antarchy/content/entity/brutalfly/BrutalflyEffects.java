package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.boss.BossEffects;
import com.craisinlord.antarchy.content.boss.BossGeometry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import com.craisinlord.antarchy.content.AntarchyObjects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class BrutalflyEffects {
    private static final ParticleOptions POLLEN = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.3F), 1.2F);
    private static final double STICKY_LIFT = 0.1D;
    private static final double WING_SPAN = 3.2D;
    private static final double WING_ROW = 0.9D;
    private static final double WING_UP = 1.5D;
    private static final ParticleOptions SILK = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WHITE_WOOL.defaultBlockState());

    private final BrutalflyEntity boss;
    private final ServerLevel level;

    BrutalflyEffects(BrutalflyEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
    }

    private void emit(ParticleOptions particle, Vec3 at, int count, double spread, double height, double speed) {
        BossEffects.emit(this.boss, particle, false, at, count, spread, height, speed);
    }

    private void snow(String effect, Vec3 at, double angle, boolean sticky) {
        BrutalflyVfx.play(this.level, effect, at, angle, sticky);
    }

    void clutch(Vec3 from, Vec3 to) {
        ParticleOptions egg = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(AntarchyObjects.CATERKILLER_EGG.get()));
        double length = from.distanceTo(to);
        for (double along = 0.0D; along < length; along += 0.8D) {
            this.emit(egg, from.lerp(to, along / length), 1, 0.15D, 0.15D, 0.0D);
        }
    }

    void silkLine(Vec3 from, Vec3 to) {
        BrutalflyVfx.line(this.level, BrutalflyVfx.SILK_LINE, from, to);
    }

    void ember(Vec3 at, double spread) {
        this.emit(ParticleTypes.LAVA, at, 6, spread, spread * 0.5D, 0.0D);
        this.emit(ParticleTypes.LARGE_SMOKE, at, 10, spread, spread * 0.5D, 0.02D);
    }

    void charge(Vec3 stinger, boolean sticky) {
        this.snow(BrutalflyVfx.CHARGE, stinger, this.boss.facingAngle(), sticky);
    }

    void spray(Vec3 stinger, boolean sticky) {
        this.snow(BrutalflyVfx.TRAIL, stinger, this.boss.facingAngle(), sticky);
    }

    void splat(Vec3 at, boolean sticky) {
        for (String effect : sticky ? BrutalflyVfx.STICKY_LAND : BrutalflyVfx.LAND) {
            this.snow(effect, at.add(0.0D, effect.startsWith("sticky") ? STICKY_LIFT : 0.0D, 0.0D), 0.0D, sticky);
        }
    }

    void puddle(Vec3 at, boolean sticky) {
        for (String effect : BrutalflyVfx.PUDDLE) {
            this.snow(effect, at, 0.0D, sticky);
        }
    }

    void slam(Vec3 at) {
        BossVfx.play(this.boss, BossVfx.DUST_SMALL, at, 0.45F);
    }

    void screech(Vec3 mouth, double angle) {
        this.snow(BrutalflyVfx.SHOCKWAVE, mouth, angle, false);
        this.snow(BrutalflyVfx.SCREECH_WIND, mouth, angle, false);
    }

    void pollen(Vec3 at, double radius) {
        this.emit(POLLEN, at.add(0.0D, 2.5D, 0.0D), 30, radius * 0.5D, 1.5D, 0.0D);
        this.emit(ParticleTypes.FALLING_SPORE_BLOSSOM, at.add(0.0D, 4.0D, 0.0D), 12, radius * 0.5D, 0.5D, 0.0D);
    }

    void dust(Vec3 body) {
        double angle = this.boss.facingAngle();
        for (int side = -1; side <= 1; side += 2) {
            for (int row = -1; row <= 1; row += 2) {
                this.snow(BrutalflyVfx.DUST, BossGeometry.off(body, angle, row * WING_ROW, side * WING_SPAN).add(0.0D, row * WING_ROW * 0.5D, 0.0D), angle, false);
            }
        }
    }

    void pollenPuff(Vec3 at) {
        this.snow(BrutalflyVfx.POLLEN, at, this.boss.facingAngle(), false);
    }

    void silk(Vec3 at, int count) {
        this.emit(SILK, at, count, 1.2D, 2.0D, 0.1D);
    }

    void wingDust(Vec3 at, double spread) {
        this.emit(ParticleTypes.CLOUD, at, 10, spread, 0.5D, 0.06D);
        this.dust(at.add(0.0D, WING_UP, 0.0D));
    }

    void blade(Vec3 at) {
        this.emit(ParticleTypes.POOF, at.add(0.0D, 0.3D, 0.0D), 6, 0.6D, 0.2D, 0.08D);
    }

    void thump(Vec3 at) {
        BossVfx.play(this.boss, BossVfx.GROUND_IMPACT, at, 0.6F);
    }

    void twister(Vec3 at, double angle, long age, int key) {
        for (int i = 0; i < BrutalflyVfx.TORNADO.length; i++) {
            if (age == Math.round(BrutalflyVfx.TORNADO_DELAYS[i] * 20.0D)) {
                BrutalflyVfx.keyed(this.level, BrutalflyVfx.TORNADO[i], at, angle, key);
            }
        }
    }

    void twisterGone(Vec3 at, int key) {
        BrutalflyVfx.stop(this.level, key, at);
    }

    void shockwave(Vec3 at, double angle) {
        this.snow(BrutalflyVfx.SHOCKWAVE, at, angle, false);
    }

    void lifted(BlockState state, Vec3 at) {
        this.emit(new BlockParticleOption(ParticleTypes.BLOCK, state), at.add(0.0D, 1.0D, 0.0D), 12, 0.8D, 1.5D, 0.2D);
    }

    void burst(Vec3 at) {
        this.silk(at, 60);
        this.emit(ParticleTypes.POOF, at, 20, 2.0D, 2.0D, 0.08D);
    }
}
