package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

final class KrakenEffects {
    private static final DustParticleOptions INK = new DustParticleOptions(new Vector3f(0.02F, 0.02F, 0.02F), 1.2F);
    private static final DustParticleOptions CRACKLE = new DustParticleOptions(new Vector3f(0.75F, 0.85F, 1.0F), 0.8F);

    private KrakenEffects() {
    }

    static void splash(ServerLevel level, @Nullable Entity source, Vec3 at, double size) {
        int count = (int) (size * 12.0D);
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, count * 2, size * 0.5D, 0.4D, size * 0.5D, 0.3D);
        level.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y, at.z, count, size * 0.4D, 0.3D, size * 0.4D, 0.1D);
        level.sendParticles(GlimmerEchoes.particle(source, ParticleTypes.CLOUD), at.x, at.y + 0.5D, at.z, count / 2, size * 0.3D, 0.3D, size * 0.3D, 0.05D);
    }

    static void ink(ServerLevel level, @Nullable Entity source, Vec3 at, int count) {
        level.sendParticles(GlimmerEchoes.particle(source, INK), at.x, at.y, at.z, count, 0.4D, 0.4D, 0.4D, 0.05D);
        level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y, at.z, count / 2, 0.3D, 0.3D, 0.3D, 0.03D);
    }

    static void inkBurst(ServerLevel level, @Nullable Entity source, Vec3 at, double radius) {
        ParticleOptions ink = GlimmerEchoes.particle(source, INK);
        level.sendParticles(ink, at.x, at.y, at.z, 125, radius * 0.5D, radius * 0.5D, radius * 0.5D, 0.1D);
        level.sendParticles(ink, at.x, at.y, at.z, 75, radius * 0.2D, radius * 0.2D, radius * 0.2D, 0.2D);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 4, 0.5D, 0.5D, 0.5D, 0.0D);
    }

    static void bubbles(ServerLevel level, Vec3 at, double spread, int count) {
        level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, at.x, at.y, at.z, count, spread, 0.6D, spread, 0.15D);
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, count, spread, 0.2D, spread, 0.1D);
    }

    static void crackle(ServerLevel level, Entity around) {
        Vec3 at = around.position();
        double width = around.getBbWidth() * 0.7D;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + around.getBbHeight() * 0.5D, at.z, 4, width, around.getBbHeight() * 0.4D, width, 0.05D);
        level.sendParticles(CRACKLE, at.x, at.y + around.getBbHeight(), at.z, 2, width, 0.2D, width, 0.0D);
    }

    static void weather(ServerLevel level, int clear, int rain, boolean raining, boolean thundering) {
        ServerLevel weather = level.getLevelData() instanceof DerivedLevelData ? level.getServer().overworld() : level;
        weather.setWeatherParameters(clear, rain, raining, thundering);
    }

    static void rain(ServerLevel level, Vec3 at, double radius, int count) {
        level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y, at.z, count, radius, 0.5D, radius, 0.0D);
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, count / 2, radius, 0.5D, radius, 0.2D);
    }
}
