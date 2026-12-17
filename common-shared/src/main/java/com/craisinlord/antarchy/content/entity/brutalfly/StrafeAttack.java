package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class StrafeAttack extends BrutalflyAttack {
    static final double REACH = 48.0D;
    private static final double RADIUS = 13.0D;
    private static final double HEIGHT = 9.0D;
    private static final double START_TURN = 0.25D;
    private static final double TURN = 3.95D;
    private static final double STORM_START_TURN = 0.35D;
    private static final double STORM_TURN = 1.95D;
    private static final double STORM_SPEED = 14.0D;
    private static final double[] STORM_LOCKS = {1.0D, 2.1D};
    private static final double STEP = 0.45D;
    private static final double SPEED = 10.5D;
    private static final double[] LOCKS = {1.3D, 2.75D, 4.2D};
    private static final double LAND_OUT = 8.5D;
    private static final double OPENING_AFTER = 0.6D;
    private static final double OPENING = 1.8D;
    private static final double RASP_GAP = 0.9D;
    private static final double LIFT_GAP = 0.05D;
    private static final double SETTLE = 0.1D;

    private final List<Vec3> spots = new ArrayList<>();
    private final boolean storm;

    StrafeAttack(BrutalflyFight fight) {
        this(fight, false);
    }

    StrafeAttack(BrutalflyFight fight, boolean storm) {
        super(fight);
        this.storm = storm;
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.FLY;
    }

    @Override
    protected void script() {
        Vec3 target = this.quarrySpot();
        double from = BossGeometry.angleTo(target, this.boss.position());
        double way = this.way(target);
        double start = this.storm ? STORM_START_TURN : START_TURN;
        double turn = this.storm ? STORM_TURN : TURN;
        double speed = this.storm ? STORM_SPEED : SPEED;
        double[] locks = this.storm ? STORM_LOCKS : LOCKS;
        BrutalflyFlight flight = this.fly(this.orbit(target, RADIUS, from + way * start, way * turn, HEIGHT, STEP), speed, speed);
        for (double lock : locks) {
            BrutalflyGlobs.airShot(this, lock, BrutalflyOrbEntity.Variant.POISON, this.spots);
        }
        double round = Math.max(this.seconds(flight.end()), locks[locks.length - 1] + BrutalflyGlobs.SHOT_RELEASE);
        if (!this.storm) {
            this.at(round, () -> this.land(round));
        }
        this.until(round + SETTLE);
    }

    private void land(double start) {
        Vec3 here = this.quarrySpot();
        Vec3 puddles = this.boss.position();
        if (!this.spots.isEmpty()) {
            Vec3 sum = Vec3.ZERO;
            for (Vec3 spot : this.spots) {
                sum = sum.add(spot);
            }
            puddles = sum.scale(1.0D / this.spots.size());
        }
        double away = BossGeometry.flatDistance(puddles, here) < 0.5D ? BossGeometry.angleTo(this.boss.position(), here) : BossGeometry.angleTo(puddles, here);
        Vec3 spot = this.fight.inCourt(this.fight.onFloor(BossGeometry.off(here, away, LAND_OUT)));
        double touch = Landings.descend(this, spot, start);
        this.at(touch, () -> this.touchDown(touch));
        this.until(touch + SETTLE);
    }

    private void touchDown(double touch) {
        Landings.touchDown(this, touch);
        double opening = touch + OPENING_AFTER;
        this.at(opening, () -> this.sound(BrutalflySounds.HISS, 1.5F, 0.5F));
        this.at(opening + RASP_GAP, () -> this.sound(BrutalflySounds.HISS, 1.5F, 0.5F));
        double up = opening + OPENING + LIFT_GAP;
        this.at(up, () -> this.until(Landings.climb(this, up)));
        this.until(up + SETTLE);
    }
}
