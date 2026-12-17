package com.craisinlord.antarchy.content.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class HerculesCombatGoal extends Goal {
    private static final int REPATH_INTERVAL_TICKS = 6;
    private static final int REPATH_FAILURE_INTERVAL_TICKS = 10;
    private static final double REPATH_TARGET_MOVED_SQR = 9.0D;
    private static final double TALLEST_CLIMB = 5.0D;
    private static final double LANDING_HEIGHT = 3.5D;
    private static final double STANDING_DISTANCE_SQR = 64.0D;
    private static final double HURRY_DISTANCE = 12.0D;
    private static final double HURRY_SPEED = 1.7D;
    private static final double FLY_AFTER_DISTANCE = 30.0D;
    private static final double LAND_WITHIN_DISTANCE = 14.0D;
    private static final int STUCK_REPATHS = 3;

    private final HerculesBeetleEntity beetle;
    private long nextRepathTick;
    private boolean lastRepathStarted;
    private boolean lastRepathFlying;
    private Vec3 lastRepathTargetPos = Vec3.ZERO;
    private int failedRepaths;

    HerculesCombatGoal(HerculesBeetleEntity beetle) {
        this.beetle = beetle;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public void start() {
        this.nextRepathTick = 0L;
        this.failedRepaths = 0;
    }

    private void repathToTarget(LivingEntity target) {
        this.repathToTarget(target, 1.0D);
    }

    private void repathToTarget(LivingEntity target, double groundSpeed) {
        boolean flying = this.beetle.isFlying();
        long gameTime = this.beetle.level().getGameTime();
        boolean targetMoved = target.position().distanceToSqr(this.lastRepathTargetPos) > REPATH_TARGET_MOVED_SQR;
        boolean movedSinceSuccess = targetMoved && this.lastRepathStarted;
        if (gameTime < this.nextRepathTick && !movedSinceSuccess && flying == this.lastRepathFlying) {
            return;
        }
        this.lastRepathStarted = this.beetle.getNavigation().moveTo(target, flying ? 1.2D : groundSpeed);
        this.failedRepaths = this.lastRepathStarted ? 0 : this.failedRepaths + 1;
        this.lastRepathFlying = flying;
        this.lastRepathTargetPos = target.position();
        this.nextRepathTick = gameTime + (this.lastRepathStarted ? REPATH_INTERVAL_TICKS : REPATH_FAILURE_INTERVAL_TICKS);
    }

    @Override
    public boolean canUse() {
        return !this.beetle.isKnockedDown()
                && !this.beetle.isLeashed()
                && !this.beetle.isVehicle()
                && this.beetle.getTarget() != null
                && this.beetle.canAttack(this.beetle.getTarget());
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.beetle.getTarget();
        return target != null
                && target.isAlive()
                && !this.beetle.isKnockedDown()
                && !this.beetle.isLeashed()
                && !this.beetle.isVehicle()
                && this.beetle.canAttack(target);
    }

    @Override
    public void tick() {
        LivingEntity target = this.beetle.getTarget();
        if (target == null) {
            return;
        }
        if (!this.beetle.canAttack(target)) {
            this.beetle.setTarget(null);
            this.beetle.getNavigation().stop();
            return;
        }

        this.beetle.getLookControl().setLookAt(target, 30.0F, 20.0F);

        if (this.beetle.fightsForReal()) {
            this.followTarget(target);
            return;
        }

        if (!this.beetle.combatCryDone && this.beetle.cryCooldown <= 0 && !this.beetle.isInBusyAnimation()) {
            this.beetle.startCry();
            return;
        }

        if (this.beetle.isInBusyAnimation() || this.beetle.chargeTicksRemaining > 0) {
            this.nextRepathTick = 0L;
            return;
        }

        double distanceSqr = this.beetle.distanceToSqr(target);
        double verticalDelta = Math.abs(target.getY() - this.beetle.getY());

        if (!this.beetle.isFlying() && (verticalDelta > 5.0D || this.beetle.fallDistance > 4.0F)) {
            this.beetle.requestFlightStart();
        } else if (this.beetle.isFlying() && this.beetle.onGround() && distanceSqr < 25.0D && verticalDelta < 1.5D) {
            this.beetle.requestFlightStop();
        }

        if (this.beetle.chargeCooldown <= 0
                && distanceSqr >= HerculesBeetleEntity.CHARGE_TRIGGER_RANGE * HerculesBeetleEntity.CHARGE_TRIGGER_RANGE
                && distanceSqr <= 36.0D * 36.0D
                && this.beetle.getRandom().nextFloat() < this.beetle.chargeRollChance()) {
            this.beetle.startCharge(target.position().subtract(this.beetle.position()), HerculesBeetleEntity.MAX_CHARGE_TICKS, false);
            return;
        }

        double attackRange = this.beetle.isFlying() ? HerculesBeetleEntity.FLY_ATTACK_RANGE : HerculesBeetleEntity.ATTACK_RANGE;
        if (this.beetle.attackCooldown <= 0 && distanceSqr <= attackRange * attackRange) {
            this.beetle.startRegularAttack(this.beetle.isFlying(), target);
            return;
        }

        this.repathToTarget(target);
    }

    private void followTarget(LivingEntity target) {
        if (this.beetle.isInBusyAnimation()) {
            this.nextRepathTick = 0L;
            return;
        }
        double distanceSqr = this.beetle.distanceToSqr(target);
        double verticalDelta = Math.abs(target.getY() - this.beetle.getY());
        double flatDistance = Math.hypot(target.getX() - this.beetle.getX(), target.getZ() - this.beetle.getZ());
        boolean chasing = this.beetle.hasWoken();
        if (!this.beetle.isFlying()) {
            if (verticalDelta > TALLEST_CLIMB || this.beetle.fallDistance > 4.0F || this.beetle.isInWater()
                    || chasing && (flatDistance > FLY_AFTER_DISTANCE || this.failedRepaths >= STUCK_REPATHS)) {
                this.beetle.requestFlightStart();
            }
            if (distanceSqr < STANDING_DISTANCE_SQR && verticalDelta < TALLEST_CLIMB) {
                this.beetle.getNavigation().stop();
                return;
            }
            this.repathToTarget(target, chasing && flatDistance > HURRY_DISTANCE ? HURRY_SPEED : 1.0D);
            return;
        }
        this.failedRepaths = 0;
        if (verticalDelta < LANDING_HEIGHT && (!chasing || flatDistance < LAND_WITHIN_DISTANCE) && this.beetle.overGround()) {
            this.beetle.requestFlightStop();
            return;
        }
        if (this.beetle.attackCooldown <= 0 && distanceSqr <= HerculesBeetleEntity.FLY_ATTACK_RANGE * HerculesBeetleEntity.FLY_ATTACK_RANGE) {
            this.beetle.startFlyingJab(target);
        }
        this.repathToTarget(target);
    }
}
