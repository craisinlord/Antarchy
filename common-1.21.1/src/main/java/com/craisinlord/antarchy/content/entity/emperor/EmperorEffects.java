package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class EmperorEffects {
    private static final double VIEW_DISTANCE_SQR = 96.0D * 96.0D;
    private static final BlockParticleOption STONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());

    private final EmperorScorpionEntity boss;

    EmperorEffects(EmperorScorpionEntity boss) {
        this.boss = boss;
    }

    void slam(Vec3 at, double size) {
        this.emit(this.ground(at), at.add(0.0D, 0.15D, 0.0D), (int) (14 + size * 16), size * 0.45D, 0.1D, 0.15D);
        this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.2D, 0.0D), (int) (2 + size * 2), size * 0.45D, 0.05D, 0.04D);
    }

    void slamAlong(Vec3 from, double angle, double length) {
        for (int i = 1; i < 5; i++) {
            this.slam(from.add(EmperorFight.direction(angle).scale(length * i / 5.0D)), 1.0D);
        }
    }

    void venom(Vec3 at, int count, double spread) {
        this.emit(VenomLook.particle(this.boss), at.add(0.0D, 0.25D, 0.0D), count, spread, 0.25D, 1.0D);
    }

    void spark(Vec3 at, int count, double spread) {
        this.emit(ParticleTypes.CRIT, at, count, spread * 0.4D, spread * 0.3D, 0.45D);
    }

    void chips(Vec3 at) {
        this.emit(STONE, at, 46, 0.6D, 0.5D, 0.3D);
        this.spark(at, 14, 1.0D);
        this.venom(at, 16, 0.5D);
    }

    void flakes(Vec3 at) {
        this.emit(STONE, at.add(0.0D, 1.9D, 0.0D), 4, 1.3D, 0.3D, 0.02D);
    }

    void shatter(Vec3 at, double size) {
        this.emit(STONE, at.add(0.0D, 1.5D, 0.0D), (int) (260 * size), 1.6D * size, 0.8D, 0.35D);
        this.emit(STONE, at.add(0.0D, 0.6D, 0.0D), (int) (160 * size), 2.6D * size, 0.4D, 0.25D);
        this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.6D, 0.0D), (int) (18 * size), 1.8D * size, 0.3D, 0.08D);
    }

    void shards(Vec3 from, double angle, double length) {
        for (double along = 1.2D; along < length; along += 1.3D) {
            this.emit(STONE, from.add(EmperorFight.direction(angle).scale(along)).add(0.0D, 0.4D, 0.0D), 16, 0.35D, 0.3D, 0.15D);
        }
    }

    void puff(Vec3 at, double size) {
        this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.2D, 0.0D), (int) (4 + size * 6), size * 0.5D, 0.1D, 0.03D);
    }

    void dig(Vec3 at) {
        this.emit(this.ground(at), at.add(0.0D, 0.15D, 0.0D), 18, 0.45D, 0.15D, 0.12D);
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
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        boolean venom = particle.getType() == ParticleTypes.ENTITY_EFFECT;
        ParticleOptions shown = venom ? particle : GlimmerEchoes.particle(this.boss, particle);
        int amount = shown == particle ? count : Mth.ceil(count * 0.3D);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) < VIEW_DISTANCE_SQR) {
                level.sendParticles(player, shown, true, at.x, at.y, at.z, amount, spread, height, spread, speed);
            }
        }
    }
}
