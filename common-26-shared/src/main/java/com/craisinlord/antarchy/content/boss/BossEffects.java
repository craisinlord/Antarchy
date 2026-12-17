package com.craisinlord.antarchy.content.boss;

import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class BossEffects {
    private static final double VIEW_DISTANCE_SQR = 96.0D * 96.0D;
    private static final double ECHO_SHARE = 0.3D;

    private BossEffects() {
    }

    public static void emit(Entity source, ParticleOptions particle, boolean force, Vec3 at, int count, double spread, double height, double speed) {
        send(source, particle, true, force, at, count, spread, height, spread, speed);
    }

    public static void send(Entity source, ParticleOptions particle, boolean echoed, boolean force, Vec3 at, int count,
                            double dx, double dy, double dz, double speed) {
        if (!(source.level() instanceof ServerLevel level)) {
            return;
        }
        ParticleOptions shown = echoed ? GlimmerEchoes.particle(source, particle) : particle;
        int amount = shown == particle ? count : Mth.ceil(count * ECHO_SHARE);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) < VIEW_DISTANCE_SQR) {
                level.sendParticles(player, shown, force, false, at.x, at.y, at.z, amount, dx, dy, dz, speed);
            }
        }
    }
}
