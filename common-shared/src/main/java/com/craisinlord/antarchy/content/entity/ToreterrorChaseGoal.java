package com.craisinlord.antarchy.content.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

final class ToreterrorChaseGoal extends Goal {
    private final ToreterrorEntity toreterror;
    private int repathTicks;

    ToreterrorChaseGoal(ToreterrorEntity toreterror) {
        this.toreterror = toreterror;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canUse() {
        return !this.toreterror.isBusy() && this.toreterror.canTargetEntity(this.toreterror.getTarget());
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        this.repathTicks = 0;
    }

    @Override
    public void tick() {
        LivingEntity target = this.toreterror.getTarget();
        if (target == null) {
            return;
        }
        this.toreterror.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.toreterror.distanceToSqr(target) <= ToreterrorEntity.CHASE_STOP_RANGE_SQR) {
            this.toreterror.getNavigation().stop();
            return;
        }
        if (--this.repathTicks <= 0) {
            boolean moving = this.toreterror.getNavigation().moveTo(target, 1.0D);
            this.repathTicks = moving ? ToreterrorEntity.CHASE_REPATH_TICKS : ToreterrorEntity.CHASE_REPATH_FAIL_TICKS;
        }
    }

    @Override
    public void stop() {
        this.toreterror.getNavigation().stop();
    }
}
