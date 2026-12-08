package com.craisinlord.antarchy.content.entity.flying_squirrel;

import com.craisinlord.antarchy.content.block.OuranwoodLeavesBlock;
import it.unimi.dsi.fastutil.ints.IntArrays;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SquirrelGlideTargets {
    private final FlyingSquirrelEntity squirrel;

    SquirrelGlideTargets(FlyingSquirrelEntity squirrel) {
        this.squirrel = squirrel;
    }

    @Nullable
    private BlockPos getRecentGlideTargetFrom(Vec3 launchFrom) {
        if (this.squirrel.recentGlideCooldown <= 0 || this.squirrel.recentGlideLaunch == null || this.squirrel.recentGlideTarget == null) {
            return null;
        }

        BlockPos launchPos = BlockPos.containing(launchFrom);
        return this.squirrel.recentGlideLaunch.closerThan(launchPos, 4.0D) ? this.squirrel.recentGlideTarget : null;
    }

    @Nullable
    BlockPos findFallGlideTarget() {
        BlockPos origin = this.squirrel.blockPosition();
        BlockPos bestPos = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        Vec3 motion = this.squirrel.getDeltaMovement();
        Vec3 preferredDirection = new Vec3(motion.x, 0.0D, motion.z);
        if (preferredDirection.lengthSqr() <= 1.0E-4D) {
            float yawRad = this.squirrel.getYRot() * ((float)Math.PI / 180.0F);
            preferredDirection = new Vec3(-Mth.sin(yawRad), 0.0D, Mth.cos(yawRad));
        }
        if (preferredDirection.lengthSqr() > 1.0E-4D) {
            preferredDirection = preferredDirection.normalize();
        }

        double posX = this.squirrel.getX();
        double posZ = this.squirrel.getZ();
        boolean hasPreferredDirection = preferredDirection.lengthSqr() > 1.0E-4D;
        BlockPos recentTarget = this.getRecentGlideTargetFrom(this.squirrel.position());
        int columnCount = 41 * 41;
        int[] columnOrder = new int[columnCount];
        double[] columnDistance = new double[columnCount];
        double[] columnAlignment = new double[columnCount];
        boolean[] columnAligned = new boolean[columnCount];
        double[] columnUpper = new double[columnCount];
        int sortedCount = 0;
        double maxDropTerm = Math.min(18.0D, 18.0D) * 0.8D;

        for (int column = 0; column < columnCount; column++) {
            int dx = column / 41 - 20;
            int dz = column % 41 - 20;
            double standCenterX = origin.getX() + dx + 0.5D;
            double standCenterZ = origin.getZ() + dz + 0.5D;
            double horizontalDistance = Math.sqrt((standCenterX - posX) * (standCenterX - posX)
                    + (standCenterZ - posZ) * (standCenterZ - posZ));
            if (horizontalDistance < 3.0D || horizontalDistance > 28.0D) {
                continue;
            }

            boolean aligned = false;
            double alignmentTerm = 0.0D;
            if (hasPreferredDirection) {
                Vec3 toTarget = new Vec3(standCenterX - posX, 0.0D, standCenterZ - posZ);
                if (toTarget.lengthSqr() > 1.0E-4D) {
                    double alignment = preferredDirection.dot(toTarget.normalize());
                    alignmentTerm = alignment * 10.0D;
                    aligned = true;
                }
            }

            double upper = horizontalDistance * 1.6D;
            upper += maxDropTerm;
            if (aligned) {
                upper += alignmentTerm;
            }
            upper += 4.0D;
            upper += 6.0D;

            columnDistance[column] = horizontalDistance;
            columnAlignment[column] = alignmentTerm;
            columnAligned[column] = aligned;
            columnUpper[column] = upper;
            columnOrder[sortedCount++] = column;
        }

        IntArrays.quickSort(columnOrder, 0, sortedCount, (a, b) -> {
            int compare = Double.compare(columnUpper[b], columnUpper[a]);
            return compare != 0 ? compare : Integer.compare(a, b);
        });

        SquirrelBlockReader reader = new SquirrelBlockReader(this.squirrel.level());
        int bestIndex = Integer.MAX_VALUE;

        for (int k = 0; k < sortedCount; k++) {
            int column = columnOrder[k];
            if (columnUpper[column] < bestScore) {
                break;
            }

            int x = origin.getX() + column / 41 - 20;
            int z = origin.getZ() + column % 41 - 20;
            double horizontalDistance = columnDistance[column];
            double alignmentTerm = columnAlignment[column];
            boolean aligned = columnAligned[column];

            for (int dy = -28; dy <= -2; dy++) {
                int supportY = origin.getY() + dy;
                if (reader.sectionHasOnlyAir(x, supportY, z)) {
                    dy = (supportY | 15) - origin.getY();
                    continue;
                }

                int standY = supportY + 1;
                double verticalDrop = origin.getY() - standY;
                double baseScore = horizontalDistance * 1.6D;
                baseScore += Math.min(verticalDrop, 18.0D) * 0.8D;
                if (aligned) {
                    baseScore += alignmentTerm;
                }
                int index = column * 27 + (dy + 28);
                double maxScore = baseScore + 4.0D + 6.0D;
                if (!(maxScore > bestScore || (maxScore == bestScore && index < bestIndex))) {
                    continue;
                }

                BlockState supportState = reader.getBlockState(x, supportY, z);
                if (!FlyingSquirrelEntity.isStandableSurface(supportState)) {
                    continue;
                }
                if (!reader.isAir(x, standY, z)) {
                    continue;
                }
                if (recentTarget != null && isWithinFourBlocks(recentTarget, x, standY, z)) {
                    continue;
                }

                double surfaceBonus = 0.0D;
                boolean hasSurfaceBonus = true;
                if (supportState.getBlock() instanceof OuranwoodLeavesBlock) {
                    surfaceBonus = 6.0D;
                } else if ((supportState.isSolid() && !supportState.is(Blocks.COBWEB) && !supportState.is(Blocks.BAMBOO_SAPLING))) {
                    surfaceBonus = 2.0D;
                } else {
                    hasSurfaceBonus = false;
                }

                double logScore = baseScore + 4.0D;
                if (hasSurfaceBonus) {
                    logScore += surfaceBonus;
                }
                if (!(logScore > bestScore || (logScore == bestScore && index < bestIndex))) {
                    continue;
                }

                double score;
                if (FlyingSquirrelEntity.isAdjacentToLog(reader, x, standY, z)) {
                    score = logScore;
                } else {
                    score = baseScore;
                    if (hasSurfaceBonus) {
                        score += surfaceBonus;
                    }
                }

                if (score > bestScore || (score == bestScore && index < bestIndex)) {
                    bestScore = score;
                    bestIndex = index;
                    bestPos = new BlockPos(x, standY, z);
                }
            }
        }

        if (bestPos == null) {
            bestPos = this.findFallbackFallLanding(preferredDirection);
        }

        return bestPos;
    }

    @Nullable
    BlockPos findBestGlideTarget() {
        BlockPos origin = this.squirrel.blockPosition();
        BlockPos bestPos = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        Vec3 from = this.squirrel.position();
        BlockPos recentTarget = this.getRecentGlideTargetFrom(from);
        SquirrelBlockReader reader = new SquirrelBlockReader(this.squirrel.level());

        for (int dx = -24; dx <= 24; dx++) {
            int x = origin.getX() + dx;
            double offsetX = x + 0.5D - from.x;
            for (int dz = -24; dz <= 24; dz++) {
                int z = origin.getZ() + dz;
                double offsetZ = z + 0.5D - from.z;
                double horizontalDistance = Math.sqrt(offsetX * offsetX + offsetZ * offsetZ);
                if (horizontalDistance < FlyingSquirrelEntity.MIN_GLIDE_DISTANCE || horizontalDistance > FlyingSquirrelEntity.MAX_GLIDE_DISTANCE) {
                    continue;
                }

                for (int dy = -32; dy <= -1; dy++) {
                    int supportY = origin.getY() + dy;
                    int standY = supportY + 1;
                    double score = FlyingSquirrelEntity.scoreGlideTargetFrom(from, x, standY, z);
                    if (!(score > bestScore)) {
                        continue;
                    }

                    if (!FlyingSquirrelEntity.isStandableSurface(reader.getBlockState(x, supportY, z))) {
                        continue;
                    }
                    if (!reader.isAir(x, standY, z) || !reader.isAir(x, standY + 1, z)) {
                        continue;
                    }
                    if (recentTarget != null && isWithinFourBlocks(recentTarget, x, standY, z)) {
                        continue;
                    }

                    bestScore = score;
                    bestPos = new BlockPos(x, standY, z);
                }
            }
        }

        return bestPos;
    }

    @Nullable
    private BlockPos findFallbackFallLanding(Vec3 preferredDirection) {
        if (preferredDirection.lengthSqr() <= 1.0E-4D) {
            return null;
        }

        BlockPos origin = this.squirrel.blockPosition();
        int minY = Math.max(this.squirrel.level().getMinY() + 1, origin.getY() - 40);
        SquirrelBlockReader reader = new SquirrelBlockReader(this.squirrel.level());

        for (int step = 4; step <= 18; step += 2) {
            int x = Mth.floor(this.squirrel.getX() + preferredDirection.x * step);
            int z = Mth.floor(this.squirrel.getZ() + preferredDirection.z * step);

            BlockPos landing = findLandingInColumn(reader, x, z, origin.getY() - 2, minY);
            if (landing != null) {
                return landing;
            }
        }

        return null;
    }

    @Nullable
    BlockPos findForcedFallLanding() {
        Vec3 preferredDirection = this.getPreferredGlideDirection();
        BlockPos origin = this.squirrel.blockPosition();
        int minY = Math.max(this.squirrel.level().getMinY() + 1, origin.getY() - 96);
        SquirrelBlockReader reader = new SquirrelBlockReader(this.squirrel.level());

        for (int forward = 4; forward <= 20; forward += 2) {
            double sampleX = this.squirrel.getX() + preferredDirection.x * forward;
            double sampleZ = this.squirrel.getZ() + preferredDirection.z * forward;

            BlockPos landing = findLandingInColumn(reader, Mth.floor(sampleX), Mth.floor(sampleZ), origin.getY() - 1, minY);
            if (landing != null && !this.squirrel.isRecentGlidePath(this.squirrel.position(), landing)) {
                return landing;
            }

            Vec3 side = new Vec3(-preferredDirection.z, 0.0D, preferredDirection.x);
            for (int lateral = 2; lateral <= 4; lateral += 2) {
                BlockPos leftLanding = findLandingInColumn(
                        reader,
                        Mth.floor(sampleX + side.x * lateral),
                        Mth.floor(sampleZ + side.z * lateral),
                        origin.getY() - 1,
                        minY
                );
                if (leftLanding != null && !this.squirrel.isRecentGlidePath(this.squirrel.position(), leftLanding)) {
                    return leftLanding;
                }

                BlockPos rightLanding = findLandingInColumn(
                        reader,
                        Mth.floor(sampleX - side.x * lateral),
                        Mth.floor(sampleZ - side.z * lateral),
                        origin.getY() - 1,
                        minY
                );
                if (rightLanding != null && !this.squirrel.isRecentGlidePath(this.squirrel.position(), rightLanding)) {
                    return rightLanding;
                }
            }
        }

        BlockPos directLanding = findLandingInColumn(reader, origin.getX(), origin.getZ(), origin.getY() - 1, minY);
        return directLanding != null && !this.squirrel.isRecentGlidePath(this.squirrel.position(), directLanding) ? directLanding : null;
    }

    @Nullable
    private static BlockPos findLandingInColumn(SquirrelBlockReader reader, int x, int z, int startY, int minY) {
        for (int y = startY; y >= minY; y--) {
            if (reader.sectionHasOnlyAir(x, y, z)) {
                y &= ~15;
                continue;
            }
            if (!FlyingSquirrelEntity.isStandableSurface(reader.getBlockState(x, y, z))) {
                continue;
            }

            if (reader.isAir(x, y + 1, z)) {
                return new BlockPos(x, y + 1, z);
            }
        }

        return null;
    }

    private static boolean isWithinFourBlocks(BlockPos pos, int x, int y, int z) {
        double dx = pos.getX() - x;
        double dy = pos.getY() - y;
        double dz = pos.getZ() - z;
        return dx * dx + dy * dy + dz * dz < 16.0D;
    }

    private Vec3 getPreferredGlideDirection() {
        Vec3 motion = this.squirrel.getDeltaMovement();
        Vec3 preferredDirection = new Vec3(motion.x, 0.0D, motion.z);
        if (preferredDirection.lengthSqr() > 1.0E-4D) {
            return preferredDirection.normalize();
        }

        float yawRad = this.squirrel.getYRot() * ((float)Math.PI / 180.0F);
        return new Vec3(-Mth.sin(yawRad), 0.0D, Mth.cos(yawRad)).normalize();
    }
}
