package com.craisinlord.antarchy.content.entity.nightmare;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class NightmareFlyToTargetGoal extends Goal {
    private final NightmareEntity nightmare;

    NightmareFlyToTargetGoal(NightmareEntity nightmare) {
        this.nightmare = nightmare;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.nightmare.getTarget();
        return target != null
                && this.nightmare.landingCooldown <= 0
                && this.nightmare.shouldUseFlightPressure(target)
                && !this.nightmare.isCombatLocked()
                && !this.nightmare.isAttackBusy()
                && !this.nightmare.isRoaring()
                && this.nightmare.portalAttackTicks <= 0;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.nightmare.isAttackBusy() && !this.nightmare.isCombatLocked()) {
            return true;
        }
        LivingEntity target = this.nightmare.getTarget();
        return target != null
                && this.nightmare.shouldUseFlightPressure(target)
                && !this.nightmare.isCombatLocked()
                && !this.nightmare.isRoaring()
                && this.nightmare.portalAttackTicks <= 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.nightmare.flyingToTarget = true;
        this.nightmare.takeoffCommitTicks = NightmareEntity.TAKEOFF_COMMIT_TICKS;
        this.nightmare.flightGoalTick = this.nightmare.tickCount;
        this.nightmare.flightStuckTicks = 0;
        this.nightmare.flightBestDistance = Double.MAX_VALUE;
        this.nightmare.approachSide = this.nightmare.getRandom().nextBoolean() ? 1 : -1;
    }

    @Override
    public void stop() {
        this.nightmare.flyingToTarget = false;
        this.nightmare.landingCooldown = 18;
        this.nightmare.getNavigation().stop();
    }

    @Override
    public void tick() {
        nightmare.flightGoalTick = nightmare.tickCount;
        LivingEntity target = nightmare.getTarget();
        if (target == null || nightmare.isAttackBusy()) {
            return;
        }
        if (nightmare.isTooCloseToCeiling()) {
            nightmare.flyingToTarget = false;
            nightmare.getNavigation().stop();
            return;
        }
        if (nightmare.onGround() && nightmare.distanceToSqr(target) >= NightmareEntity.FLIGHT_DISENGAGE_RANGE_SQR) {
            nightmare.setDeltaMovement(nightmare.getDeltaMovement().add(nightmare.toWorld(new Vec3(0.0D, 0.38D, 0.0D))));
            nightmare.hasImpulse = true;
        }
        double horizontalDistanceSqr = nightmare.horizontalDistanceToSqr(target);
        double overheadGap = nightmare.overheadGapTo(target);
        if (this.detectStuck(target, horizontalDistanceSqr, overheadGap)) {
            return;
        }
        if (nightmare.swoop.canStartSwoop(target)) {
            nightmare.swoop.startSwoop();
            return;
        }
        if (horizontalDistanceSqr <= NightmareEntity.ATTACK_COMMIT_HORIZONTAL_RANGE_SQR
                && overheadGap > NightmareEntity.FLYING_ATTACK_MAX_OVERHEAD_COMMIT_HEIGHT) {
            Vec3 descentPos = nightmare.getFlightDescentPosition(target);
            nightmare.getMoveControl().setWantedPosition(descentPos.x, descentPos.y, descentPos.z, NightmareEntity.COMBAT_FLIGHT_SPEED * 1.08D);
            return;
        }
        if (nightmare.attackCooldown <= 0 && nightmare.canStartAttackOn(target)) {
            nightmare.startAttack(target);
            return;
        }
        if (nightmare.unseenTargetTicks > NightmareEntity.LAST_SEEN_PURSUIT_TICKS
                && nightmare.lastSeenTargetPos != null
                && nightmare.distanceToSqr(nightmare.lastSeenTargetPos) > 16.0D) {
            Vec3 lastSeen = nightmare.lastSeenTargetPos;
            nightmare.getMoveControl().setWantedPosition(lastSeen.x, lastSeen.y + 1.0D, lastSeen.z, NightmareEntity.COMBAT_FLIGHT_SPEED);
            return;
        }
        Vec3 approachPos = nightmare.getFlightApproachPosition(target);
        nightmare.getMoveControl().setWantedPosition(approachPos.x, approachPos.y, approachPos.z, NightmareEntity.COMBAT_FLIGHT_SPEED);
    }

    private boolean detectStuck(LivingEntity target, double horizontalDistanceSqr, double overheadGap) {
        double distance = Math.sqrt(horizontalDistanceSqr) + Math.abs(overheadGap);
        if (distance < nightmare.flightBestDistance - 0.5D) {
            nightmare.flightBestDistance = distance;
            nightmare.flightStuckTicks = 0;
            return false;
        }
        if (nightmare.horizontalCollision || nightmare.verticalCollision || horizontalDistanceSqr <= NightmareEntity.ATTACK_COMMIT_HORIZONTAL_RANGE_SQR) {
            nightmare.flightStuckTicks++;
        }
        if (nightmare.flightStuckTicks < NightmareEntity.FLIGHT_STUCK_TICKS) {
            return false;
        }
        nightmare.flightStuckTicks = 0;
        nightmare.flightBestDistance = Double.MAX_VALUE;
        nightmare.approachSide = -nightmare.approachSide;
        nightmare.forcedGroundTicks = NightmareEntity.FORCED_GROUND_TICKS;
        nightmare.flyingToTarget = false;
        nightmare.portalCooldown = Math.min(nightmare.portalCooldown, 20);
        nightmare.portalSearchRetryTicks = 0;
        nightmare.roarCooldown = Math.min(nightmare.roarCooldown, 40);
        return true;
    }
}
