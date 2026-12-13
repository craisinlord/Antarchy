package com.craisinlord.antarchy.content.entity.flying_squirrel;

import com.craisinlord.antarchy.content.entity.flying_squirrel.FlyingSquirrelEntity.ClimbScanBuffers;
import com.craisinlord.antarchy.content.entity.flying_squirrel.FlyingSquirrelEntity.ClimbTarget;
import it.unimi.dsi.fastutil.ints.IntArrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SquirrelClimbSearch {
    private static final int MIN_CLIMB_HEIGHT = 5;
    private static final int MAX_CLIMB_HEIGHT = 18;
    private static final int GROUND_ESCAPE_MIN_CLIMB_HEIGHT = 12;
    private static final double SCORE_BOUND_EPSILON = 1.0E-6D;
    private static final ThreadLocal<ClimbScanBuffers> CLIMB_SCAN_BUFFERS = ThreadLocal.withInitial(ClimbScanBuffers::new);
    private final FlyingSquirrelEntity squirrel;

    SquirrelClimbSearch(FlyingSquirrelEntity squirrel) {
        this.squirrel = squirrel;
    }

    private double getClimbFaceOffset() {
        return Math.clamp(0.5D - this.squirrel.getBbWidth() * 0.5D + 0.04D, 0.16D, 0.30D);
    }

    @Nullable
    ClimbTarget findBestClimbTarget(boolean favorClimbing) {
        BlockPos origin = this.squirrel.blockPosition();
        int horizontalRange = favorClimbing ? 24 : 10;
        ClimbTarget bestTarget = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        int bestIndex = Integer.MAX_VALUE;
        int currentY = Mth.floor(this.squirrel.getY());
        int minimumTargetY = currentY + (favorClimbing ? Math.max(MIN_CLIMB_HEIGHT, GROUND_ESCAPE_MIN_CLIMB_HEIGHT) : MIN_CLIMB_HEIGHT);
        int maximumTargetY = currentY + MAX_CLIMB_HEIGHT;
        double heightWeight = favorClimbing ? 10.0D : 4.5D;
        double favorBonus = favorClimbing ? 20.0D : 0.0D;
        double posX = this.squirrel.getX();
        double posY = this.squirrel.getY();
        double posZ = this.squirrel.getZ();
        int minX = origin.getX() - horizontalRange;
        int minY = origin.getY() - 1;
        int minZ = origin.getZ() - horizontalRange;
        int width = horizontalRange * 2 + 1;
        int count = width * width * 3;
        ClimbScanBuffers buffers = CLIMB_SCAN_BUFFERS.get();
        int[] order = buffers.order;
        double[] walkDistances = buffers.walkDistances;
        double[] upperBounds = buffers.upperBounds;

        for (int index = 0; index < count; index++) {
            int x = minX + index % width;
            int layer = index / width;
            int y = minY + layer % 3;
            int z = minZ + layer / 3;
            double offsetX = posX - (x + 0.5D);
            double offsetY = posY - y;
            double offsetZ = posZ - (z + 0.5D);
            double walkDistance = Math.sqrt(offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ);
            walkDistances[index] = walkDistance;
            upperBounds[index] = climbScoreUpperBound(MAX_CLIMB_HEIGHT, heightWeight, walkDistance, currentY - y, favorBonus);
            order[index] = index;
        }

        IntArrays.quickSort(order, 0, count, (a, b) -> {
            int compare = Double.compare(upperBounds[b], upperBounds[a]);
            return compare != 0 ? compare : Integer.compare(a, b);
        });

        SquirrelBlockReader reader = new SquirrelBlockReader(this.squirrel.level());

        for (int k = 0; k < count; k++) {
            int index = order[k];
            if (upperBounds[index] + SCORE_BOUND_EPSILON < bestScore) {
                break;
            }

            int x = minX + index % width;
            int layer = index / width;
            int y = minY + layer % 3;
            int z = minZ + layer / 3;
            if (!FlyingSquirrelEntity.isOpenStandPos(reader, x, y, z)) {
                continue;
            }

            Direction attachDirection = this.findClimbAttachmentDirection(reader, x, y, z, null);
            if (attachDirection == null) {
                continue;
            }

            int reachableTopY = this.findHighestReachableClimbY(reader, x, y, z, maximumTargetY, attachDirection);
            if (reachableTopY < minimumTargetY) {
                continue;
            }

            double walkDistance = walkDistances[index];
            int maxClimbHeight = Math.min(MAX_CLIMB_HEIGHT, reachableTopY + 2 - currentY);
            if (climbScoreUpperBound(maxClimbHeight, heightWeight, walkDistance, currentY - y, favorBonus) + SCORE_BOUND_EPSILON < bestScore) {
                continue;
            }

            BlockPos topStandPos = this.findBestClimbPerch(reader, x, z, minimumTargetY, reachableTopY + 2, attachDirection, reachableTopY);
            if (topStandPos == null) {
                continue;
            }

            if (this.squirrel.recentFailedClimbTarget != null
                    && this.squirrel.recentFailedClimbCooldown > 0
                    && this.squirrel.recentFailedClimbTarget.closerThan(topStandPos, 4.0D)) {
                continue;
            }

            int climbHeight = topStandPos.getY() - currentY;
            if (climbHeight < MIN_CLIMB_HEIGHT || climbHeight > MAX_CLIMB_HEIGHT) {
                continue;
            }

            BlockPos baseStandPos = new BlockPos(x, y, z);
            double perchOffset = Vec3.atBottomCenterOf(topStandPos).distanceTo(Vec3.atBottomCenterOf(baseStandPos));
            double score = climbHeight * heightWeight - walkDistance - perchOffset * 0.6D;
            if (favorClimbing) {
                score += 20.0D;
            }
            if (score > bestScore || (score == bestScore && index < bestIndex)) {
                bestScore = score;
                bestIndex = index;
                bestTarget = new ClimbTarget(
                        baseStandPos,
                        topStandPos.immutable(),
                        attachDirection
                );
            }
        }

        return bestTarget;
    }

    private static double climbScoreUpperBound(int climbHeight, double heightWeight, double walkDistance, int baseDropBelowCurrent, double favorBonus) {
        return climbHeight * (heightWeight - 0.6D) - walkDistance - 0.6D * baseDropBelowCurrent + favorBonus;
    }

    private int findHighestReachableClimbY(SquirrelBlockReader reader, int x, int baseY, int z, int maxTargetY, Direction preferredDirection) {
        int highestOpenY = baseY;
        for (int y = baseY + 1; y <= maxTargetY; y++) {
            if (!this.isValidClimbColumnPos(reader, x, y, z, preferredDirection)) {
                break;
            }
            highestOpenY = y;
        }

        return highestOpenY;
    }

    private boolean hasSideClimbSupportAt(BlockPos pos) {
        return this.findClimbAttachmentDirection(pos, null) != null;
    }

    private boolean hasClimbSupportAt(BlockPos pos) {
        return this.hasSideClimbSupportAt(pos) || FlyingSquirrelEntity.isStandableSurface(this.squirrel.level().getBlockState(pos.above()));
    }

    boolean isValidClimbColumnPos(BlockPos pos, @Nullable Direction preferredDirection) {
        return this.isValidClimbColumnPos(new SquirrelBlockReader(this.squirrel.level()), pos.getX(), pos.getY(), pos.getZ(), preferredDirection);
    }

    boolean isValidClimbColumnPos(SquirrelBlockReader reader, int x, int y, int z, @Nullable Direction preferredDirection) {
        return FlyingSquirrelEntity.isOpenClimbPos(reader, x, y, z) && this.findClimbAttachmentDirection(reader, x, y, z, preferredDirection) != null;
    }

    Vec3 getClimbAttachPoint(BlockPos climbColumnPos, @Nullable Direction preferredDirection) {
        Direction attachDirection = this.findClimbAttachmentDirection(climbColumnPos, preferredDirection);
        double x = climbColumnPos.getX() + 0.5D;
        double y = climbColumnPos.getY();
        double z = climbColumnPos.getZ() + 0.5D;
        if (attachDirection == null) {
            return new Vec3(x, y, z);
        }
        double faceOffset = this.getClimbFaceOffset();
        switch (attachDirection) {
            case NORTH -> z -= faceOffset;
            case SOUTH -> z += faceOffset;
            case WEST -> x -= faceOffset;
            case EAST -> x += faceOffset;
        }
        return new Vec3(x, y, z);
    }

    @Nullable
    Direction findClimbAttachmentDirection(BlockPos pos, @Nullable Direction preferredDirection) {
        return this.findClimbAttachmentDirection(new SquirrelBlockReader(this.squirrel.level()), pos.getX(), pos.getY(), pos.getZ(), preferredDirection);
    }

    @Nullable
    Direction findClimbAttachmentDirection(SquirrelBlockReader reader, int x, int y, int z, @Nullable Direction preferredDirection) {
        if (preferredDirection != null
                && preferredDirection.getAxis().isHorizontal()
                && isValidClimbSupport(reader.getBlockState(x + preferredDirection.getStepX(), y, z + preferredDirection.getStepZ()))) {
            return preferredDirection;
        }
        Direction firstSolidDirection = null;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockState supportState = reader.getBlockState(x + direction.getStepX(), y, z + direction.getStepZ());
            if (supportState.is(BlockTags.LOGS)) {
                return direction;
            }
            if (firstSolidDirection == null && (supportState.isSolid() && !supportState.is(Blocks.COBWEB) && !supportState.is(Blocks.BAMBOO_SAPLING))) {
                firstSolidDirection = direction;
            }
        }
        return firstSolidDirection;
    }

    private static boolean isValidClimbSupport(BlockState state) {
        return state.is(BlockTags.LOGS)
                || ((state.isSolid() && !state.is(Blocks.COBWEB) && !state.is(Blocks.BAMBOO_SAPLING)) && !state.is(BlockTags.LEAVES))
                || state.is(BlockTags.LEAVES);
    }

    @Nullable
    private BlockPos findBestClimbPerch(SquirrelBlockReader reader, int baseX, int baseZ, int minimumY, int maximumY, Direction preferredDirection, int knownValidColumnTopY) {
        BlockPos bestStandPos = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int y = maximumY; y >= minimumY; y--) {
            if (!(y * 4.0D + 2.0D > bestScore)) {
                break;
            }

            int columnState = y <= knownValidColumnTopY ? 1 : 0;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) > 3) {
                        continue;
                    }

                    double horizontalOffset = Math.sqrt(dx * dx + dz * dz);
                    double baseScore = y * 4.0D - horizontalOffset * 1.5D;
                    if (!(baseScore + 2.0D > bestScore)) {
                        continue;
                    }

                    int standX = baseX + dx;
                    int standZ = baseZ + dz;
                    if (!FlyingSquirrelEntity.isOpenStandPos(reader, standX, y, standZ)) {
                        continue;
                    }

                    if (columnState == 0) {
                        columnState = this.isValidClimbColumnPos(reader, baseX, y, baseZ, preferredDirection) ? 1 : -1;
                    }
                    if (columnState < 0) {
                        continue;
                    }

                    if (this.findClimbAttachmentDirection(reader, standX, y, standZ, null) == null
                            && !FlyingSquirrelEntity.isStandableSurface(reader.getBlockState(standX, y + 1, standZ))) {
                        continue;
                    }

                    double score = baseScore;
                    if (FlyingSquirrelEntity.isAdjacentToLog(reader, standX, y, standZ)) {
                        score += 2.0D;
                    }
                    if (score > bestScore) {
                        bestScore = score;
                        bestStandPos = new BlockPos(standX, y, standZ);
                    }
                }
            }
        }

        return bestStandPos;
    }
}
