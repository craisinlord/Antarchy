package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.boss.BossEffects;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class EmperorEffects {
    private static final BlockParticleOption STONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());
    private static final double BIG_SLAM = 1.5D;
    private static final double POOL_RADIUS = 1.7D;
    private static final double SHARD_STEP = 1.9D;

    private final EmperorScorpionEntity boss;

    EmperorEffects(EmperorScorpionEntity boss) {
        this.boss = boss;
    }

    void slam(Vec3 at, double size) {
        this.emit(this.ground(at), at.add(0.0D, 0.15D, 0.0D), (int) (14 + size * 16), size * 0.45D, 0.1D, 0.15D);
        if (size >= BIG_SLAM) {
            BossVfx.play(this.boss, BossVfx.DUST_SMALL, at, (float) Mth.clamp(size * 0.15D, 0.3D, 0.6D));
        } else {
            this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.2D, 0.0D), (int) (2 + size * 2), size * 0.45D, 0.05D, 0.04D);
        }
    }

    void slamAlong(Vec3 from, double angle, double length) {
        for (int i = 1; i < 5; i++) {
            this.slam(from.add(EmperorFight.direction(angle).scale(length * i / 5.0D)), 1.0D);
        }
    }

    void splash(Vec3 at, double radius) {
        this.play(BossVfx.EMPEROR_VENOM_SPLASH, at, radius / POOL_RADIUS);
    }

    void venom(Vec3 at, double spread) {
        this.play(BossVfx.EMPEROR_VENOM_SPATTER, at, Mth.clamp(0.6D + spread, 0.8D, 1.4D));
    }

    void spark(Vec3 at, int count, double spread) {
        this.emit(ParticleTypes.CRIT, at, count, spread * 0.4D, spread * 0.3D, 0.45D);
    }

    void chips(Vec3 at) {
        this.emit(STONE, at, 16, 0.6D, 0.5D, 0.3D);
        this.play(BossVfx.EMPEROR_SHELL_SHARD, at, 1.3D);
        this.spark(at, 14, 1.0D);
        this.venom(at, 0.5D);
    }

    void flakes(Vec3 at) {
        this.emit(STONE, at.add(0.0D, 1.9D, 0.0D), 4, 1.3D, 0.3D, 0.02D);
    }

    void shatter(Vec3 at, double size) {
        this.emit(STONE, at.add(0.0D, 1.5D, 0.0D), (int) (50 * size), 1.6D * size, 0.8D, 0.35D);
        this.emit(STONE, at.add(0.0D, 0.6D, 0.0D), (int) (30 * size), 2.6D * size, 0.4D, 0.25D);
        this.play(BossVfx.EMPEROR_SHELL_SHATTER, at, size);
    }

    void shards(Vec3 from, double angle, double length) {
        for (double along = 1.2D; along < length; along += SHARD_STEP) {
            Vec3 at = from.add(EmperorFight.direction(angle).scale(along));
            this.emit(STONE, at.add(0.0D, 0.4D, 0.0D), 4, 0.35D, 0.3D, 0.15D);
            this.play(BossVfx.EMPEROR_SHELL_SHARD, at, 1.0D);
        }
    }

    void puff(Vec3 at, double size) {
        this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.2D, 0.0D), (int) (4 + size * 6), size * 0.5D, 0.1D, 0.03D);
    }

    void dig(Vec3 at) {
        this.emit(this.ground(at), at.add(0.0D, 0.15D, 0.0D), 12, 0.45D, 0.15D, 0.12D);
        this.play(BossVfx.EMPEROR_DIG, at, 1.0D);
    }

    void crash(Vec3 at) {
        this.spark(at.add(0.0D, 0.8D, 0.0D), 40, 2.0D);
        this.puff(at, 2.2D);
    }

    private ParticleOptions ground(Vec3 at) {
        BlockState state = this.boss.level().getBlockState(BlockPos.containing(at.x, at.y - 0.2D, at.z));
        return new BlockParticleOption(ParticleTypes.BLOCK, state.isAir() ? Blocks.TUFF.defaultBlockState() : state);
    }

    private void emit(ParticleOptions particle, Vec3 at, int count, double spread, double height, double speed) {
        BossEffects.emit(this.boss, particle, true, at, count, spread, height, speed);
    }

    private void play(String timeline, Vec3 at, double scale) {
        boolean upsideDown = GravityApi.getGravityDirection(this.boss) != GravityDirection.DOWN;
        BossVfx.play(this.boss.level(), BossVfx.look(this.boss, timeline), at, (float) scale, upsideDown);
    }
}
