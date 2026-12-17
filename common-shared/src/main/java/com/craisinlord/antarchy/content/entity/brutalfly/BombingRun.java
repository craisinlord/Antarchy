package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class BombingRun extends BrutalflyAttack {
    static final double CLOSEST = 14.0D;
    static final double REACH = 64.0D;
    private static final double HEIGHT = 9.0D;
    private static final double SPEED = 17.0D;
    private static final double[] LANDS = {-8.7D, -0.7D, 5.3D};
    private static final BrutalflyOrbEntity.Variant[] BOMBS = {
            BrutalflyOrbEntity.Variant.POISON, BrutalflyOrbEntity.Variant.STICKY, BrutalflyOrbEntity.Variant.POISON};
    private static final double RELEASE_PAST = 4.0D;
    private static final double FALL = 1.3D;
    private static final double SETTLE = 0.2D;
    private static final int MOST_ALIVE = 4;
    private static final int EGGS = 2;
    private static final double CLUTCH_AHEAD = 2.0D;
    private static final double CLUTCH_SIDE = 6.0D;

    BombingRun(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.FLY;
    }

    @Override
    protected void script() {
        Vec3 target = this.quarrySpot();
        double line = this.lineTo(target);
        Vec3 past = BossGeometry.off(target, line, 17.0D);
        BrutalflyFlight flight = this.fly(List.of(
                this.inSky(BossGeometry.off(target, line, -7.0D), HEIGHT),
                this.inSky(BossGeometry.off(target, line, 7.0D), HEIGHT),
                this.inSky(past, HEIGHT + 1.0D),
                this.inSky(BossGeometry.off(past, line, 6.0D, 7.0D), HEIGHT + 2.0D),
                this.inSky(BossGeometry.off(past, line, 2.0D, 16.0D), HEIGHT + 3.0D)), SPEED, SPEED);
        double last = 0.0D;
        for (int i = 0; i < LANDS.length; i++) {
            Vec3 spot = this.fight.onFloor(BossGeometry.off(target, line, LANDS[i]));
            double release = this.seconds(flight.passing(BossGeometry.off(target, line, LANDS[i] + RELEASE_PAST)));
            BrutalflyGlobs.bomb(this, release, FALL, spot, BOMBS[i]);
            last = Math.max(last, release + FALL);
        }
        if (this.fight.brood().size() < MOST_ALIVE) {
            double side = this.fight.random().nextBoolean() ? CLUTCH_SIDE : -CLUTCH_SIDE;
            Vec3 clutch = this.fight.inCourt(this.fight.onFloor(BossGeometry.off(target, line, CLUTCH_AHEAD, side)));
            double lay = this.seconds(flight.passing(BossGeometry.off(target, line, CLUTCH_AHEAD + RELEASE_PAST)));
            this.overlay(BrutalflyOverlay.DROP, Math.max(0.0D, lay - BrutalflyGlobs.DROP_LEAD));
            this.at(lay, () -> this.sound(BrutalflySounds.GLOP, 2.0F, 0.6F));
            BrutalflyClutch.lay(this, lay, clutch, EGGS, BrutalflyClutch.HATCH_AFTER, BroodPass::fanOut);
            last = Math.max(last, lay + BrutalflyClutch.FALL + BrutalflyClutch.HATCH_AFTER);
        }
        this.until(Math.max(this.seconds(flight.end()), last) + SETTLE);
    }
}
