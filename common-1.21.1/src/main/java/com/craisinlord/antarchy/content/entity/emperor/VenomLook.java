package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.boss.ground.GroundSurface;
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

    public static void fill(Level level, Entity source, GroundMark area) {
        RandomSource random = level.random;
        boolean lane = area.shape() == GroundMark.Shape.LANE;
        double size = lane ? area.first() * 2.0D * area.second() : Math.PI * area.first() * area.first();
        double wanted = size * PER_BLOCK;
        int count = Mth.floor(wanted) + (random.nextDouble() < wanted % 1.0D ? 1 : 0);
        double sin = Math.sin(area.angle());
        double cos = Math.cos(area.angle());
        ParticleOptions particle = particle(source);
        for (int i = 0; i < count; i++) {
            boolean edge = random.nextFloat() < EDGE_SHARE;
            double x;
            double z;
            if (lane) {
                double along = random.nextDouble() * area.second();
                double across = area.first() * (edge ? random.nextBoolean() ? EDGE : -EDGE : (random.nextDouble() * 2.0D - 1.0D) * 0.8D);
                x = area.x() + sin * along + cos * across;
                z = area.z() + cos * along - sin * across;
            } else {
                double turn = random.nextDouble() * Math.PI * 2.0D;
                double radius = area.first() * (edge ? EDGE : Math.sqrt(random.nextDouble()) * 0.85D);
                x = area.x() + Math.sin(turn) * radius;
                z = area.z() + Math.cos(turn) * radius;
            }
            double ground = GroundSurface.height(level, Mth.floor(x), Mth.floor(z), area.y());
            if (!Double.isNaN(ground)) {
                level.addParticle(particle, true, x, ground + LIFT, z, 0.0D, 0.02D + random.nextDouble() * 0.04D, 0.0D);
            }
        }
    }

    public static void wrap(Level level, Entity source, Entity victim) {
        RandomSource random = level.random;
        for (int i = 0; i < 2; i++) {
            double turn = random.nextDouble() * Math.PI * 2.0D;
            level.addParticle(particle(source), true, victim.getX() + Math.sin(turn) * 0.6D, victim.getY() + random.nextDouble() * victim.getBbHeight(),
                    victim.getZ() + Math.cos(turn) * 0.6D, 0.0D, 0.05D, 0.0D);
        }
    }

    public static void ooze(Level level, Entity source, Vec3 at) {
        RandomSource random = level.random;
        double turn = random.nextDouble() * Math.PI * 2.0D;
        double radius = 0.3D + random.nextDouble() * 0.7D;
        level.addParticle(particle(source), true, at.x + Math.sin(turn) * radius, at.y + 0.2D, at.z + Math.cos(turn) * radius, 0.0D, 0.06D, 0.0D);
    }
}
