package com.craisinlord.antarchy.content.worldgen.thoraxis;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

public final class QueenCageBuilder {
    private QueenCageBuilder() {
    }

    public static boolean build(ServerLevel level, QueenCageLayout cage) {
        if (!(level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(QueenCageStructure.KEY).map(holder -> holder.value()).orElse(null) instanceof QueenCageStructure structure)) {
            return false;
        }
        List<StructurePiece> pieces = structure.assemble(level, cage);
        if (pieces.isEmpty()) {
            return false;
        }
        BoundingBox area = QueenCageGround.bounds(cage);
        for (int chunkX = area.minX() >> 4; chunkX <= area.maxX() >> 4; chunkX++) {
            for (int chunkZ = area.minZ() >> 4; chunkZ <= area.maxZ() >> 4; chunkZ++) {
                level.getChunk(chunkX, chunkZ);
            }
        }
        QueenCageGround.prepare(level, cage, area);
        for (StructurePiece piece : pieces) {
            if (piece instanceof PoolElementStructurePiece element) {
                element.place(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
                        piece.getBoundingBox(), cage.center(), false);
            }
        }
        QueenCages.get(level).remember(cage);
        return true;
    }
}
