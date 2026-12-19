package com.craisinlord.antarchy.content.entity.rolly;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

record RollyRow(BlockPos start, Direction along, int length, int hungry, double need) {
    private static final int REACH = 8;
    private static final int LONGEST = 24;

    BlockPos end() {
        return this.start.relative(this.along, this.length - 1);
    }

    private static boolean isPlant(TamableAnimal mob, BlockPos pos) {
        return mob.level().getBlockState(pos).getBlock() instanceof CropBlock;
    }

    static <T extends TamableAnimal & RollyBall> boolean anyPlant(T mob) {
        BlockPos from = mob.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-REACH, -2, -REACH), from.offset(REACH, 2, REACH))) {
            if (mob.canGrow(pos)) {
                return true;
            }
        }
        return false;
    }

    static <T extends TamableAnimal & RollyBall> RollyRow best(T mob, int scraps) {
        BlockPos from = mob.blockPosition();
        RollyRow best = null;
        double bestScore = 0.0D;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-REACH, -2, -REACH), from.offset(REACH, 2, REACH))) {
            if (!isPlant(mob, pos)) {
                continue;
            }
            for (Direction along : new Direction[] {Direction.EAST, Direction.SOUTH}) {
                boolean atEdge = pos.get(along.getAxis()) == from.get(along.getAxis()) - REACH;
                boolean rowStart = atEdge || !isPlant(mob, pos.relative(along, -1));
                BlockPos first = pos.immutable();
                for (int i = 0; atEdge && i < LONGEST && isPlant(mob, first.relative(along, -1)); i++) {
                    first = first.relative(along, -1);
                }
                RollyRow row = rowStart ? measure(mob, first, along) : null;
                if (row == null) {
                    continue;
                }
                if (row.end().distSqr(from) < row.start().distSqr(from)) {
                    row = new RollyRow(row.end(), along.getOpposite(), row.length(), row.hungry(), row.need());
                }
                double score = Math.min(scraps, row.hungry()) + row.need() / row.hungry() - Math.sqrt(row.start().distSqr(from)) * 0.05D;
                if (best == null || score > bestScore) {
                    best = row;
                    bestScore = score;
                }
            }
        }
        return best;
    }

    private static <T extends TamableAnimal & RollyBall> RollyRow measure(T mob, BlockPos start, Direction along) {
        int hungry = 0;
        double need = 0.0D;
        int first = -1;
        int last = -1;
        for (int i = 0; i < LONGEST && isPlant(mob, start.relative(along, i)); i++) {
            if (mob.canGrow(start.relative(along, i))) {
                hungry++;
                BlockState state = mob.level().getBlockState(start.relative(along, i));
                need += state.getBlock() instanceof CropBlock crop ? 1.0D - crop.getAge(state) / (double) crop.getMaxAge() : 0.0D;
                last = i;
                if (first < 0) {
                    first = i;
                }
            }
        }
        return hungry == 0 ? null : new RollyRow(start.relative(along, first), along, last - first + 1, hungry, need);
    }
}
