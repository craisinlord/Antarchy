package com.craisinlord.antarchy.content.entity.rolly;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public class RollyFightGoal<T extends TamableAnimal & RollyBall> extends Goal {
    private static final double LAUNCH = 11.0D;
    private static final double LINE_UP_PACE = 7.5D;
    private static final double BACK_PACE = 2.2D;
    private static final int BACK_TICKS = 12;
    private static final int AIM_UNTIL = 13;
    private static final int LONGEST_CHARGE = 50;
    private static final int LONGEST_LINE_UP = 50;
    private static final double NEAREST = 2.5D;
    private static final double FARTHEST = 9.0D;
    private static final double REACH_UP = 4.5D;
    private static final double REACH_DOWN = 2.0D;
    private static final double HOPS_FROM = 1.2D;
    private static final double LEASH = 28.0D;
    private static final double LEAD_TICKS_PER_BLOCK = 1.4D;

    private enum Step { LINE_UP, BACK, WIND, CHARGE }

    private final T mob;
    private Step step = Step.LINE_UP;
    private int ticks;
    private Vec3 aim = Vec3.ZERO;
    private Vec3 targetWas = Vec3.ZERO;
    private Vec3 targetMotion = Vec3.ZERO;
    private Vec3 away = Vec3.ZERO;

    public RollyFightGoal(T mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        if (!this.mob.isTame() || target == null || !target.isAlive() || !this.mob.canAttack(target)) {
            return false;
        }
        if (this.mob.roll().isParked() && !this.mob.roll().isProvoked()) {
            return false;
        }
        LivingEntity owner = this.mob.getOwner();
        return owner == null || this.mob.distanceToSqr(owner) < LEASH * LEASH;
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.begin(this.mob.roll().takePunt() ? Step.CHARGE : Step.LINE_UP);
        this.targetWas = this.mob.getTarget().position();
        this.targetMotion = Vec3.ZERO;
    }

    @Override
    public void stop() {
        this.mob.setTarget(null);
        this.mob.roll().calmDown();
    }

    private void begin(Step step) {
        this.step = step;
        this.ticks = 0;
        this.mob.roll().wind(step == Step.WIND);
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        RollyRoll roll = this.mob.roll();
        roll.curl();
        if (target == null || !roll.isReady()) {
            return;
        }
        this.ticks++;
        this.targetMotion = target.position().subtract(this.targetWas);
        this.targetWas = target.position();
        if (roll.takePunt()) {
            this.begin(Step.CHARGE);
        }
        Vec3 to = RollyGround.toLocal(this.mob, target.position().subtract(this.mob.position()));
        switch (this.step) {
            case LINE_UP -> this.lineUp(target, roll, to);
            case BACK -> this.back(roll, to);
            case WIND -> this.wind(target, roll, to);
            case CHARGE -> this.charge(roll, to);
        }
    }

    private void lineUp(LivingEntity target, RollyRoll roll, Vec3 to) {
        double distance = to.horizontalDistance();
        boolean tired = this.ticks > LONGEST_LINE_UP && distance < FARTHEST;
        boolean inLine = distance > NEAREST && distance < FARTHEST && to.y < REACH_UP && to.y > -REACH_DOWN && RollyGround.clear(this.mob, target.position());
        if (inLine || tired) {
            roll.brake();
            if (roll.speed() < 2.5D && this.mob.onGround()) {
                this.begin(Step.BACK);
            }
            return;
        }
        if (distance >= NEAREST) {
            this.away = Vec3.ZERO;
            roll.driveTo(target.position(), RollyRoll.pace(LINE_UP_PACE), 1.0D);
            return;
        }
        if (this.away == Vec3.ZERO || roll.isBlocked()) {
            Vec3 motion = this.mob.getDeltaMovement();
            this.away = roll.speed() > 2.0D && !roll.isBlocked() ? RollyGround.flat(motion) : RollyGround.escape(this.mob, target.position()).direction();
        }
        roll.drive(this.away, RollyRoll.pace(LINE_UP_PACE));
    }

    private void back(RollyRoll roll, Vec3 to) {
        this.away = Vec3.ZERO;
        roll.face(to, 30.0F);
        roll.drive(RollyGround.flat(to).scale(-1.0D), BACK_PACE);
        if (this.ticks >= BACK_TICKS || this.ticks > 3 && roll.isBlocked()) {
            this.begin(Step.WIND);
        }
    }

    private void wind(LivingEntity target, RollyRoll roll, Vec3 to) {
        boolean flies = to.y > HOPS_FROM && !target.onGround();
        if (this.ticks <= AIM_UNTIL || flies) {
            double lead = RollySpin.WIND_TICKS - this.ticks + to.horizontalDistance() * LEAD_TICKS_PER_BLOCK;
            this.aim = target.position().add(this.targetMotion.scale(Math.min(20.0D, lead)));
        }
        Vec3 way = RollyGround.toLocal(this.mob, this.aim.subtract(this.mob.position()));
        roll.face(way, 25.0F);
        if (this.ticks % 3 == 0) {
            roll.dust(2 + this.ticks / 4);
        }
        if (this.ticks % 5 == 1) {
            this.mob.playSound(AntarchySoundEvents.ROLLY_POLLY_ROLL.get(), 0.5F + this.ticks * 0.02F, 0.8F + this.ticks * 0.04F);
        }
        if (this.ticks >= RollySpin.WIND_TICKS) {
            Vec3 line = RollyGround.flat(way);
            double pace = RollyRoll.pace(LAUNCH);
            roll.launch(line == Vec3.ZERO ? RollyGround.facing(this.mob.getYRot()) : line, pace, true, null);
            double up = way.y + (target.getBbHeight() - this.mob.getBbHeight()) / 2.0D;
            if (up > HOPS_FROM && up < REACH_UP + 1.0D) {
                roll.hop(up, way.horizontalDistance() / pace);
            }
            this.begin(Step.CHARGE);
        }
    }

    private void charge(RollyRoll roll, Vec3 to) {
        boolean past = this.mob.getDeltaMovement().dot(new Vec3(to.x, 0.0D, to.z)) < 0.0D && to.horizontalDistance() > 3.5D;
        if (this.ticks > 3 && (past || roll.speed() < 3.5D) || this.ticks > LONGEST_CHARGE) {
            this.begin(Step.LINE_UP);
        }
    }
}
