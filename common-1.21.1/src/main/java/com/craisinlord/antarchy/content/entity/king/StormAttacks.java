package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class StormAttacks {
    private static final double LATE_SPIN = 0.34D;
    private static final double WALL_FIRST = 2.1D;
    private static final double WALL_APART = 2.75D;
    private static final double WALL_WINDUP = 1.1D;
    private static final double ICE_APART = 13.0D;

    private final KingFight fight;

    StormAttacks(KingFight fight) {
        this.fight = fight;
    }

    /** Each head throws in turn, and the ground stays dangerous where it lands. */
    void volley(KingScript script, int shots) {
        double pace = this.fight.pace();
        for (int i = 0; i < shots; i++) {
            int turn = i;
            script.then(() -> {
                List<KingHead> heads = this.fight.heads();
                KingHead head = heads.get(turn % heads.size());
                this.fight.play(KingMove.shoot(head), pace);
                script.hold(KingMove.WHIP / pace).then(() -> this.fight.flow().shoot(head, turn % 2 == 0 ? 0.2D : 0.8D, true)).hold(0.55D);
            });
        }
        script.hold(0.6D);
    }

    /** Five small crowns, with lightning jumping from one to the next. Stand in the middle of the star, then step off it. */
    void chain(KingScript script, int rounds) {
        boolean late = this.fight.boss().stage() >= KingFight.LAST_ACT;
        double pace = this.fight.pace();
        Vec3 centre = this.fight.place().inside(this.fight.aim(), 13.0D);
        this.fight.play(KingMove.STORM_THROW);
        this.fight.effects().sound(AntarchySoundEvents.KING_DECREE_CAST.get(), this.fight.mouth(KingHead.CROWN), 4.0F, 0.8F);
        KingShape.Star star = new KingShape.Star(rounds, this.fight.random().nextDouble() * Math.PI * 2.0D, late ? LATE_SPIN : 0.0D, pace);
        script.hold(0.45D).then(() -> {
            this.fight.base(KingMove.CONDUCT);
            this.fight.hazard(new KingHazard.Shaped(this.fight, KingHit.CHAIN, centre, star));
            KingScript sounds = this.fight.side();
            sounds.hold(KingShape.Star.FIRST);
            double clock = KingShape.Star.FIRST;
            for (int i = 0; i < star.links(); i++) {
                double on = star.link(i).on();
                float pitch = 1.3F + (i % KingShape.Star.CROWNS) * 0.12F;
                sounds.hold(on - clock).then(() -> this.fight.effects().sound(AntarchySoundEvents.KING_BEAM_SHOOT.get(), centre, 1.6F, pitch));
                clock = on;
            }
            KingScript hearts = this.fight.side();
            clock = 0.0D;
            for (int i = 0; i < rounds; i++) {
                hearts.hold(star.heart(i) - clock).then(() -> this.fight.effects().bolt(centre, true));
                clock = star.heart(i);
            }
            if (late) {
                KingScript shots = this.fight.side();
                for (int i = 0; i < rounds; i++) {
                    shots.hold(4.2D / pace).then(() -> {
                        KingHead head = this.fight.sideHead();
                        if (head != KingHead.CROWN) {
                            this.fight.play(KingMove.shoot(head));
                            shots.hold(KingMove.WHIP).then(() -> this.fight.flow().shoot(head, 0.2D, false));
                        }
                    });
                }
            }
        }).hold(star.lasts()).then(this.fight::stand).hold(0.25D);
    }

    /** The ice head raises three great spikes, then the fire head breathes walls of fire across the court. Only the ice stops them. */
    void cover(KingScript script, int waves) {
        Vec3 way = this.fight.forward();
        Vec3 origin = this.fight.boss().position();
        Vec3 aim = this.fight.aim();
        double ahead = Mth.clamp(KingFight.along(aim, origin, way) - 4.0D, 26.0D, 62.0D);
        double across = Mth.clamp(KingFight.across(aim, origin, way), -14.0D, 14.0D);
        double apart = WALL_APART / this.fight.pace();
        double[] starts = new double[waves];
        for (int i = 0; i < waves; i++) {
            starts[i] = WALL_FIRST + i * apart;
        }
        this.fight.play(KingMove.ICE_WALL);
        script.hold(0.66D).then(() -> {
            List<KingHazard.Walls.Ice> ice = new ArrayList<>();
            for (int i = -1; i <= 1; i++) {
                Vec3 at = KingFight.spot(origin, way, Math.min(66.0D, ahead + (i == 0 ? 0.0D : 3.0D)), Mth.clamp(across + i * ICE_APART, -27.0D, 27.0D));
                ice.add(new KingHazard.Walls.Ice(this.fight, at, way));
                this.fight.effects().burst(KingHead.ICE, at, 1.2D);
            }
            this.fight.effects().sound(AntarchySoundEvents.KING_ICE_SPIKES.get(), aim, 5.0F, 0.7F);
            this.fight.effects().shake(0.5F, 10);
            this.fight.hazard(new KingHazard.Walls(this.fight, origin, Math.atan2(way.x, way.z), starts, ice));
        }).hold(WALL_FIRST - WALL_WINDUP);
        for (int i = 0; i < waves; i++) {
            script.then(() -> {
                this.fight.play(KingMove.FIRE_WALL);
                this.fight.effects().charge(KingHead.FIRE);
                this.fight.effects().sound(AntarchySoundEvents.KING_ROAR.get(), this.fight.mouth(KingHead.FIRE), 3.5F, 0.8F);
            }).hold(i + 1 < waves ? apart : WALL_WINDUP + 2.1D);
        }
    }

    private void rearUp(double pace) {
        this.fight.base(KingMove.CONDUCT);
        this.fight.play(KingMove.REAR_SLAM, pace);
        this.fight.side().hold(1.1D / pace).then(() -> {
            Vec3 at = this.fight.boss().position();
            this.fight.effects().crash(at, 9.0D);
            this.fight.effects().bolt(this.fight.ground(this.fight.mouth(KingHead.CROWN)), true);
            this.fight.effects().shake(0.7F, 12);
        });
    }

    /** Rows of lightning march across the court. Find the gap in each. */
    void ranks(KingScript script) {
        Vec3 way = this.fight.forward();
        Vec3 origin = this.fight.boss().position();
        double[] gaps = new double[KingShape.Ranks.ROWS];
        double gap = KingFight.across(this.fight.aim(), origin, way);
        for (int i = 0; i < gaps.length; i++) {
            gap = Mth.clamp(gap + (this.fight.random().nextBoolean() ? 6.5D : -6.5D), -26.0D, 26.0D);
            gaps[i] = gap;
        }
        KingShape.Ranks ranks = new KingShape.Ranks(Math.atan2(way.x, way.z), gaps);
        this.rearUp(1.0D);
        this.fight.hazard(new KingHazard.Shaped(this.fight, KingHit.BOLT, origin, ranks));
        KingScript sounds = this.fight.side();
        double clock = 0.0D;
        for (int i = 0; i < gaps.length; i++) {
            Vec3 at = origin.add(ranks.at(i, 0.0D));
            sounds.hold(ranks.falls(i) - clock).then(() -> {
                this.fight.effects().sound(SoundEvents.LIGHTNING_BOLT_IMPACT, at, 4.0F, 0.9F);
                this.fight.effects().shake(0.3F, 5);
            });
            clock = ranks.falls(i);
        }
        script.hold(ranks.lasts()).then(this.fight::stand).hold(0.2D);
    }

    /** Three walls of lightning turn round the middle of the court, slow down and turn back. Run with them. */
    void wheel(KingScript script) {
        Vec3 middle = this.fight.ground(this.fight.place().middle());
        KingShape.Wheel wheel = new KingShape.Wheel(KingFight.angleTo(middle, this.fight.aim()) + Math.PI / 3.0D, this.fight.random().nextBoolean() ? 1.0D : -1.0D);
        this.rearUp(1.1D / KingShape.Wheel.WARM);
        this.fight.effects().sound(AntarchySoundEvents.KING_DECREE_CAST.get(), middle, 5.0F, 0.6F);
        this.fight.hazard(new KingHazard.Shaped(this.fight, KingHit.BOLT, middle, wheel));
        double calls = KingMove.WHIP;
        script.hold(KingShape.Wheel.WARM).then(() -> this.fight.effects().bolt(middle, true));
        for (int i = 0; i < 2; i++) {
            script.hold(2.8D).then(() -> this.fight.play(KingMove.SHOOT_CROWN)).hold(calls).then(() -> this.fight.flow().shoot(KingHead.CROWN, 0.0D, false));
        }
        script.hold(KingShape.Wheel.TURNS - 2.0D * (2.8D + calls) + 0.1D).then(this.fight::stand);
    }
}
