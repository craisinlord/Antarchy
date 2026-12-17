package com.craisinlord.antarchy.content.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

final class ToreterrorReturnGoal extends Goal {
    private final ToreterrorEntity toreterror;
    private int repathTicks;

    ToreterrorReturnGoal(ToreterrorEntity toreterror) {
        this.toreterror = toreterror;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.toreterror.shouldReturnHome();
    }

    @Override
    public boolean canContinueToUse() {
        return this.toreterror.shouldReturnHome();
    }

    @Override
    public void start() {
        this.repathTicks = 0;
    }

    @Override
    public void tick() {
        BlockPos home = this.toreterror.encounterHome;
        if (home != null && --this.repathTicks <= 0) {
            this.toreterror.getNavigation().moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D, 0.8D);
            this.repathTicks = ToreterrorEntity.RETURN_REPATH_TICKS;
        }
    }

    @Override
    public void stop() {
        this.toreterror.getNavigation().stop();
    }
}
