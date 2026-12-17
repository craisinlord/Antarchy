package com.craisinlord.antarchy.content.entity.kraken;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

final class KrakenSpray {
    private static final double FULL = 0.99D;
    private static final float POOL_DRIP_CHANCE = 0.35F;
    private static final double DRIP_SPREAD = 0.7D;
    private static final int FEED_SPLASHES = 2;
    private static final float SPILL_CHANCE = 0.5F;
    private static final double BREAK_SPEED = 0.05D;
    private static final int BREAK_SPLASHES = 10;
    private static final int BREAK_DRIPS = 4;
    private static final double EMERGE_SPEED = 0.15D;
    private static final int MOST_SPLASHES = 8;
    private static final int RUNOFF = 3;
    private static final int SURFACE_SCAN = 16;
    private static final double SURFACE_DROP = 0.125D;

    private KrakenSpray() {
    }

    static void tick(KrakenEntity kraken, long now) {
        Level level = kraken.level();
        KrakenWater water = kraken.water();
        if (!water.isEmpty()) {
            feed(level, water, now);
            drip(level, water, now);
            breaks(level, kraken, water, now);
        }
        if (!kraken.isInvisible()) {
            emerge(level, kraken, water, now, EMERGE_SPEED);
        }
    }

    static void tickLimb(KrakenLimb limb, long now) {
        if (!limb.rising() || limb.isInvisible()) {
            return;
        }
        KrakenEntity owner = limb.owner();
        emerge(limb.level(), limb, owner == null ? null : owner.water(), now, BREAK_SPEED);
    }

