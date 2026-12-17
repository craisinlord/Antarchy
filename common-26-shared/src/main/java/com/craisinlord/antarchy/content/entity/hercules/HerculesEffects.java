package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.boss.BossEffects;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.util.BlockSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class HerculesEffects {
    private final HerculesBeetleEntity boss;

    HerculesEffects(HerculesBeetleEntity boss) {
        this.boss = boss;
    }

    void burst(Vec3 at, double size) {
        this.burst(at, size, BossVfx.GROUND_IMPACT);
    }

    void burst(Vec3 at, double size, String timeline) {
        this.emit(this.groundDust(at), at.add(0.0D, 0.3D, 0.0D), (int) (26 + size * 30), size * 0.5D, 0.25D, 0.12D + size * 0.06D);
        BossVfx.play(this.boss, timeline, at, (float) Math.clamp(size * 0.2D, 0.35D, 0.8D));
        this.boss.soundAt(at, SoundEvents.GENERIC_EXPLODE.value(), 0.5F + (float) size * 0.12F, 1.25F - (float) size * 0.1F);
        this.boss.soundAt(at, BlockSounds.breaking(this.boss.level(), this.boss.level().getBlockState(BlockPos.containing(at.x, at.y - 0.4D, at.z))), 2.0F, 0.6F);
    }

    void pop(Vec3 at) {
        this.emit(this.groundDust(at), at.add(0.0D, 0.3D, 0.0D), 40, 0.8D, 0.35D, 0.2D);
    }

    void dust(Vec3 at, double size) {
        this.emit(this.groundDust(at), at.add(0.0D, 0.2D, 0.0D), (int) (10 + size * 14), size * 0.5D, 0.12D, 0.12D);
    }

    void gallop(Vec3 at) {
        this.emit(this.groundDust(at), at.add(0.0D, 0.15D, 0.0D), 8, 1.1D, 0.08D, 0.12D);
    }

    void wash(Vec3 at) {
        this.emit(this.groundDust(at), at.add(0.0D, 0.1D, 0.0D), 6, 2.2D, 0.05D, 0.2D);
    }

    void bump(Vec3 at) {
        this.emit(this.groundDust(at), at.add(0.0D, 0.15D, 0.0D), 14, 0.7D, 0.12D, 0.06D);
        this.boss.soundAt(at, BlockSounds.vanilla("block.rooted_dirt.break"), 1.4F, 0.6F);
    }

    void crackRing(Vec3 center, double radius) {
        double turn = this.boss.getRandom().nextDouble() * Math.PI;
        for (int i = 0; i < 12; i++) {
            double angle = turn + i * Math.PI / 6.0D;
            Vec3 at = center.add(Math.sin(angle) * radius, 0.0D, Math.cos(angle) * radius);
            this.emit(this.groundDust(at), at.add(0.0D, 0.15D, 0.0D), 2, 0.2D, 0.05D, 0.06D);
        }
    }

    void crumbs(Vec3 at, BlockState state, double radius) {
        this.emit(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), at, 5, radius, 0.1D, 0.0D);
    }

    void knock(Vec3 at, BlockState state) {
        this.emit(new BlockParticleOption(ParticleTypes.BLOCK, state), at, 30, 0.5D, 0.5D, 0.2D);
        this.emit(ParticleTypes.CRIT, at, 10, 0.4D, 0.4D, 0.2D);
        this.boss.soundAt(at, BlockSounds.vanilla("item.axe.strip"), 2.6F, 0.5F);
        this.boss.soundAt(at, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.2F, 0.6F);
    }

    private ParticleOptions groundDust(Vec3 at) {
        BlockState state = this.boss.level().getBlockState(BlockPos.containing(at.x, at.y - 0.4D, at.z));
        return new BlockParticleOption(ParticleTypes.BLOCK, state.isAir() ? Blocks.COARSE_DIRT.defaultBlockState() : state);
    }

    private void emit(ParticleOptions particle, Vec3 at, int count, double spread, double height, double speed) {
        BossEffects.emit(this.boss, particle, false, at, count, spread, height, speed);
    }
}
