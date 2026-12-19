package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KrakenEffects {
    private static final DustParticleOptions INK = new DustParticleOptions(ARGB.colorFromFloat(1.0F, 0.02F, 0.02F, 0.02F), 1.2F);
    private static final DustParticleOptions CRACKLE = new DustParticleOptions(ARGB.colorFromFloat(1.0F, 0.75F, 0.85F, 1.0F), 0.8F);

    private KrakenEffects() {
    }

    static void splash(ServerLevel level, Vec3 at, double size) {
        if (!wet(level, at)) {
            BossVfx.play(level, BossVfx.WATER_EXPLOSION_AIR, at, (float) Math.clamp(size / 10.0D, 0.4D, 1.0D));
        } else if (size >= 12.0D) {
            BossVfx.play(level, BossVfx.MASSIVE_WAVE, at, 1.0F);
            BossVfx.play(level, BossVfx.WATER_EXPLOSION, at, 1.0F);
        } else if (size >= 5.0D) {
            BossVfx.play(level, BossVfx.MEDIUM_WAVE, at, (float) (size / 9.0D));
            BossVfx.play(level, BossVfx.CANNON_IMPACT, at, 1.2F);
        } else {
            impact(level, at, (float) Math.clamp(size / 3.5D, 0.5D, 1.0D));
        }
    }

    static void grip(ServerLevel level, Vec3 hand) {
        BossVfx.play(level, BossVfx.WATER_EXPLOSION_LIGHT_AIR, hand, 0.55F);
        impact(level, hand, 1.1F);
    }

    static void wave(ServerLevel level, Vec3 at, float scale) {
        BossVfx.play(level, BossVfx.MEDIUM_WAVE, at, scale);
    }

    static void impact(ServerLevel level, Vec3 at, float scale) {
        BossVfx.play(level, BossVfx.CANNON_IMPACT, at, scale);
    }

    static void poolBurst(ServerLevel level, Vec3 at, double width) {
        BossVfx.play(level, BossVfx.WATER_EXPLOSION_LIGHT_AIR, at, (float) Math.clamp(width / 10.0D, 0.5D, 1.0D));
    }

    static void spout(ServerLevel level, Vec3 at, boolean full) {
        BossVfx.play(level, full ? BossVfx.GEYSER : BossVfx.GEYSER_CHEAP, at, 1.0F);
    }

    static void limbTell(ServerLevel level, Vec3 at) {
        BossVfx.play(level, BossVfx.GEYSER_FOAM, at, 0.7F);
    }

    static void limbRise(ServerLevel level, Vec3 at) {
        BossVfx.play(level, BossVfx.GEYSER_CHEAP, at, 0.8F);
    }

    static void squidEnd(ServerLevel level, Vec3 at) {
        if (wet(level, at)) {
            impact(level, at, 0.8F);
        } else {
            BossVfx.play(level, BossVfx.WATER_EXPLOSION_LIGHT_AIR, at, 0.45F);
        }
    }

    private static boolean wet(ServerLevel level, Vec3 at) {
        return level.getFluidState(BlockPos.containing(at)).is(FluidTags.WATER) || level.getFluidState(BlockPos.containing(at.x, at.y - 1.0D, at.z)).is(FluidTags.WATER);
    }

    static void ink(ServerLevel level, @Nullable Entity source, Vec3 at, int count) {
        level.sendParticles(GlimmerEchoes.particle(source, INK), at.x, at.y, at.z, count, 0.4D, 0.4D, 0.4D, 0.05D);
        level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y, at.z, count / 2, 0.3D, 0.3D, 0.3D, 0.03D);
    }

    public static void inkBurst(ServerLevel level, @Nullable Entity source, Vec3 at, double radius, boolean big) {
        ParticleOptions ink = GlimmerEchoes.isGlimmerEcho(source) ? GlimmerEchoes.particle(source, INK) : AntarchyObjects.KRAKEN_INK.get();
        level.sendParticles(ink, at.x, at.y, at.z, 90, 0.3D, 0.3D, 0.3D, radius * 0.113D);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 8, radius * 0.3D, radius * 0.3D, radius * 0.3D, 0.0D);
        boolean wet = wet(level, at);
        float scale = (float) (radius / KrakenBomb.RADIUS);
        if (big || !wet) {
            BossVfx.play(level, wet ? BossVfx.WATER_EXPLOSION : BossVfx.WATER_EXPLOSION_AIR, at, big ? scale : scale * 0.6F);
        } else {
            BossVfx.play(level, BossVfx.WATER_EXPLOSION_LIGHT, at, scale);
        }
    }

    static void bubbles(ServerLevel level, Vec3 at, double spread, int count) {
        level.sendParticles(KrakenVersion.RISING_BUBBLE, at.x, at.y, at.z, count, spread, 0.6D, spread, 0.15D);
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, count, spread, 0.2D, spread, 0.1D);
    }

    static void crackle(ServerLevel level, Entity around) {
        Vec3 at = around.position();
        double width = around.getBbWidth() * 0.7D;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + around.getBbHeight() * 0.5D, at.z, 4, width, around.getBbHeight() * 0.4D, width, 0.05D);
        level.sendParticles(CRACKLE, at.x, at.y + around.getBbHeight(), at.z, 2, width, 0.2D, width, 0.0D);
    }

    static boolean storming(ServerLevel level) {
        return level.getServer().getWeatherData().isRaining() && level.getServer().getWeatherData().isThundering();
    }

    static void weather(ServerLevel level, int clear, int rain, boolean raining, boolean thundering) {
        level.getServer().setWeatherParameters(clear, rain, raining, thundering);
    }

    @Nullable
    static LightningBolt bolt(ServerLevel level) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("lightning_bolt"));
        return type.create(level, EntitySpawnReason.MOB_SUMMONED) instanceof LightningBolt bolt ? bolt : null;
    }

    static boolean isVanilla(Entity entity, String path) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(Identifier.withDefaultNamespace(path));
    }

    static void rain(ServerLevel level, Vec3 at, double radius, int count) {
        BossVfx.play(level, BossVfx.RAIN, at, 0.8F);
        level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y, at.z, count, radius, 0.5D, radius, 0.0D);
        level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, count / 2, radius, 0.5D, radius, 0.2D);
    }
}
