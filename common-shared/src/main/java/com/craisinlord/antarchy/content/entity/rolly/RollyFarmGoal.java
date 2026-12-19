package com.craisinlord.antarchy.content.entity.rolly;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public class RollyFarmGoal<T extends TamableAnimal & RollyBall> extends Goal {
    private static final double PACE = 3.6D;
    private static final int LONGEST_WALK = 200;
    private static final int LONGEST_ROLL = 300;
    private static final double AT_START = 0.9D;

    private final T mob;
    private RollyRow row;
    private BlockPos fed;
    private int wait = 40;
    private int ticks;
    private int rolled;
    private int stuck;

    public RollyFarmGoal(T mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        RollyRoll roll = this.mob.roll();
        if (roll.scraps() <= 0 || roll.isCurled() || this.mob.getTarget() != null || --this.wait > 0) {
            return false;
        }
        this.wait = 20 + this.mob.getRandom().nextInt(20);
        this.row = RollyRow.best(this.mob, roll.scraps());
        return this.row != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.row != null && this.mob.getTarget() == null && this.ticks < LONGEST_WALK && this.rolled < LONGEST_ROLL && this.stuck < 10;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.fed = null;
        this.ticks = 0;
        this.rolled = 0;
        this.stuck = 0;
        this.mob.roll().setBusy(true);
    }

    @Override
    public void stop() {
        this.row = null;
        this.mob.roll().setBusy(false);
        this.mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.row == null) {
            return;
        }
        RollyRoll roll = this.mob.roll();
        Vec3 start = Vec3.atBottomCenterOf(this.row.start());
        if (!roll.isCurled()) {
            // path stops a block short
            if (this.mob.position().subtract(start).horizontalDistance() < 2.5D) {
                this.mob.getNavigation().stop();
                this.mob.getMoveControl().setWantedPosition(start.x, start.y, start.z, 1.1D);
            } else if (this.ticks % 10 == 0) {
                this.mob.getNavigation().moveTo(start.x, start.y, start.z, 1.1D);
            }
            this.ticks++;
            if (this.mob.position().subtract(start).horizontalDistance() > AT_START || Math.abs(this.mob.getY() - start.y) > 1.2D) {
                return;
            }
        }
        roll.curl();
        Vec3 along = Vec3.atLowerCornerOf(BlockPos.ZERO.relative(this.row.along()));
        if (!roll.isReady()) {
            roll.face(along, 20.0F);
            return;
        }
        this.rolled++;
        Vec3 from = this.mob.position().subtract(start);
        double done = from.x * along.x + from.z * along.z;
        Vec3 aside = new Vec3(from.x - along.x * done, 0.0D, from.z - along.z * done);
        this.feed(this.mob.blockPosition());
        this.feed(this.mob.blockPosition().above());
        if (done > this.row.length() - 0.6D || roll.scraps() <= 0) {
            this.row = null;
            return;
        }
        this.stuck = this.rolled > 10 && roll.isBlocked() ? this.stuck + 1 : 0;
        roll.drive(along.subtract(aside).normalize(), PACE);
    }

    private void feed(BlockPos pos) {
        if (this.mob.roll().scraps() > 0 && this.mob.canGrow(pos) && this.isInRow(pos)) {
            this.mob.grow(pos);
            this.mob.roll().setScraps(this.mob.roll().scraps() - 1);
            this.fed = pos.immutable();
        }
    }

    private boolean isInRow(BlockPos pos) {
        BlockPos start = this.row.start();
        boolean inLine = this.row.along().getStepX() != 0 ? pos.getZ() == start.getZ() : pos.getX() == start.getX();
        return inLine && pos.getY() == start.getY() && !pos.equals(this.fed);
    }
}
