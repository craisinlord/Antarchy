package com.craisinlord.antarchy.content.worldgen.cavaryn;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.SpiracleBlock;
import com.craisinlord.antarchy.content.block.VilliBlock;
import com.craisinlord.antarchy.content.fluid.BileLiquidBlock;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public final class CavarynGutFixturesFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceLocation VILLI_ID = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "villi");
    private static final ResourceLocation SPIRACLE_ID = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "spiracle");
    private static final ResourceLocation BIOMITE_ID = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "biomite");
    private static final ResourceLocation TURF_ID = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "biomite_turf");
    private static final int BILE_SEARCH = 10;
    private static final int SPIRACLE_ODDS = 160;
    private static final double VILLI_COVERAGE = 0.55D;

    public CavarynGutFixturesFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        NormalNoise noise = level.getLevel().getChunkSource().randomState().getOrCreateNoise(CavarynBiowartGutDressingFeature.GUT_NOISE);
        CavarynCavityGrid grid = CavarynCavityGrid.forSalt(CavarynWormBoreFunction.saltFor(
                noise.getValue(1234.567D, 89.123D, -456.789D),
                noise.getValue(-987.654D, 12.345D, 654.321D)
        ));
        Block villi = block(VILLI_ID);
        Block spiracle = block(SPIRACLE_ID);
        Block biomite = block(BIOMITE_ID);
        Block turf = block(TURF_ID);
        if (grid == null || villi == null || spiracle == null || biomite == null || turf == null) {
            return false;
        }
        int originX = context.origin().getX() & ~15;
        int originZ = context.origin().getZ() & ~15;
        if (!grid.hasCandidates(originX, originZ)) {
            return false;
        }
        int minBuild = level.getMinBuildHeight() + 6;
        int maxBuild = level.getMaxBuildHeight() - 8;
        long seed = level.getSeed();
        Map<Long, Direction> cellFlow = new HashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;

        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = originX + dx;
                int z = originZ + dz;
                int[] range = grid.verticalRange(x, z);
                if (range == null) {
                    continue;
                }
                int minY = Math.max(minBuild, range[0] - 2);
                int maxY = Math.min(maxBuild, range[1] + 2);
                for (int y = minY; y <= maxY; y++) {
                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(turf)) {
                        BlockPos above = pos.above();
                        if (!level.getBlockState(above).isAir()) {
                            continue;
                        }
                        if (hash(seed, x, y, z) % (SPIRACLE_ODDS * 2L) == 1L) {
                            level.setBlock(pos, spiracle.defaultBlockState().setValue(SpiracleBlock.FACING, Direction.UP), 2);
                            placed = true;
                        } else if (coverage(seed, x, z) < VILLI_COVERAGE) {
                            Direction flow = cellFlow.computeIfAbsent(cellKey(x, y, z), key -> flowToward(level, above, seed));
                            level.setBlock(above, villi.defaultBlockState().setValue(VilliBlock.FACING, flow), 2);
                            placed = true;
                        }
                    } else if (state.is(biomite) && hash(seed, x, y, z) % SPIRACLE_ODDS == 0) {
                        Direction open = openSide(level, pos);
                        if (open != null) {
                            level.setBlock(pos, spiracle.defaultBlockState().setValue(SpiracleBlock.FACING, open), 2);
                            placed = true;
                        }
                    }
                }
            }
        }
        return placed;
    }

    private static Direction openSide(WorldGenLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (direction == Direction.DOWN) {
                continue;
            }
            if (level.getBlockState(pos.relative(direction)).isAir()) {
                return direction;
            }
        }
        return null;
    }

    private static Direction flowToward(WorldGenLevel level, BlockPos start, long seed) {
        Direction best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int step = 1; step <= BILE_SEARCH && step < bestDistance; step++) {
                BlockPos probe = start.relative(direction, step);
                if (BileLiquidBlock.isBile(level.getFluidState(probe)) || BileLiquidBlock.isBile(level.getFluidState(probe.below()))) {
                    best = direction;
                    bestDistance = step;
                    break;
                }
            }
        }
        if (best != null) {
            return best;
        }
        return Direction.from2DDataValue(Math.floorMod(hash(seed, start.getX() >> 3, 0, start.getZ() >> 3), 4));
    }

    private static double coverage(long seed, int x, int z) {
        double fx = x / 6.0D;
        double fz = z / 6.0D;
        int x0 = Mth.floor(fx);
        int z0 = Mth.floor(fz);
        double tx = smooth(fx - x0);
        double tz = smooth(fz - z0);
        double a = unit(seed, x0, z0);
        double b = unit(seed, x0 + 1, z0);
        double c = unit(seed, x0, z0 + 1);
        double d = unit(seed, x0 + 1, z0 + 1);
        return Mth.lerp(tz, Mth.lerp(tx, a, b), Mth.lerp(tx, c, d));
    }

    private static double smooth(double t) {
        return t * t * (3.0D - 2.0D * t);
    }

    private static double unit(long seed, int x, int z) {
        return (hash(seed, x, 7, z) & 0xFFFFL) / 65535.0D;
    }

    private static long cellKey(int x, int y, int z) {
        return BlockPos.asLong(x >> 2, y >> 2, z >> 2);
    }

    private static long hash(long seed, int x, int y, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return h & Long.MAX_VALUE;
    }

    private static Block block(ResourceLocation id) {
        return BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
    }
}
