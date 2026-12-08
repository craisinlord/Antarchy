package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity.FightPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class BrutalflyFlight {
    private static final double FLY_SPEED_SCALE = 0.55D;
    private static final int ORBIT_REFRESH_INTERVAL_TICKS = 5;
    private static final double ORBIT_TANGENTIAL_RATIO = 0.7D;
    private static final double ORBIT_MAX_RATE = 0.09D;
    private static final double ORBIT_RATE_STEP = 0.004D;
    private static final double ORBIT_RADIUS_STEP = 0.08D;
    private static final double ORBIT_HEIGHT_STEP = 0.05D;
    private static final double ORBIT_BOB = 0.5D;
    private static final double ORBIT_MIN_HEIGHT = 0.6D;
    private static final float ORBIT_FLIP_CHANCE = 0.25F;
    private static final int ORBIT_STUCK_LIMIT = 30;
    private static final double[] ORBIT_RADIUS_SCALES = {1.0D, 0.65D};
    private static final double[] ORBIT_HEIGHT_OFFSETS = {0.0D, -1.2D, 1.5D};
    private static final int PATROL_RETARGET_TICKS = 60;
    private static final int PATROL_FAILED_RETRY_TICKS = 20;
    private static final int PATROL_GROUND_SCAN = 12;
    private final BrutalflyEntity brutalfly;
    private int strafeTicks;
    private float orbitDirection = 1.0F;
    private double currentStrafeRadius = 7.5D;
    private double currentFlightHeight = 4.0D;
    private double wantedStrafeRadius = 7.5D;
    private double wantedFlightHeight = 4.0D;
    private int patrolRetargetTicks;
    private int nextPatrolSearchTick;

    BrutalflyFlight(BrutalflyEntity brutalfly) {
        this.brutalfly = brutalfly;
    }

    void tickPatrol() {
        Vec3 destination = this.brutalfly.patrolTarget;
        if (destination == null || this.brutalfly.distanceToSqr(destination) < 4.0D || --this.patrolRetargetTicks <= 0) {
            destination = null;
            this.brutalfly.patrolTarget = null;
            if (this.brutalfly.tickCount >= this.nextPatrolSearchTick) {
                destination = this.findPatrolPoint();
                this.brutalfly.patrolTarget = destination;
                this.patrolRetargetTicks = PATROL_RETARGET_TICKS;
                if (destination == null) {
                    this.nextPatrolSearchTick = this.brutalfly.tickCount + PATROL_FAILED_RETRY_TICKS;
                }
            }
        }

        if (destination != null) {
            this.brutalfly.getMoveControl().setWantedPosition(destination.x, destination.y, destination.z, 0.8D);
        }
    }

    @Nullable
    private Vec3 findPatrolPoint() {
        double x = this.brutalfly.getX() + this.brutalfly.getRandom().nextDouble() * 14.0D - 7.0D;
        double z = this.brutalfly.getZ() + this.brutalfly.getRandom().nextDouble() * 14.0D - 7.0D;
        BlockPos.MutableBlockPos cursor = BlockPos.containing(x, this.brutalfly.getY(), z).mutable();
        if (!this.brutalfly.level().hasChunkAt(cursor)) {
            return null;
        }
        double groundY = this.brutalfly.getY() - 3.0D;
        for (int i = 0; i < PATROL_GROUND_SCAN; i++) {
            if (!this.brutalfly.level().getBlockState(cursor).getCollisionShape(this.brutalfly.level(), cursor).isEmpty()) {
                groundY = cursor.getY() + 1.0D;
                break;
            }
            cursor.move(0, -1, 0);
        }
        double preferredY = groundY + 3.5D + this.brutalfly.getRandom().nextDouble() * 1.5D;
        if (this.isFlightPointClear(x, preferredY, z)) {
            return new Vec3(x, preferredY, z);
        }
        double lowY = groundY + 1.5D;
        return this.isFlightPointClear(x, lowY, z) ? new Vec3(x, lowY, z) : null;
    }

    boolean isFlightPointClear(double x, double y, double z) {
        if (!this.brutalfly.level().hasChunkAt(BlockPos.containing(x, y, z))) {
            return false;
        }
        AABB box = this.brutalfly.getBoundingBox().move(x - this.brutalfly.getX(), y - this.brutalfly.getY(), z - this.brutalfly.getZ());
        return this.brutalfly.level().noCollision(this.brutalfly, box);
    }

    boolean isFlightRouteClear(Vec3 from, Vec3 to, double sampleSpacing) {
        double distance = from.distanceTo(to);
        int samples = Math.max(1, Math.min(14, Mth.ceil(distance / sampleSpacing)));
        for (int i = 1; i <= samples; i++) {
            Vec3 sample = from.lerp(to, i / (double) samples);
            if (!this.isFlightPointClear(sample.x, sample.y, sample.z)) {
                return false;
            }
        }
        return true;
    }

    void tickStrafeMovement(LivingEntity target, FightPhase phase, double speed) {
        if (target.getId() != this.brutalfly.orbitTargetId) {
            this.brutalfly.updateTargetSight(target);
        }
        if (--this.strafeTicks <= 0) {
            this.startNewStrafeCycle(phase);
        }

        this.currentStrafeRadius = Mth.approach((float) this.currentStrafeRadius, (float) this.wantedStrafeRadius, (float) ORBIT_RADIUS_STEP);
        this.currentFlightHeight = Mth.approach((float) this.currentFlightHeight, (float) this.wantedFlightHeight, (float) ORBIT_HEIGHT_STEP);
        double tangentialSpeed = this.flightTopSpeed(speed) * ORBIT_TANGENTIAL_RATIO;
        double wantedRate = this.orbitDirection * Math.min(ORBIT_MAX_RATE, tangentialSpeed / Math.max(1.0D, this.currentStrafeRadius));
        this.brutalfly.orbitRate = Mth.approach((float) this.brutalfly.orbitRate, (float) wantedRate, (float) ORBIT_RATE_STEP);
        this.brutalfly.orbitAngle += this.brutalfly.orbitRate;

        if ((this.brutalfly.horizontalCollision || (this.brutalfly.verticalCollision && !this.brutalfly.onGround())) && this.brutalfly.getDeltaMovement().lengthSqr() < 0.04D) {
            this.brutalfly.orbitStuckTicks += 2;
            if (this.brutalfly.orbitStuckTicks >= ORBIT_STUCK_LIMIT) {
                this.orbitDirection *= -1.0F;
                this.brutalfly.orbitStuckTicks = 0;
                this.brutalfly.orbitPoint = null;
            }
        } else if (this.brutalfly.orbitStuckTicks > 0) {
            this.brutalfly.orbitStuckTicks--;
        }

        if (this.brutalfly.orbitPoint == null || this.brutalfly.tickCount % ORBIT_REFRESH_INTERVAL_TICKS == 0) {
            this.brutalfly.orbitPoint = this.findOrbitPoint(target);
        }
        Vec3 point = this.brutalfly.orbitPoint;
        if (point != null) {
            this.brutalfly.getMoveControl().setWantedPosition(point.x, point.y, point.z, speed);
        } else {
            this.brutalfly.getMoveControl().setWantedPosition(target.getX(), target.getY() + this.currentFlightHeight, target.getZ(), speed);
        }
    }

    @Nullable
    private Vec3 findOrbitPoint(LivingEntity target) {
        Vec3 from = this.brutalfly.position();
        Vec3 eye = target.getEyePosition();
        Vec3 visibleless = null;
        double bob = Mth.sin((float) (this.brutalfly.orbitAngle * 1.5D)) * ORBIT_BOB;
        for (double radiusScale : ORBIT_RADIUS_SCALES) {
            double radius = this.currentStrafeRadius * radiusScale;
            double x = target.getX() + Math.cos(this.brutalfly.orbitAngle) * radius;
            double z = target.getZ() + Math.sin(this.brutalfly.orbitAngle) * radius;
            for (double heightOffset : ORBIT_HEIGHT_OFFSETS) {
                double y = target.getY() + Math.max(ORBIT_MIN_HEIGHT, this.currentFlightHeight + heightOffset + bob);
                if (!this.isFlightPointClear(x, y, z)) {
                    continue;
                }
                Vec3 candidate = new Vec3(x, y, z);
                if (!this.isFlightRouteClear(from, candidate, 4.0D)) {
                    continue;
                }
                if (this.hasClearSightFrom(candidate, eye)) {
                    return candidate;
                }
                if (visibleless == null) {
                    visibleless = candidate;
                }
            }
        }
        return visibleless;
    }

    private boolean hasClearSightFrom(Vec3 bodyPosition, Vec3 eye) {
        Vec3 viewpoint = bodyPosition.add(0.0D, this.brutalfly.getBbHeight() * 0.5D, 0.0D);
        return this.brutalfly.level().clip(new ClipContext(viewpoint, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.brutalfly)).getType() == HitResult.Type.MISS;
    }

    private void startNewStrafeCycle(FightPhase phase) {
        this.strafeTicks = phase.minStrafeTicks + this.brutalfly.getRandom().nextInt(phase.maxStrafeTicks - phase.minStrafeTicks + 1);
        this.wantedStrafeRadius = phase.minRadius + this.brutalfly.getRandom().nextDouble() * (phase.maxRadius - phase.minRadius);
        this.wantedFlightHeight = phase.minHeight + this.brutalfly.getRandom().nextDouble() * (phase.maxHeight - phase.minHeight);
        if (this.brutalfly.getRandom().nextFloat() < ORBIT_FLIP_CHANCE) {
            this.orbitDirection *= -1.0F;
        }
    }

    double flightTopSpeed(double speedModifier) {
        return this.brutalfly.getAttributeValue(Attributes.FLYING_SPEED) * speedModifier * FLY_SPEED_SCALE;
    }
}
