package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Everything he does with his whole body: flying between his perches, biting, slamming down and passing low over you. */
final class BodyAttacks {
    private static final double CLIMBS = 27.0D;
    private static final double FALLS = 0.36D;
    private static final double BITE_REACH = 4.6D;
    private static final double BITE_PACE = 0.72D;
    private static final double FLIES_OUT = 12.0D;
    private static final double FLIES_UP = 13.0D;
    private static final double PASS_SPEED = 34.0D;
    private static final double PASS_LENGTH = 100.0D;
    private static final double PASS_UNDER = 6.0D;

    private final KingFight fight;

    BodyAttacks(KingFight fight) {
        this.fight = fight;
    }

    /** Round the outside of the court to another perch, with his heads to the middle the whole way. */
    void flyTo(KingScript script, Vec3 perch, double seconds) {
        Vec3 from = this.fight.boss().position();
        Vec3 middle = this.fight.place().middle();
        if (KingFight.apart(from, perch) < 2.0D && Math.abs(from.y - perch.y) < 1.0D) {
            return;
        }
        double start = KingFight.angleTo(middle, from);
        double turn = Math.IEEEremainder(KingFight.angleTo(middle, perch) - start, Math.PI * 2.0D);
        double out = KingFight.apart(middle, from);
        double end = KingFight.apart(middle, perch);
        MotionPath.Builder path = MotionPath.from(this.fight.now(), from);
        int ticks = (int) Math.round(seconds * KingFight.TICKS);
        for (int tick = 2; tick <= ticks; tick += 2) {
            double share = (double) tick / ticks;
            double f = KingFight.smooth(share);
            double lift = Math.sin(share * Math.PI);
            Vec3 at = middle.add(KingFight.heading(start + turn * f).scale(out + (end - out) * f + lift * FLIES_OUT));
            path.to(tick, tick + 2 > ticks ? perch : new Vec3(at.x, from.y + (perch.y - from.y) * f + lift * FLIES_UP, at.z), MotionPath.Ease.LINEAR);
        }
        this.fight.boss().setFlying(true);
        this.fight.boss().followPath(path.build());
        this.fight.turn(KingFight.angleTo(perch, middle), seconds);
        this.flaps(seconds);
        script.hold(ticks / KingFight.TICKS + 0.05D).then(this::alight);
    }

    void alight() {
        Vec3 at = this.fight.boss().position();
        this.fight.boss().setFlying(false);
        this.fight.play(KingMove.ALIGHT);
        this.fight.effects().crash(at, 6.0D);
        this.fight.effects().sound(AntarchySoundEvents.KING_STOMP.get(), at, 2.5F, 1.1F);
        this.fight.effects().shake(0.25F, 8);
    }

    private void flaps(double seconds) {
        KingScript flaps = this.fight.side();
        for (double at = 0.0D; at < seconds; at += 1.0D) {
            flaps.then(() -> this.fight.effects().sound(AntarchySoundEvents.KING_WING_FLAP.get(), this.fight.boss().position(), 4.0F, 0.9F)).hold(1.0D);
        }
    }

    void bite(KingScript script, KingHead head) {
        this.fight.play(KingMove.bite(head), BITE_PACE);
        script.hold(KingMove.SNAP / BITE_PACE).then(() -> {
            Vec3 mouth = this.fight.mouth(head);
            this.fight.effects().sound(AntarchySoundEvents.KING_BITE.get(), mouth, 4.0F, 1.0F);
            for (LivingEntity foe : this.fight.foes()) {
                if (KingFight.apart(mouth, foe.position()) < BITE_REACH && this.fight.place().up(foe) < 4.0D) {
                    this.fight.hurt(foe, KingHit.BITE, KingFight.flat(mouth, foe.position()));
                }
            }
        }).hold(0.35D);
    }

