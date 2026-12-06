package com.craisinlord.antarchy.content.worldgen.cavaryn;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.AntennaeBlock;
import com.craisinlord.antarchy.content.block.TallAntennaeBlock;
import com.mojang.serialization.Codec;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class CavarynAntennaeFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceLocation ANTENNAE_ID = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "antennae");
    private static final ResourceLocation TALL_ANTENNAE_ID = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "tall_antennae");
    private static final int ATTEMPTS = 12;
    private static final int BROOD_RADIUS = 4;
    private static final CavarynBlockSet BROOD = new CavarynBlockSet(Set.of(
            ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "chitin_block"),
            ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "chitin_spike"),
            ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "brood_womb"),
            ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "termite_nest")
    ));

    public CavarynAntennaeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        Block antennae = BuiltInRegistries.BLOCK.getOptional(ANTENNAE_ID).orElse(null);
        if (!(antennae instanceof AntennaeBlock)) {
            return false;
        }
        Block tallAntennae = BuiltInRegistries.BLOCK.getOptional(TALL_ANTENNAE_ID).orElse(null);
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            int x = (origin.getX() & ~15) + random.nextInt(16);
            int z = (origin.getZ() & ~15) + random.nextInt(16);
            int startY = origin.getY() + random.nextInt(24) - 12;
            Direction facing = random.nextInt(4) == 0 ? Direction.DOWN : Direction.UP;
            for (int step = 0; step < 20; step++) {
                int y = facing == Direction.UP ? startY - step : startY + step;
                if (y <= level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 2) {
                    break;
                }
                pos.set(x, y, z);
                if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.relative(facing)).isAir()) {
                    continue;
                }
                if (!nearBrood(level, pos)) {
                    break;
                }
                BlockPos tip = pos.relative(facing, 2);
                if (tallAntennae instanceof TallAntennaeBlock && random.nextInt(5) < 2 && level.getBlockState(tip).isAir()) {
                    BlockState base = tallAntennae.defaultBlockState().setValue(AntennaeBlock.FACING, facing).setValue(TallAntennaeBlock.HALF, DoubleBlockHalf.LOWER);
                    if (base.canSurvive(level, pos)) {
                        level.setBlock(pos, base, 2);
                        level.setBlock(pos.relative(facing), base.setValue(TallAntennaeBlock.HALF, DoubleBlockHalf.UPPER), 2);
                        placed = true;
                    }
                    break;
                }
                BlockState state = antennae.defaultBlockState().setValue(AntennaeBlock.FACING, facing);
                if (state.canSurvive(level, pos)) {
                    level.setBlock(pos, state, 2);
                    placed = true;
                }
                break;
            }
        }
        return placed;
    }

    private static boolean nearBrood(WorldGenLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -BROOD_RADIUS; dx <= BROOD_RADIUS; dx++) {
            for (int dy = -BROOD_RADIUS; dy <= BROOD_RADIUS; dy++) {
                for (int dz = -BROOD_RADIUS; dz <= BROOD_RADIUS; dz++) {
                    cursor.setWithOffset(pos, dx, dy, dz);
                    if (BROOD.contains(level.getBlockState(cursor))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
