package com.craisinlord.antarchy.content.entity.rolly;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public class RollyCurledGoal<T extends TamableAnimal & RollyBall> extends Goal {
    private static final double FETCH_PACE = 6.0D;
    private static final double AT_FEET = 1.7D;
    private static final double TOO_FAR = 32.0D;
    private static final double FLEE_PACE = 6.5D;
    private static final int FLEE_TICKS = 70;
    private static final int SHORTEST_HIDE = 130;
    private static final int LONGEST_HIDE = 240;
    private static final double SAFE = 9.0D;

    private final T mob;
    private int ticks;
    private Vec3 way = Vec3.ZERO;

    public RollyCurledGoal(T mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        RollyRoll roll = this.mob.roll();
        return roll.isScattering() || roll.isParked() || roll.isCurled() && !roll.isBusy();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        RollyRoll roll = this.mob.roll();
        if (roll.isScattering()) {
            this.scatter(roll);
            return;
        }
        this.ticks = 0;
        if (!roll.isParked()) {
            return;
        }
        roll.curl();
        if (!roll.isComingBack() || !roll.isReady() || roll.isLingering() && roll.speed() > 0.8D) {
            return;
        }
        LivingEntity owner = this.mob.getOwner();
        if (owner == null || !owner.isAlive() || this.mob.distanceToSqr(owner) > TOO_FAR * TOO_FAR) {
            roll.setComingBack(false);
        } else if (roll.driveTo(owner.position(), RollyRoll.pace(FETCH_PACE), AT_FEET) && roll.speed() < 1.0D) {
            roll.setComingBack(false);
        }
    }

    private void scatter(RollyRoll roll) {
        if (!roll.countDownScatter()) {
            return;
        }
        roll.curl();
        if (!roll.isReady()) {
            return;
        }
        this.ticks++;
        if (this.ticks < FLEE_TICKS) {
            if (this.ticks % 8 == 1 || roll.isBlocked()) {
                this.way = RollyGround.escape(this.mob, roll.threat()).direction();
            }
            roll.drive(this.way, RollyRoll.pace(FLEE_PACE));
            return;
        }
        boolean safe = this.mob.level().getNearestPlayer(this.mob, SAFE) == null;
        if (this.ticks > (safe ? SHORTEST_HIDE : LONGEST_HIDE)) {
            roll.stopScatter();
        }
    }
}
