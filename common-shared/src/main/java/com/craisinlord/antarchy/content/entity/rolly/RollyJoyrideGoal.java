package com.craisinlord.antarchy.content.entity.rolly;

import java.util.EnumSet;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public class RollyJoyrideGoal<T extends TamableAnimal & RollyBall> extends Goal {
    private static final int RIDES = 3;
    private static final int LONGEST_WALK = 240;
    private static final int SHOVE_TICKS = 12;
    private static final int FLAT_TICKS = 30;
    private static final double SHOVE_PACE = 5.0D;
    private static final double FLAT_PACE = 6.0D;

    private enum Step { WALK, ROLL, COAST }

    private final T mob;
    private Step step = Step.WALK;
    private Vec3 top;
    private Vec3 way = Vec3.ZERO;
    private int rides;
    private int ticks;
    private boolean done;

    public RollyJoyrideGoal(T mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.mob.isBaby() || this.mob.roll().isCurled() || !this.mob.onGround() || this.mob.isInWater()
                || this.mob.getRandom().nextInt(reducedTickDelay(this.mob.isTame() ? 1200 : 240)) != 0) {
            return false;
        }
        this.top = RollyGround.slope(this.mob);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.done;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.rides = 0;
        this.done = false;
        this.begin(this.top == null ? Step.ROLL : Step.WALK);
        this.mob.roll().setBusy(true);
        this.mob.roll().setJoyriding(true);
    }

    @Override
    public void stop() {
        this.mob.roll().setBusy(false);
        this.mob.roll().setJoyriding(false);
        this.mob.getNavigation().stop();
    }

    private void begin(Step step) {
        this.step = step;
        this.ticks = 0;
        this.way = Vec3.ZERO;
    }

    @Override
    public void tick() {
        if (this.done) {
            return;
        }
        RollyRoll roll = this.mob.roll();
        switch (this.step) {
            case WALK -> this.walk(roll);
            case ROLL -> this.roll(roll);
            case COAST -> this.coast(roll);
        }
    }

    private void walk(RollyRoll roll) {
        if (roll.isCurled()) {
            return;
        }
        if (this.ticks++ % 20 == 0) {
            this.mob.getNavigation().moveTo(this.top.x, this.top.y, this.top.z, 1.0D);
        }
        double left = this.mob.position().distanceToSqr(this.top);
        if (left < 1.8D || left < 6.0D && this.ticks > 5 && this.mob.getNavigation().isDone()) {
            this.begin(Step.ROLL);
        } else if (this.ticks > LONGEST_WALK || this.ticks > 5 && this.mob.getNavigation().isDone()) {
            this.done = true;
        }
    }

    private void roll(RollyRoll roll) {
        roll.curl();
        if (!roll.isReady()) {
            return;
        }
        boolean slope = this.top != null;
        if (this.way == Vec3.ZERO) {
            RollyGround.Way found = RollyGround.downhill(this.mob);
            if (found.length() < 3) {
                this.done = true;
                return;
            }
            this.way = found.direction();
        }
        roll.drive(this.way, RollyRoll.pace(slope ? SHOVE_PACE : FLAT_PACE));
        if (++this.ticks > (slope ? SHOVE_TICKS : FLAT_TICKS)) {
            this.begin(Step.COAST);
        }
    }

    private void coast(RollyRoll roll) {
        if (roll.isCurled()) {
            return;
        }
        this.top = this.top == null || ++this.rides >= RIDES ? null : RollyGround.slope(this.mob);
        if (this.top == null) {
            this.done = true;
        } else {
            this.begin(Step.WALK);
        }
    }
}
