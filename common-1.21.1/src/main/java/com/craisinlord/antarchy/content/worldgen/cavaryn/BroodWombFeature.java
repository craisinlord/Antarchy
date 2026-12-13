package com.craisinlord.antarchy.content.worldgen.cavaryn;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.block.AntennaeBlock;
import com.craisinlord.antarchy.content.block.BroodNerveBlock;
import com.craisinlord.antarchy.content.block.BroodWombBlock;
import com.craisinlord.antarchy.content.block.TallAntennaeBlock;
import com.craisinlord.antarchy.content.block.VilliBlock;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.fossil.FossilPools;
import com.craisinlord.antarchy.content.fossil.FossilRarity;
import com.craisinlord.antarchy.content.fossil.FossilType;
import com.mojang.serialization.Codec;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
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
    private static final ResourceLocation ANTENNAE_ID = Antarchy.id("antennae");
    private static final ResourceLocation TALL_ANTENNAE_ID = Antarchy.id("tall_antennae");
    private static final ResourceLocation NERVE_ID = Antarchy.id("brood_nerve");
    private static final int NERVE_REACH = 8;
    private static final int NERVE_LENGTH = 12;
    private static final int ATTEMPTS = 32;
    private static final int PAD_RADIUS = 3;
    private static final float PREGROWN_CHANCE = 0.5F;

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
                this.placeAntennae(level, random, center);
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
        for (BlockPos spot : spots) {
            level.setBlock(spot, womb.defaultBlockState(), 2);
            level.setBlock(spot.above(), womb.defaultBlockState().setValue(BroodWombBlock.HALF, DoubleBlockHalf.UPPER), 2);
            if (random.nextFloat() < PREGROWN_CHANCE && level.getBlockEntity(spot) instanceof BroodWombBlockEntity entity) {
                EntityType<?> hatchling = randomNative(random);
                if (hatchling != null) {
                    FossilType fossil = FossilPools.classify(hatchling, null);
                    entity.setPregrownMob(fossil == null ? FossilType.CLAW : fossil, FossilRarity.rollFossil(random),
                            BuiltInRegistries.ENTITY_TYPE.getKey(hatchling),
                            (int) (BroodWombBlockEntity.REQUIRED_PROGRESS * (0.15F + random.nextFloat() * 0.7F)),
                            3 + random.nextInt(6));
                }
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

    private void placeAntennae(WorldGenLevel level, RandomSource random, BlockPos center) {
        Block single = BuiltInRegistries.BLOCK.getOptional(ANTENNAE_ID).orElse(null);
        Block tall = BuiltInRegistries.BLOCK.getOptional(TALL_ANTENNAE_ID).orElse(null);
        if (!(single instanceof AntennaeBlock)) {
            return;
        }
        int wanted = 2 + random.nextInt(3);
        int placed = 0;
        for (int tries = 0; tries < 16 && placed < wanted; tries++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = PAD_RADIUS + random.nextDouble() * 1.5D;
            BlockPos spot = center.offset((int) Math.round(Math.cos(angle) * distance), 0, (int) Math.round(Math.sin(angle) * distance));
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos at = spot.above(dy);
                if (!level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) {
                    continue;
                }
                BlockState base = single.defaultBlockState().setValue(AntennaeBlock.FACING, Direction.UP);
                if (!base.canSurvive(level, at)) {
                    continue;
                }
                if (tall instanceof TallAntennaeBlock && random.nextBoolean() && level.getBlockState(at.above(2)).isAir()) {
                    BlockState lower = tall.defaultBlockState().setValue(AntennaeBlock.FACING, Direction.UP).setValue(TallAntennaeBlock.HALF, DoubleBlockHalf.LOWER);
                    level.setBlock(at, lower, 2);
                    level.setBlock(at.above(), lower.setValue(TallAntennaeBlock.HALF, DoubleBlockHalf.UPPER), 2);
                } else {
                    level.setBlock(at, base, 2);
                }
                this.layNerve(level, at);
                placed++;
                break;
            }
        }
    }

    /**
     * Lays a Brood Nerve along the floor from the antenna to the nearest womb, so the antenna reports to it
     * (see NervePulses). Steps up or down one block at most. If no path is found, the antenna stays without a nerve.
     */
    private void layNerve(WorldGenLevel level, BlockPos antenna) {
        Block nerve = BuiltInRegistries.BLOCK.getOptional(NERVE_ID).orElse(null);
        if (!(nerve instanceof BroodNerveBlock)) {
            return;
        }
        Map<BlockPos, BlockPos> parent = new HashMap<>();
        Map<BlockPos, Integer> depth = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos start = antenna.relative(side);
            if (nerveCell(level, start)) {
                parent.put(start, null);
                depth.put(start, 1);
                queue.add(start);
            }
        }
        BlockPos goal = null;
        while (!queue.isEmpty() && goal == null) {
            BlockPos at = queue.removeFirst();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(at.relative(side)).getBlock() instanceof BroodWombBlock) {
                    goal = at;
                    break;
                }
            }
            if (goal != null || depth.get(at) >= NERVE_LENGTH) {
                continue;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos beside = at.relative(side);
                for (int dy : new int[] {0, 1, -1}) {
                    BlockPos next = beside.above(dy);
                    if (parent.containsKey(next) || Math.abs(next.getX() - antenna.getX()) > NERVE_REACH
                            || Math.abs(next.getZ() - antenna.getZ()) > NERVE_REACH || !nerveCell(level, next)) {
                        continue;
                    }
                    if (dy == -1 && !level.getBlockState(beside).isAir()) {
                        continue;
                    }
                    if (dy == 1 && !level.getBlockState(at.above()).isAir()) {
                        continue;
                    }
                    parent.put(next, at);
                    depth.put(next, depth.get(at) + 1);
                    queue.add(next);
                    break;
                }
            }
        }
        if (goal == null) {
            return;
        }
        List<BlockPos> path = new ArrayList<>();
        for (BlockPos at = goal; at != null; at = parent.get(at)) {
            path.add(at);
            level.setBlock(at, nerve.defaultBlockState(), 2);
        }
        for (BlockPos at : path) {
            level.setBlock(at, BroodNerveBlock.connections(level, at, level.getBlockState(at)), 2);
        }
    }

    private static boolean nerveCell(WorldGenLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(pos).isAir() && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    private static boolean roomForWomb(WorldGenLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.above(2)).isAir()) {
            return false;
        }
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    private static EntityType<?> randomNative(RandomSource random) {
        HolderSet.Named<EntityType<?>> natives = BuiltInRegistries.ENTITY_TYPE.getTag(AntarchyTags.Entities.BROOD_WOMB_NATIVES).orElse(null);
        if (natives == null || natives.size() == 0) {
            return null;
        }
        Holder<EntityType<?>> holder = natives.get(random.nextInt(natives.size()));
        return holder.value();
    }
}
