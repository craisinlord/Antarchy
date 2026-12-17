package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class StingAttack extends BrutalflyAttack {
    static final double RATE = 1.25D;
    static final double LENGTH = 4.5D / RATE;
    static final double SCUTTLE_RATE = 1.6D;
    static final double FIRST_CHARGE = 1.0D / RATE;
    static final double LOCK = 1.6D / RATE;
    static final double FIRE = 2.4D / RATE;
    static final double FLIGHT = 0.75D;
    static final double SLAM = 2.85D / RATE;
    static final double NEXT = 2.55D;
    static final double SCUTTLE_AFTER_LOCK = 1.2D;
    static final double SCUTTLE = 1.0D;
    static final double OPENING = 1.4D;
    private static final double SIDESTEP = 4.0D;
    private static final double SIDESTEP_SECONDS = 0.6D;
    private static final double SLAM_NEAR = 1.0D;
    private static final double SLAM_FAR = 4.6D;
    private static final double SLAM_HALF = 2.4D;
    private static final double SLAM_HOLD = 0.25D;
    private static final double STOP_SHORT = 6.5D;
    private static final double STINGER_AHEAD = 2.5D;
    private static final double STINGER_UP = 6.0D;
    private static final double MOST_CLIMB = 3.0D;
    static final double REACH = 30.0D;
    static final double CLOSEST = 3.0D;

    StingAttack(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.STING;
    }

    @Override
    protected void script() {
        sting(this, 0.0D);
        double second = NEXT + SIDESTEP_SECONDS;
        this.at(NEXT, () -> this.sidestep(NEXT, second));
        sting(this, second);
        scuttleIn(this, second + LOCK + SCUTTLE_AFTER_LOCK);
    }

    private void sidestep(double from, double to) {
        this.show(BrutalflyAction.SCUTTLE, from);
        this.track();
        double side = this.fight.random().nextBoolean() ? SIDESTEP : -SIDESTEP;
        Vec3 spot = this.fight.inCourt(this.local(0.0D, side));
        if (Math.abs(spot.y - this.boss.getY()) < MOST_CLIMB) {
            this.glide(from, to, spot, MotionPath.Ease.SMOOTH);
        }
        this.sound(BrutalflySounds.SKITTER, 1.5F, 0.7F);
    }

    static double sting(BrutalflyAttack attack, double start) {
        attack.showAt(start, BrutalflyAction.STING);
        attack.at(start, attack::track);
        attack.at(start + FIRST_CHARGE, () -> charge(attack, 1.0F));
        attack.at(start + LOCK, () -> {
            charge(attack, 1.4F);
            attack.hold();
            LivingEntity quarry = attack.quarry();
            Vec3 spot = attack.fight.onFloor(quarry == null ? attack.local(10.0D, 0.0D) : quarry.position());
            BrutalflyGlobs.glob(attack, () -> stinger(attack), spot, start + FIRE, start + FIRE + FLIGHT, BrutalflyOrbEntity.Variant.POISON);
            slam(attack, start + LOCK, start + SLAM);
        });
        return start + LOCK;
    }

    static void scuttleIn(BrutalflyAttack attack, double start) {
        attack.showAt(start, BrutalflyAction.SCUTTLE);
        attack.at(start, () -> {
            attack.track();
            attack.sound(BrutalflySounds.SKITTER, 1.5F, 0.8F);
            LivingEntity quarry = attack.quarry();
            if (quarry == null) {
                return;
            }
            Vec3 here = attack.boss.position();
            double gap = BossGeometry.flatDistance(here, quarry.position()) - STOP_SHORT;
            if (gap > 0.5D) {
                Vec3 spot = attack.fight.inCourt(attack.fight.onFloor(BossGeometry.off(here, attack.aim(), gap)));
                if (Math.abs(spot.y - here.y) < MOST_CLIMB) {
                    attack.glide(start, start + SCUTTLE, spot, MotionPath.Ease.SMOOTH);
                }
            }
        });
        attack.showAt(start + SCUTTLE, BrutalflyAction.REST);
        attack.until(start + SCUTTLE + OPENING);
    }

    static Vec3 stinger(BrutalflyAttack attack) {
        return attack.boss.position().add(0.0D, STINGER_UP, 0.0D).add(attack.boss.facing().scale(STINGER_AHEAD));
    }

    private static void charge(BrutalflyAttack attack, float pitch) {
        attack.sound(BrutalflySounds.CHARGE, 2.0F, pitch);
        attack.fight.effects().charge(stinger(attack), false);
    }

    private static void slam(BrutalflyAttack attack, double show, double strike) {
        double angle = attack.boss.facingAngle();
        Vec3 from = attack.local(SLAM_NEAR, 0.0D);
        GroundMark lane = attack.lane(from, angle, SLAM_HALF, SLAM_FAR - SLAM_NEAR, show, strike, SLAM_HOLD);
        attack.fight.strike(new BrutalflyStrike(lane, BrutalflyStrike.Kind.SLAM, () -> {
            attack.sound(BrutalflySounds.SLAM, 2.0F, 0.9F);
            attack.fight.effects().slam(attack.local((SLAM_NEAR + SLAM_FAR) * 0.5D, 0.0D));
        }));
    }
}
