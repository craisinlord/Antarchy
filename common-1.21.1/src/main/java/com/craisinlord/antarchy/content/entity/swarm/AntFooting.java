package com.craisinlord.antarchy.content.entity.swarm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

final class AntFooting {
    private static final int LOOK_UP = 2;
    private static final int LOOK_DOWN = 4;

    private AntFooting() {
    }

    static double floor(Level level, double x, double y, double z, double fallback) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = (int) Math.floor(y) + LOOK_UP;
        for (int blockY = top; blockY >= top - LOOK_UP - LOOK_DOWN; blockY--) {
            pos.set(x, blockY, z);
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double surface = blockY + shape.max(Direction.Axis.Y);
                if (surface <= y + LOOK_UP) {
                    return surface;
                }
            }
        }
        return fallback;
    }

    static double floorBelow(Level level, double x, double y, double z, int depth) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = (int) Math.floor(y) + LOOK_UP;
        for (int blockY = top; blockY >= top - LOOK_UP - depth; blockY--) {
            pos.set(x, blockY, z);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double surface = blockY + shape.max(Direction.Axis.Y);
                if (surface <= y + LOOK_UP) {
                    return surface;
                }
            }
        }
        return Double.NaN;
    }

    static boolean supported(Level level, double x, double y, double z, double drop) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (double below = 0.05D; below <= drop; below += 0.5D) {
            pos.set(x, y - below, z);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
