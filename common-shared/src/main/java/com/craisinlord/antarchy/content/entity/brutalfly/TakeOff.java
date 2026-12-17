package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class TakeOff extends BrutalflyAttack {
    static final double LIFT = 2.4D;
    private static final double[] SHAKES = {0.3D, 1.1D, 1.8D};
    private static final double SHAKE_UP = 3.0D;
    private static final double SHAKE_SPREAD = 5.0D;
    private static final double LEAP_AHEAD = 3.0D;
    private static final double LEAP_HEIGHT = 2.2D;
    private static final double CLIMB_AHEAD = 10.0D;
    private static final double CLIMB_SIDE = 3.0D;
    private static final double CLIMB_HEIGHT = 6.5D;
    private static final double RING = 15.0D;
    private static final double RING_HEIGHT = 9.5D;
    private static final double RING_TURN = 4.2D;
    private static final double RING_STEP = 0.7D;
    private static final double LEAP_SPEED = 6.0D;
    private static final double TOP_SPEED = 16.0D;
    private static final double SHOT_SHARE = 0.55D;
    private static final double SETTLE = 0.2D;

    TakeOff(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.TAKE_OFF;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    protected void script() {
        this.hold();
        for (double shake : SHAKES) {
            this.at(shake, () -> {
                this.sound(BrutalflySounds.RATTLE, 2.5F, 0.6F);
                this.sound(BrutalflySounds.WINGS, 2.0F, 0.8F);
                this.fight.effects().wingDust(this.boss.position().add(0.0D, SHAKE_UP, 0.0D), SHAKE_SPREAD);
                this.fight.effects().pollenPuff(this.boss.head());
            });
        }
        this.at(LIFT, this::leap);
        this.until(LIFT + SETTLE);
    }

    private void leap() {
        this.boss.setStage(BrutalflyEntity.AIR);
        this.show(BrutalflyAction.FLY, LIFT);
        this.overlay(BrutalflyOverlay.ASCEND, LIFT);
        this.sound(BrutalflySounds.WINGS, 3.0F, 0.6F);
        this.fight.effects().wingDust(this.boss.position(), SHAKE_SPREAD);
        Vec3 here = this.boss.position();
        double angle = this.boss.facingAngle();
        Vec3 climb = this.inSky(BossGeometry.off(here, angle, CLIMB_AHEAD, CLIMB_SIDE), CLIMB_HEIGHT);
        Vec3 center = this.quarrySpot();
        List<Vec3> points = new ArrayList<>();
        points.add(this.inSky(BossGeometry.off(here, angle, LEAP_AHEAD), LEAP_HEIGHT));
        points.add(climb);
        double from = BossGeometry.angleTo(center, climb);
        double turn = Math.abs(BrutalflyEntity.turnBetween(angle, from + Math.PI / 2.0D)) < Math.PI / 2.0D ? RING_TURN : -RING_TURN;
        List<Vec3> ring = this.orbit(center, RING, from, turn, RING_HEIGHT, RING_STEP);
        points.addAll(ring);
        BrutalflyFlight flight = this.fly(points, LEAP_SPEED, TOP_SPEED);
        double lock = this.seconds(flight.passing(ring.get((int) (ring.size() * SHOT_SHARE))));
        double release = BrutalflyGlobs.airShot(this, lock, BrutalflyOrbEntity.Variant.POISON, null);
        this.until(Math.max(this.seconds(flight.end()), release + BrutalflyGlobs.SHOT_FALL) + SETTLE);
    }
}
