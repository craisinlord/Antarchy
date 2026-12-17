package com.craisinlord.antarchy.content.computer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageFinder;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.craisinlord.antarchy.content.worldgen.elythia.KingsTreeGrid;
import com.craisinlord.antos.api.archive.ArchiveLocatorRegistry;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AntarchyArchiveLocators {
    private AntarchyArchiveLocators() {
    }

    public static void register() {
        ArchiveLocatorRegistry.register(Antarchy.id("queen"), (level, origin) -> {
            QueenCageFinder.NearestSite nearest = QueenCageFinder.findNearestSite(level, origin.getX(), origin.getZ());
            return nearest == null ? null : nearest.marker().getSpawnPos();
        });
        ArchiveLocatorRegistry.register(Antarchy.id("kings_tree"), (level, origin) -> {
            BlockPos center = KingsTreeGrid.nearestTreeCenter(origin);
            int surfaceY = level.getChunkSource().getGenerator().getFirstFreeHeight(center.getX(), center.getZ(),
                    Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
            return new BlockPos(center.getX(), surfaceY, center.getZ());
        });
        ArchiveLocatorRegistry.register(Antarchy.id("brutalfly"), (level, origin) -> {
            AABB searchArea = AABB.ofSize(Vec3.atCenterOf(origin), 1_024.0D, 1_024.0D, 1_024.0D);
            return level.getEntitiesOfClass(BrutalflyEntity.class, searchArea, BrutalflyEntity::isAlive)
                    .stream()
                    .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(Vec3.atCenterOf(origin))))
                    .map(entity -> entity.blockPosition())
                    .orElse(null);
        });
    }

}
