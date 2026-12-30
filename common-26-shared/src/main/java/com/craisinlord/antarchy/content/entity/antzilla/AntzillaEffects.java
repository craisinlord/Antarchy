package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.client.vfx.VfxOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class AntzillaEffects {
    private static final double FAR = 160.0D;
    private static final double LIGHT_SLAM = 2.2D;
    private static final double SLAM_SIZE = 0.45D;
    private static final double BIGGEST_SLAM = 5.0D;
    private static final double BLAST_SIZE = 0.55D;
    private static final float DEATH_SCALE = 0.6F;
    private static final float CUT_OFF_FADE = 0.3F;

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
                this.level.sendParticles(player, particle, true, false, at.x, at.y, at.z, this.count(count), spread, rise, spread, speed);
            }
        }
    }

    static void follow(Entity entity) {
        entity.level().addParticle(options("@antzilla_follow", 1.0F, entity.getId(), VfxOptions.SPAWN, 0.0F), true, false,
                entity.getX(), entity.getY(), entity.getZ(), 0.0D, 0.0D, 0.0D);
    }

    private static VfxOptions options(String effect, float scale, int key, int mode, float reach) {
        return new VfxOptions(AntarchyObjects.VFX.get(), effect, 0.0F, 0.0F, scale, false, key, mode, reach);
    }

    private void show(VfxOptions options, Vec3 at) {
        for (ServerPlayer player : this.level.players()) {
            if (player.distanceToSqr(at) < FAR * FAR) {
                this.level.sendParticles(player, options, true, false, at.x, at.y, at.z, 0, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private void paint(String name, Vec3 at, double size) {
        this.show(options("@antzilla_" + name, (float) size, 0, VfxOptions.SPAWN, 0.0F), at);
    }

    void meltdownCharge(Entity boss, Vec3 at) {
        this.show(options("#antzilla_meltdown", DEATH_SCALE, boss.getId(), VfxOptions.SPAWN, 0.0F), at);
    }

    void meltdownCutOff(Entity boss) {
        this.show(options("", 1.0F, boss.getId(), VfxOptions.FADE, CUT_OFF_FADE), boss.position());
    }

    void groundOpens(Vec3 at) {
        this.show(options("#antzilla_ground_opens", 1.0F, 0, VfxOptions.SPAWN, 0.0F), at);
    }

    void meltdown(Vec3 at, double radius) {
        this.show(options("#antzilla_blast", DEATH_SCALE, 0, VfxOptions.SPAWN, 0.0F), at);
        this.sendFar(ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF), at.add(0.0D, 4.0D, 0.0D), 6, 2.0D, 2.0D, 0.0D);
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
        this.slam(at, radius * 0.4D);
    }

    void pulse(Vec3 at, double radius) {
        this.paint("pulse", at, radius);
        this.slam(at, radius * 0.35D);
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
        if (radius >= LIGHT_SLAM) {
            this.paint("impact", at, Math.min(BIGGEST_SLAM, radius * SLAM_SIZE));
        } else {
            this.send(smoke(), at.add(0.0D, 0.4D, 0.0D), (int) (radius * 5.0D), radius * 0.45D, 0.2D, 0.04D);
        }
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

    void acidPool(Vec3 at) {
        this.show(options("antzilla_death/acid_pool", 1.0F, 0, VfxOptions.SPAWN, 0.0F), at);
    }

    void acidSplash(Vec3 at) {
        this.show(options("antzilla_death/acid_splash", 1.0F, 0, VfxOptions.SPAWN, 0.0F), at);
    }

    void deathPool(Vec3 at) {
        this.show(options("antzilla_death/death_pool", DEATH_SCALE, 0, VfxOptions.SPAWN, 0.0F), at);
    }

    void heat(Vec3 at, int count) {
        this.send(hot(), at, count, 1.2D, 1.0D, 0.02D);
    }

    void sparks(Vec3 at) {
        this.paint("spark", at, 1.0D);
    }

    void star(Vec3 at, double size) {
        this.paint("star", at, size);
    }

    void cracked(Vec3 at) {
        this.paint("crack", at, 1.0D);
    }

    void broken(Vec3 at) {
        this.paint("broken", at, 1.0D);
    }

    void fed(Vec3 at, double size) {
        this.paint("feed", at, size);
    }

    void heartTaken(Vec3 at) {
        this.paint("heart", at, 1.0D);
        this.show(options("antzilla_death/lift", 0.8F, 0, VfxOptions.SPAWN, 0.0F), at);
    }

    void blast(Vec3 at, double radius) {
        this.paint("hot_impact", at, radius * BLAST_SIZE);
    }
}
