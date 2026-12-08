package com.craisinlord.antarchy.content.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

final class ToreterrorAttackGoal extends Goal {
    private final ToreterrorEntity toreterror;
    private int pendingAction = ToreterrorEntity.ACTION_NONE;

    ToreterrorAttackGoal(ToreterrorEntity toreterror) {
        this.toreterror = toreterror;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.toreterror.getTarget();
        if (this.toreterror.isBusy() || target == null || !this.toreterror.canTargetEntity(target)) {
            return false;
        }
        this.pendingAction = this.toreterror.selectAction(target);
        return this.pendingAction != ToreterrorEntity.ACTION_NONE;
    }

    @Override
    public void start() {
        LivingEntity target = this.toreterror.getTarget();
        if (target != null) {
            this.toreterror.beginAction(this.pendingAction, target);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return this.toreterror.isBusy();
    }

    @Override
    public void tick() {
        LivingEntity target = this.toreterror.getTarget();
        if (target != null) {
            this.toreterror.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }
}
