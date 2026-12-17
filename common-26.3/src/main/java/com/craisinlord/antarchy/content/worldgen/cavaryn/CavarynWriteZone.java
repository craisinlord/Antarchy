package com.craisinlord.antarchy.content.worldgen.cavaryn;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelAccessor;

final class CavarynWriteZone {
    private CavarynWriteZone() {
    }

    static boolean canReadNeighborhood(LevelAccessor level, BlockPos center) {
        return !(level instanceof WorldGenRegion region)
                || (region.isWithinWriteZone(center.offset(-1, 0, -1))
                && region.isWithinWriteZone(center.offset(1, 0, 1)));
    }
}
