package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import net.minecraft.world.phys.Vec3;

final class Cruise extends BrutalflyAttack {
    private static final double RADIUS = 18.0D;
    private static final double HEIGHT = 9.5D;
    private static final double TURN = 1.4D;
    private static final double STEP = 0.45D;
    private static final double SPEED = 13.0D;
    private static final double SHORTEST = 0.3D;

    Cruise(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.FLY;
    }

    @Override
    boolean filler() {
        return true;
    }

    @Override
    protected void script() {
        Vec3 center = this.quarrySpot();
        double from = BossGeometry.angleTo(center, this.boss.position());
        BrutalflyFlight flight = this.fly(this.orbit(center, RADIUS, from, this.way(center) * TURN, HEIGHT, STEP), SPEED, SPEED);
        this.until(this.seconds(flight.end()));
    }

    @Override
    protected void everyTick(long now) {
        if (this.elapsed() >= SHORTEST && this.fight.chooser().rested() && this.fight.target() != null) {
            this.endNow();
        }
    }
}
