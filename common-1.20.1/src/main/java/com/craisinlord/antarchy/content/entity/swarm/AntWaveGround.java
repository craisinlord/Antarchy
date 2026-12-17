package com.craisinlord.antarchy.content.entity.swarm;

import com.craisinlord.antarchy.content.AntarchyTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class AntWaveGround {
    private static final float HARDEST = 5.0F;
    private static final double SKIRTING = 0.6D;
    private static final double NONE = Double.NEGATIVE_INFINITY;

    private AntWaveGround() {
    }

    static boolean smashable(Level level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.hasBlockEntity() || state.is(AntarchyTags.Blocks.ANT_WAVE_CLIMBS) || state.is(BlockTags.WITHER_IMMUNE)) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0.0F && hardness <= HARDEST
                && (state.is(Blocks.COBWEB) || !state.getCollisionShape(level, pos).isEmpty());
    }

    public static double footing(Level level, double x, double z, double base, boolean smashes, int rise, int drop) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(base + 0.01D), Mth.floor(z));
        if (!level.hasChunkAt(pos)) {
            return base;
        }
        double top = top(level, pos, base, smashes);
        if (top != NONE) {
            for (int i = 0; i < rise; i++) {
                double next = top(level, pos.move(Direction.UP), base, smashes);
                if (next == NONE) {
                    return top;
                }
                top = next;
            }
            return top;
        }
        for (int i = 0; i < drop; i++) {
            top = top(level, pos.move(Direction.DOWN), base, smashes);
            if (top != NONE) {
                return top;
            }
        }
        return Double.NaN;
    }

    static double headroom(Level level, double x, double z, double floor, double base, boolean smashes, int most) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int from = Mth.ceil(floor - 0.01D);
        for (int y = from; y < from + most; y++) {
            if (top(level, pos.set(Mth.floor(x), y, Mth.floor(z)), base, smashes) != NONE) {
                return y - floor;
            }
        }
        return most;
    }

    private static double top(Level level, BlockPos pos, double base, boolean smashes) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return NONE;
        }
        FluidState fluid = state.getFluidState();
        double top = fluid.isEmpty() ? NONE : pos.getY() + fluid.getHeight(level, pos);
        VoxelShape shape = state.getCollisionShape(level, pos);
        if (!shape.isEmpty()) {
            double solid = pos.getY() + shape.max(Direction.Axis.Y);
            if (!smashes || solid <= base + SKIRTING || !smashable(level, pos, state)) {
                top = Math.max(top, solid);
            }
        }
        return top;
    }
}
