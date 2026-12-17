package com.craisinlord.antarchy.content.worldgen.cavaryn;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.block.BroodWombBlock;
import com.craisinlord.antarchy.content.block.VilliBlock;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.brood.BroodEncounterProfile;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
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

public final class BroodWombFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceLocation WOMB_ID = Antarchy.id("brood_womb");
    private static final ResourceLocation CHITIN_ID = Antarchy.id("chitin_block");
    private static final ResourceLocation VILLI_ID = Antarchy.id("villi");
    private static final int ATTEMPTS = 32;
    private static final int PAD_RADIUS = 3;

    public BroodWombFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        Block womb = BuiltInRegistries.BLOCK.getOptional(WOMB_ID).orElse(null);
        Block chitin = BuiltInRegistries.BLOCK.getOptional(CHITIN_ID).orElse(null);
        if (!(womb instanceof BroodWombBlock) || chitin == null) {
            return false;
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            int x = (origin.getX() & ~15) + 4 + random.nextInt(8);
            int z = (origin.getZ() & ~15) + 4 + random.nextInt(8);
            int startY = origin.getY() + random.nextInt(24) - 12;
            for (int y = startY; y > startY - 20 && y > level.getMinBuildHeight() + 1; y--) {
                pos.set(x, y, z);
                if (!roomForWomb(level, pos)) {
                    continue;
                }
                BlockPos center = pos.immutable();
                this.layPad(level, random, center, chitin);
                List<BlockPos> wombs = this.placeNursery(level, random, center, womb, chitin);
                this.placeVilli(level, random, wombs);
                return true;
            }
        }
        return false;
    }

    private void layPad(WorldGenLevel level, RandomSource random, BlockPos center, Block chitin) {
        BlockPos.MutableBlockPos floor = new BlockPos.MutableBlockPos();
        for (int dx = -PAD_RADIUS; dx <= PAD_RADIUS; dx++) {
            for (int dz = -PAD_RADIUS; dz <= PAD_RADIUS; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > PAD_RADIUS + 0.3D || (distance > PAD_RADIUS - 1.0D && random.nextFloat() < 0.5F)) {
                    continue;
                }
                for (int dy = 1; dy >= -2; dy--) {
                    floor.set(center.getX() + dx, center.getY() - 1 + dy, center.getZ() + dz);
                    BlockState state = level.getBlockState(floor);
                    if (state.isFaceSturdy(level, floor, Direction.UP) && level.getBlockState(floor.above()).isAir()) {
                        level.setBlock(floor, chitin.defaultBlockState(), 2);
                        break;
                    }
                }
            }
        }
    }

    private List<BlockPos> placeNursery(WorldGenLevel level, RandomSource random, BlockPos center, Block womb, Block chitin) {
        List<BlockPos> spots = new ArrayList<>();
        spots.add(center);
        int wanted = 2 + random.nextInt(3);
        for (int tries = 0; tries < 24 && spots.size() < wanted; tries++) {
            BlockPos candidate = center.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            if (spots.contains(candidate) || !roomForWomb(level, candidate) || !level.getBlockState(candidate.below()).is(chitin)) {
                continue;
            }
            boolean crowded = false;
            for (BlockPos spot : spots) {
                if (spot.distManhattan(candidate) < 2) {
                    crowded = true;
                    break;
                }
            }
            if (!crowded) {
                spots.add(candidate);
            }
        }
        List<ResourceLocation> natives = natives();
        for (BlockPos spot : spots) {
            level.setBlock(spot, womb.defaultBlockState(), 2);
            level.setBlock(spot.above(), womb.defaultBlockState().setValue(BroodWombBlock.HALF, DoubleBlockHalf.UPPER), 2);
            if (!natives.isEmpty() && level.getBlockEntity(spot) instanceof BroodWombBlockEntity entity) {
                entity.arm(BroodEncounterProfile.wild(natives, random));
            }
        }
        return spots;
    }

    private void placeVilli(WorldGenLevel level, RandomSource random, List<BlockPos> wombs) {
        Block villi = BuiltInRegistries.BLOCK.getOptional(VILLI_ID).orElse(null);
        if (!(villi instanceof VilliBlock)) {
            return;
        }
        for (BlockPos womb : wombs) {
            List<Direction> sides = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
            int lanes = 1 + random.nextInt(2);
            for (int lane = 0; lane < lanes && !sides.isEmpty(); lane++) {
                Direction side = sides.remove(random.nextInt(sides.size()));
                int length = 2 + random.nextInt(3);
                for (int step = 1; step <= length; step++) {
                    BlockPos spot = womb.relative(side, step);
                    BlockPos below = spot.below();
                    if (!level.getBlockState(spot).isAir() || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                        break;
                    }
                    level.setBlock(spot, villi.defaultBlockState().setValue(VilliBlock.FACING, side.getOpposite()), 2);
                }
            }
        }
    }

    
    private static boolean roomForWomb(WorldGenLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.above(2)).isAir()) {
            return false;
        }
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    private static List<ResourceLocation> natives() {
        return BuiltInRegistries.ENTITY_TYPE.stream()
                .filter(type -> type.builtInRegistryHolder().is(AntarchyTags.Entities.BROOD_WOMB_NATIVES))
                .map(BuiltInRegistries.ENTITY_TYPE::getKey)
                .toList();
    }
}
