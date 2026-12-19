package com.craisinlord.antarchy.content.worldgen.elythia;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.mojang.serialization.Codec;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class KingsTreeGridFeature extends Feature<NoneFeatureConfiguration> {
    private static final Map<ServerLevel, Set<Long>> CLAIMED_TREE_KINGS = new WeakHashMap<>();
    private static final Map<ServerLevel, Map<Long, Integer>> TREE_BASE_HEIGHTS = new WeakHashMap<>();
    private static final ConcurrentLinkedQueue<PendingKingSpawn> PENDING_KING_SPAWNS = new ConcurrentLinkedQueue<>();
    private static final int SPAWN_RETRY_TICKS = 100;
    private static final int SPAWN_ANGLES = 16;
    private static final double[] SPAWN_RADII = {96.0D, 80.0D, 64.0D};
    private static final double[] SPAWN_HEIGHT_OFFSETS = {0.0D, 18.0D, -12.0D, 32.0D};
    private static final int TILE_CACHE_SIZE = 16;
    private static final Map<Identifier, Optional<StructureTemplate>> TILE_CACHE = new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Identifier, Optional<StructureTemplate>> eldest) {
            return this.size() > TILE_CACHE_SIZE;
        }
    };
    private static final int[] GROUND_SAMPLE_RADII = {0, 48, 96, 144, 192};
    private static final double GROUND_SAMPLE_PERCENTILE = 0.25D;
    private static final int TREE_MIN_X = -191;
    private static final int TREE_MAX_X = 192;
    private static final int TREE_MIN_Z = -227;
    private static final int TREE_MAX_Z = 227;
    public static final int TREE_BOTTOM_Y = -22;
    private static final int TREE_TOP_Y = 335;

    public KingsTreeGridFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        ChunkPos chunk = ChunkPos.containing(context.origin());
        int centerX = KingsTreeGrid.nearestCoordinate(chunk.getMiddleBlockX(), true);
        int centerZ = KingsTreeGrid.nearestCoordinate(chunk.getMiddleBlockZ(), true);
        if (centerX == 0 || centerZ == 0) {
            return false;
        }

        int relativeMinX = chunk.getMinBlockX() - centerX;
        int relativeMaxX = chunk.getMaxBlockX() - centerX;
        int relativeMinZ = chunk.getMinBlockZ() - centerZ;
        int relativeMaxZ = chunk.getMaxBlockZ() - centerZ;
        if (relativeMaxX < TREE_MIN_X || relativeMinX > TREE_MAX_X
                || relativeMaxZ < TREE_MIN_Z || relativeMinZ > TREE_MAX_Z) {
            return false;
        }
        int minTileX = Math.floorDiv(relativeMinX, 16);
        int maxTileX = Math.floorDiv(relativeMaxX, 16);
        int minTileZ = Math.floorDiv(relativeMinZ, 16);
        int maxTileZ = Math.floorDiv(relativeMaxZ, 16);

        int baseY = treeBaseY(level, context.chunkGenerator(), centerX, centerZ);
        BlockPos treeBottomOrigin = new BlockPos(0, baseY + TREE_BOTTOM_Y, 0);

        BoundingBox chunkBounds = new BoundingBox(
                chunk.getMinBlockX(),
                level.getMinY(),
                chunk.getMinBlockZ(),
                chunk.getMaxBlockX(),
                level.getMaxY(),
                chunk.getMaxBlockZ()
        );
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setBoundingBox(chunkBounds)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK)
                .addProcessor(TerrainPreservingProcessor.INSTANCE);
        StructureTemplateManager templates = templates(level.getLevel());
        RandomSource random = context.random();
        boolean placed = false;
        boolean centralTilePlaced = false;

        for (int tileX = minTileX; tileX <= maxTileX; tileX++) {
            for (int tileZ = minTileZ; tileZ <= maxTileZ; tileZ++) {
                Optional<StructureTemplate> template = tile(templates, tileLocation(tileX, tileZ));
                if (template.isEmpty()) {
                    continue;
                }
                BlockPos tileOrigin = treeBottomOrigin.offset(centerX + tileX * 16, 0, centerZ + tileZ * 16);
                boolean tilePlaced = template.get().placeInWorld(level, tileOrigin, tileOrigin, settings, random, 2);
                placed |= tilePlaced;
                centralTilePlaced |= tileX == 0 && tileZ == 0 && tilePlaced;
            }
        }
        KingsCourtStructure.generate(level, treeBottomOrigin.offset(centerX, 0, centerZ), chunkBounds, random);
        if (centralTilePlaced) {
            queueTreeKing(level.getLevel(), centerX, centerZ, baseY);
        }
        return placed;
    }

    static StructureTemplateManager templates(ServerLevel level) {
        return level.getStructureManager();
    }

    private static Optional<StructureTemplate> tile(StructureTemplateManager templates, Identifier location) {
        synchronized (TILE_CACHE) {
            Optional<StructureTemplate> cached = TILE_CACHE.get(location);
            if (cached != null) {
                return cached;
            }
        }
        Optional<StructureTemplate> loaded = templates.get(location);
        templates.remove(location);
        synchronized (TILE_CACHE) {
            Optional<StructureTemplate> raced = TILE_CACHE.putIfAbsent(location, loaded);
            return raced != null ? raced : loaded;
        }
    }

    public static void clearTileCache() {
        synchronized (TILE_CACHE) {
            TILE_CACHE.clear();
        }
    }

    public static int treeBaseY(ServerLevel level, int centerX, int centerZ) {
        return treeBaseY(level, level.getChunkSource().getGenerator(), centerX, centerZ);
    }

    private static int treeBaseY(WorldGenLevel level, ChunkGenerator generator, int centerX, int centerZ) {
        ServerLevel serverLevel = level.getLevel();
        long treeKey = KingsTreeSavedData.treeKey(centerX, centerZ);
        synchronized (TREE_BASE_HEIGHTS) {
            Integer cached = TREE_BASE_HEIGHTS.computeIfAbsent(serverLevel, ignored -> new HashMap<>()).get(treeKey);
            if (cached != null) {
                return cached;
            }
        }
        int surfaceY = sampleGroundY(level, generator, centerX, centerZ);
        int minimumBaseY = level.getMinY() - TREE_BOTTOM_Y;
        int maximumBaseY = level.getMaxY() - TREE_TOP_Y;
        int baseY = Math.clamp(surfaceY, minimumBaseY, maximumBaseY);
        synchronized (TREE_BASE_HEIGHTS) {
            TREE_BASE_HEIGHTS.computeIfAbsent(serverLevel, ignored -> new HashMap<>()).put(treeKey, baseY);
        }
        return baseY;
    }

    private static int sampleGroundY(WorldGenLevel level, ChunkGenerator generator, int centerX, int centerZ) {
        var randomState = level.getLevel().getChunkSource().randomState();
        int sampleCount = 0;
        for (int radius : GROUND_SAMPLE_RADII) {
            sampleCount += samplesAtRadius(radius);
        }
        int[] heights = new int[sampleCount];
        int index = 0;
        for (int radius : GROUND_SAMPLE_RADII) {
            int samples = samplesAtRadius(radius);
            for (int sample = 0; sample < samples; sample++) {
                double angle = sample * Math.PI * 2.0D / samples;
                int x = centerX + (int) Math.round(Math.cos(angle) * radius);
                int z = centerZ + (int) Math.round(Math.sin(angle) * radius);
                heights[index++] = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
            }
        }
        Arrays.sort(heights);
        return heights[(int) ((heights.length - 1) * GROUND_SAMPLE_PERCENTILE)];
    }

    private static int samplesAtRadius(int radius) {
        return radius == 0 ? 1 : Math.max(8, radius / 12);
    }

    private static void queueTreeKing(ServerLevel serverLevel, int centerX, int centerZ, int baseY) {
        long treeKey = KingsTreeSavedData.treeKey(centerX, centerZ);
        synchronized (CLAIMED_TREE_KINGS) {
            if (!CLAIMED_TREE_KINGS.computeIfAbsent(serverLevel, ignored -> new HashSet<>()).add(treeKey)) {
                return;
            }
        }
        PENDING_KING_SPAWNS.add(new PendingKingSpawn(new WeakReference<>(serverLevel), centerX, centerZ, baseY, 0L));
    }

    private static void restoreSavedTrees(ServerLevel level, KingsTreeSavedData saved) {
        if (!saved.markRestored()) {
            return;
        }
        synchronized (TREE_BASE_HEIGHTS) {
            Map<Long, Integer> heights = TREE_BASE_HEIGHTS.computeIfAbsent(level, ignored -> new HashMap<>());
            saved.treeBaseHeights().forEach(heights::putIfAbsent);
        }
        synchronized (CLAIMED_TREE_KINGS) {
            Set<Long> claimed = CLAIMED_TREE_KINGS.computeIfAbsent(level, ignored -> new HashSet<>());
            for (long treeKey : saved.pendingTrees()) {
                if (claimed.add(treeKey)) {
                    PENDING_KING_SPAWNS.add(new PendingKingSpawn(new WeakReference<>(level),
                            KingsTreeSavedData.centerX(treeKey), KingsTreeSavedData.centerZ(treeKey),
                            saved.treeBaseHeights().get(treeKey), 0L));
                }
            }
            claimed.addAll(saved.treeBaseHeights().keySet());
        }
    }

    static void queueLostKing(ServerLevel level, KingsTreeSavedData saved, long treeKey) {
        saved.kingLost(treeKey);
        PENDING_KING_SPAWNS.add(new PendingKingSpawn(new WeakReference<>(level), KingsTreeSavedData.centerX(treeKey),
                KingsTreeSavedData.centerZ(treeKey), saved.treeBaseHeights().get(treeKey), 0L));
    }

    public static void tickPendingSpawns(ServerLevel level) {
        if (!level.dimension().equals(KingsTreeGrid.ELYTHIA)) {
            return;
        }
        KingsTreeSavedData saved = KingsTreeSavedData.get(level);
        restoreSavedTrees(level, saved);
        saved.watch().tick(level);
        int pendingCount = PENDING_KING_SPAWNS.size();
        for (int index = 0; index < pendingCount; index++) {
            PendingKingSpawn pending = PENDING_KING_SPAWNS.poll();
            if (pending == null) {
                return;
            }
            ServerLevel pendingLevel = pending.level().get();
            if (pendingLevel == null) {
                continue;
            }
            if (pendingLevel != level) {
                PENDING_KING_SPAWNS.add(pending);
                continue;
            }
            long treeKey = KingsTreeSavedData.treeKey(pending.centerX(), pending.centerZ());
            if (!saved.claim(treeKey, pending.baseY())) {
                continue;
            }
            if (level.getGameTime() < pending.nextAttemptTick()) {
                PENDING_KING_SPAWNS.add(pending);
            } else if (spawnTreeKing(level, pending)) {
                saved.complete(treeKey);
            } else {
                PENDING_KING_SPAWNS.add(pending.retryAt(level.getGameTime() + SPAWN_RETRY_TICKS));
            }
        }
    }

    private static boolean spawnTreeKing(ServerLevel serverLevel, PendingKingSpawn pending) {
        if (serverLevel.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        int centerX = pending.centerX();
        int centerZ = pending.centerZ();
        int baseY = pending.baseY();
        double minimumY = baseY + 24.0D;
        double maximumY = baseY + 304.0D;
        double spawnY = minimumY + (maximumY - minimumY) * 0.65D;
        if (!hasLoadedSpawnCandidate(serverLevel, centerX, centerZ, spawnY)) {
            return false;
        }
        Vec3 treeCenter = new Vec3(centerX + 0.5D, 0.0D, centerZ + 0.5D);
        AABB searchBox = new AABB(
                centerX - 512.0D, serverLevel.getMinY(), centerZ - 512.0D,
                centerX + 512.0D, serverLevel.getMaxY() + 1, centerZ + 512.0D);
        List<KingEntity> treeKings = serverLevel.getEntitiesOfClass(KingEntity.class, searchBox,
                king -> king.isAlive() && !king.isGlimmerEcho() && king.isTreePatrolFor(treeCenter));
        if (!treeKings.isEmpty()) {
            for (int index = 1; index < treeKings.size(); index++) {
                treeKings.get(index).discard();
            }
            return true;
        }
        KingEntity king = AntarchyObjects.KING.get().create(serverLevel, EntitySpawnReason.CHUNK_GENERATION);
        if (king == null) {
            return true;
        }
        Vec3 spawn = findSafeKingSpawn(serverLevel, king, centerX, centerZ, spawnY);
        if (spawn == null) {
            return false;
        }
        king.snapTo(spawn.x, spawn.y, spawn.z,
                (float) (Math.atan2(centerZ + 0.5D - spawn.z, centerX + 0.5D - spawn.x)
                        * 180.0D / Math.PI) - 90.0F,
                0.0F);
        king.setTreePatrolHome(treeCenter, minimumY, maximumY, 0.0D);
        king.setPersistenceRequired();
        serverLevel.addFreshEntity(king);
        return true;
    }

    private static Vec3 findSafeKingSpawn(ServerLevel level, KingEntity king,
                                          int centerX, int centerZ, double spawnY) {
        for (double radius : SPAWN_RADII) {
            for (int angleIndex = 0; angleIndex < SPAWN_ANGLES; angleIndex++) {
                double angle = angleIndex * Math.PI * 2.0D / SPAWN_ANGLES;
                double x = centerX + 0.5D + Math.cos(angle) * radius;
                double z = centerZ + 0.5D + Math.sin(angle) * radius;
                for (double heightOffset : SPAWN_HEIGHT_OFFSETS) {
                    Vec3 candidate = new Vec3(x, spawnY + heightOffset, z);
                    BlockPos blockPos = BlockPos.containing(candidate);
                    if (!areCollisionChunksLoaded(level, blockPos.offset(-8, -8, -8), blockPos.offset(8, 16, 8))) {
                        continue;
                    }
                    king.snapTo(candidate.x, candidate.y, candidate.z, 0.0F, 0.0F);
                    if (level.noCollision(king, king.getBoundingBox())) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }

    private static boolean hasLoadedSpawnCandidate(ServerLevel level, int centerX, int centerZ, double spawnY) {
        for (double radius : SPAWN_RADII) {
            for (int angleIndex = 0; angleIndex < SPAWN_ANGLES; angleIndex++) {
                double angle = angleIndex * Math.PI * 2.0D / SPAWN_ANGLES;
                double x = centerX + 0.5D + Math.cos(angle) * radius;
                double z = centerZ + 0.5D + Math.sin(angle) * radius;
                BlockPos blockPos = BlockPos.containing(x, spawnY, z);
                if (areCollisionChunksLoaded(level, blockPos.offset(-8, -8, -8), blockPos.offset(8, 16, 8))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean areCollisionChunksLoaded(ServerLevel level, BlockPos min, BlockPos max) {
        var chunkSource = level.getChunkSource();
        for (int chunkX = min.getX() >> 4; chunkX <= max.getX() >> 4; chunkX++) {
            for (int chunkZ = min.getZ() >> 4; chunkZ <= max.getZ() >> 4; chunkZ++) {
                if (chunkSource.getChunkNow(chunkX, chunkZ) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private record PendingKingSpawn(WeakReference<ServerLevel> level, int centerX, int centerZ, int baseY, long nextAttemptTick) {
        private PendingKingSpawn retryAt(long tick) {
            return new PendingKingSpawn(this.level, this.centerX, this.centerZ, this.baseY, tick);
        }
    }

    private static Identifier tileLocation(int tileX, int tileZ) {
        return Antarchy.id("kings_tree_tiles/x" + tileX + "_z" + tileZ);
    }

    private static final class TerrainPreservingProcessor extends StructureProcessor {
        private static final TerrainPreservingProcessor INSTANCE = new TerrainPreservingProcessor();

        @Override
        public StructureTemplate.StructureBlockInfo processBlock(
                LevelReader level,
                BlockPos offset,
                BlockPos pos,
                StructureTemplate.StructureBlockInfo blockInfo,
                StructureTemplate.StructureBlockInfo relativeBlockInfo,
                StructurePlaceSettings settings
        ) {
            BlockState templateState = relativeBlockInfo.state();
            if (!templateState.isAir() && !templateState.is(Blocks.LIGHT)) {
                return relativeBlockInfo;
            }
            BoundingBox bounds = settings.getBoundingBox();
            if (bounds != null && !bounds.isInside(relativeBlockInfo.pos())) {
                return relativeBlockInfo;
            }
            BlockState worldState = level.getBlockState(relativeBlockInfo.pos());
            if (!worldState.isAir() && (worldState.isSolid() || !worldState.getFluidState().isEmpty())) {
                return null;
            }
            return relativeBlockInfo;
        }

        @Override
        protected StructureProcessorType<?> getType() {
            return StructureProcessorType.NOP;
        }
    }
}
