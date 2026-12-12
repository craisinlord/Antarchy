package com.craisinlord.antarchy.content.boss.ground;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class GroundSurface {
    public static final int REACH_UP = 4;
    public static final int REACH_DOWN = 4;
    public static final int NONE = Integer.MIN_VALUE;

    private GroundSurface() {
    }

    public static int topBlock(Level level, int x, int z, double baseY) {
        return floorBlock(level, x, z, baseY, false);
    }

    public static int floorBlock(Level level, int x, int z, double baseY, boolean upsideDown) {
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return NONE;
        }
        int up = upsideDown ? -1 : 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int y = Mth.floor(baseY + 0.01D * up);
        if (shape(level, pos.set(x, y, z)).isEmpty()) {
            for (int drop = 1; drop <= REACH_DOWN; drop++) {
                if (!shape(level, pos.set(x, y - drop * up, z)).isEmpty()) {
                    return y - drop * up;
                }
            }
            return NONE;
        }
        for (int rise = 1; rise <= REACH_UP; rise++) {
            if (shape(level, pos.set(x, y + rise * up, z)).isEmpty()) {
                return y + (rise - 1) * up;
            }
        }
        return NONE;
    }

    public static double height(Level level, int x, int z, double baseY) {
        return height(level, x, z, baseY, false);
    }

    public static double height(Level level, int x, int z, double baseY, boolean upsideDown) {
        int y = floorBlock(level, x, z, baseY, upsideDown);
        if (y == NONE) {
            return Double.NaN;
        }
        VoxelShape shape = shape(level, new BlockPos(x, y, z));
        return y + (upsideDown ? shape.min(Direction.Axis.Y) : shape.max(Direction.Axis.Y));
    }

    public static VoxelShape shape(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos);
    }
}
