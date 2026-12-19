package com.craisinlord.antarchy.content.entity.rolly;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;

public class RollyGuardGoal<T extends TamableAnimal & RollyBall> extends Goal {
    private static final double SEES = 14.0D;
    private static final double STAYS_NEAR = 22.0D;

    private static final double TOO_HIGH = 6.0D;

    private final T mob;
    private LivingEntity found;

    public RollyGuardGoal(T mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (!this.mob.isTame() || this.mob.isBaby() || this.mob.roll().isParked() || this.mob.getRandom().nextInt(4) != 0) {
            return false;
        }
        LivingEntity owner = this.mob.getOwner();
        if (owner == null || !owner.isAlive() || this.mob.distanceToSqr(owner) > STAYS_NEAR * STAYS_NEAR) {
            return false;
        }
        this.found = null;
        for (Mob other : this.mob.level().getEntitiesOfClass(Mob.class, this.mob.getBoundingBox().inflate(SEES, 5.0D, SEES),
                other -> other.isAlive() && (other.getTarget() == owner || other.getTarget() == this.mob))) {
            double up = RollyGround.toLocal(this.mob, other.position().subtract(this.mob.position())).y;
            if (up < TOO_HIGH && this.mob.canAttack(other) && this.mob.wantsToAttack(other, owner)
                    && (this.found == null || other.distanceToSqr(owner) < this.found.distanceToSqr(owner))) {
                this.found = other;
            }
        }
        return this.found != null;
    }

    @Override
    public void start() {
        this.mob.setTarget(this.found);
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.mob.getTarget();
        LivingEntity owner = this.mob.getOwner();
        return target != null && target == this.found && target.isAlive() && owner != null
                && target.distanceToSqr(owner) < STAYS_NEAR * STAYS_NEAR;
    }

    @Override
    public void stop() {
        if (this.mob.getTarget() == this.found) {
            this.mob.setTarget(null);
        }
        this.found = null;
    }
}
