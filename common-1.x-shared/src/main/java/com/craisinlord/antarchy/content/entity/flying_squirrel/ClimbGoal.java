package com.craisinlord.antarchy.content.entity.flying_squirrel;

import com.craisinlord.antarchy.content.entity.flying_squirrel.FlyingSquirrelEntity.ClimbTarget;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

class ClimbGoal extends Goal {
    private final FlyingSquirrelEntity squirrel;
    @Nullable
    private ClimbTarget target;
    @Nullable
    private Direction activeAttachDirection;
    private int repathDelay;
    private int climbTicks;
    private int approachTicks;
    private int searchCooldown;
    private int noProgressTicks;
    private double lastDistanceToBase;
    private boolean climbing;
    private int attachDirectionRefreshTick;
    private boolean failedScanValid;
    private long failedScanOrigin;
    private boolean failedScanFavorClimbing;
    private int failedScanExpiryTick;
    private int failedScanStreak;

    ClimbGoal(FlyingSquirrelEntity squirrel) {
        this.squirrel = squirrel;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.searchCooldown > 0) {
            this.searchCooldown--;
            return false;
        }

        if (this.squirrel.isIdleFarFromPlayers()) {
            return false;
        }

        boolean favorClimbing = this.squirrel.shouldFavorClimbingFromGround();

        if (this.squirrel.isOrderedToSit()
                || this.squirrel.isGliding()
                || this.squirrel.isPickingUpNut()
                || !this.squirrel.onGround()
                || (!favorClimbing && this.squirrel.getWanderCooldown() > 30)) {
            return false;
        }

        long origin = this.squirrel.blockPosition().asLong();
        boolean rememberedFailure = this.failedScanValid
                && this.failedScanOrigin == origin
                && this.failedScanFavorClimbing == favorClimbing
                && this.squirrel.tickCount < this.failedScanExpiryTick;
        if (!rememberedFailure) {
            boolean excludedTargetActive = this.squirrel.recentFailedClimbCooldown > 0;
            this.target = this.squirrel.climbSearch.findBestClimbTarget(favorClimbing);
            if (this.target != null) {
                this.failedScanValid = false;
                this.failedScanStreak = 0;
                return true;
            }
            this.failedScanValid = !excludedTargetActive;
            this.failedScanOrigin = origin;
            this.failedScanFavorClimbing = favorClimbing;
            this.failedScanExpiryTick = this.squirrel.tickCount + FlyingSquirrelEntity.FAILED_CLIMB_SCAN_MEMORY_TICKS;
        }

