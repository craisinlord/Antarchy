package com.craisinlord.antarchy.content.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class HerculesCombatGoal extends Goal {
    private static final int REPATH_INTERVAL_TICKS = 6;
    private static final int REPATH_FAILURE_INTERVAL_TICKS = 10;
    private static final double REPATH_TARGET_MOVED_SQR = 9.0D;

    private final HerculesBeetleEntity beetle;
    private long nextRepathTick;
    private boolean lastRepathStarted;
    private boolean lastRepathFlying;
    private Vec3 lastRepathTargetPos = Vec3.ZERO;

    HerculesCombatGoal(HerculesBeetleEntity beetle) {
        this.beetle = beetle;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public void start() {
        this.nextRepathTick = 0L;
    }

    private void repathToTarget(LivingEntity target) {
        boolean flying = this.beetle.isFlying();
        long gameTime = this.beetle.level().getGameTime();
        boolean targetMoved = target.position().distanceToSqr(this.lastRepathTargetPos) > REPATH_TARGET_MOVED_SQR;
        boolean movedSinceSuccess = targetMoved && this.lastRepathStarted;
        if (gameTime < this.nextRepathTick && !movedSinceSuccess && flying == this.lastRepathFlying) {
            return;
        }
        this.lastRepathStarted = this.beetle.getNavigation().moveTo(target, flying ? 1.2D : 1.0D);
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
}
