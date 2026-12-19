package com.craisinlord.antarchy.content.entity.rolly;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;

public class RollyTailGoal<T extends TamableAnimal & RollyBall> extends Goal {
    private static final double NOTICES = 12.0D;
    private static final double LOSES = 20.0D;
    private static final double PACE = 7.0D;
    private static final double FIRST_GAP = 1.2D;
    private static final double GAP = 0.8D;

    private final T mob;
    private TamableAnimal leader;
    private double gap;
    private int ticks;

    public RollyTailGoal(T mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    private static RollyRoll roll(TamableAnimal animal) {
        return ((RollyBall) animal).roll();
    }

    @Override
    public boolean canUse() {
        if (!this.mob.isBaby() || this.mob.roll().isCurled() || this.mob.getRandom().nextInt(5) != 0) {
            return false;
        }
        this.leader = null;
        for (TamableAnimal other : this.near(NOTICES)) {
            if (roll(other).isJoyriding() && (this.leader == null || other.distanceToSqr(this.mob) < this.leader.distanceToSqr(this.mob))) {
                this.leader = other;
            }
        }
        if (this.leader == null) {
            return false;
        }
        long ahead = this.near(NOTICES).stream().filter(other -> other.isBaby() && other.getId() < this.mob.getId()).count();
        this.gap = FIRST_GAP + GAP * ahead;
        return true;
    }

    private List<TamableAnimal> near(double reach) {
        return this.mob.level().getEntitiesOfClass(TamableAnimal.class, this.mob.getBoundingBox().inflate(reach, 6.0D, reach),
                other -> other instanceof RollyBall && other != this.mob && other.isAlive());
    }

    @Override
    public boolean canContinueToUse() {
        return this.leader != null && this.leader.isAlive() && roll(this.leader).isJoyriding() && this.mob.distanceToSqr(this.leader) < LOSES * LOSES;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.mob.roll().setBusy(true);
    }

    @Override
    public void stop() {
        this.leader = null;
        this.mob.roll().setBusy(false);
        this.mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        RollyRoll own = this.mob.roll();
        RollyState leads = ((RollyBall) this.leader).rollState();
        if (leads == RollyState.BALL || leads == RollyState.CURLING) {
            own.curl();
            if (own.isReady() && leads == RollyState.BALL) {
                own.driveTo(this.leader.position(), RollyRoll.pace(PACE), this.gap);
            }
        } else if (!own.isCurled() && this.ticks++ % 10 == 0 && this.mob.distanceTo(this.leader) > this.gap + 0.5D) {
            this.mob.getNavigation().moveTo(this.leader, 1.25D);
        }
    }
}
