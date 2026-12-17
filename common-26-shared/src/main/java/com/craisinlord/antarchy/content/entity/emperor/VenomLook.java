package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class VenomLook {
    public static final int COLOR = 0xFFCF86FF;
    public static final int GLIMMER_COLOR = 0xFF8CD9FF;
    private static final float EDGE_SHARE = 0.5F;
    private static final double EDGE = 0.93D;
    private static final double PER_BLOCK = 0.62D;
    private static final double LIFT = 0.12D;

    private VenomLook() {
    }

    public static ParticleOptions particle(Entity source) {
        return ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, color(source));
    }

    public static int color(Entity source) {
        return GlimmerEchoes.isGlimmerEcho(source) ? GLIMMER_COLOR : COLOR;
    }

    public static void fill(Level level, Entity source, GroundMark area, boolean edgeOnly) {
        RandomSource random = level.getRandom();
        double size = Math.PI * area.first() * area.first();
        double wanted = size * PER_BLOCK * (edgeOnly ? EDGE_SHARE : 1.0D);
        int count = Mth.floor(wanted) + (random.nextDouble() < wanted % 1.0D ? 1 : 0);
        ParticleOptions particle = particle(source);
        for (int i = 0; i < count; i++) {
            boolean edge = edgeOnly || random.nextFloat() < EDGE_SHARE;
            double turn = random.nextDouble() * Math.PI * 2.0D;
            double radius = area.first() * (edge ? EDGE : Math.sqrt(random.nextDouble()) * 0.85D);
            double x = area.x() + Math.sin(turn) * radius;
            double z = area.z() + Math.cos(turn) * radius;
            double ground = GroundSurface.height(level, Mth.floor(x), Mth.floor(z), area.y());
            if (!Double.isNaN(ground)) {
                level.addParticle(particle, true, false, x, ground + LIFT, z, 0.0D, 0.02D + random.nextDouble() * 0.04D, 0.0D);
            }
        }
    }

    public static void ooze(Level level, Entity source, Vec3 at) {
        RandomSource random = level.getRandom();
        double turn = random.nextDouble() * Math.PI * 2.0D;
        double radius = 0.3D + random.nextDouble() * 0.7D;
        level.addParticle(particle(source), true, false, at.x + Math.sin(turn) * radius, at.y + 0.2D, at.z + Math.cos(turn) * radius, 0.0D, 0.06D, 0.0D);
    }
}
