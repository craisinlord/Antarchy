package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import java.util.ArrayList;
import java.util.List;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class ThreeHeads extends QueenPlateAttack {
    static final double REST_SECONDS = 24.0D;
    private static final double TELL = 1.4D;
    private static final double GLIDE_SPEED = 18.0D;
    private static final double OPENS = 0.55D;
    private static final double RISES_AFTER = 0.4D;
    private static final double TURNS = 0.35D;
    private static final double WATCH = 0.9D;
    private static final double HOLD = 1.2D;
    private static final double HALF = 1.1D;
    private static final double AIM_UP = 0.9D;
    private static final double RIPPLE = 1.8D;
    private static final double ROUNDS_APART = 3.1D;
    private static final double RAIN_LASTS = 1.2D;
    private static final double AFTER_SHOT = 1.4D;
    private static final double TIRED = 1.7D;
    private static final double SHUTS_AFTER = 0.45D;
    private static final double NEAREST = 11.0D;
    private static final double FURTHEST = 25.0D;
    private static final double BEST = 15.0D;
    private static final double TURN_PER_TICK = 5.0D;
    private static final float WIDE = 100.0F;
    private static final double SOONER = 0.1D;
    private static final int EXTRA_SHOT_DODGING = 2;

    private final boolean fireballs;
    private final int dodging;
    private final double haste;
    @Nullable
    private final Integer plate;
    private boolean risen;
    private boolean opened;

    ThreeHeads(QueenFight fight, LivingEntity target, boolean fireballs) {
        super(fight, target);
        this.fireballs = fireballs;
        this.dodging = fight.chooser().dodging();
        this.haste = 1.0D - SOONER * this.dodging;
        this.plate = this.plates == null ? null : this.pick();
    }

    @Override
    boolean exclusive() {
        return true;
    }

    @Override
    boolean fits() {
        return super.fits() && this.across() && this.plate != null && !this.heads().isEmpty();
    }

    @Nullable
    private Integer pick() {
        Vec3 aim = this.aim();
        Vec3 look = this.target.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        Vec3 facing = look.lengthSqr() < 1.0E-4D ? Vec3.ZERO : look.normalize();
        Integer best = null;
        double most = Double.NEGATIVE_INFINITY;
        for (int option = 0; option < QueenCagePlates.COUNT; option++) {
            Vec3 middle = this.plates.middle(option);
            double away = middle.subtract(aim).horizontalDistance();
            if (away < NEAREST || away > FURTHEST || !this.roomToOpen(option) || this.occupied(option)
                    || !this.fight.onFloor(this.standFor(middle, QueenFight.flat(middle, aim)))) {
                continue;
            }
            double score = QueenFight.flat(aim, middle).dot(facing) - Math.abs(away - BEST) / BEST + this.fight.random().nextDouble() * 0.5D;
            if (score > most) {
                most = score;
                best = option;
            }
        }
        return best;
    }

    private boolean roomToOpen(int plate) {
        int size = QueenCageLayout.PLATES;
        for (int other = 0; other < QueenCagePlates.COUNT; other++) {
            boolean near = Math.abs(other % size - plate % size) <= 1 && Math.abs(other / size - plate / size) <= 1;
            if (near && !this.plates.free(other) && (other == plate || !this.plates.broken(other))) {
                return false;
            }
        }
        return true;
    }

    private Vec3 standFor(Vec3 middle, Vec3 toward) {
        return this.fight.ground(middle.add(toward.scale(QueenHead.PEEK_HOLE * this.boss.cageScale())));
    }

    @Override
    protected void script() {
        Vec3 middle = this.plates.middle(this.plate);
        Vec3 toward = QueenFight.flat(middle, this.aim());
        Vec3 stand = this.standFor(middle, toward);
        double arrives = Math.max(TELL, this.real(stand.distanceTo(this.boss.position()) / GLIDE_SPEED));
        this.crown(this.plate, arrives + OPENS);
        this.shake(this.plate, arrives + OPENS);
        this.lookAlong(toward.scale(-1.0D));
        this.boss.setStriding(true);
        this.glide(0.0D, arrives, stand, MotionPath.Ease.SMOOTH);
        this.at(arrives, () -> this.rise(middle, arrives));
        this.until(60.0D);
    }

    private void rise(Vec3 middle, double now) {
        Vec3 toward = QueenFight.flat(middle, this.aim());
        boolean alongX = Math.abs(toward.x) > Math.abs(toward.z);
        boolean hingeFar = (alongX ? toward.x : toward.z) < 0.0D;
        if (!this.plates.leverToward(this.plate, alongX, hingeFar, this.up(), WIDE, this.span(OPENS))) {
            this.drop();
            return;
        }
        this.opens(this.plate);
        this.lookAlong(toward.scale(-1.0D));
        this.glide(now, now + TURNS, this.standFor(middle, toward), MotionPath.Ease.SMOOTH);
        double rises = now + RISES_AFTER;
        this.at(rises, () -> {
            this.boss.setStriding(false);
            this.risen = true;
            this.boss.lookAhead();
            this.play(QueenTrack.BODY, QueenMove.PEEK, rises);
            for (QueenHead head : this.heads()) {
                this.playHead(head, QueenMove.PEEK, rises);
            }
        });
        double out = rises + QueenMove.PEEK_UP;
        this.at(out, () -> {
            this.roar(this.ground(middle).add(0.0D, 2.0D * this.up(), 0.0D), 4.0F, 1.1F);
            this.fight.effects().shake(0.5F, 8);
        });
        this.shoot(out + WATCH * this.haste + QueenMove.PEEK_SHOT);
    }

    private void shoot(double first) {
        ObjectArrayList<QueenHead> heads = new ObjectArrayList<>(this.heads());
        Util.shuffle(heads, this.fight.random());
        int stage = Mth.clamp(this.boss.stage(), 1, 3);
        double last = first;
        QueenHead spent = heads.get(0);
        boolean rains = heads.contains(QueenHead.CENTER) && (this.fireballs || stage == 3);
        int shots = this.dodging >= EXTRA_SHOT_DODGING ? stage + 1 : stage;
        int rounds = this.fireballs && stage == 1 ? 1 : 2;
        for (int round = 0; round < rounds; round++) {
            boolean raining = rains && (round == 0) == this.fireballs;
            List<QueenHead> firing = new ArrayList<>(heads);
            if (raining) {
                firing.remove(QueenHead.CENTER);
                firing.add(0, QueenHead.CENTER);
            } else if (round == 1) {
                for (int i = 0; i < stage && i < 2; i++) {
                    firing.add(firing.remove(0));
                }
            }
            int count = Math.min(firing.size(), raining || round == 0 ? shots : Math.max(1, stage - 1));
            double start = round == 0 ? first : last + this.real(ROUNDS_APART);
            for (int i = 0; i < count; i++) {
                boolean rain = raining && i == 0;
                double shot = start + this.real((raining && i > 0 ? i + 1 : i) * RIPPLE * this.haste);
                this.fire(firing.get(i), shot, rain);
                last = Math.max(last, shot + (rain ? this.real(RAIN_LASTS) : 0.0D));
                spent = firing.get(i);
            }
        }
        QueenHead tired = spent;
        double tires = last + this.real(HOLD) + AFTER_SHOT;
        double ends = tires + this.real(TIRED);
        this.at(tires, () -> {
            this.opened = true;
            this.boss.open(QueenOpening.of(tired), this.tick(ends));
        });
        this.at(ends, () -> {
            this.duck(ends);
            this.at(ends + SHUTS_AFTER, () -> this.shut(this.plate, OPENS));
            this.until(ends + QueenMove.PEEK_DOWN.length());
        });
    }

    private void fire(QueenHead head, double fires, boolean rain) {
        double begins = fires - QueenMove.PEEK_SHOT;
        this.at(begins, () -> this.playHead(head, QueenMove.PEEK_FIRE, begins));
        if (rain) {
            this.windUp(head, fires);
            this.at(fires, () -> FireballRain.throwAll(this, head, this.aim(), fires));
        } else {
            this.track(head, fires, this.real(HOLD), HALF, QueenHit.BEAM);
        }
        double after = fires + AFTER_SHOT;
        this.at(after, () -> this.settle(head, after));
    }

    private void settle(QueenHead head, double now) {
        this.playHead(head, QueenMove.PEEK, now - QueenMove.PEEK_UP);
    }

    private void duck(double now) {
        this.risen = false;
        this.play(QueenTrack.BODY, QueenMove.PEEK_DOWN, now);
        for (QueenHead head : this.heads()) {
            this.playHead(head, QueenMove.PEEK_DOWN, now);
        }
    }

    @Override
    protected void pointHead(QueenHead head, Vec3 at) {
        Vec3 want = QueenPose.peekAngles(head, this.fight.local(at.add(0.0D, AIM_UP * this.up(), 0.0D)));
        Vec3 is = this.boss.lookThrough(head);
        this.boss.lookThrough(head, is.x + Mth.clamp(want.x - is.x, -TURN_PER_TICK, TURN_PER_TICK),
                is.y + Mth.clamp(want.y - is.y, -TURN_PER_TICK, TURN_PER_TICK));
    }

    @Override
    protected void everyTick(long now) {
        super.everyTick(now);
        if (!this.risen) {
            return;
        }
        if (!this.targetHere() || this.fight.upOf(this.target) != this.up()) {
            this.drop();
            return;
        }
        for (QueenHead head : this.heads()) {
            if (!this.tracking(head)) {
                this.pointHead(head, this.ground(this.target.position()));
            }
        }
    }

    @Override
    protected void stop() {
        super.stop();
        if (this.opened) {
            this.boss.open(QueenOpening.NONE, 0L);
        }
        if (this.risen && !this.boss.isDeadOrDying()) {
            this.duck(this.time());
        }
    }
}
