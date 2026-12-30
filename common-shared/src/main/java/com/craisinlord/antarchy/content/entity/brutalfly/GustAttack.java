package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class GustAttack extends BrutalflyAttack {
    static final double REACH = 48.0D;
    private static final double HOVER_OUT = 15.0D;
    private static final double HOVER = 7.5D;
    private static final double GLIDE_SHARE = 0.55D;
    private static final double GLIDE_HEIGHT = 9.0D;
    private static final double GLIDE_SPEED = 17.0D;
    private static final double STOP_SPEED = 2.0D;
    private static final double FACE = 0.35D;
    private static final double PEEL = 2.6D;
    private static final double LEAVE_SPEED = 6.0D;
    private static final double OUT_SPEED = 16.0D;
    private static final double SETTLE = 0.1D;
    private static final double FIRST_DROP = 1.0D;
    private static final double DROP_GAP = 0.4D;
    private static final double DROP_FALL = 1.0D;
    private static final double PUDDLES_BEHIND = 6.5D;
    private static final double PUDDLES_APART = 2.5D;
    private static final double BLAST_AFTER = 0.9D;
    private static final double BLAST_REACH = 24.0D;
    private static final double BLAST_HALF_ANGLE = 0.3D;
    private static final double BLAST_HOLD = 0.15D;

    private final boolean blast;

    GustAttack(BrutalflyFight fight) {
        this(fight, false);
    }

    GustAttack(BrutalflyFight fight, boolean blast) {
        super(fight);
        this.blast = blast;
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.FLY;
    }

    @Override
    protected void script() {
        Vec3 target = this.quarrySpot();
        Vec3 here = this.boss.position();
        Vec3 hover = this.inSky(BossGeometry.off(target, BossGeometry.angleTo(target, here), HOVER_OUT), HOVER);
        Vec3 glide = this.inSky(here.lerp(hover, GLIDE_SHARE), GLIDE_HEIGHT);
        BrutalflyFlight flight = this.fly(List.of(glide, hover), GLIDE_SPEED, STOP_SPEED);
        double arrive = this.seconds(flight.end());
        double gust = arrive + FACE;
        double out = gust + PEEL;
        if (this.blast) {
            this.layPuddles(target, BossGeometry.angleTo(hover, target), Math.max(BrutalflyGlobs.SHOT_FLASH, arrive - FIRST_DROP));
        }
        this.at(arrive, () -> {
            this.show(BrutalflyAction.HOVER, arrive);
            this.track();
        });
        this.at(gust, () -> this.gust(gust));
        this.overlay(BrutalflyOverlay.GUST, gust);
        this.at(gust + BrutalflyTwister.THROWN, () -> this.sound(BrutalflySounds.THROW, 3.0F, 0.7F));
        this.at(out, () -> this.leave(out));
        this.until(out + SETTLE);
    }

    private void layPuddles(Vec3 target, double back, double release) {
        Vec3 sticky = this.fight.onFloor(BossGeometry.off(target, back, PUDDLES_BEHIND, PUDDLES_APART));
        Vec3 poison = this.fight.onFloor(BossGeometry.off(target, back, PUDDLES_BEHIND, -PUDDLES_APART));
        BrutalflyGlobs.bomb(this, release, DROP_FALL, sticky, BrutalflyOrbEntity.Variant.STICKY);
        BrutalflyGlobs.bomb(this, release + DROP_GAP, DROP_FALL, poison, BrutalflyOrbEntity.Variant.POISON);
    }

    private void blast(double gust, Vec3 under, double angle) {
        double blow = gust + BLAST_AFTER;
        this.fight.strike(new BrutalflyStrike(this.wedge(under, BLAST_REACH, BLAST_HALF_ANGLE, angle, gust, blow, BLAST_HOLD), BrutalflyStrike.Kind.GUST, () -> {
            this.sound(BrutalflySounds.WHOOSH, 3.0F, 0.6F);
            for (double ahead = 5.0D; ahead < BLAST_REACH; ahead += 5.0D) {
                this.fight.effects().wingDust(this.fight.onFloor(BossGeometry.off(under, angle, ahead)), ahead * BLAST_HALF_ANGLE);
            }
        }));
    }

    private void gust(double gust) {
        this.hold();
        Vec3 under = this.ground();
        double angle = BossGeometry.angleTo(under, this.quarrySpot());
        this.fight.twist(new BrutalflyTwister(this.fight, this.tick(gust), under, angle));
        if (this.blast) {
            this.blast(gust, under, angle);
        }
        this.sound(BrutalflySounds.WINGS, 3.0F, 1.1F);
        this.fight.effects().wingDust(this.ground(), BrutalflyTwister.RADIUS);
    }

    private void leave(double out) {
        this.show(BrutalflyAction.FLY, out);
        Vec3 here = this.boss.position();
        double angle = this.boss.facingAngle();
        BrutalflyFlight flight = this.fly(List.of(
                this.inSky(BossGeometry.off(here, angle, 3.0D, -6.0D), 8.5D),
                this.inSky(BossGeometry.off(here, angle, -2.0D, -15.0D), 10.0D),
                this.inSky(BossGeometry.off(here, angle, -12.0D, -12.0D), 10.5D)), LEAVE_SPEED, OUT_SPEED);
        this.until(this.seconds(flight.end()));
    }
}