    /** He climbs over you, hangs there and drops. Run out from under him, then jump what comes off the floor. */
    void slam(KingScript script, int rings) {
        double pace = this.fight.pace();
        this.fight.play(KingMove.TAKEOFF, pace);
        this.fight.effects().sound(AntarchySoundEvents.KING_ROAR.get(), this.fight.boss().position(), 4.0F, 1.1F);
        script.hold(0.24D / pace).then(() -> {
            this.fight.boss().setFlying(true);
            this.fight.effects().sound(AntarchySoundEvents.KING_WING_FLAP.get(), this.fight.boss().position(), 5.0F, 0.7F);
            this.fight.effects().crash(this.fight.boss().position(), 9.0D);
            this.fight.effects().shake(0.4F, 10);
            this.fight.glide(this.over(0.45D / pace), 0.5D / pace, 0.0D, MotionPath.Ease.IN);
        }).hold(0.5D / pace).then(() -> this.fight.glide(this.over(0.0D), 0.5D / pace, 0.0D, MotionPath.Ease.SMOOTH)).hold(0.5D / pace).then(() -> {
            double hangs = 1.1D / pace;
            Vec3 over = this.fight.boss().position();
            Vec3 down = this.fight.ground(over);
            this.fight.play(KingMove.HANG, pace);
            this.fight.effects().sound(AntarchySoundEvents.KING_WING_FLAP.get(), over, 5.0F, 0.6F);
            this.fight.hazard(new KingHazard.Landing(this.fight, down, hangs + FALLS));
            script.hold(hangs).then(() -> {
                this.fight.play(KingMove.DIVE);
                this.fight.glide(down, FALLS, 0.0D, MotionPath.Ease.IN);
            }).hold(FALLS).then(() -> this.landed(script, down, rings));
        });
    }

    private Vec3 over(double later) {
        LivingEntity target = this.fight.target();
        Vec3 at = target == null ? this.fight.place().middle() : this.fight.read().lead(target, later * KingFight.TICKS, 6.0D);
        return this.fight.place().inside(at, 10.0D).add(0.0D, CLIMBS, 0.0D);
    }

    private void landed(KingScript script, Vec3 at, int rings) {
        this.fight.boss().setFlying(false);
        this.fight.play(KingMove.LAND);
        this.boom(at, 12.0D, 1.1F);
        List<KingHead> heads = new ArrayList<>(this.fight.heads());
        heads.remove(KingHead.CROWN);
        heads.add(KingHead.CROWN);
        for (int i = 0; i < rings; i++) {
            KingHead head = heads.get(i % heads.size());
            if (i == 0) {
                this.ring(head, at);
                continue;
            }
            KingMove stamp = i % 2 == 0 ? KingMove.STAMP_LEFT : KingMove.STAMP_RIGHT;
            script.hold(0.8D).then(() -> this.fight.play(stamp)).hold(0.5D).then(() -> {
                this.boom(at, 8.0D, 0.5F);
                this.ring(head, at);
            });
        }
        script.hold(0.75D);
    }

    private void ring(KingHead head, Vec3 at) {
        this.fight.flow().beams().ring(head, at, 0.0D, 16.0D, 60.0D, KingHit.RING);
        this.fight.effects().burst(head, at.add(0.0D, 0.5D, 0.0D), 1.8D);
    }

    void boom(Vec3 at, double radius, float shake) {
        this.fight.effects().crash(at, radius);
        this.fight.effects().shake(shake, 14);
        this.fight.effects().sound(AntarchySoundEvents.KING_STOMP.get(), at, 5.0F, 0.8F);
    }

    /** One low pass straight across the court, over whoever he is after. */
    void pass(KingScript script) {
        Vec3 from = this.fight.boss().position();
        Vec3 way = KingFight.flat(from, this.fight.aim());
        double takes = PASS_LENGTH / PASS_SPEED;
        this.fight.boss().setFlying(true);
        this.fight.base(KingMove.SWOOP);
        this.fight.effects().sound(AntarchySoundEvents.KING_ROAR.get(), from, 4.0F, 1.2F);
        this.fight.turn(Math.atan2(way.x, way.z), 0.6D);
        script.hold(0.6D).then(() -> {
            MotionPath.Builder path = MotionPath.from(this.fight.now(), from);
            long ticks = Math.round(takes * KingFight.TICKS);
            for (int tick = 2; tick <= ticks; tick += 2) {
                double share = (double) tick / ticks;
                double dips = PASS_UNDER * Math.min(KingFight.smooth(share * 5.0D), KingFight.smooth((1.0D - share) * 6.0D));
                path.to(tick, from.add(way.scale(PASS_LENGTH * share)).add(0.0D, -dips, 0.0D), MotionPath.Ease.LINEAR);
            }
            this.fight.boss().followPath(path.build());
            this.fight.hazard(new KingHazard.Pass(this.fight, way, takes));
            this.flaps(takes);
        }).hold(takes + 0.05D).then(() -> {
            Vec3 perch = this.fight.place().perchBy(this.fight.boss().position());
            this.fight.stand();
            this.fight.turn(KingFight.angleTo(perch, this.fight.place().middle()), 0.7D);
            this.fight.glide(perch, 0.7D, 0.0D, MotionPath.Ease.SMOOTH);
        }).hold(0.75D).then(this::alight);
    }
}
