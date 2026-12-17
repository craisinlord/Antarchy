package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.integrated_api.world.structures.JigsawStructure;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import org.jetbrains.annotations.Nullable;

public final class QueenCageStructure extends JigsawStructure {
    public static final Identifier TYPE_ID = Antarchy.id("queen_cage");
    public static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE, Antarchy.id("queen_cage"));
    public static final MapCodec<QueenCageStructure> CODEC = JigsawStructure.CODEC.xmap(QueenCageStructure::new, structure -> structure);
    public static final int CENTER = QueenCageLayout.FLOOR_HALF;
    private static final int SHIFT_X = 2;
    private static final int SHIFT_SOUTH = 2;
    private static final int REACH_X = 4;
    private static final int REACH_NORTH = 6;
    private static final int REACH_SOUTH = 4;
    private static final int SAMPLES = (REACH_X * 2 + 1) * (REACH_NORTH + REACH_SOUTH + 1);
    private static final int MAX_LOW_SAMPLES = SAMPLES / 10;
    private static final int MAX_HIGH_SAMPLES = SAMPLES / 25;
    private static final int LOW = Integer.MIN_VALUE;
    private static final int HIGH = Integer.MAX_VALUE;
    private static final int MIN_GROUND = 5;
    private static final int MAX_GROUND = 40;
    private static final int MAX_UNDERSIDE_DEPTH = 60;

    private QueenCageStructure(JigsawStructure base) {
        super(new StructureSettings(base.biomes(), base.spawnOverrides(), base.step(), base.terrainAdaptation()),
                base.startPool, base.size, base.yAllowance, base.startHeight, base.projectStartToHeightmap,
                base.cannotSpawnInLiquid, base.terrainHeightCheckRadius, base.allowedTerrainHeightRange, base.biomeRadius,
                base.maxDistanceFromCenter, base.buryingType, base.rotationFixed, base.enhancedTerrainAdaptation,
                base.overridePieceTerrainAdaptation, base.liquidSettings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos origin = context.chunkPos();
        if (!context.validBiome().test(context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(origin.getMinBlockX()),
                QuartPos.fromBlock(-1), QuartPos.fromBlock(origin.getMinBlockZ())))) {
            return Optional.empty();
        }
        ChunkPos site = flattest(context, origin);
        if (site == null) {
            return Optional.empty();
        }
        GenerationContext shifted = new GenerationContext(context.registryAccess(), context.chunkGenerator(), context.biomeSource(),
                context.climateSampler(), context.randomState(), context.structureTemplateManager(), context.seed(), site,
                context.heightAccessor(), biome -> true);
        return super.findGenerationPoint(shifted).map(stub -> new GenerationStub(
                new BlockPos(site.getMinBlockX(), -1, site.getMinBlockZ()), Either.left(builder -> {
                    List<StructurePiece> pieces = stub.getPiecesBuilder().build().pieces();
                    QueenCageLayout cage = centerOf(pieces);
                    if (cage != null) {
                        builder.addPiece(new QueenCageGroundPiece(cage));
                        pieces.forEach(builder::addPiece);
                    }
                })));
    }

    public List<StructurePiece> assemble(ServerLevel level, QueenCageLayout cage) {
        ChunkPos chunk = new ChunkPos(cage.centerX() >> 4, cage.centerZ() >> 4);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        var randomState = level.getChunkSource().randomState();
        GenerationContext context = new GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                randomState.createClimateSampler(SamplerContext.EMPTY_UNCACHED), randomState, level.getStructureTemplateManager(),
                level.getSeed(), chunk, level, biome -> true);
        List<StructurePiece> pieces = super.findGenerationPoint(context)
                .map(stub -> stub.getPiecesBuilder().build().pieces()).orElse(List.of());
        QueenCageLayout assembled = centerOf(pieces);
        if (assembled == null) {
            return List.of();
        }
        for (StructurePiece piece : pieces) {
            piece.move(cage.centerX() - assembled.centerX(), 0, cage.centerZ() - assembled.centerZ());
        }
        return pieces;
    }

    @Nullable
    private static ChunkPos flattest(GenerationContext context, ChunkPos origin) {
        int west = SHIFT_X + REACH_X;
        int south = SHIFT_SOUTH + REACH_SOUTH;
        int[][] grounds = new int[west * 2 + 1][REACH_NORTH + south + 1];
        for (int x = 0; x < grounds.length; x++) {
            for (int z = 0; z < grounds[x].length; z++) {
                grounds[x][z] = ground(context.chunkGenerator().getBaseColumn(origin.getMinBlockX() + (x - west) * 16,
                        origin.getMinBlockZ() + (z - REACH_NORTH) * 16, context.heightAccessor(), context.randomState()));
            }
        }
        ChunkPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int shiftX = -SHIFT_X; shiftX <= SHIFT_X; shiftX++) {
            for (int shiftZ = 0; shiftZ <= SHIFT_SOUTH; shiftZ++) {
                double score = score(grounds, west + shiftX, REACH_NORTH + shiftZ);
                if (score < bestScore) {
                    bestScore = score;
                    best = new ChunkPos(origin.x() + shiftX, origin.z() + shiftZ);
                }
            }
        }
        return best;
    }

    private static double score(int[][] grounds, int centerX, int centerZ) {
        int[] heights = new int[SAMPLES];
        int good = 0;
        int low = 0;
        long total = 0L;
        for (int x = centerX - REACH_X; x <= centerX + REACH_X; x++) {
            for (int z = centerZ - REACH_NORTH; z <= centerZ + REACH_SOUTH; z++) {
                int ground = grounds[x][z];
                if (ground == LOW) {
                    low++;
                } else if (ground != HIGH) {
                    heights[good++] = ground;
                    total += ground;
                }
            }
        }
        if (low > MAX_LOW_SAMPLES || SAMPLES - good - low > MAX_HIGH_SAMPLES) {
            return Double.MAX_VALUE;
        }
        Arrays.sort(heights, 0, good);
        return heights[good * 9 / 10] + (double) total / good * 0.25D + SAMPLES - good;
    }

    private static int ground(NoiseColumn column) {
        if (!solid(column.getBlock(0)) || !solid(column.getBlock(-1))) {
            return LOW;
        }
        if (!openBelow(column)) {
            return HIGH;
        }
        for (int y = 1; y <= MAX_GROUND + 1; y++) {
            BlockState state = column.getBlock(y);
            if (!solid(state)) {
                return y > MIN_GROUND && state.getFluidState().isEmpty() ? y - 1 : LOW;
            }
        }
        return HIGH;
    }

    private static boolean openBelow(NoiseColumn column) {
        for (int y = -2; y >= -MAX_UNDERSIDE_DEPTH; y--) {
            if (!solid(column.getBlock(y))) {
                return true;
            }
        }
        return false;
    }

    private static boolean solid(BlockState state) {
        return state == NoiseColumn.SOLID || !state.isAir() && state.getFluidState().isEmpty();
    }

    @Nullable
    public static QueenCageLayout cageOf(StructureStart start) {
        if (start.getPieces().isEmpty()) {
            return null;
        }
        for (StructurePiece piece : start.getPieces()) {
            if (piece instanceof QueenCageGroundPiece ground) {
                return ground.cage();
            }
        }
        return null;
    }

    @Nullable
    private static QueenCageLayout centerOf(List<StructurePiece> pieces) {
        if (pieces.isEmpty()) {
            return null;
        }
        BoundingBox floor = pieces.getFirst().getBoundingBox();
        return QueenCageLayout.custom(floor.minX() + CENTER, floor.minZ() + CENTER);
    }

    @Override
    public StructureType<?> type() {
        return BuiltInRegistries.STRUCTURE_TYPE.getValue(TYPE_ID);
    }
}
