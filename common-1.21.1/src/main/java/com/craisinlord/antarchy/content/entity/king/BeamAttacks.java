package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.Comparator;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class BeamAttacks {
    private static final double LOW_HALF = 0.75D;

    private final KingFight fight;

    BeamAttacks(KingFight fight) {
        this.fight = fight;
    }

    private void beam(KingHead head, KingHit hit, double warm, double lasts, double half, boolean low, KingHazard.Aim aim) {
        this.fight.hazard(new KingHazard.Beam(this.fight, hit, head, warm, lasts, half, low, aim));
    }

    /** He takes one long step sideways, settles, and every head fires straight ahead. Stand between the heads. */
    void march(KingScript script, int beats) {
        double pace = this.fight.pace() * 1.1D;
        script.hold(0.15D);
        Vec3 way = this.fight.forward();
        Vec3 origin = this.fight.boss().position();
        for (int i = 0; i < beats; i++) {
            script.then(() -> this.step(script, way, origin, pace));
        }
        script.hold(0.25D);
    }

    private void step(KingScript script, Vec3 way, Vec3 origin, double pace) {
        Vec3 boss = this.fight.boss().position();
        double off = KingFight.across(boss, origin, way);
        double wanted = KingFight.across(this.fight.aim(), origin, way);
        List<Double> steps = this.fight.heads().stream().map(head -> wanted - head.mouthOut() - off).filter(step -> Math.abs(off + step) < 22.0D)
                .sorted(Comparator.comparingDouble(Math::abs)).toList();
        double go = Mth.clamp(steps.stream().filter(step -> Math.abs(step) > 2.6D).findFirst().orElse(steps.isEmpty() ? -off : steps.getFirst()), -9.0D, 9.0D);
        this.fight.play(go > 0.0D ? KingMove.MARCH_RIGHT : KingMove.MARCH_LEFT, pace);
        for (KingHead head : this.fight.heads()) {
            this.beam(head, KingHit.BEAM, 1.7D / pace, 0.45D / pace, 1.8D, false, (age, mouth) -> way);
        }
        script.hold(0.25D / pace).then(() -> {
            this.fight.effects().sound(AntarchySoundEvents.KING_WING_FLAP.get(), boss, 4.0F, 0.9F);
            this.fight.glide(KingFight.spot(origin, way, 0.0D, off + go), 0.6D / pace, 0.0D, MotionPath.Ease.SMOOTH);
        }).hold(0.61D / pace).then(() -> {
            this.fight.effects().sound(AntarchySoundEvents.KING_STOMP.get(), this.fight.boss().position(), 2.5F, 1.0F);
            this.fight.effects().shake(0.2F, 6);
        }).hold(1.74D / pace);
    }

    /** Fire and ice swing shut on both sides of you, then the crown fires down the middle as they go out. */
    void gate(KingScript script) {
        double pace = 0.85D;
        this.fight.play(KingMove.GATE, pace);
        script.hold(0.35D / pace).then(() -> {
            Vec3 aim = this.fight.aim();
            Vec3 way = KingFight.flat(this.fight.boss().position(), aim);
            for (KingHead head : List.of(KingHead.FIRE, KingHead.ICE)) {
                Vec3 beside = KingFight.spot(aim, way, 0.0D, head.sign() * 3.8D);
                double warm = 0.8D / pace;
                this.beam(head, KingHit.BEAM, warm, 1.9D / pace, 1.3D, false, (age, mouth) -> {
                    double open = 1.25D * (1.0D - KingFight.smooth((age - warm) / 1.4D * pace));
                    return KingFight.heading(KingFight.angleTo(mouth, beside) - head.sign() * open);
                });
            }
            script.hold(1.9D / pace)
                    .then(() -> this.beam(KingHead.CROWN, KingHit.WIDE_BEAM, 1.55D / pace, 0.5D / pace, 3.0D, false, (age, mouth) -> KingFight.flat(mouth, aim)))
                    .hold(1.55D / pace).then(() -> this.fight.effects().sound(AntarchySoundEvents.KING_WING_FLAP.get(), this.fight.boss().position(), 4.0F, 0.7F))
                    .hold(0.95D / pace);
        });
    }

    /** Two low beams swing in from both sides and cross where you stand. Jump as they cross, then jump the ring. */
    void cross(KingScript script, int times) {
        for (int i = 0; i < times; i++) {
            script.then(() -> this.crossing(script));
        }
        script.hold(0.2D);
    }

    private void crossing(KingScript script) {
        double pace = this.fight.pace();
        List<KingHead> heads = this.fight.heads().size() > 2 ? List.of(KingHead.FIRE, KingHead.ICE) : this.fight.heads();
        Vec3 aim = this.fight.place().inside(this.fight.aim(), 3.0D);
        double warm = 0.95D / pace;
        double lasts = 1.5D / pace;
        this.fight.play(KingMove.CROSS, pace);
        for (int i = 0; i < heads.size(); i++) {
            KingHead head = heads.get(i);
            double side = head != KingHead.CROWN ? head.sign() : heads.size() > 1 ? -heads.get(1 - i).sign() : -1.0D;
            this.beam(head, KingHit.BEAM, warm, lasts, LOW_HALF, true,
                    (age, mouth) -> KingFight.heading(KingFight.angleTo(mouth, aim) - side * Mth.lerp((age - warm) / lasts, 0.93D, -0.57D)));
        }
        script.hold(warm + lasts * 0.62D).then(() -> {
            heads.forEach(head -> this.fight.effects().burst(head, aim.add(0.0D, 0.4D, 0.0D), 1.0D));
            this.fight.effects().sound(AntarchySoundEvents.KING_STOMP.get(), aim, 4.0F, 1.3F);
            this.ring(heads.getFirst(), aim, 0.4D, 15.0D, 40.0D, KingHit.CROSSED_RING);
        }).hold(lasts * 0.38D + 0.9D);
    }

    /** A ring that rolls out along the floor. Jump it. */
    void ring(KingHead head, Vec3 at, double wait, double speed, double reach, KingHit hit) {
        this.fight.hazard(new KingHazard.Shaped(this.fight, hit, this.fight.ground(at), new KingShape.Ring(head, wait, speed, reach, false)));
        this.fight.effects().sound(head == KingHead.ICE ? SoundEvents.GLASS_BREAK : AntarchySoundEvents.KING_BEAM_SHOOT.get(), at, 2.5F, 0.7F);
    }

    /** One low beam along the floor, across the court and back again. The crown joins in near the end. */
    void sweep(KingScript script, int times) {
        Vec3 way = this.fight.forward();
        double angle = Math.atan2(way.x, way.z);
        KingHead head = this.fight.sideHead();
        Vec3 hub = this.fight.boss().position().add(way.scale(22.0D));
        double pace = this.fight.pace();
        double warm = 0.65D / pace;
        double lasts = 1.75D / pace;
        for (int i = 0; i < times; i++) {
            double side = i % 2 == 0 ? 1.0D : -1.0D;
            script.then(() -> {
                this.fight.play(side > 0.0D ? KingMove.SWEEP_LEFT : KingMove.SWEEP_RIGHT, pace);
                // His body swings with the beam, so it follows a point that crosses the floor evenly instead of an angle from his mouth.
                this.beam(head, KingHit.BEAM, warm, lasts, LOW_HALF, true, (age, mouth) -> KingFight.flat(mouth,
                        hub.add(KingFight.heading(angle + side * Mth.lerp(Mth.clamp((age - warm) / lasts, 0.0D, 1.0D), -1.1D, 1.1D)).scale(34.0D))));
            });
            if (head != KingHead.CROWN && this.fight.boss().stage() >= KingFight.LAST_ACT) {
                script.hold(warm + lasts * 0.2D).then(() -> this.fight.flow().shoot(KingHead.CROWN, 0.9D, false)).hold(lasts * 0.8D + 0.08D);
            } else {
                script.hold(warm + lasts + 0.08D);
            }
        }
        script.then(() -> this.fight.boss().endMove(KingTrack.CROWN)).hold(0.25D);
    }
}
