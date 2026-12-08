package com.craisinlord.antarchy.content.entity.nightmare;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

final class NightmareMeleeGoal extends MeleeAttackGoal {
    private final NightmareEntity nightmare;

    NightmareMeleeGoal(NightmareEntity nightmare) {
        super(nightmare, NightmareEntity.GROUND_APPROACH_SPEED, true);
        this.nightmare = nightmare;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.nightmare.getTarget();
        return !this.nightmare.isCombatLocked()
                && this.nightmare.portalAttackTicks <= 0
                && target != null
                && target.isAlive()
                && (this.nightmare.landingCooldown > 0 || !this.nightmare.shouldUseFlightPressure(target));
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.nightmare.getTarget();
        return !this.nightmare.isCombatLocked()
                && this.nightmare.portalAttackTicks <= 0
                && target != null
                && (this.nightmare.landingCooldown > 0 || !this.nightmare.shouldUseFlightPressure(target))
                && super.canContinueToUse();
    }

    @Override
    public void tick() {
        if (nightmare.isAttackBusy()) {
            nightmare.getNavigation().stop();
            return;
        }
        LivingEntity target = nightmare.getTarget();
        if (target == null) {
            return;
        }
        double hdSqr = nightmare.horizontalDistanceToSqr(target);
        if (target.onGround() && hdSqr <= 25.0D && nightmare.overheadGapTo(target) > 1.6D) {
            nightmare.tryBreakBlocksToTarget();
        }
        super.tick();
        if (nightmare.getNavigation().isDone() && (hdSqr > NightmareEntity.ATTACK_COMMIT_HORIZONTAL_RANGE_SQR || nightmare.unreachablePressure)) {
            nightmare.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), NightmareEntity.GROUND_APPROACH_SPEED);
        }
    }

    @Override
    protected void checkAndPerformAttack(LivingEntity target, double distanceSqr) {
        if (this.nightmare.shouldUseFlightPressure(target) && this.nightmare.distanceToSqr(target) >= NightmareEntity.FLIGHT_ATTACK_RANGE_SQR) {
            return;
        }
        if (this.nightmare.attackCooldown <= 0 && this.nightmare.canStartAttackOn(target)) {
            this.nightmare.startAttack(target);
        }
    }
}
