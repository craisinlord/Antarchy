package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class BroodPass extends BrutalflyAttack {
    static final double REACH = 56.0D;
    static final int MOST_ALIVE = 2;
    private static final double HEIGHT = 9.0D;
    private static final double PASS_SPEED = 15.0D;
    private static final double RING_SPEED = 13.0D;
    private static final double LAY_OUT = 7.5D;
    private static final double LAY_LEAD = 0.35D;
    private static final int EGGS = 3;
    private static final double[] SIDES = {-4.2D, 0.0D, 4.2D};
    private static final double RING = 13.0D;
    private static final double RING_FROM = 0.2D;
    private static final double RING_TURN = 3.2D;
    private static final double RING_STEP = 0.45D;
    private static final double SHOT_AFTER_HATCH = 2.5D;
    private static final double SETTLE = 0.2D;

    BroodPass(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.FLY;
    }

    @Override
    boolean fits() {
        return this.fight.brood().size() < MOST_ALIVE;
    }

    @Override
    protected void script() {
        Vec3 target = this.quarrySpot();
        double line = this.lineTo(target);
        Vec3 clutch = this.fight.inCourt(this.fight.onFloor(BossGeometry.off(target, line, -LAY_OUT)));
        Vec3 over = this.inSky(clutch, HEIGHT - 0.5D);
        Vec3 past = this.inSky(BossGeometry.off(clutch, line, 7.0D, 2.0D), HEIGHT);
        double way = BrutalflyEntity.turnBetween(line, BossGeometry.angleTo(target, past)) > 0.0D ? -1.0D : 1.0D;
        double from = BossGeometry.angleTo(target, past);
        List<Vec3> points = new ArrayList<>();
        points.add(this.inSky(BossGeometry.off(clutch, line, -6.0D), HEIGHT));
        points.add(over);
        points.add(past);
        points.addAll(this.orbit(target, RING, from + way * RING_FROM, way * RING_TURN, HEIGHT, RING_STEP));
        Vec3 last = points.get(points.size() - 1);
        double out = BossGeometry.angleTo(target, last);
        points.add(this.inSky(BossGeometry.off(last, out, 8.0D, way * 4.0D), HEIGHT + 2.0D));
        points.add(this.inSky(BossGeometry.off(last, out, 16.0D, way * -2.0D), HEIGHT + 3.0D));
        BrutalflyFlight flight = this.fly(points, PASS_SPEED, RING_SPEED);
        double lay = Math.max(BrutalflyGlobs.DROP_LEAD, this.seconds(flight.passing(over)) - LAY_LEAD);
        this.overlay(BrutalflyOverlay.DROP, lay - BrutalflyGlobs.DROP_LEAD);
        this.at(lay, () -> this.sound(BrutalflySounds.GLOP, 2.0F, 0.6F));
        BrutalflyClutch.lay(this, lay, clutch, EGGS, BrutalflyClutch.HATCH_AFTER, BroodPass::fanOut);
        double hatch = lay + BrutalflyClutch.FALL + BrutalflyClutch.HATCH_AFTER;
        double release = BrutalflyGlobs.airShot(this, hatch + SHOT_AFTER_HATCH, BrutalflyOrbEntity.Variant.POISON, null);
        this.until(Math.max(this.seconds(flight.end()), release + BrutalflyGlobs.SHOT_FALL) + SETTLE);
    }

    static void fanOut(List<CaterkillerEntity> born) {
        for (int i = 0; i < born.size(); i++) {
            born.get(i).setSide(SIDES[i % SIDES.length]);
        }
    }
}
