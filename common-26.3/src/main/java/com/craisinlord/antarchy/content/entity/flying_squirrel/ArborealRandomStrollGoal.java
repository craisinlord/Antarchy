package com.craisinlord.antarchy.content.entity.flying_squirrel;

import it.unimi.dsi.fastutil.ints.IntArrays;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

class ArborealRandomStrollGoal extends WaterAvoidingRandomStrollGoal {
    private static final int INTERVAL = 80;

    private final FlyingSquirrelEntity squirrel;

    ArborealRandomStrollGoal(FlyingSquirrelEntity squirrel) {
        super(squirrel, 1.0D, INTERVAL);
        this.squirrel = squirrel;
    }

    @Override
    public boolean canUse() {
        if (this.squirrel.isOrderedToSit()) {
            return false;
        }

        if (!this.squirrel.onGround()
                && !this.squirrel.isClimbingTrunk()
                && !this.squirrel.isAtStandPos(this.squirrel.blockPosition())
                && !FlyingSquirrelEntity.hasNearbyCanopy(
                this.squirrel.level(),
                this.squirrel.blockPosition())) {
            return false;
        }
        if (this.squirrel.isGliding()) {
            return false;
        }

        if (this.squirrel.isClimbingTrunk()) {
            return false;
        }

        if (this.squirrel.isPickingUpNut()) {
            return false;
        }

        if (this.squirrel.getWanderCooldown() > 0) {
            return false;
        }

        return super.canUse();
    }

    @Override
    @Nullable
    protected Vec3 getPosition() {
        BlockPos target = this.findBestArborealDestination();
        if (target != null) {
            return Vec3.atBottomCenterOf(target);
        }
        return super.getPosition();
    }

    @Override
    public void start() {
        BlockPos target = BlockPos.containing(this.wantedX, this.wantedY, this.wantedZ);
        this.squirrel.requestTravelTo(target, this.speedModifier, "arboreal_wander");
    }

    @Override
    public void stop() {
        super.stop();

        if (!this.squirrel.isGliding()) {
            this.squirrel.setWanderCooldown(
                    25 + this.squirrel.getRandom().nextInt(35)
            );
        }
    }

