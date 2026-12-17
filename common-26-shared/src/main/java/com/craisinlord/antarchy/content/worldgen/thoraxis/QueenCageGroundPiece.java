package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public final class QueenCageGroundPiece extends StructurePiece {
    public static final Identifier TYPE_ID = Antarchy.id("queen_cage_ground");
    private QueenCageLayout cage;

    public QueenCageGroundPiece(QueenCageLayout cage) {
        super(BuiltInRegistries.STRUCTURE_PIECE.getValue(TYPE_ID), 0, QueenCageGround.bounds(cage));
        this.cage = cage;
    }

    public QueenCageGroundPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(BuiltInRegistries.STRUCTURE_PIECE.getValue(TYPE_ID), tag);
        this.cage = QueenCageLayout.custom(tag.getIntOr("X", 0), tag.getIntOr("Z", 0));
    }

    public QueenCageLayout cage() {
        return this.cage;
    }

    @Override
    public void move(int x, int y, int z) {
        super.move(x, y, z);
        this.cage = QueenCageLayout.custom(this.cage.centerX() + x, this.cage.centerZ() + z);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", this.cage.centerX());
        tag.putInt("Z", this.cage.centerZ());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox area, ChunkPos chunk, BlockPos pivot) {
        QueenCageGround.prepare(level, this.cage, area);
    }
}
