package com.craisinlord.antarchy.content.worldgen.elythia;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.block.ElythiaPalette;
import com.craisinlord.antarchy.content.block.OuranwoodLeavesBlock;
import com.craisinlord.antarchy.content.block.OuranwoodSquirrelNestBlock;
import com.craisinlord.antarchy.content.block.WaspNestBlock;
import com.craisinlord.antarchy.content.entity.flying_squirrel.FlyingSquirrelEntity;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.Reference2BooleanOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import org.jetbrains.annotations.Nullable;

public class OuranwoodTreeFeature implements Feature {
    public static final MapCodec<OuranwoodTreeFeature> LARGE_CODEC = createCodec(Variant.LARGE);

    public static final MapCodec<OuranwoodTreeFeature> MEDIUM_CODEC = createCodec(Variant.MEDIUM);

    public static final MapCodec<OuranwoodTreeFeature> YOUNG_CODEC = createCodec(Variant.YOUNG);

    protected OuranwoodTreeFeature(OuranwoodTreeConfiguration config, Variant variant) {
        this.config = config;
        this.variant = variant;
    }

    private static MapCodec<OuranwoodTreeFeature> createCodec(Variant variant) {
        return OuranwoodTreeConfiguration.CODEC.xmap(config -> new OuranwoodTreeFeature(config, variant), OuranwoodTreeFeature::config);
    }

    public OuranwoodTreeConfiguration config() {
        return this.config;
    }

    public MapCodec<? extends OuranwoodTreeFeature> codec() {
        return switch (this.variant) {
            case LARGE -> LARGE_CODEC;
            case MEDIUM -> MEDIUM_CODEC;
            case YOUNG -> YOUNG_CODEC;
            case COCOON -> OuranwoodCocoonTreeFeature.CODEC;
        };
    }

    private final OuranwoodTreeConfiguration config;

    private final Variant variant;

    protected enum Variant {
        LARGE,
        MEDIUM,
        YOUNG,
        COCOON
    }
    private static final ThreadLocal<TreePlacement> ACTIVE_PLACEMENT = new ThreadLocal<>();
    private static final Direction[] LEAF_DIRECTIONS = Direction.values();
    private static final short NO_LEAF_DISTANCE = -1;
    protected static final int MAX_FOOTING_DROP = 8;
    protected static final int FOOTING_SHIFT = 4;
    protected static final int SHOULDER_MAX_FILL = 4;
    protected static final int BASE_SUPPORT_DEPTH = MAX_FOOTING_DROP + 2;
    protected static final int ROOT_MIN_COUNT = 5;
    protected static final int ROOT_EXTRA_COUNT = 2;
    protected static final int ROOT_MAX_LENGTH = 12;
    protected static final int ROOT_STEP_DROP = 2;
    protected static final int ROOT_MAX_DROP = 14;
    protected static final int ROOT_SCAN_DEPTH = 16;
    protected static final int NO_GROUND = Integer.MIN_VALUE;

    private static final class TreePlacement {
        private final LongLinkedOpenHashSet logPositions = new LongLinkedOpenHashSet();
        private final LongLinkedOpenHashSet leafPositions = new LongLinkedOpenHashSet();
        private final BlockTagCache logs = new BlockTagCache(BlockTags.LOGS);
        private final BlockTagCache leaves = new BlockTagCache(BlockTags.LEAVES);
        private Long2ObjectOpenHashMap<BlockState> pendingLeaves;
    }

    private static final class RegionLeafWriter {
        private static final int CHUNK_RADIUS = 1;
        private static final int CHUNK_SPAN = CHUNK_RADIUS * 2 + 1;

        private final WorldGenRegion region;
        private final ServerLevel serverLevel;
        private final int centerX;
        private final int centerZ;
        private final ChunkAccess[] chunks = new ChunkAccess[CHUNK_SPAN * CHUNK_SPAN];
        private BlockState lastState;
        private boolean lastStatePlain;

        private RegionLeafWriter(WorldGenRegion region) {
            this.region = region;
            this.serverLevel = region.getLevel();
            this.centerX = region.getCenter().x();
            this.centerZ = region.getCenter().z();
        }

        private void write(BlockPos pos, BlockState state) {
            if (state != this.lastState) {
                this.lastState = state;
                this.lastStatePlain = !state.hasBlockEntity() && !PoiTypes.hasPoi(state);
            }
            ChunkAccess chunk = this.lastStatePlain && state.getPostProcessPos(this.region, pos) == null ? this.chunkAt(pos) : null;
            if (chunk == null) {
                this.region.setBlock(pos, state, Block.UPDATE_ALL);
                return;
            }
            if (!this.region.ensureCanWrite(pos)) {
                return;
            }
            BlockState previous = chunk.setBlockState(pos, state, Block.UPDATE_ALL);
            if (previous != null && !previous.isAir()) {
                this.serverLevel.updatePOIOnBlockStateChange(pos, previous, state);
                if (previous.hasBlockEntity()) {
                    chunk.removeBlockEntity(pos);
                }
            }
        }

        @Nullable
        private ChunkAccess chunkAt(BlockPos pos) {
            int chunkX = SectionPos.blockToSectionCoord(pos.getX());
            int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
            int offsetX = chunkX - this.centerX + CHUNK_RADIUS;
            int offsetZ = chunkZ - this.centerZ + CHUNK_RADIUS;
            if (offsetX < 0 || offsetX >= CHUNK_SPAN || offsetZ < 0 || offsetZ >= CHUNK_SPAN) {
                return null;
            }
            int index = offsetX * CHUNK_SPAN + offsetZ;
            ChunkAccess chunk = this.chunks[index];
            if (chunk == null) {
                chunk = this.region.getChunk(chunkX, chunkZ);
                this.chunks[index] = chunk;
            }
            return chunk;
        }
    }

    private static final class BlockTagCache {
        private final TagKey<Block> tag;
        private final Reference2BooleanOpenHashMap<Block> results = new Reference2BooleanOpenHashMap<>();

        private BlockTagCache(TagKey<Block> tag) {
            this.tag = tag;
        }

        private boolean matches(BlockState state) {
            Block block = state.getBlock();
            if (this.results.containsKey(block)) {
                return this.results.getBoolean(block);
            }
            boolean result = state.is(this.tag);
            this.results.put(block, result);
            return result;
        }
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        OuranwoodTreeConfiguration config = this.config();

        TreePlacement placement = new TreePlacement();
        ACTIVE_PLACEMENT.set(placement);
        try {
            if (!canGrowOn(level, origin.below())) {
                return false;
            }

        int height = config.height().sample(random);
        int trunkRadius = config.trunkRadius().sample(random);
        int canopyRadius = config.canopyRadius().sample(random);
        int canopyDepth = Math.min(config.canopyDepth().sample(random), height / 2);
        int buttressHeight = config.buttressHeight().sample(random);

        if (!config.juvenile()) {
            BlockPos footing = this.findFooting(level, origin, trunkRadius);
            if (footing == null) {
                return false;
            }
            origin = footing;
        }

        if (origin.getY() + height + canopyDepth + 4 >= (level.getMaxY() + 1)) {
            return false;
        }

        if (!config.juvenile()) {
            this.placeButtresses(level, origin, config, random, trunkRadius, buttressHeight);
            this.stabilizeBase(level, origin, config, random, trunkRadius + 1);
        }

        this.placeTrunk(level, origin, config, random, trunkRadius, height);
        this.placeWaspNest(level, origin, config, random, trunkRadius, height);
        this.placeBaseTrunkVines(level, origin, config, random, trunkRadius, height);
        if (!config.juvenile()) {
            this.adaptAndRefreshTerrain(level, origin, random, trunkRadius);
            this.placeCliffRoots(level, origin, config, random, trunkRadius);
        }
        BlockPos canopyCenter = this.resolveCanopyCenter(origin, height, canopyDepth);
        BlockPos crownCenter = canopyCenter.above(canopyDepth / 3);
        int branchThickness = !config.juvenile() && trunkRadius >= 3 ? 2 : 1;
        if (level instanceof WorldGenRegion) {
            placement.pendingLeaves = new Long2ObjectOpenHashMap<>();
        }
        this.placeUpperBranches(level, origin, canopyCenter, config, random, height, canopyRadius, branchThickness);
        this.placeCanopyScaffolding(level, canopyCenter, config, random, canopyRadius, branchThickness);
        this.placeCanopy(level, canopyCenter, config, random, canopyRadius, canopyDepth);
        this.placeMidCanopy(level, origin, config, random, canopyRadius, height, trunkRadius, branchThickness);
        this.placeTopCrown(level, crownCenter, config, random, canopyRadius, random.nextInt(4));
        this.placeHiddenCanopySupports(level, canopyCenter, crownCenter, config, random, canopyRadius, canopyDepth);
        this.coverExposedBranchSides(level, origin, canopyCenter, config, random, trunkRadius, canopyRadius, canopyDepth, height);
        this.pruneExposedTopLogs(level, origin, canopyCenter, config, random, trunkRadius, canopyRadius, canopyDepth, height);
        this.updateLeafDistances(level, origin, height, canopyRadius, canopyDepth);
        this.flushPendingLeaves(level, placement);
        this.placeHangingAcorns(level, canopyCenter, config, random, canopyRadius, canopyDepth);
        this.placeTrunkVines(level, origin, config, random, trunkRadius, height);
        this.placeVinesAndGlowBerries(level, canopyCenter, config, random, canopyRadius, canopyDepth, height);
        this.placeFlyingSquirrelNest(level, origin, config, random, trunkRadius, height);
        this.placeCaterpillarChrysalis(level, origin, config, random, canopyCenter, canopyRadius, canopyDepth);
        this.afterTreePlaced(level, origin, config, random);
            return true;
        } finally {
            ACTIVE_PLACEMENT.remove();
        }
    }

    protected void afterTreePlaced(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random) {
    }

