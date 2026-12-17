package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class BodyDrop extends QueenBodyAttack {
    private static final double RISE = 13.0D;
    private static final double LIFTED = 0.8D;
    private static final double LOCK = 1.6D;
    private static final double HANG = 2.5D;
    private static final double LAND = 2.8D;
    private static final double RADIUS = 6.0D;
    private static final double REACH = 45.0D;
    private static final double SECOND = 0.95D;
    private static final double HOP_FROM = 0.65D;
    private static final double HOP = 2.4D;
    private static final double HOP_RISE = 10.0D;
    private static final double HOP_LIFTED = 0.5D;
    private static final double HOP_ARRIVES = 1.0D;
    private static final double HOP_FALLS = 0.28D;
    private static final double SHORT_WAVE = 22.0D;
    private static final double PASSES = 2.0D;
    private static final int HOPS = 3;
    private final int stage;
    private int marked = -1;

    BodyDrop(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
        this.stage = this.boss.stage();
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean jumps() {
        return true;
    }

    @Override
    double settles() {
        return this.last() + PASSES;
    }

    private double last() {
        return LAND + (this.stage >= 3 ? (HOPS - 1) * HOP : this.stage == 2 ? SECOND : 0.0D);
    }

    @Override
    boolean fits() {
        return super.fits() && this.target.distanceTo(this.boss) < REACH;
    }

    @Override
    protected void script() {
        Vec3 start = this.boss.position();
        this.boss.setFlying(true);
        this.play(QueenTrack.BODY, QueenMove.GUST, 0.0D);
        this.glide(0.0D, LIFTED, start.add(0.0D, RISE * this.up(), 0.0D), MotionPath.Ease.OUT);
        this.sound(AntarchySoundEvents.QUEEN_FLY_LOOP.get(), start, 3.0F, 1.0F);
        this.at(LIFTED, () -> this.stomp(LIFTED, LOCK, HANG, LAND, RISE, this.stage >= 3 ? SHORT_WAVE : QueenWaves.REACH));
        if (this.stage == 2) {
            this.again(LAND + SECOND);
        } else if (this.stage >= 3) {
            for (int hop = 1; hop < HOPS; hop++) {
                this.hop(LAND + (hop - 1) * HOP, hop == HOPS - 1 ? QueenWaves.REACH : SHORT_WAVE);
            }
        }
        this.until(this.last() + QueenMove.LAND.length() - QueenMove.SLAM);
    }

    private void again(double lands) {
        double from = lands - QueenMove.SLAM;
        this.at(from, () -> this.play(QueenTrack.BODY, QueenMove.STOMP, from));
        this.at(lands, () -> this.slam(this.ground(this.boss.position()), 0.9F, QueenWaves.REACH));
    }

    private void hop(double landed, double reach) {
        double leaves = landed + HOP_FROM;
        double lifted = leaves + HOP_LIFTED;
        double lands = landed + HOP;
        this.at(leaves, () -> {
            this.boss.setFlying(true);
            this.play(QueenTrack.BODY, QueenMove.GUST, leaves);
            this.glide(leaves, lifted, this.boss.position().add(0.0D, HOP_RISE * this.up(), 0.0D), MotionPath.Ease.OUT);
        });
        this.at(lifted, () -> this.stomp(lifted, leaves + HOP_ARRIVES, lands - HOP_FALLS, lands, HOP_RISE, reach));
    }

    private void stomp(double from, double over, double falls, double lands, double rise, double reach) {
        QueenCagePlates plates = this.fight.plates();
        Vec3 aim = this.aim();
        int plate = plates == null ? -1 : plates.cage().plateNear(aim.x, aim.z);
        boolean marked = plate >= 0 && plates.free(plate);
        Vec3 landing = marked ? this.ground(plates.middle(plate)) : this.fight.landing(aim);
        this.unmark();
        if (plates != null) {
            plates.freeFeet();
        }
        if (marked) {
            this.marked = plate;
            plates.show(plate, QueenCagePlates.Rune.CROWN, this.fight.now(), this.tick(lands));
        }
        Vec3 inner = this.fight.awayFromWall(landing);
        if (inner.distanceToSqr(landing) > 1.0D) {
            this.fight.face(this.boss.position().add(QueenFight.flat(landing, inner)));
        }
        this.glide(from, over, landing.add(0.0D, rise * this.up(), 0.0D), MotionPath.Ease.SMOOTH);
        QueenStrike strike = this.strike(this.circle(landing, RADIUS * this.fight.roomy(), from, lands, 0.1D), QueenHit.DROP,
                () -> this.slam(landing, 1.2F, reach)).tall();
        if (!marked) {
            strike.shown();
        }
        this.at(falls, () -> this.glide(falls, lands, landing, MotionPath.Ease.IN));
        this.touchDown(lands);
    }

    private void unmark() {
        if (this.marked >= 0 && this.fight.plates() != null) {
            this.fight.plates().clear(this.marked, QueenCagePlates.Rune.CROWN);
        }
        this.marked = -1;
    }

    @Override
    protected void stop() {
        super.stop();
        this.unmark();
    }

    private void slam(Vec3 at, float shake, double reach) {
        this.fight.effects().crash(at, RADIUS * this.fight.roomy());
        this.fight.effects().shake(shake, 14);
        this.sound(SoundEvents.GENERIC_EXPLODE.value(), at, 4.0F, 0.5F);
        this.fight.wave(at, reach, QueenWaves.SPEED * this.speed() / QueenFight.TICKS);
    }
}
