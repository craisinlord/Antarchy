package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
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

final class ToreterrorEffects {
    private static final double VIEW_DISTANCE_SQR = 96.0D * 96.0D;

    private final ToreterrorEntity boss;

    ToreterrorEffects(ToreterrorEntity boss) {
        this.boss = boss;
    }

    void splash(Vec3 at, double radius) {
        double height = 0.5D + radius * 0.28D;
        this.emit(ParticleTypes.SPLASH, at.add(0.0D, height, 0.0D), (int) (50 + radius * 60), radius * 0.45D, height * 0.7D, 0.2D);
        this.emit(ParticleTypes.BUBBLE_POP, at.add(0.0D, 0.5D, 0.0D), (int) (8 + radius * 8), radius * 0.45D, radius * 0.16D, 0.05D);
        this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.3D, 0.0D), (int) (5 + radius * 5), radius * 0.35D, 0.1D, 0.04D + radius * 0.015D);
    }

    void pop(Vec3 at, double radius) {
        this.emit(ParticleTypes.BUBBLE_POP, at, 8, radius * 0.3D, radius * 0.3D, 0.08D);
        this.emit(ParticleTypes.SPLASH, at, 26, radius * 0.5D, radius * 0.4D, 0.2D);
    }

    void puff(Vec3 at, double radius, int count) {
        this.emit(ParticleTypes.CLOUD, at, count, radius * 0.3D, radius * 0.25D, 0.05D);
        this.emit(ParticleTypes.SPLASH, at, count * 3, radius * 0.45D, radius * 0.35D, 0.2D);
        this.emit(ParticleTypes.BUBBLE_POP, at, count, radius * 0.4D, radius * 0.3D, 0.06D);
    }

    void burst(Vec3 at, double size) {
        this.emit(this.groundDust(at), at.add(0.0D, 0.3D, 0.0D), (int) (40 + size * 45), size * 0.5D, 0.25D, 0.12D + size * 0.07D);
        this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.25D, 0.0D), (int) (8 + size * 5), size * 0.5D, 0.1D, 0.06D + size * 0.02D);
    }

    void dust(Vec3 at, double size) {
        this.emit(this.groundDust(at), at.add(0.0D, 0.2D, 0.0D), (int) (30 + size * 25), size * 0.5D, 0.15D, 0.15D);
        this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.2D, 0.0D), (int) (4 + size * 3), size * 0.5D, 0.05D, 0.05D);
    }

    void barrelBlast(Vec3 at) {
        this.emit(ParticleTypes.EXPLOSION, at, 4, 0.6D, 0.5D, 0.0D);
        this.emit(ParticleTypes.CLOUD, at, 24, 0.5D, 0.4D, 0.16D);
        this.emit(ParticleTypes.SPLASH, at, 160, 1.4D, 1.0D, 0.2D);
        this.emit(ParticleTypes.BUBBLE_POP, at, 24, 1.0D, 0.7D, 0.1D);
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

    void fountain(Vec3 at) {
        this.emit(ParticleTypes.SPLASH, at.add(0.0D, 1.1D, 0.0D), 16, 0.35D, 0.8D, 0.2D);
        this.emit(ParticleTypes.BUBBLE_POP, at.add(0.0D, 0.6D, 0.0D), 3, 0.3D, 0.5D, 0.05D);
    }

    void skim(Vec3 at) {
        this.emit(ParticleTypes.SPLASH, at.add(0.0D, 0.35D, 0.0D), 14, 1.1D, 0.2D, 0.1D);
    }

    void slide(Vec3 at) {
        this.emit(this.groundDust(at), at.add(0.0D, 0.2D, 0.0D), 12, 0.8D, 0.1D, 0.12D);
        if (this.boss.tickCount % 3 == 0) {
            this.emit(ParticleTypes.CLOUD, at.add(0.0D, 0.4D, 0.0D), 1, 0.3D, 0.1D, 0.02D);
        }
    }

    void wave(Vec3 center, double radius) {
        int points = Mth.clamp((int) (radius * 2.2D), 8, 40);
        double turn = this.boss.getRandom().nextDouble() * Math.PI;
        for (int i = 0; i < points; i++) {
            double angle = turn + i * Math.PI * 2.0D / points;
            this.emit(ParticleTypes.SPLASH, center.add(Math.sin(angle) * radius, 0.4D, Math.cos(angle) * radius), 3, 0.3D, 0.3D, 0.1D);
        }
    }

    private ParticleOptions groundDust(Vec3 at) {
        BlockState state = this.boss.level().getBlockState(BlockPos.containing(at.x, at.y - 0.2D, at.z));
        return new BlockParticleOption(ParticleTypes.BLOCK, state.isAir() ? Blocks.SAND.defaultBlockState() : state);
    }

    private void push(ParticleOptions particle, Vec3 at, Vec3 motion) {
        this.send(particle, at, 0, motion.x, motion.y, motion.z, 1.0D);
    }

    private void emit(ParticleOptions particle, Vec3 at, int count, double spread, double height, double speed) {
        this.send(particle, at, count, spread, height, spread, speed);
    }

    private void send(ParticleOptions particle, Vec3 at, int count, double dx, double dy, double dz, double speed) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        ParticleOptions shown = GlimmerEchoes.particle(this.boss, particle);
        int amount = shown == particle ? count : Mth.ceil(count * 0.3D);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) < VIEW_DISTANCE_SQR) {
                level.sendParticles(player, shown, true, at.x, at.y, at.z, amount, dx, dy, dz, speed);
            }
        }
    }
}
