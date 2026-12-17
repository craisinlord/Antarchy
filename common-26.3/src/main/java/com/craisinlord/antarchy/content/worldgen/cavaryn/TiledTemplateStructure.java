package com.craisinlord.antarchy.content.worldgen.cavaryn;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public class TiledTemplateStructure extends Structure {
    public static final Identifier TYPE_ID = Antarchy.id("tiled_template");

    public record Tile(Identifier template, BlockPos offset) {
        public static final Codec<Tile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("template").forGetter(Tile::template),
                BlockPos.CODEC.fieldOf("offset").forGetter(Tile::offset)
        ).apply(instance, Tile::new));
    }

    public static final MapCodec<TiledTemplateStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            Tile.CODEC.listOf().fieldOf("tiles").forGetter(s -> s.tiles),
            BlockPos.CODEC.fieldOf("size").forGetter(s -> s.size),
            Codec.INT.fieldOf("floor_offset").forGetter(s -> s.floorOffset),
            Codec.INT.fieldOf("min_floor_y").forGetter(s -> s.minFloorY),
            Codec.INT.fieldOf("max_floor_y").forGetter(s -> s.maxFloorY),
            Codec.INT.optionalFieldOf("probe_radius", 40).forGetter(s -> s.probeRadius),
            Codec.INT.optionalFieldOf("biome_probe_height", 8).forGetter(s -> s.biomeProbeHeight)
    ).apply(instance, TiledTemplateStructure::new));

    private static final int FLOOR_STEP = 4;

    private final List<Tile> tiles;
    private final BlockPos size;
    private final int floorOffset;
    private final int minFloorY;
    private final int maxFloorY;
    private final int probeRadius;
    private final int biomeProbeHeight;

    public TiledTemplateStructure(StructureSettings settings, List<Tile> tiles, BlockPos size, int floorOffset,
                                  int minFloorY, int maxFloorY, int probeRadius, int biomeProbeHeight) {
        super(settings);
        this.tiles = tiles;
        this.size = size;
        this.floorOffset = floorOffset;
        this.minFloorY = minFloorY;
        this.maxFloorY = maxFloorY;
        this.probeRadius = probeRadius;
        this.biomeProbeHeight = biomeProbeHeight;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        WorldgenRandom random = context.random();
        Rotation rotation = Rotation.getRandom(random);
        List<Integer> floors = new ArrayList<>();
        for (int y = this.minFloorY; y <= this.maxFloorY; y += FLOOR_STEP) {
            floors.add(y);
        }
        Collections.shuffle(floors, new Random(random.nextLong()));
        for (int floor : floors) {
            if (this.biomesHold(context, x, floor + this.biomeProbeHeight, z)) {
                return Optional.of(new GenerationStub(new BlockPos(x, floor + this.biomeProbeHeight, z),
                        builder -> this.place(context, builder, x, floor, z, rotation)));
            }
        }
        return Optional.empty();
    }

    private boolean biomesHold(GenerationContext context, int x, int y, int z) {
        var resolver = context.biomeSource().createResolver(context.randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED));
        int[][] probes = {{0, 0}, {this.probeRadius, 0}, {-this.probeRadius, 0}, {0, this.probeRadius}, {0, -this.probeRadius}};
        for (int[] probe : probes) {
            var biome = resolver.getNoiseBiome(QuartPos.fromBlock(x + probe[0]), QuartPos.fromBlock(y), QuartPos.fromBlock(z + probe[1]));
            if (!context.validBiome().test(biome)) {
                return false;
            }
        }
        return true;
    }

    private void place(GenerationContext context, StructurePiecesBuilder builder, int x, int floor, int z, Rotation rotation) {
        BlockPos centre = new BlockPos(this.size.getX() / 2, this.floorOffset, this.size.getZ() / 2).rotate(rotation);
        BlockPos origin = new BlockPos(x - centre.getX(), floor - this.floorOffset, z - centre.getZ());
        for (Tile tile : this.tiles) {
            BlockPos pos = origin.offset(tile.offset().rotate(rotation));
            builder.addPiece(new TiledTemplatePiece(context.structureTemplateManager(), tile.template(), pos, rotation));
        }
    }

    @Override
    public StructureType<?> type() {
        return BuiltInRegistries.STRUCTURE_TYPE.getOptional(TYPE_ID).orElseThrow();
    }
}