    @Nullable
    private BlockPos findBestArborealDestination() {
        BlockPos origin = this.squirrel.blockPosition();
        double heightBias = this.getHeightBias(origin);

        int horizontalRange = Mth.floor(Mth.lerp(heightBias, 24.0D, 30.0D));
        int verticalDown = Mth.floor(Mth.lerp(heightBias, 8.0D, 4.0D));
        int verticalUp = Mth.floor(Mth.lerp(heightBias, 30.0D, 40.0D));

        double posX = this.squirrel.getX();
        double posY = this.squirrel.getY();
        double posZ = this.squirrel.getZ();
        double minPreferredRise = Mth.lerp(heightBias, 0.0D, 8.0D);
        double riseWeight = Mth.lerp(heightBias, 3.0D, 5.5D);
        double distanceWeight = Mth.lerp(heightBias, 1.1D, 0.9D);
        double highRiseBonus = Mth.lerp(heightBias, 10.0D, 18.0D);
        double dropWeight = Mth.lerp(heightBias, 0.75D, 0.15D);

        int minX = origin.getX() - horizontalRange;
        int minY = origin.getY() - verticalDown;
        int minZ = origin.getZ() - horizontalRange;
        int width = horizontalRange * 2 + 1;
        int height = verticalDown + verticalUp + 1;

        double[] columnDistance = new double[width * width];
        double maxHorizontalDistance = 0.0D;
        for (int column = 0; column < columnDistance.length; column++) {
            int x = minX + column % width;
            int z = minZ + column / width;
            double dx = x + 0.5D - posX;
            double dz = z + 0.5D - posZ;
            double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
            columnDistance[column] = horizontalDistance;
            maxHorizontalDistance = Math.max(maxHorizontalDistance, horizontalDistance);
        }

        int[] layerOrder = new int[height];
        double[] layerUpper = new double[height];
        int layerCount = 0;
        for (int layer = 0; layer < height; layer++) {
            double dy = minY + layer - posY;
            if (heightBias > 0.15D && dy < minPreferredRise) {
                continue;
            }
            layerUpper[layer] = this.scoreDestination(18.0D, dy, maxHorizontalDistance, heightBias, riseWeight, distanceWeight, highRiseBonus, dropWeight);
            layerOrder[layerCount++] = layer;
        }

        IntArrays.quickSort(layerOrder, 0, layerCount, (a, b) -> {
            int compare = Double.compare(layerUpper[b], layerUpper[a]);
            return compare != 0 ? compare : Integer.compare(a, b);
        });

        SquirrelBlockReader reader = new SquirrelBlockReader(this.squirrel.level());
        int bestX = 0;
        int bestY = 0;
        int bestZ = 0;
        int bestIndex = -1;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (int k = 0; k < layerCount; k++) {
            int layer = layerOrder[k];
            if (layerUpper[layer] < bestScore) {
                break;
            }

            int y = minY + layer;
            if (this.isSupportLayerEmpty(reader, minX, minZ, width, y - 1)) {
                continue;
            }
            double dy = y - posY;
            for (int column = 0; column < columnDistance.length; column++) {
                double horizontalDistance = columnDistance[column];
                if (horizontalDistance < 6.0D) {
                    continue;
                }

                int index = ((column / width) * height + layer) * width + column % width;
                double maxScore = this.scoreDestination(18.0D, dy, horizontalDistance, heightBias, riseWeight, distanceWeight, highRiseBonus, dropWeight);
                if (!(maxScore > bestScore || (maxScore == bestScore && index < bestIndex))) {
                    continue;
                }

                int x = minX + column % width;
                int z = minZ + column / width;
                if (this.squirrel.isAtStandPos(x, y, z)) {
                    continue;
                }

                if (!FlyingSquirrelEntity.isOpenStandPos(reader, x, y, z)) {
                    continue;
                }

                boolean nearLog = FlyingSquirrelEntity.isAdjacentToLog(reader, x, y, z);
                double canopyScore = this.scoreDestination(nearLog ? 18.0D : 10.0D, dy, horizontalDistance, heightBias, riseWeight, distanceWeight, highRiseBonus, dropWeight);
                if (!(canopyScore > bestScore || (canopyScore == bestScore && index < bestIndex))) {
                    continue;
                }

                boolean nearCanopy = FlyingSquirrelEntity.hasNearbyCanopy(reader, x, y, z);
                if (!nearCanopy && !nearLog) {
                    continue;
                }

                double score = nearCanopy
                        ? canopyScore
                        : this.scoreDestination(8.0D, dy, horizontalDistance, heightBias, riseWeight, distanceWeight, highRiseBonus, dropWeight);

                if (score > bestScore || (score == bestScore && index < bestIndex)) {
                    bestScore = score;
                    bestIndex = index;
                    bestX = x;
                    bestY = y;
                    bestZ = z;
                }
            }
        }

        return bestIndex < 0 ? null : new BlockPos(bestX, bestY, bestZ);
    }

    private boolean isSupportLayerEmpty(SquirrelBlockReader reader, int minX, int minZ, int width, int supportY) {
        int maxChunkX = (minX + width - 1) >> 4;
        int maxChunkZ = (minZ + width - 1) >> 4;
        for (int chunkX = minX >> 4; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minZ >> 4; chunkZ <= maxChunkZ; chunkZ++) {
                if (!reader.sectionHasOnlyAir(chunkX << 4, supportY, chunkZ << 4)) {
                    return false;
                }
            }
        }
        return true;
    }

    private double scoreDestination(double baseScore, double dy, double horizontalDistance, double heightBias,
                                    double riseWeight, double distanceWeight, double highRiseBonus, double dropWeight) {
        double score = baseScore;

        score += Math.max(dy, 0.0D) * riseWeight;
        score += Math.min(horizontalDistance, 24.0D) * distanceWeight;

        if (dy <= -4.0D && horizontalDistance >= 10.0D) {
            score += 18.0D * (1.0D - heightBias);
        }

        if (dy >= 12.0D) {
            score += highRiseBonus;
        }
        if (horizontalDistance >= 12.0D) {
            score += 12.0D;
        }
        if (horizontalDistance >= 18.0D) {
            score += 10.0D;
        }

        if (dy < -2.0D) {
            score += dy * dropWeight;
        }

        return score;
    }

    private double getHeightBias(BlockPos origin) {
        double yBias = Mth.clampedMap(origin.getY(), 120.0D, 210.0D, 1.0D, 0.0D);
        if (origin.getY() >= 230) {
            yBias = 0.0D;
        }

        if (FlyingSquirrelEntity.isGroundEscapeSurface(
                this.squirrel.level().getBlockState(origin.below()))) {
            yBias = Math.min(1.0D, yBias + 0.15D);
        }

        return yBias;
    }
}