    private static void feed(Level level, KrakenWater water, long now) {
        RandomSource random = level.getRandom();
        for (KrakenWater.Spout spout : water.spouts()) {
            if (spout.growth.fill(now) < FULL) {
                continue;
            }
            for (int i = 0; i < FEED_SPLASHES; i++) {
                double angle = random.nextDouble() * Mth.TWO_PI;
                double reach = KrakenWater.SPOUT_RADIUS * (0.8D + random.nextDouble() * 0.4D);
                level.addParticle(ParticleTypes.SPLASH, spout.x + Math.cos(angle) * reach, spout.bottom + 0.1D, spout.z + Math.sin(angle) * reach, 0.0D, 0.0D, 0.0D);
            }
            if (random.nextFloat() < SPILL_CHANCE) {
                double angle = random.nextDouble() * Mth.TWO_PI;
                double reach = KrakenWater.SPOUT_RADIUS * 1.1D;
                level.addParticle(ParticleTypes.FALLING_WATER, spout.x + Math.cos(angle) * reach, spout.top, spout.z + Math.sin(angle) * reach, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private static void drip(Level level, KrakenWater water, long now) {
        RandomSource random = level.getRandom();
        for (KrakenWater.Pool pool : water.pools()) {
            if (pool.fill(now) < FULL || random.nextFloat() >= POOL_DRIP_CHANCE) {
                continue;
            }
            double angle = random.nextDouble() * Mth.TWO_PI;
            double out = Math.sqrt(random.nextDouble()) * DRIP_SPREAD * pool.width;
            double x = pool.center.x + Math.cos(angle) * out;
            double z = pool.center.z + Math.sin(angle) * out;
            double underside = pool.surfaceBelow(x, z);
            if (!Double.isNaN(underside)) {
                level.addParticle(ParticleTypes.FALLING_WATER, x, underside - 0.05D, z, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private static void breaks(Level level, KrakenEntity kraken, KrakenWater water, long now) {
        for (Entity entity : level.getEntities(kraken, water.bounds(), entity -> entity instanceof LivingEntity && !(entity instanceof KrakenEntity))) {
            double before = entity.yo;
            double after = entity.getY();
            if (Math.abs(after - before) < BREAK_SPEED) {
                continue;
            }
            for (KrakenWater.Pool pool : water.pools()) {
                if (pool.fill(now) < FULL) {
                    continue;
                }
                double top = pool.surfaceAbove(entity.getX(), entity.getZ());
                if (Double.isNaN(top)) {
                    continue;
                }
                double underside = pool.surfaceBelow(entity.getX(), entity.getZ());
                if (crosses(before, after, top - SURFACE_DROP)) {
                    burst(level, entity, top - SURFACE_DROP, true);
                } else if (crosses(before, after, underside)) {
                    burst(level, entity, underside, false);
                }
            }
        }
    }

    private static boolean crosses(double before, double after, double surface) {
        return Math.min(before, after) < surface && surface <= Math.max(before, after);
    }

    private static void burst(Level level, Entity entity, double surface, boolean top) {
        RandomSource random = level.getRandom();
        double spread = Math.max(0.6D, entity.getBbWidth());
        ParticleOptions spray = top ? ParticleTypes.SPLASH : ParticleTypes.FALLING_WATER;
        for (int i = 0; i < BREAK_SPLASHES; i++) {
            level.addParticle(spray, entity.getX() + (random.nextDouble() - 0.5D) * spread * 2.0D, surface + (top ? 0.1D : -0.1D),
                    entity.getZ() + (random.nextDouble() - 0.5D) * spread * 2.0D, 0.0D, 0.0D, 0.0D);
        }
        if (top) {
            for (int i = 0; i < BREAK_DRIPS; i++) {
                level.addParticle(ParticleTypes.FALLING_WATER, entity.getX() + (random.nextDouble() - 0.5D) * spread, surface + 0.3D + random.nextDouble() * entity.getBbHeight(),
                        entity.getZ() + (random.nextDouble() - 0.5D) * spread, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private static void emerge(Level level, Entity entity, @Nullable KrakenWater water, long now, double threshold) {
        double rise = entity.getY() - entity.yo;
        if (Math.abs(rise) < threshold) {
            return;
        }
        AABB box = entity.getBoundingBox();
        double surface = surface(level, water, entity.getX(), entity.getZ(), box.minY, box.maxY, now);
        if (Double.isNaN(surface)) {
            return;
        }
        RandomSource random = level.getRandom();
        double halfX = box.getXsize() * 0.5D;
        double halfZ = box.getZsize() * 0.5D;
        int splashes = Math.min(MOST_SPLASHES, 2 + (int) (Math.abs(rise) * 4.0D));
        for (int i = 0; i < splashes; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            level.addParticle(ParticleTypes.SPLASH, entity.getX() + Math.cos(angle) * halfX * 1.1D, surface + 0.1D, entity.getZ() + Math.sin(angle) * halfZ * 1.1D, 0.0D, 0.0D, 0.0D);
        }
        if (rise <= 0.0D) {
            return;
        }
        double above = box.maxY - surface;
        if (above <= 0.5D) {
            return;
        }
        for (int i = 0; i < RUNOFF; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            level.addParticle(ParticleTypes.FALLING_WATER, entity.getX() + Math.cos(angle) * halfX, surface + 0.5D + random.nextDouble() * (above - 0.5D),
                    entity.getZ() + Math.sin(angle) * halfZ, 0.0D, 0.0D, 0.0D);
        }
    }

    private static double surface(Level level, @Nullable KrakenWater water, double x, double z, double minY, double maxY, long now) {
        if (water != null) {
            for (KrakenWater.Pool pool : water.pools()) {
                if (pool.fill(now) < FULL) {
                    continue;
                }
                double top = pool.surfaceAbove(x, z) - SURFACE_DROP;
                if (top >= minY && top <= maxY) {
                    return top;
                }
            }
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(maxY) + 1, Mth.floor(z));
        int lowest = Math.max(Mth.floor(minY), pos.getY() - SURFACE_SCAN);
        for (; pos.getY() >= lowest; pos.move(0, -1, 0)) {
            if (!level.isLoaded(pos)) {
                return Double.NaN;
            }
            FluidState fluid = level.getFluidState(pos);
            if (fluid.is(FluidTags.WATER)) {
                double top = pos.getY() + fluid.getHeight(level, pos);
                return top <= maxY ? top : Double.NaN;
            }
        }
        return Double.NaN;
    }
}
