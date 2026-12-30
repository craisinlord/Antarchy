package com.craisinlord.antarchy.content.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;

public final class WorldgenWriteZone {
    private static final int FEATURE_WRITE_RADIUS = 1;

    private WorldgenWriteZone() {
    }

    public static boolean contains(WorldGenRegion region, BlockPos pos) {
        ChunkPos center = region.getCenter();
        return Math.abs((pos.getX() >> 4) - center.x()) <= FEATURE_WRITE_RADIUS
                && Math.abs((pos.getZ() >> 4) - center.z()) <= FEATURE_WRITE_RADIUS;
    }
}
