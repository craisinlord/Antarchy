package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.FightFloor;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class RicochetAttack extends ToreterrorAttack {
    private static final int RUNS = 8;
    private static final int FIRST_TELL = 22;
    private static final int TELL = 17;
    private static final double SPEED = 1.6D;
    private static final double HALF_WIDTH = 2.5D;
    private static final double SHORTEST = 12.0D;
    private static final double LONGEST = 40.0D;
    private static final double INTO_BANK = 1.2D;
    private static final double SHELL_WINDOW = 1.9D + SPEED * 0.5D;
    private static final double[] GLANCES = {32.0D, 38.0D, 45.0D, 52.0D};
    private static final int ROOMY_CELLS = 380;
    private static final int COMPASS = 24;
    private static final int LAND_TICK = 16;
    private static final double HEIGHT_SAMPLE = 1.0D;

    private MotionPath.Builder route;
    private Vec3 from;
    private double heading;
    private int run;
    private double nextStrike = ToreterrorAction.SPIN_START;
    private boolean rolling = true;
    private int stopStart = -1;

    RicochetAttack(ToreterrorFight fight) {
        super(fight);
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.RICOCHET;
    }

    @Override
    boolean prepare() {
        FightFloor floor = this.fight.floor();
        if (floor.openCells() < ROOMY_CELLS) {
            return false;
        }
        for (int i = 0; i < COMPASS; i++) {
            if (floor.reach(this.boss.position(), i * Math.PI * 2.0D / COMPASS, LONGEST) >= SHORTEST) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void step(int tick) {
        if (tick == 0) {
            this.from = this.ground();
            this.route = MotionPath.from(this.start, this.from).to(ToreterrorAction.SPIN_START, this.from, MotionPath.Ease.LINEAR);
            this.end = Integer.MAX_VALUE;
            this.boss.sound(AntarchySoundEvents.TORETERROR_WINDUP.get(), 2.2F, 0.9F);
        }
        if (tick == 29) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_SPIN.get(), 2.0F, 0.8F);
        }
        if (this.stopStart >= 0) {
            this.stepStop(tick - this.stopStart);
            return;
        }
        if (this.rolling && tick >= Mth.ceil(this.nextStrike) - (this.run == 0 ? FIRST_TELL : TELL)) {
            this.planRun(tick);
        }
        if (tick > ToreterrorAction.SPIN_START) {
            this.fight.effects().slide(this.boss.position());
        }
        if (!this.rolling && tick >= this.nextStrike) {
            this.brake(tick);
        }
    }

    private void planRun(int tick) {
        Run next = this.nextRun();
        if (next == null) {
            this.rolling = false;
            return;
        }
        long strike = this.at(Mth.ceil(this.nextStrike));
        boolean first = this.run == 0;
        Vec3 bounce = this.from;
        this.fight.strike(new ToreterrorStrike(next.mark(), ToreterrorStrike.Source.SHELL, ToreterrorDamage.RICOCHET.amount(),
                AntarchySettings.toreterrorSpinKnockback(), SHELL_WINDOW, () -> this.bounce(bounce, first)));
        this.boss.sound(AntarchySoundEvents.TORETERROR_CLANK.get(), 1.8F, 0.8F + this.run * 0.06F);
        Vec3 direction = ToreterrorFight.direction(next.angle());
        double begin = strike - this.start;
        this.route.to(begin, this.from, MotionPath.Ease.LINEAR);
        for (double along = HEIGHT_SAMPLE; along < next.length(); along += HEIGHT_SAMPLE) {
            Vec3 at = this.from.add(direction.scale(along));
            this.route.to(begin + along / SPEED, this.fight.floor().onGround(at.x, at.z), MotionPath.Ease.LINEAR);
        }
        Vec3 stop = this.from.add(direction.scale(next.length()));
        Vec3 landing = this.fight.floor().onGround(stop.x, stop.z);
        this.nextStrike = begin + Mth.ceil(next.length() / SPEED);
        this.route.to(begin + next.length() / SPEED, landing, MotionPath.Ease.LINEAR);
        this.boss.followPath(this.route.build(), landing);
        this.from = landing;
        this.heading = next.angle();
        this.run++;
        this.rolling = this.run < RUNS;
    }

    private void bounce(Vec3 at, boolean first) {
        if (first) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_SPIN.get(), 2.0F, 1.1F);
            this.fight.effects().dust(at, 1.6D);
            return;
        }
        this.boss.sound(AntarchySoundEvents.TORETERROR_RICOCHET.get(), 2.2F, 0.9F + this.fight.random().nextFloat() * 0.2F);
        this.fight.effects().burst(at, 1.1D);
        this.boss.shake(0.3F, 5);
    }

    @Nullable
    private Run nextRun() {
        if (this.run == RUNS - 1) {
            return this.lastRun();
        }
        LivingEntity foe = this.fight.aim();
        Vec3 prey = foe == null ? this.fight.aimSpot() : this.run % 2 == 0 ? foe.position() : this.fight.leadSpot(foe, TELL);
        if (this.run % 4 != 3) {
            Run aimed = this.fairRun(ToreterrorFight.angleTo(this.from, prey), true);
            if (aimed != null) {
                return aimed;
            }
        }
        for (double angle : this.glances(prey)) {
            Run glance = this.fairRun(angle, true);
            if (glance != null) {
                return glance;
            }
        }
        return null;
    }

    private List<Double> glances(Vec3 prey) {
        List<Double> angles = new ArrayList<>();
        if (this.run == 0) {
            for (int i = 0; i < COMPASS; i++) {
                angles.add(i * Math.PI * 2.0D / COMPASS);
            }
        } else {
            for (double glance : GLANCES) {
                angles.add(this.heading + Math.PI + Math.toRadians(glance));
                angles.add(this.heading + Math.PI - Math.toRadians(glance));
            }
        }
        angles.sort(Comparator.comparingDouble(angle -> Math.abs((prey.x - this.from.x) * Math.cos(angle) - (prey.z - this.from.z) * Math.sin(angle))));
        return angles;
    }

    @Nullable
    private Run lastRun() {
        Vec3 middle = this.fight.floor().middle();
        double angle = ToreterrorFight.angleTo(this.from, middle);
        double length = Math.min(middle.subtract(this.from).horizontalDistance(), this.fight.floor().reach(this.from, angle, LONGEST));
        return length < 2.0D ? null : this.checked(angle, length, length);
    }

    @Nullable
    private Run fairRun(double angle, boolean intoBank) {
        double length = this.fight.floor().reach(this.from, angle, LONGEST);
        return length < SHORTEST ? null : this.checked(angle, length, length + (intoBank ? INTO_BANK : 0.0D));
    }

    @Nullable
    private Run checked(double angle, double length, double marked) {
        GroundMark mark = GroundMark.lane(this.from, angle, HALF_WIDTH, marked, this.fight.now(), this.at(Mth.ceil(this.nextStrike)), SPEED);
        return this.fight.staysFair(mark) ? new Run(mark, angle, length) : null;
    }

    private void brake(int tick) {
        this.stopStart = tick;
        this.end = tick + ToreterrorAction.RICOCHET_STOP.length();
        this.boss.startAction(ToreterrorAction.RICOCHET_STOP, this.at(tick));
        this.boss.sound(AntarchySoundEvents.TORETERROR_SKID.get(), 2.2F, 1.0F);
    }

    private void stepStop(int since) {
        this.boss.turnTo(ToreterrorFight.angleTo(this.boss.position(), this.fight.lookSpot()), 14.0F);
        if (since < ToreterrorAction.BRAKE_TICKS) {
            this.fight.effects().slide(this.boss.position());
        }
        if (since == LAND_TICK) {
            this.fight.effects().burst(this.from, 1.4D);
            this.boss.sound(AntarchySoundEvents.TORETERROR_JUMP_LAND.get(), 1.8F, 0.9F);
            this.boss.shake(0.4F, 7);
        }
    }

    private record Run(GroundMark mark, double angle, double length) {
    }
}
