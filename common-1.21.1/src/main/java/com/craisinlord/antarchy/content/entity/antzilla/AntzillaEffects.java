package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class AntzillaEffects {
    private static final double FAR = 160.0D;
    private static final double COLUMN = 22.0D;

    private final ServerLevel level;

    static ParticleOptions acid() {
        return AntarchyObjects.ANTZILLA_ACID_PUFF.get();
    }

    static ParticleOptions hot() {
        return AntarchyObjects.ANTZILLA_HOT_PUFF.get();
    }

    static ParticleOptions smoke() {
        return AntarchyObjects.ANTZILLA_SMOKE_PUFF.get();
    }

    AntzillaEffects(ServerLevel level) {
        this.level = level;
    }

    private int count(int wanted) {
        return Math.max(1, Math.round(wanted * (float) AntarchySettings.antzillaParticleScale()));
    }

    void send(ParticleOptions particle, Vec3 at, int count, double spread, double rise, double speed) {
        this.level.sendParticles(particle, at.x, at.y, at.z, this.count(count), spread, rise, spread, speed);
    }

    private void sendFar(ParticleOptions particle, Vec3 at, int count, double spread, double rise, double speed) {
        for (ServerPlayer player : this.level.players()) {
            if (player.distanceToSqr(at) < FAR * FAR) {
                this.level.sendParticles(player, particle, true, at.x, at.y, at.z, this.count(count), spread, rise, spread, speed);
            }
        }
    }

    void meltdown(Vec3 at, double radius) {
        this.sendFar(ParticleTypes.FLASH, at.add(0.0D, 4.0D, 0.0D), 6, 2.0D, 2.0D, 0.0D);
        this.sendFar(ParticleTypes.EXPLOSION_EMITTER, at.add(0.0D, 2.0D, 0.0D), 4, 2.0D, 1.0D, 0.0D);
        for (int ring = 1; ring <= 3; ring++) {
            double distance = radius * ring / 3.5D;
            int points = 6 + ring * 4;
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2.0D * (i + ring * 0.5D) / points;
                Vec3 spot = AntzillaFight.off(at, angle, distance).add(0.0D, 1.0D, 0.0D);
                this.sendFar(ParticleTypes.EXPLOSION, spot, 2, 1.0D, 0.5D, 0.0D);
                this.sendFar(hot(), spot, 4, 1.2D, 0.6D, 0.1D);
            }
        }
        for (double up = 0.0D; up < COLUMN; up += 2.0D) {
            double width = 1.5D + up * 0.08D;
            this.sendFar(hot(), at.add(0.0D, up, 0.0D), 10, width, 1.0D, 0.05D);
            this.sendFar(acid(), at.add(0.0D, up, 0.0D), 6, width * 0.6D, 1.0D, 0.03D);
            this.sendFar(smoke(), at.add(0.0D, up, 0.0D), 6, width * 1.3D, 1.0D, 0.02D);
        }
        Vec3 cap = at.add(0.0D, COLUMN, 0.0D);
        this.sendFar(smoke(), cap, 80, 7.0D, 2.0D, 0.06D);
        this.sendFar(hot(), cap, 60, 6.0D, 1.5D, 0.08D);
        this.sendFar(ParticleTypes.EXPLOSION, cap, 6, 4.0D, 1.0D, 0.0D);
        this.slam(at, radius * 0.4D);
    }

    void smoulder(Vec3 at) {
        this.sendFar(smoke(), at, 4, 2.5D, 1.5D, 0.04D);
        this.sendFar(hot(), at, 2, 2.0D, 1.0D, 0.03D);
    }

    void slam(Vec3 at, double radius) {
        BlockState floor = this.level.getBlockState(BlockPos.containing(at.x, at.y - 0.5D, at.z));
        if (!floor.isAir()) {
            this.send(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.add(0.0D, 0.3D, 0.0D), (int) (radius * 14.0D), radius * 0.5D, 0.3D, 0.2D);
        }
        this.send(smoke(), at.add(0.0D, 0.4D, 0.0D), (int) (radius * 5.0D), radius * 0.45D, 0.2D, 0.04D);
    }

    void slamAlong(Vec3 from, double angle, double length) {
        for (double along = 1.0D; along < length; along += 2.5D) {
            this.slam(AntzillaFight.off(from, angle, along), 1.4D);
        }
    }

    void acid(Vec3 at, double radius, int count) {
        this.send(acid(), at.add(0.0D, 0.4D, 0.0D), count, radius * 0.5D, 0.3D, 0.02D);
        this.send(smoke(), at.add(0.0D, 0.5D, 0.0D), count / 3, radius * 0.4D, 0.3D, 0.01D);
    }

    void ring(Vec3 center, double radius) {
        int points = this.count(Mth.clamp((int) (radius * 0.6D), 6, 16));
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            Vec3 at = AntzillaFight.off(center, angle, radius);
            this.level.sendParticles(acid(), at.x, at.y + 0.25D, at.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
        }
    }

    void scorch(Vec3 at) {
        this.send(hot(), at, 6, 0.4D, 0.2D, 0.04D);
        this.send(acid(), at, 3, 0.6D, 0.1D, 0.02D);
        this.send(smoke(), at.add(0.0D, 0.6D, 0.0D), 2, 0.5D, 0.3D, 0.01D);
    }

    void glow(Vec3 at, int count) {
        this.send(acid(), at, count, 0.6D, 0.6D, 0.02D);
    }

    void heat(Vec3 at, int count) {
        this.send(hot(), at, count, 1.2D, 1.0D, 0.02D);
    }

    void sparks(Vec3 at) {
        this.send(hot(), at, 8, 0.4D, 0.4D, 0.15D);
    }

    void blast(Vec3 at, double radius) {
        this.send(ParticleTypes.EXPLOSION_EMITTER, at.add(0.0D, 1.0D, 0.0D), 3, radius * 0.2D, 0.5D, 0.0D);
        this.send(hot(), at.add(0.0D, 1.0D, 0.0D), (int) (radius * 4.0D), radius * 0.3D, 1.0D, 0.15D);
        this.send(acid(), at.add(0.0D, 1.0D, 0.0D), (int) (radius * 12.0D), radius * 0.5D, 2.0D, 0.1D);
        this.send(smoke(), at.add(0.0D, 1.0D, 0.0D), (int) (radius * 6.0D), radius * 0.5D, 2.0D, 0.04D);
    }
}
