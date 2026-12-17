package com.craisinlord.antarchy.content.worldgen.cavaryn;

import com.craisinlord.antarchy.content.block.HangingCreeprootsBlock;
import com.craisinlord.antarchy.content.block.MoltingVinesBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class CavarynFoliageGuard {
    private CavarynFoliageGuard() {
    }

    static boolean canReadNeighborhood(LevelAccessor level, BlockPos center) {
        return !(level instanceof WorldGenRegion region)
                || (region.isWithinWriteZone(center.offset(-1, 0, -1))
                && region.isWithinWriteZone(center.offset(1, 0, 1)));
    }

    public static boolean isFoliageNearby(LevelAccessor level, BlockPos center) {
        if (isFoliage(level.getBlockState(center))) {
            return true;
        }
        for (Direction direction : Direction.values()) {
            if (isFoliage(level.getBlockState(center.relative(direction)))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isFoliage(BlockState state) {
        return state.getBlock() instanceof VineBlock
                || state.getBlock() instanceof HangingCreeprootsBlock
                || state.getBlock() instanceof MoltingVinesBlock;
    }
}
