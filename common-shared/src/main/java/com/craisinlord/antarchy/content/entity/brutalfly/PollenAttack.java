package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class PollenAttack extends BrutalflyAttack {
    static final double LENGTH = 5.4167D;
    static final double REACH = 16.0D;
    private static final double WALK_IN = 1.2D;
    private static final double LONGEST_WALK = 6.0D;
    private static final double STOP_SHORT = 4.0D;
    private static final double AHEAD = 3.0D;
    private static final double RADIUS = 7.0D;
    private static final double FALLS = 2.2D;
    private static final double LINGERS = 2.8D;
    private static final double SHAKE = 0.2D;
    private static final double SHOWER_EVERY = 0.4D;
    private static final double WALK_ON = 1.6D;
    private static final double WALK_ON_DISTANCE = 5.0D;
    private static final double MOST_CLIMB = 3.0D;

    PollenAttack(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.STRIDE;
    }

    @Override
    protected void script() {
        this.track();
        this.walkIn();
        this.showAt(WALK_IN, BrutalflyAction.POLLEN);
        this.at(WALK_IN, () -> {
            this.hold();
            this.sound(BrutalflySounds.RATTLE, 3.0F, 0.6F);
            Vec3 under = this.local(AHEAD, 0.0D);
            GroundMark cloud = this.circle(under, RADIUS, WALK_IN, WALK_IN + FALLS, LINGERS);
            this.fight.strike(new BrutalflyStrike(cloud, BrutalflyStrike.Kind.POLLEN, null));
            this.at(WALK_IN + SHAKE, () -> {
                this.fight.effects().dust(this.boss.position().add(0.0D, 4.0D, 0.0D));
                this.fight.effects().pollenPuff(this.boss.head());
            });
            for (double t = WALK_IN + FALLS - SHOWER_EVERY * 2.0D; t < WALK_IN + FALLS + LINGERS; t += SHOWER_EVERY) {
                this.at(t, () -> this.fight.effects().pollen(under, RADIUS));
            }
            this.at(WALK_IN + FALLS - SHOWER_EVERY * 2.0D, () -> this.sound(BrutalflySounds.HISS, 2.0F, 0.6F));
        });
        double walkOn = WALK_IN + LENGTH - 0.1D;
        this.showAt(walkOn, BrutalflyAction.STRIDE);
        this.at(walkOn, () -> {
            this.track();
            this.stride(walkOn, walkOn + WALK_ON, BossGeometry.off(this.boss.position(), this.aim(), WALK_ON_DISTANCE));
        });
        this.until(walkOn + WALK_ON);
    }

    private void walkIn() {
        LivingEntity quarry = this.quarry();
        if (quarry == null) {
            return;
        }
        double gap = Math.min(LONGEST_WALK, BossGeometry.flatDistance(this.boss.position(), quarry.position()) - STOP_SHORT);
        if (gap > 0.5D) {
            this.stride(0.0D, WALK_IN, BossGeometry.off(this.boss.position(), this.aim(), gap));
        }
    }

    private void stride(double from, double to, Vec3 toward) {
        Vec3 spot = this.fight.inCourt(this.fight.onFloor(toward));
        if (Math.abs(spot.y - this.boss.getY()) < MOST_CLIMB) {
            this.glide(from, to, spot, MotionPath.Ease.LINEAR);
        }
    }
}
