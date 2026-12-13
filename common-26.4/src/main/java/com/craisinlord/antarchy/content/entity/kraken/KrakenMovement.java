package com.craisinlord.antarchy.content.entity.kraken;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KrakenMovement {
    private static final int PATROL_SEARCH_RETRY_TICKS = 10;
    private static final float ORBIT_RATE_PHASE_ONE = 0.018F;
    private static final float ORBIT_RATE_PHASE_TWO = 0.026F;
    private static final float ORBIT_RATE_EASE = 0.0012F;
    private static final double ORBIT_RADIUS_PHASE_ONE = 14.0D;
    private static final double ORBIT_RADIUS_PHASE_TWO = 11.0D;
    private static final double ORBIT_WATER_BIAS = 0.06D;
    private static final int DESTINATION_REFRESH_TICKS = 6;
    private static final double WATERLINE_SUBMERGE = 18.0D;
    private static final double PATROL_RETURN_RANGE = 32.0D;
    private static final int WATER_SAMPLE_INTERVAL = 40;
    private static final int[] WATER_SAMPLE_RADII = {16, 32};
    private static final int STUCK_CHECK_INTERVAL = 40;
    private static final int STUCK_LIFT_TICKS = 40;
    private static final int STUCK_GIVE_UP_CHECKS = 6;
    private static final double STUCK_MIN_DISTANCE_SQR = 36.0D;
    private final KrakenEntity kraken;
    @Nullable
    private Vec3 patrolTarget;
    private int patrolRetargetTicks;
    private int patrolSearchRetryTicks;
    private float orbitAngle;
    private float orbitRate;
    private int destinationRefreshTicks;
    @Nullable
    private Vec3 progressDestination;
    private double progressDistanceSqr;
    private int progressCheckTicks;
    private int stuckChecks;
    private int stuckLiftTicks;
    private int strafeRetargetTicks;
    private float orbitDirection = 1.0F;

    KrakenMovement(KrakenEntity kraken) {
        this.kraken = kraken;
    }

    void tickPursuitMovement(LivingEntity target) {
        this.patrolTarget = null;
        if (!this.kraken.orbitInitialized) {
            this.kraken.orbitInitialized = true;
            this.orbitAngle = (float) Mth.atan2(this.kraken.getZ() - target.getZ(), this.kraken.getX() - target.getX());
            this.orbitRate = 0.0F;
            this.strafeRetargetTicks = 100 + this.kraken.getRandom().nextInt(100);
        }
        if (this.strafeRetargetTicks-- <= 0) {
            this.strafeRetargetTicks = 100 + this.kraken.getRandom().nextInt(100);
            if (this.kraken.getRandom().nextFloat() < 0.4F) {
                this.orbitDirection *= -1.0F;
            }
        }
        float wantedRate = this.orbitDirection * (this.kraken.isPhaseTwo() ? ORBIT_RATE_PHASE_TWO : ORBIT_RATE_PHASE_ONE);
        this.orbitRate += Math.clamp(wantedRate - this.orbitRate, -ORBIT_RATE_EASE, ORBIT_RATE_EASE);
        this.orbitAngle += this.orbitRate;

        if (this.kraken.edgeDistance(target) > KrakenEntity.BREACH_MIN_EDGE + 2.0D && this.kraken.getSensing().hasLineOfSight(target)) {
            this.kraken.kiteTicks++;
        } else {
            this.kraken.kiteTicks = Math.max(0, this.kraken.kiteTicks - 2);
        }

        Vec3 destination;
        if (this.stuckLiftTicks > 0) {
            this.stuckLiftTicks--;
            destination = this.kraken.position().add(0.0D, 6.0D, 0.0D);
            this.kraken.combatDestination = null;
        } else {
            destination = this.resolveCombatDestination(target);
            this.trackMovementProgress(destination, target);
        }
        this.kraken.getMoveControl().setWantedPosition(destination.x, destination.y, destination.z, this.kraken.isPhaseTwo() ? 1.2D : 1.1D);
    }

    void tickPatrolMovement() {
        if (this.stuckLiftTicks > 0) {
            this.stuckLiftTicks--;
            Vec3 lift = this.kraken.position().add(0.0D, 6.0D, 0.0D);
            this.kraken.getMoveControl().setWantedPosition(lift.x, lift.y, lift.z, 0.45D);
            return;
        }
        if (this.patrolRetargetTicks-- <= 0 || this.patrolTarget == null || this.kraken.position().distanceToSqr(this.patrolTarget) < 16.0D) {
            this.patrolRetargetTicks = 120 + this.kraken.getRandom().nextInt(80);
            if (this.patrolSearchRetryTicks > 0) {
                this.patrolSearchRetryTicks--;
                this.patrolTarget = this.kraken.position();
            } else {
                this.patrolTarget = this.findPatrolTarget();
            }
        }

        if (this.patrolTarget != null) {
            Vec3 destination = this.patrolTarget;
            this.trackMovementProgress(destination, null);
            this.kraken.getMoveControl().setWantedPosition(destination.x, destination.y, destination.z, 0.45D);
        }
    }

    private void trackMovementProgress(Vec3 destination, @Nullable LivingEntity target) {
        if (++this.progressCheckTicks < STUCK_CHECK_INTERVAL) {
            return;
        }
        this.progressCheckTicks = 0;
        double distanceSqr = this.kraken.position().distanceToSqr(destination);
        boolean sameGoal = this.progressDestination != null && this.progressDestination.distanceToSqr(destination) < 100.0D;
        boolean madeProgress = !sameGoal || Math.sqrt(this.progressDistanceSqr) - Math.sqrt(distanceSqr) >= 1.0D;
        this.progressDestination = destination;
        this.progressDistanceSqr = distanceSqr;
        if (madeProgress || distanceSqr <= STUCK_MIN_DISTANCE_SQR) {
            this.stuckChecks = Math.max(0, this.stuckChecks - 1);
            return;
        }
        this.stuckChecks++;
        this.stuckLiftTicks = STUCK_LIFT_TICKS;
        this.progressDestination = null;
        this.orbitDirection *= -1.0F;
        this.patrolTarget = null;
        if (this.stuckChecks >= STUCK_GIVE_UP_CHECKS) {
            this.stuckChecks = 0;
            if (target != null && !this.kraken.getSensing().hasLineOfSight(target)) {
                this.kraken.setTarget(null);
            }
        }
    }

    private Vec3 findPatrolTarget() {
        if (this.kraken.waterAnchor != null && this.kraken.anchorDistanceSqr(this.kraken) > PATROL_RETURN_RANGE * PATROL_RETURN_RANGE) {
            double x = this.kraken.waterAnchor.getX() + 0.5D;
            double z = this.kraken.waterAnchor.getZ() + 0.5D;
            return new Vec3(x, this.restingHeight(x, z), z);
        }

        BlockPos origin = this.kraken.blockPosition();
        Vec3 landFallback = null;
        for (int attempt = 0; attempt < 12; attempt++) {
            double x = origin.getX() + this.kraken.getRandom().nextInt(57) - 28 + 0.5D;
            double z = origin.getZ() + this.kraken.getRandom().nextInt(57) - 28 + 0.5D;
            if (!this.kraken.level().hasChunkAt(BlockPos.containing(x, this.kraken.getY(), z))) {
                continue;
            }
            double y = this.restingHeight(x, z);
            if (!this.isBodyClearAt(x, y, z)) {
                continue;
            }
            if (this.isWaterColumn(x, z)) {
                return new Vec3(x, y, z);
            }
            if (landFallback == null) {
                landFallback = new Vec3(x, y, z);
            }
        }

        if (landFallback != null) {
            return landFallback;
        }
        this.patrolSearchRetryTicks = PATROL_SEARCH_RETRY_TICKS;
        return this.kraken.position();
    }

    void tickWaterAnchor() {
        if (this.kraken.waterAnchor == null) {
            this.kraken.waterAnchor = this.kraken.blockPosition();
        }
        if (this.kraken.tickCount % WATER_SAMPLE_INTERVAL != 0) {
            return;
        }
        if (this.isWaterColumn(this.kraken.getX(), this.kraken.getZ())) {
            this.kraken.waterAnchor = this.kraken.blockPosition();
            return;
        }
        for (int radius : WATER_SAMPLE_RADII) {
            for (int direction = 0; direction < 8; direction++) {
                double angle = direction * Mth.TWO_PI / 8.0D;
                double x = this.kraken.getX() + Math.cos(angle) * radius;
                double z = this.kraken.getZ() + Math.sin(angle) * radius;
                if (this.isWaterColumn(x, z)) {
                    this.kraken.waterAnchor = BlockPos.containing(x, this.kraken.getY(), z);
                    return;
                }
            }
        }
    }

    private boolean isWaterColumn(double x, double z) {
        BlockPos column = BlockPos.containing(x, this.kraken.getY(), z);
        if (!this.kraken.level().hasChunkAt(column)) {
            return false;
        }
        int surface = this.kraken.level().getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ());
        return this.kraken.level().getFluidState(new BlockPos(column.getX(), surface - 1, column.getZ())).is(FluidTags.WATER);
    }

    private double groundHeight(double x, double z) {
        BlockPos column = BlockPos.containing(x, this.kraken.getY(), z);
        if (!this.kraken.level().hasChunkAt(column)) {
            return this.kraken.getY();
        }
        if (this.isWaterColumn(x, z)) {
            return this.kraken.level().getHeight(Heightmap.Types.OCEAN_FLOOR, column.getX(), column.getZ()) + 1.0D;
        }
        return this.kraken.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) + 1.0D;
    }

    private double restingHeight(double x, double z) {
        double ground = this.groundHeight(x, z);
        if (!this.isWaterColumn(x, z)) {
            return ground;
        }
        BlockPos column = BlockPos.containing(x, this.kraken.getY(), z);
        double surface = this.kraken.level().getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ());
        return Math.max(ground, surface - WATERLINE_SUBMERGE);
    }

    double combatHeight(double x, double z, LivingEntity target) {
        double ground = this.groundHeight(x, z);
        double y = Math.clamp(this.restingHeight(x, z), target.getY() - KrakenEntity.STRIKE_BAND_ABOVE + 4.0D, target.getY() + 2.0D);
        return Math.max(ground, y);
    }

    boolean isBodyClearAt(double x, double y, double z) {
        AABB box = this.kraken.getDimensions(this.kraken.getPose()).makeBoundingBox(x, y, z);
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        if (!this.kraken.level().hasChunksAt(min, max)) {
            return false;
        }
        return !this.kraken.level().getBlockCollisions(this.kraken, box).iterator().hasNext();
    }

    private Vec3 resolveCombatDestination(LivingEntity target) {
        if (--this.destinationRefreshTicks > 0 && this.kraken.combatDestination != null) {
            return this.kraken.combatDestination;
        }
        this.destinationRefreshTicks = DESTINATION_REFRESH_TICKS;

        double radius = this.kraken.isPhaseTwo() ? ORBIT_RADIUS_PHASE_TWO : ORBIT_RADIUS_PHASE_ONE;
        double x = target.getX() + Math.cos(this.orbitAngle) * radius;
        double z = target.getZ() + Math.sin(this.orbitAngle) * radius;

        if (!this.isWaterColumn(x, z) && this.kraken.waterAnchor != null) {
            double anchorBearing = Mth.atan2(this.kraken.waterAnchor.getZ() + 0.5D - target.getZ(), this.kraken.waterAnchor.getX() + 0.5D - target.getX());
            double difference = Mth.wrapDegrees((anchorBearing - this.orbitAngle) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
            this.orbitAngle += (float) Math.clamp(difference, -ORBIT_WATER_BIAS, ORBIT_WATER_BIAS);
        }

        double bob = Math.sin(this.kraken.tickCount * 0.05D) * 0.8D;
        double y = this.combatHeight(x, z, target) + bob;
        for (double raise = 0.0D; raise <= 16.0D; raise += 4.0D) {
            if (this.isBodyClearAt(x, y + raise, z)) {
                this.kraken.combatDestination = new Vec3(x, y + raise, z);
                return this.kraken.combatDestination;
            }
        }
        if (this.kraken.combatDestination == null) {
            this.kraken.combatDestination = this.kraken.position();
        }
        return this.kraken.combatDestination;
    }
}
