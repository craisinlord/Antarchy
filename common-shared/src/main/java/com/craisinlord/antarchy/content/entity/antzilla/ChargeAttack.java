package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class ChargeAttack extends AntzillaAttack {
    private static final double WINDUP = 1.0D;
    private static final double PATTER_ENDS = 2.8D;
    private static final double HIT = 3.35D;
    static final double RUN_STARTS = 3.0D;
    static final double RUN_ENDS = 4.7D;
    private static final double SPEED_UP = 0.35D;
    private static final double SLOW_DOWN = 0.45D;
    private static final int RUN_BREAKS = 200;
    private static final double HALF = 9.0D;
    private static final double LONGEST = 46.0D;
    private static final double BEHIND = 4.0D;
    private static final double HOLD = 1.2D;
    private static final double TURN_ROUND = 5.6D;
    private static final double EATS = 7.0D;

    private final boolean lookback;
    private final boolean left;
    private final double startAt;
    private double runAngle = Double.NaN;
    @Nullable
    private final HiveOfferingEntity bait;

    ChargeAttack(AntzillaFight fight, boolean lookback, double startAt) {
        super(fight);
        this.lookback = lookback;
        this.left = fight.random().nextBoolean();
        this.startAt = startAt;
        this.bait = fight.feeding().bait();
    }

    private boolean baited() {
        return this.bait != null && this.bait.lyingFor(0);
    }

    private double heading(Vec3 here) {
        return this.bait != null && this.baited() ? AntzillaFight.angleTo(here, this.bait.position()) : this.aim(here);
    }

    @Override
    protected AntzillaAction action() {
        if (!this.lookback) {
            return AntzillaAction.CHARGE;
        }
        return this.left ? AntzillaAction.CHARGE_LOOKBACK_LEFT : AntzillaAction.CHARGE_LOOKBACK;
    }

    @Override
    protected double startAt() {
        return this.startAt;
    }

    @Override
    boolean fits() {
        Vec3 here = this.ground();
        return this.fight.ground().reach(here, this.heading(here), 16.0D, this.boss.home(), this.boss.courtRadius()) >= 12.0D;
    }

    @Override
    protected void script() {
        if (this.baited()) {
            this.face(this.heading(this.ground()));
        } else {
            this.track();
        }
        for (double patter = WINDUP; patter < PATTER_ENDS; patter += 0.15D) {
            this.at(patter, () -> this.sound(AntzillaSounds.PATTER.get(), 1.8F, 0.95F + this.fight.random().nextFloat() * 0.1F));
        }
        this.at(Math.max(WINDUP, this.startAt), this::lockLane);
        if (this.lookback) {
            this.at(4.6D, () -> this.sound(AntzillaSounds.RATTLE.get(), 2.5F, 1.0F));
            this.at(SwatAttack.HIT - SwatAttack.TELL + 4.6D, () -> SwatAttack.swing(this, 4.6D));
        } else {
            this.at(TURN_ROUND, this::track);
        }
    }

    private void lockLane() {
        Vec3 here = this.ground();
        double angle = this.heading(here);
        this.face(angle);
        double run = this.fight.ground().reach(here, angle, LONGEST, this.boss.home(), this.boss.courtRadius());
        Vec3 start = AntzillaFight.off(here, angle, -BEHIND);
        Vec3 end = this.fight.advance(here, angle, run);
        GroundMark mark = this.lane(start, angle, HALF, run + BEHIND + 6.0D, this.time(), HIT, HOLD);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.CHARGE, () -> this.boss.shake(0.3F, 30)).unmarked());
        this.runAngle = angle;
        this.at(RUN_STARTS, () -> this.run(end));
        this.at(RUN_ENDS, () -> {
            this.hold();
            this.boss.shake(0.5F, 10);
            this.fight.effects().slamAlong(AntzillaFight.off(end, angle, -6.0D), angle, 8.0D);
        });
    }

    private void run(Vec3 end) {
        Vec3 start = this.boss.position();
        double distance = end.subtract(start).horizontalDistance();
        double cruise = RUN_ENDS - RUN_STARTS - SPEED_UP - SLOW_DOWN;
        double speed = distance / (SPEED_UP * 0.5D + cruise + SLOW_DOWN * 0.5D);
        Vec3 along = end.subtract(start).multiply(1.0D, 0.0D, 1.0D).normalize();
        Vec3 fast = this.fight.onFloor(start.add(along.scale(speed * SPEED_UP * 0.5D)));
        Vec3 braking = this.fight.onFloor(start.add(along.scale(speed * (SPEED_UP * 0.5D + cruise))));
        long now = this.fight.now();
        this.boss.followPath(MotionPath.from(now, start)
                .to(this.span(SPEED_UP), fast, MotionPath.Ease.IN)
                .to(this.span(SPEED_UP + cruise), braking, MotionPath.Ease.LINEAR)
                .to(this.span(RUN_ENDS - RUN_STARTS), end, MotionPath.Ease.OUT)
                .build());
    }

    @Override
    protected void everyTick(long now) {
        double time = this.time();
        if (!Double.isNaN(this.runAngle) && time >= RUN_STARTS && time < RUN_ENDS) {
            this.boss.clearWay(this.runAngle, RUN_BREAKS);
            this.fight.feeding().swallowNear(this.boss.position(), EATS);
        }
    }
}