        int baseCooldown = favorClimbing ? 10 : 20;
        this.searchCooldown = Math.min(FlyingSquirrelEntity.MAX_CLIMB_SEARCH_COOLDOWN, baseCooldown << Math.min(this.failedScanStreak, 2));
        this.failedScanStreak++;
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.target == null
                || this.squirrel.isGliding()
                || this.squirrel.isOrderedToSit()) {
            return false;
        }

        if (this.climbing) {
            return this.climbTicks < 200;
        }

        return !this.squirrel.isAtStandPos(this.target.topStandPos);
    }

    @Override
    public void start() {
        this.repathDelay = 0;
        this.climbTicks = 0;
        this.approachTicks = 0;
        this.searchCooldown = 0;
        this.noProgressTicks = 0;
        this.lastDistanceToBase = Double.MAX_VALUE;
        this.climbing = false;
        this.activeAttachDirection = null;
    }

    @Override
    public void stop() {
        if (this.climbing) {
            this.squirrel.setClimbingTrunk(false);
            this.squirrel.setNoGravity(false);
        }

        this.target = null;
        this.repathDelay = 0;
        this.climbTicks = 0;
        this.approachTicks = 0;
        this.noProgressTicks = 0;
        this.lastDistanceToBase = Double.MAX_VALUE;
        this.climbing = false;
        this.activeAttachDirection = null;
        this.searchCooldown = 10;

        if (!this.squirrel.isGliding()) {
            this.squirrel.getNavigation().stop();
        }
    }

    @Override
    public void tick() {
        if (this.target == null) {
            return;
        }

        if (!this.climbing) {
            this.squirrel.getLookControl().setLookAt(
                    this.target.topStandPos.getX() + 0.5D,
                    this.target.topStandPos.getY(),
                    this.target.topStandPos.getZ() + 0.5D,
                    20.0F,
                    20.0F
            );

            this.approachTicks++;

            double distanceToBase = Vec3.atBottomCenterOf(this.target.baseStandPos)
                    .distanceTo(this.squirrel.position());

            boolean closeEnoughToStart = this.squirrel.isAtStandPos(this.target.baseStandPos)
                    || this.squirrel.position().distanceToSqr(Vec3.atBottomCenterOf(this.target.baseStandPos)) <= FlyingSquirrelEntity.CLIMB_START_DISTANCE_SQR;

            if (closeEnoughToStart) {
                this.climbing = true;
                this.climbTicks = 0;
                this.activeAttachDirection = this.target.preferredAttachDirection;
                this.squirrel.setClimbingTrunk(true);
                return;
            }

            if (distanceToBase + 0.15D < this.lastDistanceToBase) {
                this.noProgressTicks = 0;
                this.lastDistanceToBase = distanceToBase;
            } else if (++this.noProgressTicks > FlyingSquirrelEntity.CLIMB_NO_PROGRESS_LIMIT
                    || this.approachTicks > FlyingSquirrelEntity.CLIMB_APPROACH_TIMEOUT_TICKS) {
                this.squirrel.rememberFailedClimbTarget(this.target.topStandPos);
                this.target = null;
                return;
            }

            if (--this.repathDelay <= 0) {
                this.repathDelay = 10;
                this.squirrel.requestTravelTo(
                        this.target.baseStandPos,
                        1.0D,
                        "climb_approach"
                );
            }

            return;
        }

        if (++this.climbTicks > 200) {
            this.squirrel.rememberFailedClimbTarget(this.target.topStandPos);
            this.squirrel.setClimbingTrunk(false);
            this.squirrel.setNoGravity(false);
            this.target = null;
            this.climbing = false;
            return;
        }

        this.squirrel.setClimbingTrunk(true);
        this.squirrel.setNoGravity(true);
        this.squirrel.fallDistance = 0.0F;

        double nextY = Math.min(
                this.squirrel.getY() + 0.24D,
                this.target.topStandPos.getY()
        );

        BlockPos climbColumnPos = new BlockPos(
                this.target.baseStandPos.getX(),
                Mth.floor(nextY),
                this.target.baseStandPos.getZ()
        );

        if (!this.squirrel.climbSearch.isValidClimbColumnPos(
                climbColumnPos,
                this.target.preferredAttachDirection
        )) {
            this.squirrel.rememberFailedClimbTarget(this.target.topStandPos);
            this.squirrel.setClimbingTrunk(false);
            this.squirrel.setNoGravity(false);
            this.target = null;
            this.climbing = false;
            return;
        }

        Vec3 attachPoint = this.squirrel.climbSearch.getClimbAttachPoint(
                climbColumnPos,
                this.activeAttachDirection
        );

        double nextX = Mth.lerp(0.45D, this.squirrel.getX(), attachPoint.x);
        double nextZ = Mth.lerp(0.45D, this.squirrel.getZ(), attachPoint.z);

        this.squirrel.setPos(nextX, nextY, nextZ);
        this.squirrel.setDeltaMovement(Vec3.ZERO);
        this.squirrel.hasImpulse = true;

        if (this.climbTicks >= this.attachDirectionRefreshTick) {
            this.attachDirectionRefreshTick = this.climbTicks + 5;
            Direction newDir = this.squirrel.climbSearch.findClimbAttachmentDirection(
                    climbColumnPos,
                    this.activeAttachDirection
            );
            if (newDir != null) {
                this.activeAttachDirection = newDir;
            }
        }
        Direction attachDirection = this.activeAttachDirection;
        if (attachDirection != null) {
            float targetYaw = attachDirection.toYRot();
            this.squirrel.setYRot(targetYaw);
            this.squirrel.yRotO = targetYaw;
            this.squirrel.yBodyRot = targetYaw;
            this.squirrel.yBodyRotO = targetYaw;
            this.squirrel.yHeadRot = targetYaw;
            this.squirrel.yHeadRotO = targetYaw;
        }

        if (this.squirrel.getY() >= this.target.topStandPos.getY() - 0.15D) {
            this.squirrel.setPos(
                    this.target.topStandPos.getX() + 0.5D,
                    this.target.topStandPos.getY(),
                    this.target.topStandPos.getZ() + 0.5D
            );
            this.squirrel.setDeltaMovement(Vec3.ZERO);
            this.squirrel.setClimbingTrunk(false);
            this.squirrel.setNoGravity(false);

            this.target = null;
            this.climbing = false;
            this.squirrel.setWanderCooldown(
                    20 + this.squirrel.getRandom().nextInt(25)
            );
        }
    }
}
