package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.Optional;
import java.util.OptionalInt;

public class GrandCavernStructure extends Structure {
    public static final ResourceLocation TYPE_ID = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "grand_cavern");
    public static final MapCodec<GrandCavernStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
            com.mojang.serialization.Codec.INT.fieldOf("ground_offset").forGetter(s -> s.groundOffset),
            com.mojang.serialization.Codec.INT.optionalFieldOf("clearance", 90).forGetter(s -> s.clearance),
            com.mojang.serialization.Codec.INT.optionalFieldOf("probe_radius", 16).forGetter(s -> s.probeRadius),
            com.mojang.serialization.Codec.INT.optionalFieldOf("min_floor_y", 0).forGetter(s -> s.minFloorY),
            com.mojang.serialization.Codec.INT.optionalFieldOf("max_floor_y", 48).forGetter(s -> s.maxFloorY)
    ).apply(instance, GrandCavernStructure::new));

    private static final int PROBE_START = 6;
    private static final int BIOME_PROBE_HEIGHT = 32;

    private final Holder<StructureTemplatePool> startPool;
    private final int groundOffset;
    private final int clearance;
    private final int probeRadius;
    private final int minFloorY;
    private final int maxFloorY;

    public GrandCavernStructure(StructureSettings settings, Holder<StructureTemplatePool> startPool, int groundOffset,
                                int clearance, int probeRadius, int minFloorY, int maxFloorY) {
        super(settings);
        this.startPool = startPool;
        this.groundOffset = groundOffset;
        this.clearance = clearance;
        this.probeRadius = probeRadius;
        this.minFloorY = minFloorY;
        this.maxFloorY = maxFloorY;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        OptionalInt found = this.findFloor(context, x, z);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        int floor = found.getAsInt();
        int[][] probes = {{this.probeRadius, 0}, {-this.probeRadius, 0}, {0, this.probeRadius}, {0, -this.probeRadius}};
        for (int[] probe : probes) {
            NoiseColumn column = this.column(context, x + probe[0], z + probe[1]);
            if (!this.open(column, floor + PROBE_START, floor + this.clearance)) {
                return Optional.empty();
            }
        }
        int ground = floor + 1;
        return Optional.of(new GenerationStub(new BlockPos(x, ground + BIOME_PROBE_HEIGHT, z),
                builder -> this.place(context, builder, x, ground, z)));
    }

    private OptionalInt findFloor(GenerationContext context, int x, int z) {
        NoiseColumn column = this.column(context, x, z);
        for (int y = this.maxFloorY; y >= this.minFloorY; y--) {
            if (solid(column.getBlock(y)) && this.open(column, y + 1, y + this.clearance)) {
                return OptionalInt.of(y);
            }
        }
        return OptionalInt.empty();
    }

    private NoiseColumn column(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
    }

    private boolean open(NoiseColumn column, int fromY, int toY) {
        for (int y = fromY; y <= toY; y++) {
            if (!column.getBlock(y).isAir()) {
                return false;
            }
        }
        return true;
    }

    private static boolean solid(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty();
    }

    private void place(GenerationContext context, StructurePiecesBuilder builder, int x, int ground, int z) {
        WorldgenRandom random = context.random();
        StructureTemplateManager templates = context.structureTemplateManager();
        StructurePoolElement element = this.startPool.value().getRandomTemplate(random);
        Rotation rotation = Rotation.getRandom(random);
        PoolElementStructurePiece piece = new PoolElementStructurePiece(templates, element, BlockPos.ZERO,
                element.getGroundLevelDelta(), rotation, element.getBoundingBox(templates, BlockPos.ZERO, rotation),
                LiquidSettings.IGNORE_WATERLOGGING);
        BoundingBox box = piece.getBoundingBox();
        int centerX = (box.minX() + box.maxX()) / 2;
        int centerZ = (box.minZ() + box.maxZ()) / 2;
        piece.move(x - centerX, ground - this.groundOffset - box.minY(), z - centerZ);
        builder.addPiece(piece);
    }

    @Override
    public StructureType<?> type() {
        return BuiltInRegistries.STRUCTURE_TYPE.get(TYPE_ID);
    }
}
