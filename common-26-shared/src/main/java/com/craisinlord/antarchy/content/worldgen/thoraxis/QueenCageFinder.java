package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.content.block.entity.QueenTrailSpawnMarkerBlockEntity;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

public final class QueenCageFinder {
    private static final int SEARCH_RADIUS = 100;
    private static final int MAX_SITE_CHECKS = 8;

    private QueenCageFinder() {
    }

    @Nullable
    public static QueenCageLayout nearestKnown(ServerLevel level, int originX, int originZ) {
        List<QueenCageLayout> cages = candidates(level, originX, originZ);
        return cages.isEmpty() ? null : cages.getFirst();
    }

    private static List<QueenCageLayout> candidates(ServerLevel level, int originX, int originZ) {
        List<QueenCageLayout> cages = new ArrayList<>(QueenCages.get(level).known());
        cages.sort(Comparator.comparingDouble(cage -> distanceSquared(originX, originZ, cage)));
        return cages;
    }

    @Nullable
    private static QueenCageLayout generated(ServerLevel level, int originX, int originZ) {
        Optional<Holder.Reference<Structure>> holder = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .get(QueenCageStructure.KEY);
        if (holder.isEmpty()) {
            return null;
        }
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                HolderSet.direct(holder.get()), new BlockPos(originX, 0, originZ), SEARCH_RADIUS, false);
        if (found == null) {
            return null;
        }
        ChunkPos chunk = new ChunkPos(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4);
        StructureStart start = level.getChunk(chunk.x(), chunk.z(), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(holder.get().value());
        QueenCageLayout cage = start == null ? null : QueenCageStructure.cageOf(start);
        if (cage != null) {
            QueenCages.get(level).remember(cage);
        }
        return cage;
    }

    @Nullable
    public static NearestSite findNearestSite(ServerLevel thoraxis, int originX, int originZ) {
        generated(thoraxis, originX, originZ);
        List<QueenCageLayout> cages = candidates(thoraxis, originX, originZ);
        int checks = Math.min(MAX_SITE_CHECKS, cages.size());
        for (int index = 0; index < checks; index++) {
            QueenCageLayout cage = cages.get(index);
            BlockPos markerPos = cage.markerPos();
            thoraxis.getChunk(markerPos.getX() >> 4, markerPos.getZ() >> 4);
            if (thoraxis.getBlockEntity(markerPos) instanceof QueenTrailSpawnMarkerBlockEntity marker) {
                marker.adopt(thoraxis);
                if (marker.isConfigured() && marker.getSiteId() == cage.id()) {
                    return new NearestSite(cage, marker);
                }
            }
        }
        return null;
    }

    public record NearestSite(QueenCageLayout cage, QueenTrailSpawnMarkerBlockEntity marker) {
    }

    public static double distanceSquared(int originX, int originZ, QueenCageLayout cage) {
        double dx = cage.centerX() - originX;
        double dz = cage.centerZ() - originZ;
        return dx * dx + dz * dz;
    }
}