    @Nullable
    protected BlockPos findFooting(WorldGenLevel level, BlockPos origin, int trunkRadius) {
        if (this.footingDrop(level, origin, trunkRadius) < SHOULDER_MAX_FILL) {
            return origin;
        }

        int chunkX = SectionPos.blockToSectionCoord(origin.getX());
        int chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
        BlockPos best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int dx = -FOOTING_SHIFT; dx <= FOOTING_SHIFT; dx += 2) {
            for (int dz = -FOOTING_SHIFT; dz <= FOOTING_SHIFT; dz += 2) {
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                if (SectionPos.blockToSectionCoord(x) != chunkX || SectionPos.blockToSectionCoord(z) != chunkZ) {
                    continue;
                }

                BlockPos candidate = dx == 0 && dz == 0
                        ? origin
                        : new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
                if (!isFootingGround(level, candidate.below())) {
                    continue;
                }

                int drop = this.footingDrop(level, candidate, trunkRadius);
                if (drop > MAX_FOOTING_DROP) {
                    continue;
                }

                int score = drop * 4 + Math.abs(dx) + Math.abs(dz);
                if (score < bestScore) {
                    bestScore = score;
                    best = candidate;
                }
            }
        }
        return best;
    }

    protected int footingDrop(WorldGenLevel level, BlockPos origin, int trunkRadius) {
        int baseY = origin.getY() - 1;
        int lowest = baseY;
        int reach = trunkRadius + 2;
        int reachSq = reach * reach;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (x * x + z * z > reachSq) {
                    continue;
                }
                int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + x, origin.getZ() + z) - 1;
                lowest = Math.min(lowest, top);
            }
        }
        return baseY - lowest;
    }

    protected static boolean isFootingGround(WorldGenLevel level, BlockPos pos) {
        BlockState state = readState(level, pos);
        return canGrowOn(level, pos) && !(state.getBlock() instanceof LeavesBlock) && !state.is(BlockTags.LOGS);
    }

    protected void placeCliffRoots(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, int trunkRadius) {
        int count = ROOT_MIN_COUNT + random.nextInt(ROOT_EXTRA_COUNT + 1);
        float offset = random.nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < count; i++) {
            float angle = offset + i * Mth.TWO_PI / count + (random.nextFloat() - 0.5F) * 0.6F;
            this.placeCliffRoot(level, origin, config, random, trunkRadius, angle);
        }
    }

    protected void placeCliffRoot(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, int trunkRadius, float angle) {
        double dirX = Mth.cos(angle);
        double dirZ = Mth.sin(angle);
        Direction.Axis horizontalAxis = Math.abs(dirX) >= Math.abs(dirZ) ? Direction.Axis.X : Direction.Axis.Z;
        int probeX = origin.getX() + Mth.floor(dirX * (trunkRadius + 4) + 0.5D);
        int probeZ = origin.getZ() + Mth.floor(dirZ * (trunkRadius + 4) + 0.5D);
        int probeGround = this.rootGroundY(level, probeX, origin.getY() + 1, probeZ);
        if (probeGround != NO_GROUND && probeGround >= origin.getY() - 2) {
            return;
        }

        int y = origin.getY();
        boolean descended = false;
        for (int step = 1; step <= ROOT_MAX_LENGTH; step++) {
            int x = origin.getX() + Mth.floor(dirX * (trunkRadius + step) + 0.5D);
            int z = origin.getZ() + Mth.floor(dirZ * (trunkRadius + step) + 0.5D);
            int ground = this.rootGroundY(level, x, y + 1, z);
            if (ground != NO_GROUND && ground >= y) {
                return;
            }

            int previousY = y;
            if (ground == NO_GROUND || ground < y - 1) {
                int gap = ground == NO_GROUND ? ROOT_STEP_DROP : y - 1 - ground;
                y -= Math.min(ROOT_STEP_DROP, gap);
                descended = true;
            }

            for (int fillY = y; fillY <= previousY; fillY++) {
                Direction.Axis axis = fillY == y && previousY == y ? horizontalAxis : Direction.Axis.Y;
                this.placeRootBlock(level, new BlockPos(x, fillY, z), config, random, axis);
            }
            if (step <= 2 && trunkRadius >= 3) {
                this.placeRootBlock(level, new BlockPos(x, previousY + 1, z), config, random, Direction.Axis.Y);
            }

            boolean grounded = ground != NO_GROUND && ground >= y - 1;
            if (grounded && descended) {
                this.placeRootLanding(level, new BlockPos(x, ground, z), random);
                return;
            }
            if (!grounded && random.nextFloat() < 0.35F) {
                this.placeHangingRoots(level, new BlockPos(x, y - 1, z));
            }
            if (origin.getY() - y > ROOT_MAX_DROP) {
                return;
            }
        }
    }

    protected int rootGroundY(WorldGenLevel level, int x, int startY, int z) {
        int minY = Math.max(level.getMinY(), startY - ROOT_SCAN_DEPTH);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = startY; y >= minY; y--) {
            cursor.set(x, y, z);
            BlockState state = readState(level, cursor);
            if (isReplaceableState(state) || !state.getFluidState().isEmpty() || state.is(BlockTags.LOGS)) {
                continue;
            }
            return y;
        }
        return NO_GROUND;
    }

    protected void placeRootBlock(WorldGenLevel level, BlockPos pos, OuranwoodTreeConfiguration config, RandomSource random, Direction.Axis axis) {
        if (!canReplaceTerrain(level, pos)) {
            return;
        }
        BlockState state = config.trunkProvider().value().getState(level, random, pos);
        if (state.hasProperty(RotatedPillarBlock.AXIS)) {
            state = state.setValue(RotatedPillarBlock.AXIS, axis);
            if (random.nextFloat() < 0.6F) {
                state = this.getMossyTrunkState(state);
            }
        }
        setBlock(level, pos, state);
    }

    protected void placeHangingRoots(WorldGenLevel level, BlockPos pos) {
        if (readState(level, pos).isAir() && readState(level, pos.above()).is(BlockTags.LOGS)) {
            setBlock(level, pos, Blocks.HANGING_ROOTS.defaultBlockState());
        }
    }

    protected void placeRootLanding(WorldGenLevel level, BlockPos ground, RandomSource random) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && random.nextFloat() < 0.35F) {
                    continue;
                }
                int y = this.rootGroundY(level, ground.getX() + dx, ground.getY() + 1, ground.getZ() + dz);
                if (y == NO_GROUND || Math.abs(y - ground.getY()) > 1) {
                    continue;
                }
                BlockPos pos = new BlockPos(ground.getX() + dx, y, ground.getZ() + dz);
                BlockState state = readState(level, pos);
                BlockState above = readState(level, pos.above());
                if ((isTreeSurfaceSoil(state) || isShoulderRock(state)) && isReplaceableState(above) && above.getFluidState().isEmpty()) {
                    setBlock(level, pos, Blocks.MOSS_BLOCK.defaultBlockState());
                }
            }
        }
    }

    protected BlockState shoulderRockState(WorldGenLevel level, int x, int groundY, int z) {
        int minY = Math.max(level.getMinY(), groundY - 6);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = groundY; y >= minY; y--) {
            BlockState state = readState(level, cursor.set(x, y, z));
            if (isShoulderRock(state)) {
                return state.getBlock().defaultBlockState();
            }
        }
        return ElythiaPalette.ROCKITE.get().defaultBlockState();
    }

    protected static boolean isShoulderRock(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(ElythiaPalette.ROCKITE.get())
                || state.is(Blocks.DRIPSTONE_BLOCK)
                || state.is(Blocks.CALCITE);
    }

    protected BlockPos resolveCanopyCenter(BlockPos origin, int height, int canopyDepth) {
        int canopyBaseY = height - Math.max(2, canopyDepth / 4);
        return origin.above(canopyBaseY);
    }

    protected void placeTrunk(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, int trunkRadius, int height) {
        for (int y = 0; y < height; y++) {
            int taper = 0;
            if (config.juvenile()) {
                taper = Math.max(0, y - (height - 10)) / 6;
            } else {
                int distanceFromTop = height - y;
                if (distanceFromTop <= 5) {
                    taper = trunkRadius >= 4 ? 2 : 1;
                } else if (distanceFromTop <= 14) {
                    taper = 1;
                }
            }
            int currentRadius = config.juvenile()
                    ? Math.max(1, trunkRadius - Math.max(0, y - (height - 10)) / 6)
                    : Math.max(1, trunkRadius - taper);
            this.fillIrregularTrunkCircle(level, origin.above(y), currentRadius, config, random, origin.getY(), height);
        }
    }

    protected void placeButtresses(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, int trunkRadius, int buttressHeight) {
        int buttressRadius = trunkRadius + 2;
        int buttressRadiusSq = buttressRadius * buttressRadius;
        int trunkRadiusSq = trunkRadius * trunkRadius;
        int profile = random.nextInt(4);
        int targetHeight = Math.max(2, Math.min(5, buttressHeight + random.nextInt(2) - 1));
        for (int x = -buttressRadius; x <= buttressRadius; x++) {
            for (int z = -buttressRadius; z <= buttressRadius; z++) {
                int distanceSq = x * x + z * z;
                if (distanceSq > buttressRadiusSq) {
                    continue;
                }

                int columnHeight = this.computeButtressColumnHeight(profile, x, z, distanceSq, trunkRadiusSq, targetHeight);
                for (int y = 0; y < columnHeight; y++) {
                    BlockPos pos = origin.offset(x, y, z);
                    if (canReplace(level, pos)) {
                        setBlock(level, pos, this.selectTrunkState(level, config, random, pos, pos.getY() - origin.getY(), 32));
                    }
                }
            }
        }
    }

    protected int computeButtressColumnHeight(int profile, int x, int z, int distanceSq, int trunkRadiusSq, int targetHeight) {
        int columnHeight;
        double radialDistance = Math.sqrt(distanceSq);
        switch (profile) {
            case 0 -> {
                int falloff = (int) Math.floor(radialDistance / 2.35D);
                columnHeight = targetHeight - falloff;
                if (distanceSq <= trunkRadiusSq) {
                    columnHeight = Math.min(5, columnHeight + 1);
                }
            }
            case 1 -> {
                int falloff = (int) Math.floor(radialDistance / 2.2D);
                columnHeight = targetHeight - falloff;
                if (Math.abs(x) > Math.abs(z) && distanceSq > trunkRadiusSq) {
                    columnHeight -= 1;
                }
            }
            case 2 -> {
                int falloff = (int) Math.floor(radialDistance / 2.2D);
                columnHeight = targetHeight - falloff;
                if (Math.abs(z) > Math.abs(x) && distanceSq > trunkRadiusSq) {
                    columnHeight -= 1;
                }
            }
            default -> {
                int falloff = (int) Math.floor(radialDistance / 2.5D);
                columnHeight = targetHeight - falloff;
                if (distanceSq > trunkRadiusSq && Math.abs(Math.abs(x) - Math.abs(z)) == 0) {
                    columnHeight -= 1;
                }
            }
        }

        return Math.max(1, Math.min(5, columnHeight));
    }

    protected void placeCanopy(WorldGenLevel level, BlockPos center, OuranwoodTreeConfiguration config, RandomSource random, int canopyRadius, int canopyDepth) {
        int minRadius = config.juvenile() ? 2 : 4;
        int lowerDepth = Math.max(2, canopyDepth * 3 / 4);
        int upperDepth = Math.max(2, canopyDepth / 2);
        for (int y = -lowerDepth; y <= upperDepth; y++) {
            float normalized = y < 0
                    ? Math.abs(y) / (float) (lowerDepth + 1)
                    : y / (float) (upperDepth + 1);
            float layerScale = y < 0
                    ? 1.08F - normalized * 0.72F
                    : 1.02F - normalized * 0.9F;
            int layerRadius = Math.max(minRadius, Math.round(canopyRadius * layerScale));
            BlockPos layerCenter = center.above(y);
            boolean dense = y <= -lowerDepth + 2 || y >= upperDepth - 1;
            this.fillLeafCircle(level, layerCenter, config, random, layerRadius, dense);

            if (layerRadius > minRadius + 1) {
                int roundedRadius = Math.max(2, layerRadius - (y < 0 ? 2 : 1));
                BlockPos roundedCenter = y < 0 ? layerCenter.above() : layerCenter.above(random.nextFloat() < 0.55F ? 1 : 0);
                this.fillLeafCircle(level, roundedCenter, config, random, roundedRadius, true);
            }
        }

        int hangerAttempts = config.juvenile() ? 3 + random.nextInt(3) : 8 + random.nextInt(5);
        for (int i = 0; i < hangerAttempts; i++) {
            Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int distance = Math.max(2, canopyRadius - 1 + random.nextInt(3));
            BlockPos leafPos = center.relative(direction, distance).below(1 + random.nextInt(2));
            this.tryPlaceGlowVineUnderLeaf(level, leafPos, random, config.juvenile() ? 2 + random.nextInt(3) : 4 + random.nextInt(5));
        }
    }

    protected void placeMidCanopy(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, int canopyRadius, int height, int trunkRadius, int branchThickness) {
        int layers = config.juvenile() ? 2 + random.nextInt(2) : 5 + random.nextInt(3);
        int verticalSpacing = config.juvenile() ? Math.max(4, height / 5) : Math.max(8, height / 9);
        int horizontalSpread = config.juvenile() ? 1 : Math.max(2, trunkRadius + canopyRadius / 6);
        for (int i = 0; i < layers; i++) {
            int y = height / 4 + i * verticalSpacing + random.nextInt(config.juvenile() ? 3 : 6);
            BlockPos layerCenter = origin.offset(
                    random.nextInt(horizontalSpread * 2 + 1) - horizontalSpread,
                    y,
                    random.nextInt(horizontalSpread * 2 + 1) - horizontalSpread
            );
            int radius = config.juvenile()
                    ? Math.max(2, canopyRadius - 2 - i - random.nextInt(2))
                    : Math.max(4, canopyRadius - 3 - i - random.nextInt(2));
            this.placeBranchHub(level, layerCenter, config, random, radius, branchThickness);
            this.fillLeafCircle(level, layerCenter, config, random, radius, false);
            if (radius > 3) {
                this.fillLeafCircle(level, layerCenter.above(), config, random, radius - 2, true);
            }
        }
    }

    protected void placeUpperBranches(WorldGenLevel level, BlockPos origin, BlockPos canopyCenter, OuranwoodTreeConfiguration config, RandomSource random, int height, int canopyRadius, int branchThickness) {
        int branches = config.juvenile() ? 4 + random.nextInt(3) : 7 + random.nextInt(4);
        for (int i = 0; i < branches; i++) {
            Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int startY = config.juvenile()
                    ? Math.max(3, height - canopyRadius - 6 - random.nextInt(6))
                    : height - 32 - random.nextInt(28);
            int branchLength = config.juvenile()
                    ? Math.max(4, canopyRadius / 2 + 1 + random.nextInt(3))
                    : Math.max(7, canopyRadius / 2 + 2 + random.nextInt(Math.max(3, canopyRadius / 2)));
            for (int step = 1; step <= branchLength; step++) {
                BlockPos branchPos = origin.above(startY + step / (config.juvenile() ? 3 : 4)).relative(direction, step);
                this.placeBranchSegment(level, branchPos, config, random, direction, branchThickness);
                this.placeBranchLeafCover(level, branchPos, config, random, direction);
                if (step >= branchLength / 3 && random.nextFloat() < 0.72F) {
                    this.fillBranchLeafCluster(level, branchPos, config, random, 2 + random.nextInt(config.juvenile() ? 2 : 3), false);
                }
            }

            BlockPos branchTip = canopyCenter.relative(direction, Math.max(2, branchLength - 2)).above(random.nextInt(3) - 1);
            this.fillBranchLeafCluster(level, branchTip, config, random, config.juvenile() ? 3 + random.nextInt(2) : 4 + random.nextInt(3), true);
            if (random.nextFloat() < 0.65F) {
                Direction sideDirection = random.nextBoolean() ? direction.getClockWise() : direction.getCounterClockWise();
                int sideLength = 2 + random.nextInt(3);
                for (int sideStep = 1; sideStep <= sideLength; sideStep++) {
                    BlockPos sideBranchPos = branchTip.relative(sideDirection, sideStep).below(sideStep / 2);
                    this.placeBranchSegment(level, sideBranchPos, config, random, sideDirection, branchThickness);
                    this.placeBranchLeafCover(level, sideBranchPos, config, random, sideDirection);
                }
                this.fillBranchLeafCluster(level, branchTip.relative(sideDirection, sideLength), config, random, 3 + random.nextInt(2), false);
            }
        }
    }

    protected void placeTopCrown(WorldGenLevel level, BlockPos crownCenter, OuranwoodTreeConfiguration config, RandomSource random, int canopyRadius, int variant) {
        int crownRadius = config.juvenile() ? Math.max(3, canopyRadius / 2) : Math.max(5, canopyRadius / 2);
        if (config.juvenile()) {
            this.placeRoundedJuvenileCrown(level, crownCenter, config, random, crownRadius);
            return;
        }

        switch (variant) {
            case 0 -> this.placeTieredCrown(level, crownCenter, config, random, crownRadius);
            case 1 -> this.placeSplitCrown(level, crownCenter, config, random, crownRadius);
            case 2 -> this.placeWindsweptCrown(level, crownCenter, config, random, crownRadius);
            default -> this.placeClusteredCrown(level, crownCenter, config, random, crownRadius);
        }
    }

    protected void placeRoundedJuvenileCrown(WorldGenLevel level, BlockPos crownCenter, OuranwoodTreeConfiguration config, RandomSource random, int crownRadius) {
        int lowerRadius = Math.max(2, crownRadius);
        int middleRadius = Math.max(2, crownRadius - 1);
        int upperRadius = Math.max(1, crownRadius - 2);
        this.fillLeafCircle(level, crownCenter.below(), config, random, lowerRadius, false);
        this.fillLeafCircle(level, crownCenter, config, random, middleRadius, true);
        this.fillLeafCircle(level, crownCenter.above(), config, random, upperRadius, true);
        if (upperRadius > 1 && random.nextFloat() < 0.45F) {
            this.fillLeafCircle(level, crownCenter.above(2), config, random, upperRadius - 1, true);
        }

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (random.nextFloat() < 0.75F) {
                BlockPos lobeCenter = crownCenter.relative(direction, Math.max(1, crownRadius - 1));
                this.fillLeafCircle(level, lobeCenter, config, random, Math.max(2, crownRadius - 2), true);
            }
        }
    }

    protected void placeCanopyScaffolding(WorldGenLevel level, BlockPos canopyCenter, OuranwoodTreeConfiguration config, RandomSource random, int canopyRadius, int branchThickness) {
        int spokeLength = config.juvenile() ? Math.max(2, canopyRadius / 3) : Math.max(4, canopyRadius / 2);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos cursor = canopyCenter;
            for (int step = 1; step <= spokeLength; step++) {
                cursor = cursor.relative(direction).above(step % (config.juvenile() ? 4 : 3) == 0 ? 1 : 0);
                this.placeBranchSegment(level, cursor, config, random, direction, branchThickness);
                this.placeBranchLeafCover(level, cursor, config, random, direction);
                if (step >= 2 && random.nextFloat() < 0.55F) {
                    this.fillBranchLeafCluster(level, cursor, config, random, 2 + random.nextInt(2), false);
                }
            }
        }
    }

    protected void placeHiddenCanopySupports(WorldGenLevel level, BlockPos canopyCenter, BlockPos crownCenter, OuranwoodTreeConfiguration config, RandomSource random, int canopyRadius, int canopyDepth) {
        int spokeLength = config.juvenile() ? Math.max(2, canopyRadius / 3) : Math.max(3, canopyRadius / 2);
        int verticalSpread = Math.max(2, canopyDepth / 3);

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int branches = config.juvenile() ? 1 : 2;
            for (int branch = 0; branch < branches; branch++) {
                BlockPos start = (branch == 0 ? canopyCenter : crownCenter).above(random.nextInt(verticalSpread + 1) - verticalSpread / 2);
                for (int step = 1; step <= spokeLength; step++) {
                    BlockPos pos = start.relative(direction, step).above(step > 2 && random.nextFloat() < 0.35F ? 1 : 0);
                    this.tryPlaceHiddenSupportLog(level, pos, config, random);
                }
            }
        }
    }

    protected void placeBranchHub(WorldGenLevel level, BlockPos center, OuranwoodTreeConfiguration config, RandomSource random, int radius, int branchThickness) {
        this.placeBranchSegment(level, center, config, random, null, branchThickness);
        this.placeBranchLeafCover(level, center, config, random, null);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int length = Math.max(2, radius / 2 + random.nextInt(2));
            for (int step = 1; step <= length; step++) {
                BlockPos branchPos = center.relative(direction, step).above(step / 3);
                this.placeBranchSegment(level, branchPos, config, random, direction, branchThickness);
                this.placeBranchLeafCover(level, branchPos, config, random, direction);
            }
        }
        this.fillBranchLeafCluster(level, center, config, random, Math.max(2, radius - 1), false);
    }

    protected void placeBranchSegment(WorldGenLevel level, BlockPos pos, OuranwoodTreeConfiguration config, RandomSource random, Direction axisDirection, int thickness) {
        this.placeLog(level, pos, config, random);
        if (thickness <= 1) {
            return;
        }

        if (axisDirection == null) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                this.placeLog(level, pos.relative(direction), config, random);
            }
            return;
        }

        if (axisDirection.getAxis() == Direction.Axis.X) {
            this.placeLog(level, pos.north(), config, random);
            this.placeLog(level, pos.south(), config, random);
        } else {
            this.placeLog(level, pos.east(), config, random);
            this.placeLog(level, pos.west(), config, random);
        }

        if (random.nextFloat() < 0.35F) {
            this.placeLog(level, pos.below(), config, random);
        }
    }

    protected void placeLog(WorldGenLevel level, BlockPos pos, OuranwoodTreeConfiguration config, RandomSource random) {
        if (canReplace(level, pos)) {
            setBlock(level, pos, config.trunkProvider().value().getState(level, random, pos));
        }
    }

    protected void placeBranchLeafCover(WorldGenLevel level, BlockPos pos, OuranwoodTreeConfiguration config, RandomSource random, Direction axisDirection) {
        this.placeBranchTopLeafPad(level, pos.above(), config, random, axisDirection);
        this.tryPlaceLeaf(level, pos.below(), config, random);

        if (axisDirection == null) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                this.tryPlaceLeaf(level, pos.relative(direction), config, random);
            }
            this.placeBranchSideLeafWrap(level, pos, config, random, null);
            return;
        }

        if (axisDirection.getAxis() == Direction.Axis.X) {
            this.tryPlaceLeaf(level, pos.north(), config, random);
            this.tryPlaceLeaf(level, pos.south(), config, random);
        } else {
            this.tryPlaceLeaf(level, pos.east(), config, random);
            this.tryPlaceLeaf(level, pos.west(), config, random);
        }

        this.placeBranchSideLeafWrap(level, pos, config, random, axisDirection);
    }

    protected void placeBranchTopLeafPad(WorldGenLevel level, BlockPos center, OuranwoodTreeConfiguration config, RandomSource random, Direction axisDirection) {
        this.tryPlaceLeaf(level, center, config, random);

        if (axisDirection == null || random.nextFloat() < 0.9F) {
            this.fillLeafCircle(level, center, config, random, 1, true);
            return;
        }

        if (axisDirection.getAxis() == Direction.Axis.X) {
            this.tryPlaceLeaf(level, center.north(), config, random);
            this.tryPlaceLeaf(level, center.south(), config, random);
            if (random.nextFloat() < 0.45F) {
                this.tryPlaceLeaf(level, center.east(), config, random);
            }
            if (random.nextFloat() < 0.45F) {
                this.tryPlaceLeaf(level, center.west(), config, random);
            }
            return;
        }

        this.tryPlaceLeaf(level, center.east(), config, random);
        this.tryPlaceLeaf(level, center.west(), config, random);
        if (random.nextFloat() < 0.45F) {
            this.tryPlaceLeaf(level, center.north(), config, random);
        }
        if (random.nextFloat() < 0.45F) {
            this.tryPlaceLeaf(level, center.south(), config, random);
        }
    }

    protected void placeBranchSideLeafWrap(WorldGenLevel level, BlockPos pos, OuranwoodTreeConfiguration config, RandomSource random, Direction axisDirection) {
        if (axisDirection == null) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                this.tryPlaceLeaf(level, pos.relative(direction).above(), config, random);
            }
            return;
        }

        if (axisDirection.getAxis() == Direction.Axis.X) {
            this.tryPlaceLeaf(level, pos.north(2), config, random);
            this.tryPlaceLeaf(level, pos.south(2), config, random);
            this.tryPlaceLeaf(level, pos.north().above(), config, random);
            this.tryPlaceLeaf(level, pos.south().above(), config, random);
            if (random.nextFloat() < 0.6F) {
                this.tryPlaceLeaf(level, pos.north().below(), config, random);
            }
            if (random.nextFloat() < 0.6F) {
                this.tryPlaceLeaf(level, pos.south().below(), config, random);
            }
            return;
        }

        this.tryPlaceLeaf(level, pos.east(2), config, random);
        this.tryPlaceLeaf(level, pos.west(2), config, random);
        this.tryPlaceLeaf(level, pos.east().above(), config, random);
        this.tryPlaceLeaf(level, pos.west().above(), config, random);
        if (random.nextFloat() < 0.6F) {
            this.tryPlaceLeaf(level, pos.east().below(), config, random);
        }
        if (random.nextFloat() < 0.6F) {
            this.tryPlaceLeaf(level, pos.west().below(), config, random);
        }
    }

    protected void placeTrunkVines(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, int trunkRadius, int height) {
        int attempts = config.juvenile() ? 4 + random.nextInt(4) : 10 + random.nextInt(8);
        int minY = config.juvenile() ? Math.max(2, height / 5) : Math.max(6, height / 6);
        int maxY = Math.max(minY, height - Math.max(5, height / 4));
        for (int i = 0; i < attempts; i++) {
            Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int y = minY + random.nextInt(maxY - minY + 1);
            int lateralOffset = random.nextInt(trunkRadius * 2 + 1) - trunkRadius;
            BlockPos supportPos = switch (direction) {
                case NORTH -> origin.offset(lateralOffset, y, -trunkRadius);
                case SOUTH -> origin.offset(lateralOffset, y, trunkRadius);
                case EAST -> origin.offset(trunkRadius, y, lateralOffset);
                case WEST -> origin.offset(-trunkRadius, y, lateralOffset);
                default -> origin.above(y);
            };
            this.tryPlaceAttachedVine(level, supportPos, direction, config.trunkVineLength().sample(random));
        }
    }

    protected void placeBaseTrunkVines(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, int trunkRadius, int height) {
        int topBand = Math.min(10, Math.max(4, height / 5));
        int attempts = config.juvenile() ? 2 + random.nextInt(3) : 6 + random.nextInt(6);
        for (int i = 0; i < attempts; i++) {
            Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int y = random.nextInt(topBand + 1);
            int lateralOffset = random.nextInt(trunkRadius * 2 + 1) - trunkRadius;
            BlockPos supportPos = switch (direction) {
                case NORTH -> origin.offset(lateralOffset, y, -trunkRadius);
                case SOUTH -> origin.offset(lateralOffset, y, trunkRadius);
                case EAST -> origin.offset(trunkRadius, y, lateralOffset);
                case WEST -> origin.offset(-trunkRadius, y, lateralOffset);
                default -> origin.above(y);
            };
            if (!this.isBaseTrunkBlock(readState(level, supportPos))) {
                continue;
            }

            this.tryPlaceAttachedVine(level, supportPos, direction, 2 + random.nextInt(4));
        }
    }

    protected void placeVinesAndGlowBerries(WorldGenLevel level, BlockPos canopyCenter, OuranwoodTreeConfiguration config, RandomSource random, int canopyRadius, int canopyDepth, int height) {
        int vineAttempts = config.juvenile() ? 8 + random.nextInt(6) : 20 + random.nextInt(12);
        for (int i = 0; i < vineAttempts; i++) {
            BlockPos anchor = canopyCenter.offset(
                    random.nextInt(canopyRadius * 2 + 1) - canopyRadius,
                    random.nextInt(canopyDepth + height / 6) - canopyDepth / 2,
                    random.nextInt(canopyRadius * 2 + 1) - canopyRadius
            );
            this.tryPlaceVine(level, anchor, random);
        }

        int berryAttempts = config.juvenile() ? 3 + random.nextInt(3) : 8 + random.nextInt(6);
        for (int i = 0; i < berryAttempts; i++) {
            BlockPos leafPos = canopyCenter.offset(
                    random.nextInt(canopyRadius * 2 + 1) - canopyRadius,
                    random.nextInt(canopyDepth + height / 7) - canopyDepth / 2,
                    random.nextInt(canopyRadius * 2 + 1) - canopyRadius
            );
            this.tryPlaceGlowVineUnderLeaf(level, leafPos, random, 2 + random.nextInt(5));
        }
    }

    protected void placeFlyingSquirrelNest(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, int trunkRadius, int height) {
        if (config.juvenile() || trunkRadius < 2 || random.nextFloat() >= config.flyingSquirrelNestChance()) {
            return;
        }

        Direction opening = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction sideways = opening.getClockWise();
        boolean expandedHollow = random.nextFloat() < config.flyingSquirrelHollowChance();
        int chamberDepth = expandedHollow ? Math.min(trunkRadius, 3) : 1;
        int halfWidth = expandedHollow ? 1 : 0;
        int chamberHeight = expandedHollow ? 3 : 2;
        int minFloorY = Math.max(3, height / 7);
        int maxFloorY = Math.max(minFloorY, Math.min(height - chamberHeight - 4, height / 2));
        int floorY = minFloorY + random.nextInt(maxFloorY - minFloorY + 1);
        List<BlockPos> floorBlocks = new ArrayList<>();

        for (int lateral = -halfWidth; lateral <= halfWidth; lateral++) {
            for (int depth = 0; depth <= chamberDepth; depth++) {
                int radialDistance = trunkRadius - depth;
                if (radialDistance * radialDistance + lateral * lateral > trunkRadius * trunkRadius) {
                    continue;
                }
                BlockPos floorPos = origin.above(floorY - 1).relative(opening, trunkRadius - depth).relative(sideways, lateral);
                floorBlocks.add(floorPos.immutable());
                for (int y = 0; y < chamberHeight; y++) {
                    setBlock(level, floorPos.above(y + 1), Blocks.AIR.defaultBlockState());
                }
            }
        }

        if (floorBlocks.isEmpty()) {
            return;
        }

        int squirrelCount = 1 + random.nextInt(3);
        BlockPos markerPos = floorBlocks.get(0);
        setBlock(level, markerPos, AntarchyObjects.SQUIRREL_NEST_BLOCK.get().defaultBlockState()
                .setValue(OuranwoodSquirrelNestBlock.SQUIRREL_COUNT, squirrelCount));
        level.scheduleTick(markerPos, AntarchyObjects.SQUIRREL_NEST_BLOCK.get(), 20);
        for (int i = 1; i < floorBlocks.size(); i++) {
            setBlock(level, floorBlocks.get(i), Blocks.COARSE_DIRT.defaultBlockState());
        }

        this.placeNestAcorns(level, floorBlocks, random);
    }

    protected void placeWaspNest(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, int trunkRadius, int height) {
        if (config.juvenile() || trunkRadius < 2 || random.nextFloat() >= config.waspNestChance()) {
            return;
        }

        Direction opening = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction span = opening.getClockWise();
        int nestY = 3 + random.nextInt(Math.max(1, Math.min(7, height / 8)));
        BlockPos nestPos = origin.above(nestY).relative(opening, trunkRadius - 1);
        BlockPos nestPos2 = nestPos.relative(span);
        BlockPos nestPos3 = nestPos.above();
        BlockPos nestPos4 = nestPos3.relative(span);
        if (!this.canFitWaspNest(level, nestPos, nestPos2, nestPos3, nestPos4)) {
            return;
        }

        this.clearWaspNestCavity(level, nestPos, opening, span);

        BlockState nestState = AntarchyObjects.WASP_NEST.get().defaultBlockState().setValue(WaspNestBlock.FACING, opening);
        setBlock(level, nestPos, nestState);
        setBlock(level, nestPos2, nestState);
        setBlock(level, nestPos3, nestState);
        setBlock(level, nestPos4, nestState);
    }

    protected boolean canFitWaspNest(WorldGenLevel level, BlockPos nestPos, BlockPos nestPos2, BlockPos nestPos3, BlockPos nestPos4) {
        return this.canFitWaspNestBlock(level, nestPos)
                && this.canFitWaspNestBlock(level, nestPos2)
                && this.canFitWaspNestBlock(level, nestPos3)
                && this.canFitWaspNestBlock(level, nestPos4);
    }

    protected boolean canFitWaspNestBlock(WorldGenLevel level, BlockPos pos) {
        BlockState state = readState(level, pos);
        return state.is(BlockTags.LOGS) || canReplace(level, pos);
    }

    protected void clearWaspNestCavity(WorldGenLevel level, BlockPos nestPos, Direction opening, Direction span) {
        BlockPos anchor = nestPos.relative(opening);
        for (int forward = 0; forward <= 3; forward++) {
            BlockPos front = anchor.relative(opening, forward);
            for (int up = -1; up <= 3; up++) {
                for (int side = -1; side <= 2; side++) {
                    BlockPos clearPos = front.above(up).relative(span, side);
                    if (!readState(level, clearPos).isAir()) {
                        setBlock(level, clearPos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    protected void placeNestAcorns(WorldGenLevel level, List<BlockPos> floorBlocks, RandomSource random) {
        List<BlockPos> plantablePositions = new ArrayList<>();
        BlockState acornState = AntarchyObjects.OURANWOOD_ACORN_BLOCK.get().defaultBlockState();
        for (BlockPos floorPos : floorBlocks) {
            BlockPos acornPos = floorPos.above();
            if (!readState(level, acornPos).isAir() || !acornState.canSurvive(level, acornPos)) {
                continue;
            }
            plantablePositions.add(acornPos.immutable());
        }

        int acornsToPlace = Math.min(plantablePositions.size(), 1 + random.nextInt(3));
        for (int i = 0; i < acornsToPlace; i++) {
            int index = random.nextInt(plantablePositions.size());
            BlockPos acornPos = plantablePositions.remove(index);
            setBlock(level, acornPos, acornState);
        }
    }

    protected void spawnFlyingSquirrels(WorldGenLevel level, List<BlockPos> interiorSpaces, RandomSource random) {
        if (interiorSpaces.isEmpty() || !(level.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }

        int squirrelCount = 1 + random.nextInt(3);
        for (int i = 0; i < squirrelCount; i++) {
            FlyingSquirrelEntity squirrel = AntarchyObjects.FLYING_SQUIRREL.get().create(serverLevel, EntitySpawnReason.CHUNK_GENERATION);
            if (squirrel == null) {
                continue;
            }

            BlockPos targetPos = interiorSpaces.get(random.nextInt(interiorSpaces.size()));
            if (!this.canSpawnSquirrelInHollow(level, targetPos)) {
                squirrel.discard();
                continue;
            }
            squirrel.snapTo(
                    targetPos.getX() + 0.2D + random.nextDouble() * 0.6D,
                    targetPos.getY() + 0.05D,
                    targetPos.getZ() + 0.2D + random.nextDouble() * 0.6D,
                    random.nextFloat() * 360.0F,
                    0.0F
            );
            serverLevel.addFreshEntity(squirrel);
        }
    }

    protected void placeCaterpillarChrysalis(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, BlockPos canopyCenter, int canopyRadius, int canopyDepth) {
    }

    protected @Nullable BlockPos findCanopyAnchor(WorldGenLevel level, RandomSource random, BlockPos canopyCenter, int canopyRadius, int canopyDepth, int clearBelow, int clearRadius, int attempts) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int r = Math.max(1, canopyRadius - 1);
        for (int i = 0; i < attempts; i++) {
            int dx = random.nextInt(r * 2 + 1) - r;
            int dz = random.nextInt(r * 2 + 1) - r;

            int cx = canopyCenter.getX() + dx;
            int cz = canopyCenter.getZ() + dz;

            for (int dy = canopyDepth / 4; dy >= -canopyDepth / 2; dy--) {
                pos.set(cx, canopyCenter.getY() + dy, cz);
                BlockState anchorState = readState(level, pos);
                if (!anchorState.is(BlockTags.LOGS) && !anchorState.is(BlockTags.LEAVES)) {
                    continue;
                }

                boolean clear = true;
                outer:
                for (int drop = 1; drop <= clearBelow; drop++) {
                    for (int bx = -clearRadius; bx <= clearRadius; bx++) {
                        for (int bz = -clearRadius; bz <= clearRadius; bz++) {
                            pos.set(cx + bx, canopyCenter.getY() + dy - drop, cz + bz);
                            BlockState below = readState(level, pos);
                            if (below.isSolid() && !below.is(BlockTags.LEAVES)) { clear = false; break outer; }
                        }
                    }
                }
                if (clear) {
                    return new BlockPos(cx, canopyCenter.getY() + dy, cz);
                }
            }
        }
        return null;
    }

    protected boolean canSpawnSquirrelInHollow(WorldGenLevel level, BlockPos targetPos) {
        return readState(level, targetPos).isAir()
                && readState(level, targetPos.above()).isAir()
                && !readState(level, targetPos.below()).canBeReplaced();
    }

    protected void adaptTerrain(WorldGenLevel level, BlockPos origin, RandomSource random, int trunkRadius) {
        int moundRadius = trunkRadius + 4;
        int moundRadiusSq = moundRadius * moundRadius;
        int baseY = origin.getY() - 1;
        for (int x = -moundRadius; x <= moundRadius; x++) {
            for (int z = -moundRadius; z <= moundRadius; z++) {
                int distanceSq = x * x + z * z;
                if (distanceSq > moundRadiusSq) {
                    continue;
                }

                int worldX = origin.getX() + x;
                int worldZ = origin.getZ() + z;
                int currentTopY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, worldX, worldZ) - 1;
                int falloff = (int) Math.floor(Math.sqrt(distanceSq) / 2.1D);
                int desiredTopY = baseY - falloff + (distanceSq <= trunkRadius * trunkRadius ? 0 : random.nextInt(2));
                if (currentTopY > desiredTopY) {
                    continue;
                }

                for (int y = currentTopY + 1; y <= desiredTopY; y++) {
                    BlockPos targetPos = new BlockPos(worldX, y, worldZ);
                    if (canReplaceTerrain(level, targetPos)) {
                        setBlock(level, targetPos, soilState(random));
                    }
                }
            }
        }

    }

    protected void refreshTerrainSurface(WorldGenLevel level, BlockPos origin, RandomSource random, int radius) {
        int radiusSq = radius * radius;
        int minY = Math.max(level.getMinY(), origin.getY() - 6);
        int maxY = Math.min((level.getMaxY() + 1) - 1, origin.getY() + 4);

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radiusSq) {
                    continue;
                }

                int worldX = origin.getX() + x;
                int worldZ = origin.getZ() + z;
                BlockPos topSoilPos = null;

                for (int y = maxY; y >= minY; y--) {
                    BlockPos pos = new BlockPos(worldX, y, worldZ);
                    BlockState state = readState(level, pos);
                    if (!isTreeSurfaceSoil(state)) {
                        continue;
                    }

                    BlockPos abovePos = pos.above();
                    if (!readState(level, abovePos).isAir()) {
                        if (state.is(Blocks.MOSS_BLOCK) && isBaseTrunkBlock(readState(level, abovePos))) {
                            topSoilPos = pos;
                            break;
                        }
                        if (isSurfaceCoverState(state)) {
                            setBlock(level, pos, soilState(random));
                        }
                        continue;
                    }

                    topSoilPos = pos;
                    break;
                }

                if (topSoilPos == null) {
                    continue;
                }

                BlockState topState = readState(level, topSoilPos);
                if (!isSurfaceCoverState(topState)) {
                    setBlock(level, topSoilPos, surfaceState(random));
                }
            }
        }
    }

    protected void adaptAndRefreshTerrain(WorldGenLevel level, BlockPos origin, RandomSource random, int trunkRadius) {
        int radius = trunkRadius + 4;
        int radiusSq = radius * radius;
        int trunkRadiusSq = trunkRadius * trunkRadius;
        int innerRadiusSq = (trunkRadius + 1) * (trunkRadius + 1);
        int baseY = origin.getY() - 1;
        int minY = Math.max(level.getMinY(), origin.getY() - 6);
        int maxY = Math.min((level.getMaxY() + 1) - 1, origin.getY() + 4);

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distanceSq = x * x + z * z;
                if (distanceSq > radiusSq) {
                    continue;
                }

                int worldX = origin.getX() + x;
                int worldZ = origin.getZ() + z;

                int groundY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, worldX, worldZ) - 1;
                int falloff = (int) Math.max(0.0D, Math.floor(Math.sqrt(distanceSq) - trunkRadius));
                int desiredTopY = baseY - falloff + (distanceSq <= trunkRadiusSq ? 0 : random.nextInt(2));
                int fillDepth = desiredTopY - groundY;
                boolean inner = distanceSq <= innerRadiusSq;
                if (fillDepth > 0 && (inner || fillDepth <= SHOULDER_MAX_FILL)) {
                    BlockState rock = this.shoulderRockState(level, worldX, groundY, worldZ);
                    int soilDepth = 1 + random.nextInt(2);
                    for (int y = groundY + 1; y <= desiredTopY; y++) {
                        BlockPos targetPos = new BlockPos(worldX, y, worldZ);
                        if (canReplaceTerrain(level, targetPos)) {
                            setBlock(level, targetPos, desiredTopY - y < soilDepth ? soilState(random) : rock);
                        }
                    }
                }

                BlockPos topSoilPos = null;
                for (int y = maxY; y >= minY; y--) {
                    BlockPos pos = new BlockPos(worldX, y, worldZ);
                    BlockState state = readState(level, pos);
                    if (!isTreeSurfaceSoil(state)) {
                        continue;
                    }
                    BlockPos abovePos = pos.above();
                    if (!readState(level, abovePos).isAir()) {
                        if (state.is(Blocks.MOSS_BLOCK) && isBaseTrunkBlock(readState(level, abovePos))) {
                            topSoilPos = pos;
                            break;
                        }
                        if (isSurfaceCoverState(state)) {
                            setBlock(level, pos, soilState(random));
                        }
                        continue;
                    }
                    topSoilPos = pos;
                    break;
                }
                if (topSoilPos != null) {
                    BlockState topState = readState(level, topSoilPos);
                    if (!isSurfaceCoverState(topState)) {
                        setBlock(level, topSoilPos, surfaceState(random));
                    }
                }
            }
        }
    }

    protected void stabilizeBase(WorldGenLevel level, BlockPos origin, OuranwoodTreeConfiguration config, RandomSource random, int radius) {
        int radiusSq = radius * radius;
        int coreRadius = Math.max(1, radius - 2);
        int minY = Math.max(level.getMinY(), origin.getY() - BASE_SUPPORT_DEPTH);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distanceSq = x * x + z * z;
                if (distanceSq > radiusSq) {
                    continue;
                }

                for (int y = origin.getY() - 1; y > minY; y--) {
                    int depth = origin.getY() - y;
                    float allowedRadius = Math.max(coreRadius, radius - depth * 0.5F);
                    if (distanceSq > allowedRadius * allowedRadius) {
                        break;
                    }

                    BlockPos belowPos = new BlockPos(origin.getX() + x, y, origin.getZ() + z);
                    if (!canReplaceTerrain(level, belowPos)) {
                        break;
                    }
                    this.placeRootBlock(level, belowPos, config, random, Direction.Axis.Y);
                }
            }
        }
    }

    protected void fillCircle(WorldGenLevel level, BlockPos center, int radius, StateFactory stateFactory) {
        int radiusSq = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radiusSq) {
                    continue;
                }

                BlockPos targetPos = center.offset(x, 0, z);
                BlockState state = stateFactory.create(targetPos);
                if (canReplace(level, targetPos)) {
                    setBlock(level, targetPos, state);
                }
            }
        }
    }

    protected void fillIrregularTrunkCircle(WorldGenLevel level, BlockPos center, int radius, OuranwoodTreeConfiguration config, RandomSource random, int baseY, int height) {
        int radiusSq = radius * radius;
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int z = -radius - 1; z <= radius + 1; z++) {
                int distanceSq = x * x + z * z;
                if (distanceSq > radiusSq + 1) {
                    continue;
                }

                if (distanceSq == radiusSq + 1 && random.nextFloat() < 0.86F) {
                    continue;
                }

                if (distanceSq >= Math.max(1, radiusSq - radius) && random.nextFloat() < 0.04F) {
                    continue;
                }

                BlockPos targetPos = center.offset(x, 0, z);
                if (canReplace(level, targetPos)) {
                    setBlock(level, targetPos, this.selectTrunkState(level, config, random, targetPos, targetPos.getY() - baseY, height));
                }
            }
        }
    }

    protected BlockState selectTrunkState(WorldGenLevel level, OuranwoodTreeConfiguration config, RandomSource random, BlockPos pos, int localY, int height) {
        BlockState baseState = config.trunkProvider().value().getState(level, random, pos);
        if (localY <= 1) {
            return Blocks.MOSS_BLOCK.defaultBlockState();
        }

        if (localY <= 4) {
            float mossChance = Mth.lerp((localY - 2) / 2.0F, 0.8F, 0.2F);
            if (random.nextFloat() < mossChance) {
                return Blocks.MOSS_BLOCK.defaultBlockState();
            }
            return this.getMossyTrunkState(baseState);
        }

        if (localY <= 10) {
            float mossyChance = Mth.lerp((localY - 5) / 5.0F, 0.95F, 0.2F);
            if (random.nextFloat() < mossyChance) {
                return this.getMossyTrunkState(baseState);
            }
            return baseState;
        }

        float mossChance = this.getMossChance(localY, height);
        if (mossChance <= 0.0F || random.nextFloat() > mossChance) {
            return baseState;
        }

        return this.getMossyTrunkState(baseState);
    }

    protected BlockState getMossyTrunkState(BlockState baseState) {
        return switch (baseState.getValue(RotatedPillarBlock.AXIS)) {
            case X, Y, Z -> AntarchyObjects.MOSSY_OURANWOOD_WOOD.get().defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, baseState.getValue(RotatedPillarBlock.AXIS));
        };
    }

    protected float getMossChance(int localY, int height) {
        int fullyMossyBand = Math.clamp(height / 20, 2, 4);
        int gradientTop = Math.clamp(height / 12, 5, 10);
        if (localY <= fullyMossyBand) {
            return 0.9F;
        }

        if (localY <= gradientTop) {
            float t = (localY - fullyMossyBand) / (float) Math.max(1, gradientTop - fullyMossyBand);
            return Mth.lerp(t, 0.75F, 0.08F);
        }

        return 0.03F;
    }

    protected void fillLeafCircle(WorldGenLevel level, BlockPos center, OuranwoodTreeConfiguration config, RandomSource random, int radius, boolean dense) {
        int radiusSq = radius * radius;
        TreePlacement placement = ACTIVE_PLACEMENT.get();
        Long2ObjectOpenHashMap<BlockState> pending = placement != null ? placement.pendingLeaves : null;
        BlockPos.MutableBlockPos targetPos = new BlockPos.MutableBlockPos();
        int centerX = center.getX();
        int centerY = center.getY();
        int centerZ = center.getZ();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distanceSq = x * x + z * z;
                if (distanceSq > radiusSq) {
                    continue;
                }

                if (!dense && distanceSq > radiusSq - radius && random.nextFloat() < 0.18F) {
                    continue;
                }

                targetPos.set(centerX + x, centerY, centerZ + z);
                if (!canWriteAt(level, targetPos)) {
                    continue;
                }

                if (!isReplaceableState(readState(pending, level, targetPos))) {
                    continue;
                }

                BlockPos leafPos = pending != null ? targetPos : targetPos.immutable();
                BlockState leafState = config.foliageProvider().value().getState(level, random, leafPos);
                if (placement != null) {
                    this.writeTracked(level, placement, leafPos, leafState);
                } else {
                    setBlock((LevelWriter) level, leafPos, leafState);
                }
            }
        }
    }

    protected void fillBranchLeafCluster(WorldGenLevel level, BlockPos center, OuranwoodTreeConfiguration config, RandomSource random, int radius, boolean dense) {
        this.fillLeafCircle(level, center, config, random, radius, dense);
        if (radius > 2) {
            this.fillLeafCircle(level, center.above(), config, random, radius - 1, true);
            this.fillLeafCircle(level, center.below(), config, random, radius - 1, true);
        }
        if (radius >= 6) {
            this.tryPlaceHiddenSupportLog(level, center, config, random);
        }
    }

    protected void setLeaf(WorldGenLevel level, BlockPos pos, OuranwoodTreeConfiguration config, RandomSource random) {
        setBlock(level, pos, config.foliageProvider().value().getState(level, random, pos));
    }

    protected void tryPlaceLeaf(WorldGenLevel level, BlockPos pos, OuranwoodTreeConfiguration config, RandomSource random) {
        if (canReplace(level, pos)) {
            this.setLeaf(level, pos, config, random);
        }
    }

    protected void tryPlaceHiddenSupportLog(WorldGenLevel level, BlockPos pos, OuranwoodTreeConfiguration config, RandomSource random) {
        BlockState state = readState(level, pos);
        if (!(state.getBlock() instanceof LeavesBlock)) {
            return;
        }

        int leafNeighbors = this.countLeafNeighbors(level, pos);
        if (leafNeighbors < 5) {
            return;
        }

        setBlock(level, pos, config.trunkProvider().value().getState(level, random, pos));
    }

    protected void pruneExposedTopLogs(WorldGenLevel level, BlockPos origin, BlockPos canopyCenter, OuranwoodTreeConfiguration config, RandomSource random, int trunkRadius, int canopyRadius, int canopyDepth, int height) {
        TreePlacement placement = ACTIVE_PLACEMENT.get();
        if (placement != null) {
            for (LongIterator iterator = placement.logPositions.iterator(); iterator.hasNext(); ) {
                BlockPos pos = BlockPos.of(iterator.nextLong());
                if (this.isWithinTrunkCore(origin, pos, trunkRadius, canopyCenter.getY())) {
                    continue;
                }
                BlockState state = readState(placement.pendingLeaves, level, pos);
                if (!placement.logs.matches(state)) {
                    continue;
                }
                int leafNeighbors = this.countLeafNeighbors(level, pos);
                int openFaces = this.countOpenFaces(level, pos);
                boolean topExposed = readState(level, pos.above()).isAir();
                boolean lowerCanopyStray = pos.getY() <= canopyCenter.getY()
                        && leafNeighbors >= 3
                        && openFaces >= 2;
                if ((topExposed && leafNeighbors >= 1) || lowerCanopyStray) {
                    this.setLeaf(level, pos, config, random);
                }
            }
            return;
        }
        int horizontalRadius = canopyRadius + 6;
        int minY = canopyCenter.getY() - Math.max(4, canopyDepth / 2 + 1);
        int maxY = origin.getY() + height + canopyDepth + 6;
        for (int x = origin.getX() - horizontalRadius; x <= origin.getX() + horizontalRadius; x++) {
            for (int z = origin.getZ() - horizontalRadius; z <= origin.getZ() + horizontalRadius; z++) {
                for (int y = minY; y <= maxY; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = readState(level, pos);
                    if (!state.is(BlockTags.LOGS)) {
                        continue;
                    }

                    if (this.isWithinTrunkCore(origin, pos, trunkRadius, canopyCenter.getY())) {
                        continue;
                    }

                    int leafNeighbors = this.countLeafNeighbors(level, pos);
                    int openFaces = this.countOpenFaces(level, pos);
                    boolean topExposed = readState(level, pos.above()).isAir();
                    boolean lowerCanopyStray = y <= canopyCenter.getY()
                            && leafNeighbors >= 3
                            && openFaces >= 2;
                    if (!(topExposed && leafNeighbors >= 1) && !lowerCanopyStray) {
                        continue;
                    }

                    this.setLeaf(level, pos, config, random);
                }
            }
        }
    }

    protected void coverExposedBranchSides(WorldGenLevel level, BlockPos origin, BlockPos canopyCenter, OuranwoodTreeConfiguration config, RandomSource random, int trunkRadius, int canopyRadius, int canopyDepth, int height) {
        TreePlacement placement = ACTIVE_PLACEMENT.get();
        if (placement != null) {
            for (LongIterator iterator = placement.logPositions.iterator(); iterator.hasNext(); ) {
                BlockPos pos = BlockPos.of(iterator.nextLong());
                if (this.isWithinTrunkCore(origin, pos, trunkRadius, canopyCenter.getY())
                        || !placement.logs.matches(readState(placement.pendingLeaves, level, pos))
                        || this.countLeafNeighbors(level, pos) < 1) {
                    continue;
                }
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    BlockPos sidePos = pos.relative(direction);
                    if (readState(level, sidePos).isAir() && this.canWrapBranchSide(level, pos, direction)) {
                        this.tryPlaceLeaf(level, sidePos, config, random);
                    }
                }
            }
            return;
        }
        int horizontalRadius = canopyRadius + 6;
        int minY = Math.max(origin.getY() + Math.max(4, height / 4), canopyCenter.getY() - canopyDepth - 3);
        int maxY = origin.getY() + height + canopyDepth + 4;

        for (int x = origin.getX() - horizontalRadius; x <= origin.getX() + horizontalRadius; x++) {
            for (int z = origin.getZ() - horizontalRadius; z <= origin.getZ() + horizontalRadius; z++) {
                for (int y = minY; y <= maxY; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = readState(level, pos);
                    if (!state.is(BlockTags.LOGS) || this.isWithinTrunkCore(origin, pos, trunkRadius, canopyCenter.getY())) {
                        continue;
                    }

                    if (this.countLeafNeighbors(level, pos) < 1) {
                        continue;
                    }

                    for (Direction direction : Direction.Plane.HORIZONTAL) {
                        BlockPos sidePos = pos.relative(direction);
                        if (!readState(level, sidePos).isAir()) {
                            continue;
                        }

                        if (!this.canWrapBranchSide(level, pos, direction)) {
                            continue;
                        }

                        this.tryPlaceLeaf(level, sidePos, config, random);
                    }
                }
            }
        }
    }

    protected void updateLeafDistances(WorldGenLevel level, BlockPos origin, int height, int canopyRadius, int canopyDepth) {
        TreePlacement placement = ACTIVE_PLACEMENT.get();
        if (placement != null) {
            this.updateLeafDistances(level, placement);
            return;
        }
        int horizontalRadius = canopyRadius + 2;
        int minY = Math.max(level.getMinY(), origin.getY() - 2);
        int maxY = Math.min((level.getMaxY() + 1) - 1, origin.getY() + height + canopyDepth + 8);
        List<BlockPos> leafPositions = new ArrayList<>();
        Map<BlockPos, Integer> distances = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int x = origin.getX() - horizontalRadius; x <= origin.getX() + horizontalRadius; x++) {
            for (int z = origin.getZ() - horizontalRadius; z <= origin.getZ() + horizontalRadius; z++) {
                for (int y = minY; y <= maxY; y++) {
                    cursor.set(x, y, z);
                    BlockState state = readState(level, cursor);
                    if (state.getBlock() instanceof LeavesBlock && this.getLeafDistanceProperty(state) != null) {
                        BlockPos pos = cursor.immutable();
                        leafPositions.add(pos);
                        distances.put(pos, this.getLeafDistanceLimit(state));
                    }
                }
            }
        }

        for (BlockPos pos : leafPositions) {
            BlockState state = readState(level, pos);
            int limit = this.getLeafDistanceLimit(state);
            int bestDistance = limit;
            for (Direction direction : Direction.values()) {
                BlockPos neighborPos = pos.relative(direction);
                BlockState neighbor = readState(level, neighborPos);
                if (neighbor.is(BlockTags.LOGS)) {
                    bestDistance = 1;
                    break;
                }

                if (!distances.containsKey(neighborPos)) {
                    IntegerProperty neighborProperty = this.getLeafDistanceProperty(neighbor);
                    if (neighborProperty != null) {
                        bestDistance = Math.min(bestDistance, neighbor.getValue(neighborProperty) + 1);
                    }
                }
            }
            if (bestDistance < distances.get(pos)) {
                distances.put(pos, bestDistance);
                queue.add(pos);
            }
        }

        while (!queue.isEmpty()) {
            BlockPos pos = queue.removeFirst();
            int distance = distances.get(pos);
            for (Direction direction : Direction.values()) {
                BlockPos neighborPos = pos.relative(direction);
                Integer neighborDistance = distances.get(neighborPos);
                if (neighborDistance == null) {
                    continue;
                }

                BlockState neighborState = readState(level, neighborPos);
                int candidate = Math.min(this.getLeafDistanceLimit(neighborState), distance + 1);
                if (candidate < neighborDistance) {
                    distances.put(neighborPos, candidate);
                    queue.addLast(neighborPos);
                }
            }
        }

        for (BlockPos pos : leafPositions) {
            BlockState state = readState(level, pos);
            IntegerProperty distanceProperty = this.getLeafDistanceProperty(state);
            if (distanceProperty == null) {
                continue;
            }

            int computedDistance = distances.get(pos);
            if (computedDistance == state.getValue(distanceProperty)) {
                continue;
            }

            BlockState updatedState;
            if (state.getBlock() instanceof OuranwoodLeavesBlock) {
                updatedState = OuranwoodLeavesBlock.setOuranwoodDistanceForWorldgen(state, computedDistance);
            } else {
                updatedState = state.setValue(distanceProperty, computedDistance);
            }
            setBlock(level, pos, updatedState);
        }
    }

    private void updateLeafDistances(WorldGenLevel level, TreePlacement placement) {
        LongLinkedOpenHashSet leafPositions = placement.leafPositions;
        Long2ObjectOpenHashMap<BlockState> pending = placement.pendingLeaves;
        placement.pendingLeaves = null;
        int count = leafPositions.size();
        if (count == 0) {
            return;
        }

        long[] keys = new long[count];
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        int next = 0;
        for (LongIterator iterator = leafPositions.iterator(); iterator.hasNext(); ) {
            long key = iterator.nextLong();
            keys[next++] = key;
            int x = BlockPos.getX(key);
            int y = BlockPos.getY(key);
            int z = BlockPos.getZ(key);
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
        }

        int strideZ = 1;
        int strideY = maxZ - minZ + 3;
        int strideX = strideY * (maxY - minY + 3);
        int volume = strideX * (maxX - minX + 3);
        BlockState[] states = new BlockState[volume];
        short[] distances = new short[volume];
        Arrays.fill(distances, NO_LEAF_DISTANCE);
        int[] indices = new int[count];
        boolean[] wasPending = new boolean[count];
        int[] neighborOffsets = new int[LEAF_DIRECTIONS.length];
        for (int i = 0; i < LEAF_DIRECTIONS.length; i++) {
            Direction direction = LEAF_DIRECTIONS[i];
            neighborOffsets[i] = direction.getStepX() * strideX + direction.getStepY() * strideY + direction.getStepZ() * strideZ;
        }
        BlockTagCache logs = placement.logs;
        BlockTagCache leaves = placement.leaves;
        IntArrayFIFOQueue queue = new IntArrayFIFOQueue();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos neighborPos = new BlockPos.MutableBlockPos();
        RegionLeafWriter writer = level instanceof WorldGenRegion region ? new RegionLeafWriter(region) : null;

        for (int i = 0; i < count; i++) {
            long key = keys[i];
            int index = (BlockPos.getX(key) - minX + 1) * strideX + (BlockPos.getY(key) - minY + 1) * strideY + (BlockPos.getZ(key) - minZ + 1) * strideZ;
            indices[i] = index;
            BlockState state = pending != null ? pending.get(key) : null;
            if (state != null) {
                wasPending[i] = true;
            } else {
                state = readState(null, level, pos.set(key));
            }
            states[index] = state;
            if (this.getLeafDistanceProperty(state) != null) {
                distances[index] = (short) this.getLeafDistanceLimit(state);
            }
        }

        for (int i = 0; i < count; i++) {
            int index = indices[i];
            if (distances[index] == NO_LEAF_DISTANCE) {
                continue;
            }
            pos.set(keys[i]);
            int bestDistance = this.getLeafDistanceLimit(states[index]);
            for (int direction = 0; direction < LEAF_DIRECTIONS.length; direction++) {
                BlockState neighbor = states[index + neighborOffsets[direction]];
                boolean inTree = neighbor != null;
                if (!inTree) {
                    neighbor = readState(null, level, neighborPos.setWithOffset(pos, LEAF_DIRECTIONS[direction]));
                }
                if (logs.matches(neighbor)) {
                    bestDistance = 1;
                    break;
                }
                if (!inTree) {
                    IntegerProperty neighborProperty = this.getLeafDistanceProperty(neighbor);
                    if (neighborProperty != null) {
                        bestDistance = Math.min(bestDistance, neighbor.getValue(neighborProperty) + 1);
                    }
                }
            }
            if (bestDistance < distances[index]) {
                distances[index] = (short) bestDistance;
                queue.enqueue(index);
            }
        }

        while (!queue.isEmpty()) {
            int index = queue.dequeueInt();
            int distance = distances[index];
            for (int direction = 0; direction < LEAF_DIRECTIONS.length; direction++) {
                int neighbor = index + neighborOffsets[direction];
                int neighborDistance = distances[neighbor];
                if (neighborDistance == NO_LEAF_DISTANCE) {
                    continue;
                }
                int candidate = Math.min(this.getLeafDistanceLimit(states[neighbor]), distance + 1);
                if (candidate < neighborDistance) {
                    distances[neighbor] = (short) candidate;
                    queue.enqueue(neighbor);
                }
            }
        }

        for (int i = 0; i < count; i++) {
            int index = indices[i];
            BlockState state = states[index];
            BlockState finalState = state;
            int computedDistance = distances[index];
            if (computedDistance != NO_LEAF_DISTANCE) {
                IntegerProperty property = this.getLeafDistanceProperty(state);
                if (computedDistance != state.getValue(property)) {
                    finalState = state.getBlock() instanceof OuranwoodLeavesBlock
                            ? OuranwoodLeavesBlock.setOuranwoodDistanceForWorldgen(state, computedDistance)
                            : state.setValue(property, computedDistance);
                }
            }
            pos.set(keys[i]);
            if (finalState != state) {
                if (logs.matches(finalState) || !leaves.matches(finalState)) {
                    setBlock(level, pos.immutable(), finalState);
                } else if (canWriteAt(level, pos)) {
                    if (writer != null) {
                        writer.write(pos, finalState);
                    } else {
                        setBlock((LevelWriter) level, pos, finalState);
                    }
                }
            } else if (wasPending[i]) {
                if (writer != null) {
                    writer.write(pos, finalState);
                } else {
                    setBlock((LevelWriter) level, pos, finalState);
                }
            }
        }
    }

    protected void placeHangingAcorns(WorldGenLevel level, BlockPos canopyCenter, OuranwoodTreeConfiguration config, RandomSource random, int canopyRadius, int canopyDepth) {
        int maxAcorns = config.juvenile() ? 12 + random.nextInt(6) : 40 + random.nextInt(20);
        int attempts = maxAcorns * 12;
        int horizontalRadius = canopyRadius + (config.juvenile() ? 2 : 6);
        int minYOffset = -Math.max(3, canopyDepth);
        int maxYOffset = Math.max(2, canopyDepth / 2);
        int placed = 0;

        for (int i = 0; i < attempts && placed < maxAcorns; i++) {
            int offsetX = random.nextInt(horizontalRadius * 2 + 1) - horizontalRadius;
            int offsetZ = random.nextInt(horizontalRadius * 2 + 1) - horizontalRadius;
            int offsetY = minYOffset + random.nextInt(maxYOffset - minYOffset + 1);
            if (random.nextFloat() < 0.72F) {
                int branchBandMin = -Math.max(3, canopyDepth * 3 / 4);
                int branchBandMax = Math.max(-1, canopyDepth / 5);
                offsetY = branchBandMin + random.nextInt(branchBandMax - branchBandMin + 1);
            }

            BlockPos leafPos = canopyCenter.offset(offsetX, offsetY, offsetZ);
            BlockState leafState = readState(level, leafPos);
            if (!(leafState.getBlock() instanceof LeavesBlock)) {
                continue;
            }

            BlockPos acornPos = leafPos.below();
            if (!readState(level, acornPos).isAir()) {
                continue;
            }

            if (!this.canHangAcornFromLeaf(level, leafPos)) {
                continue;
            }

            int openSides = 0;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                if (readState(level, acornPos.relative(direction)).isAir()) {
                    openSides++;
                }
            }

            if (openSides < 1) {
                continue;
            }

            setBlock(level, acornPos, OuranwoodLeavesBlock.createHangingAcornState(random.nextInt(3)));
            placed++;
        }
    }

    protected boolean canHangAcornFromLeaf(WorldGenLevel level, BlockPos leafPos) {
        if (readState(level, leafPos.above()).is(BlockTags.LOGS) || readState(level, leafPos.above(2)).is(BlockTags.LOGS)) {
            return true;
        }

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (readState(level, leafPos.relative(direction)).is(BlockTags.LOGS)
                    || readState(level, leafPos.relative(direction).above()).is(BlockTags.LOGS)) {
                return true;
            }
        }

        int nearbyLeaves = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (readState(level, leafPos.relative(direction)).getBlock() instanceof LeavesBlock) {
                nearbyLeaves++;
            }
            if (readState(level, leafPos.relative(direction).above()).getBlock() instanceof LeavesBlock) {
                nearbyLeaves++;
            }
        }
        return nearbyLeaves >= 2;
    }

    @Nullable
    private static Long2ObjectOpenHashMap<BlockState> activePendingLeaves() {
        TreePlacement placement = ACTIVE_PLACEMENT.get();
        return placement != null ? placement.pendingLeaves : null;
    }

    protected int countLeafNeighbors(WorldGenLevel level, BlockPos pos) {
        Long2ObjectOpenHashMap<BlockState> pending = activePendingLeaves();
        int leafNeighbors = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (Direction direction : LEAF_DIRECTIONS) {
            if (readState(pending, level, cursor.setWithOffset(pos, direction)).getBlock() instanceof LeavesBlock) {
                leafNeighbors++;
            }
        }
        return leafNeighbors;
    }

    protected int countOpenFaces(WorldGenLevel level, BlockPos pos) {
        Long2ObjectOpenHashMap<BlockState> pending = activePendingLeaves();
        int openFaces = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (Direction direction : LEAF_DIRECTIONS) {
            BlockState neighbor = readState(pending, level, cursor.setWithOffset(pos, direction));
            if (neighbor.isAir()) {
                openFaces++;
            }
        }
        return openFaces;
    }

    protected boolean canWrapBranchSide(WorldGenLevel level, BlockPos logPos, Direction direction) {
        TreePlacement placement = ACTIVE_PLACEMENT.get();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        cursor.setWithOffset(logPos, direction.getStepX(), 1, direction.getStepZ());
        if (isLeafOrLog(placement, level, cursor)) {
            return true;
        }
        cursor.setWithOffset(logPos, direction.getStepX(), -1, direction.getStepZ());
        if (isLeafOrLog(placement, level, cursor)) {
            return true;
        }
        return isLeafOrLog(placement, level, cursor.setWithOffset(logPos, direction.getClockWise()))
                || isLeafOrLog(placement, level, cursor.setWithOffset(logPos, direction.getCounterClockWise()))
                || isLeafOrLog(placement, level, cursor.setWithOffset(logPos, Direction.UP))
                || isLeafOrLog(placement, level, cursor.setWithOffset(logPos, Direction.DOWN));
    }

    private static boolean isLeafOrLog(@Nullable TreePlacement placement, WorldGenLevel level, BlockPos pos) {
        if (placement == null) {
            BlockState state = readState(null, level, pos);
            return state.getBlock() instanceof LeavesBlock || state.is(BlockTags.LOGS);
        }
        BlockState state = readState(placement.pendingLeaves, level, pos);
        return state.getBlock() instanceof LeavesBlock || placement.logs.matches(state);
    }

    protected boolean isWithinTrunkCore(BlockPos origin, BlockPos pos, int trunkRadius, int canopyCenterY) {
        if (pos.getY() > canopyCenterY) {
            return false;
        }

        int dx = pos.getX() - origin.getX();
        int dz = pos.getZ() - origin.getZ();
        int protectedRadius = Math.max(1, trunkRadius - 1);
        return dx * dx + dz * dz <= protectedRadius * protectedRadius;
    }

    protected boolean isLeafOrLog(WorldGenLevel level, BlockPos pos) {
        return isLeafOrLog(ACTIVE_PLACEMENT.get(), level, pos);
    }

    protected IntegerProperty getLeafDistanceProperty(BlockState state) {
        if (state.getBlock() instanceof OuranwoodLeavesBlock && state.hasProperty(OuranwoodLeavesBlock.OURANWOOD_DISTANCE)) {
            return OuranwoodLeavesBlock.OURANWOOD_DISTANCE;
        }

        if (state.hasProperty(LeavesBlock.DISTANCE)) {
            return LeavesBlock.DISTANCE;
        }

        return null;
    }

    protected int getLeafDistanceLimit(BlockState state) {
        if (state.getBlock() instanceof OuranwoodLeavesBlock) {
            return OuranwoodLeavesBlock.OURANWOOD_MAX_DISTANCE + 1;
        }

        return 7;
    }

    protected int computeLeafDistance(WorldGenLevel level, BlockPos pos, BlockState state) {
        Long2ObjectOpenHashMap<BlockState> pending = activePendingLeaves();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int bestDistance = this.getLeafDistanceLimit(state);
        for (Direction direction : LEAF_DIRECTIONS) {
            BlockState neighbor = readState(pending, level, cursor.setWithOffset(pos, direction));
            if (neighbor.is(BlockTags.LOGS)) {
                return 1;
            }

            IntegerProperty neighborProperty = this.getLeafDistanceProperty(neighbor);
            if (neighbor.getBlock() instanceof LeavesBlock && neighborProperty != null) {
                bestDistance = Math.min(bestDistance, neighbor.getValue(neighborProperty) + 1);
            }
        }

        return Math.min(this.getLeafDistanceLimit(state), bestDistance);
    }

    protected boolean hasLeafNeighbor(WorldGenLevel level, BlockPos pos) {
        Long2ObjectOpenHashMap<BlockState> pending = activePendingLeaves();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (Direction direction : LEAF_DIRECTIONS) {
            if (readState(pending, level, cursor.setWithOffset(pos, direction)).getBlock() instanceof LeavesBlock) {
                return true;
            }
        }
        return false;
    }

    protected void tryPlaceVine(WorldGenLevel level, BlockPos anchor, RandomSource random) {
        if (!this.canSupportVine(level, anchor)) {
            return;
        }

        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        this.tryPlaceAttachedVine(level, anchor, side, 2 + random.nextInt(5));
    }

    protected void tryPlaceAttachedVine(WorldGenLevel level, BlockPos supportPos, Direction outwardDirection, int length) {
        if (!this.canSupportVine(level, supportPos)) {
            return;
        }

        BlockPos vinePos = supportPos.relative(outwardDirection);
        if (!readState(level, vinePos).isAir()) {
            return;
        }

        this.placeVineColumn(level, vinePos, outwardDirection.getOpposite(), length);
    }

    protected void placeVineColumn(WorldGenLevel level, BlockPos startPos, Direction attachedFace, int length) {
        BlockState vineState = vineStateForAttachment(attachedFace);
        if (vineState == null) {
            return;
        }

        for (int step = 0; step < length; step++) {
            BlockPos targetPos = startPos.below(step);
            if (!readState(level, targetPos).isAir()) {
                break;
            }
            setBlock(level, targetPos, vineState);
        }
    }

    protected void tryPlaceGlowVineUnderLeaf(WorldGenLevel level, BlockPos leafPos, RandomSource random, int length) {
        if (!AntarchySettings.glowVinesUnderLeaves()) {
            return;
        }

        BlockPos anchorPos = this.findLeafAnchor(level, leafPos);
        if (anchorPos == null || !readState(level, anchorPos.below()).isAir()) {
            return;
        }

        for (int step = 1; step <= length; step++) {
            BlockPos targetPos = anchorPos.below(step);
            if (!readState(level, targetPos).isAir()) {
                break;
            }

            BlockState vineState = step == length
                    ? Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, Boolean.TRUE)
                    : Blocks.CAVE_VINES_PLANT.defaultBlockState().setValue(CaveVines.BERRIES, random.nextFloat() < 0.2F);
            setBlock(level, targetPos, vineState);
        }
    }

    protected boolean canSupportVine(WorldGenLevel level, BlockPos pos) {
        BlockState state = readState(level, pos);
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(Blocks.MOSS_BLOCK);
    }

    protected boolean canSupportGlowVine(WorldGenLevel level, BlockPos pos) {
        BlockState state = readState(level, pos);
        return state.is(BlockTags.LEAVES);
    }

    @Nullable
    protected BlockPos findLeafAnchor(WorldGenLevel level, BlockPos pos) {
        for (int offset = 0; offset <= 2; offset++) {
            BlockPos candidate = pos.above(offset);
            if (this.canSupportGlowVine(level, candidate)) {
                return candidate;
            }
        }

        return null;
    }

    protected void placeTieredCrown(WorldGenLevel level, BlockPos crownCenter, OuranwoodTreeConfiguration config, RandomSource random, int crownRadius) {
        int crownHeight = config.juvenile() ? 3 : 5;
        for (int y = 0; y <= crownHeight; y++) {
            int layerRadius = Math.max(2, crownRadius - y + random.nextInt(3) - 1);
            BlockPos layerCenter = crownCenter.offset(random.nextInt(3) - 1, y, random.nextInt(3) - 1);
            this.fillLeafCircle(level, layerCenter, config, random, layerRadius, y >= crownHeight - 1);
            if (layerRadius > 3 && random.nextFloat() < 0.75F) {
                this.fillLeafCircle(level, layerCenter.above(), config, random, layerRadius - 2, true);
            }
        }

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (random.nextFloat() < 0.8F) {
                BlockPos lobeCenter = crownCenter.relative(direction, Math.max(2, crownRadius - 1)).above(random.nextInt(3));
                this.fillLeafCircle(level, lobeCenter, config, random, Math.max(2, crownRadius - 2 + random.nextInt(2)), true);
            }
        }
    }

    protected void placeSplitCrown(WorldGenLevel level, BlockPos crownCenter, OuranwoodTreeConfiguration config, RandomSource random, int crownRadius) {
        int lobes = 3 + random.nextInt(3);
        this.fillLeafCircle(level, crownCenter, config, random, Math.max(3, crownRadius - 2), false);
        for (int i = 0; i < lobes; i++) {
            Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int distance = Math.max(2, crownRadius - 2 + random.nextInt(2));
            BlockPos lobeCenter = crownCenter.relative(direction, distance).above(random.nextInt(3));
            int lobeRadius = Math.max(2, crownRadius - 2 + random.nextInt(3) - 1);
            this.fillLeafCircle(level, lobeCenter, config, random, lobeRadius, true);
            this.fillLeafCircle(level, lobeCenter.above(), config, random, Math.max(2, lobeRadius - 1), true);
        }
    }

    protected void placeWindsweptCrown(WorldGenLevel level, BlockPos crownCenter, OuranwoodTreeConfiguration config, RandomSource random, int crownRadius) {
        Direction sweep = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int crownHeight = config.juvenile() ? 3 : 5;
        for (int y = 0; y <= crownHeight; y++) {
            int offset = Math.min(2, y / 2);
            BlockPos layerCenter = crownCenter.relative(sweep, offset).offset(random.nextInt(3) - 1, y, random.nextInt(3) - 1);
            int layerRadius = Math.max(2, crownRadius - y + (y < 2 ? 1 : 0));
            this.fillLeafCircle(level, layerCenter, config, random, layerRadius, y >= crownHeight - 1);
        }

        BlockPos tailCenter = crownCenter.relative(sweep.getOpposite(), Math.max(2, crownRadius - 2));
        this.fillLeafCircle(level, tailCenter, config, random, Math.max(2, crownRadius - 3), false);
    }

    protected void placeClusteredCrown(WorldGenLevel level, BlockPos crownCenter, OuranwoodTreeConfiguration config, RandomSource random, int crownRadius) {
        this.fillLeafCircle(level, crownCenter, config, random, Math.max(3, crownRadius - 1), false);
        int clusters = 4 + random.nextInt(3);
        for (int i = 0; i < clusters; i++) {
            BlockPos clusterCenter = crownCenter.offset(
                    random.nextInt(crownRadius + 1) - random.nextInt(crownRadius + 1),
                    random.nextInt(4),
                    random.nextInt(crownRadius + 1) - random.nextInt(crownRadius + 1)
            );
            int clusterRadius = Math.max(2, crownRadius - 3 + random.nextInt(3));
            this.fillLeafCircle(level, clusterCenter, config, random, clusterRadius, true);
            if (random.nextFloat() < 0.65F) {
                this.fillLeafCircle(level, clusterCenter.above(), config, random, Math.max(2, clusterRadius - 1), true);
            }
        }
    }

    protected static BlockState vineStateForAttachment(Direction attachedFace) {
        BlockState state = Blocks.VINE.defaultBlockState();
        return switch (attachedFace) {
            case NORTH -> state.setValue(VineBlock.NORTH, Boolean.TRUE);
            case SOUTH -> state.setValue(VineBlock.SOUTH, Boolean.TRUE);
            case EAST -> state.setValue(VineBlock.EAST, Boolean.TRUE);
            case WEST -> state.setValue(VineBlock.WEST, Boolean.TRUE);
            default -> null;
        };
    }

    protected static boolean canGrowOn(WorldGenLevel level, BlockPos pos) {
        BlockState state = readState(level, pos);
        return state.isFaceSturdy(level, pos, Direction.UP);
    }

    protected void setBlock(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!canWriteAt(level, pos)) {
            return;
        }
        TreePlacement placement = ACTIVE_PLACEMENT.get();
        if (placement == null) {
            setBlock((LevelWriter) level, pos, state);
            return;
        }
        this.writeTracked(level, placement, pos, state);
    }

    private void writeTracked(WorldGenLevel level, TreePlacement placement, BlockPos pos, BlockState state) {
        long key = pos.asLong();
        Long2ObjectOpenHashMap<BlockState> pending = placement.pendingLeaves;
        if (placement.logs.matches(state)) {
            if (pending != null) {
                pending.remove(key);
            }
            setBlock((LevelWriter) level, pos, state);
            placement.logPositions.add(key);
        } else if (placement.leaves.matches(state)) {
            if (pending != null && !level.isOutsideBuildHeight(pos) && state.getPostProcessPos(level, pos) == null) {
                if (pending.put(key, state) == null) {
                    placement.leafPositions.add(key);
                }
                return;
            }
            if (pending != null) {
                pending.remove(key);
            }
            setBlock((LevelWriter) level, pos, state);
            placement.leafPositions.add(key);
        } else {
            if (pending != null) {
                pending.remove(key);
            }
            setBlock((LevelWriter) level, pos, state);
        }
    }

    private void flushPendingLeaves(WorldGenLevel level, TreePlacement placement) {
        Long2ObjectOpenHashMap<BlockState> pending = placement.pendingLeaves;
        if (pending == null) {
            return;
        }
        placement.pendingLeaves = null;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (LongIterator iterator = placement.leafPositions.iterator(); iterator.hasNext(); ) {
            long key = iterator.nextLong();
            BlockState state = pending.get(key);
            if (state != null) {
                setBlock((LevelWriter) level, pos.set(key), state);
            }
        }
    }

    protected static BlockState readState(WorldGenLevel level, BlockPos pos) {
        if (!canWriteAt(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        TreePlacement placement = ACTIVE_PLACEMENT.get();
        if (placement != null && placement.pendingLeaves != null) {
            BlockState state = placement.pendingLeaves.get(pos.asLong());
            if (state != null) {
                return state;
            }
        }
        return level.getBlockState(pos);
    }

    private static BlockState readState(@Nullable Long2ObjectOpenHashMap<BlockState> pending, WorldGenLevel level, BlockPos pos) {
        if (!canWriteAt(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (pending != null) {
            BlockState state = pending.get(pos.asLong());
            if (state != null) {
                return state;
            }
        }
        return level.getBlockState(pos);
    }

    protected static boolean canWriteAt(WorldGenLevel level, BlockPos pos) {
        return !(level instanceof WorldGenRegion region) || region.isWithinWriteZone(pos);
    }

    protected static boolean canReplace(WorldGenLevel level, BlockPos pos) {
        return isReplaceableState(readState(level, pos));
    }

    private static boolean isReplaceableState(BlockState state) {
        return state.isAir() || state.canBeReplaced() || state.getBlock() instanceof LeavesBlock;
    }

    protected static boolean canReplaceTerrain(WorldGenLevel level, BlockPos pos) {
        BlockState state = readState(level, pos);
        return state.isAir() || state.canBeReplaced() || state.getBlock() instanceof LeavesBlock || !state.getFluidState().isEmpty();
    }

    protected static BlockState soilState(RandomSource random) {
        return random.nextFloat() < 0.35F ? Blocks.ROOTED_DIRT.defaultBlockState() : Blocks.DIRT.defaultBlockState();
    }

    protected static BlockState surfaceState(RandomSource random) {
        float roll = random.nextFloat();
        if (roll < 0.45F) {
            return Blocks.MOSS_BLOCK.defaultBlockState();
        }
        if (roll < 0.8F) {
            return Blocks.GRASS_BLOCK.defaultBlockState();
        }
        return Blocks.ROOTED_DIRT.defaultBlockState();
    }

    protected static boolean isSurfaceCoverState(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.MOSS_BLOCK);
    }

    protected static boolean isBaseTrunkBlock(BlockState state) {
        return state.is(Blocks.MOSS_BLOCK) || state.is(BlockTags.LOGS);
    }

    protected static boolean isTreeSurfaceSoil(BlockState state) {
        return state.is(Blocks.DIRT) || state.is(Blocks.ROOTED_DIRT) || isSurfaceCoverState(state);
    }

    @FunctionalInterface
    protected interface StateFactory {
        BlockState create(BlockPos pos);
    }

    protected record NestPlacement(List<BlockPos> interiorSpaces) {
    }
}
