package com.craisinlord.antarchy.content.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

final class ToreterrorBusyGoal extends Goal {
    private final ToreterrorEntity toreterror;

    ToreterrorBusyGoal(ToreterrorEntity toreterror) {
        this.toreterror = toreterror;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.toreterror.isBusy();
    }

    @Override
    public void start() {
        this.toreterror.getNavigation().stop();
    }
}
