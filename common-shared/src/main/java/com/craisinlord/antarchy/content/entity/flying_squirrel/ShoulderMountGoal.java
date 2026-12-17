package com.craisinlord.antarchy.content.entity.flying_squirrel;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

class ShoulderMountGoal extends Goal {
    private final FlyingSquirrelEntity squirrel;

    ShoulderMountGoal(FlyingSquirrelEntity squirrel) {
        this.squirrel = squirrel;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return this.squirrel.isClimbingToShoulder();
    }

    @Override
    public boolean canContinueToUse() {
        return this.squirrel.isClimbingToShoulder();
    }

    @Override
    public void start() {
        this.squirrel.cancelTravel();
        this.squirrel.setTarget(null);
    }

    @Override
    public void stop() {
        if (this.squirrel.isClimbingToShoulder()) {
            this.squirrel.shoulderRide.dismountShoulder();
        }
    }

    @Override
    public void tick() {
        this.squirrel.cancelTravel();
        this.squirrel.setTarget(null);
    }
}
