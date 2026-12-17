package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.anthology.boss.MotionPath;
import java.util.EnumSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Volley extends QueenAttack {
    private static final double BACKS = 0.9D;
    private static final double AFTER_STEP = 0.9D;
    private static final double SPEED = 18.0D;
    private static final double LASTS = 1.2D;
    private static final double[] APART = {2.0D, 1.85D, 1.7D};
    private static final double[] TURNS = {0.0D, 40.0D, -40.0D, 80.0D, -80.0D, 120.0D, -120.0D};
    private static final double ROOM = 24.0D;
    private static final double LEAST_ROOM = 18.0D;
    private static final double REACH = 60.0D;
    private static final double RADIUS = 1.0D;
    private static final float BODY_TURN = 4.0F;

    private final ObjectArrayList<QueenHead> heads = new ObjectArrayList<>();
    private final double room;
    private final Vec3 stand;

    Volley(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
        for (QueenHead each : QueenHead.values()) {
            if (!this.boss.broken(each)) {
                this.heads.add(each);
            }
        }
        this.room = ROOM * fight.roomy();
        this.stand = this.stepBack();
    }

    private Vec3 stepBack() {
        Vec3 here = this.boss.position();
        Vec3 aim = this.aim();
        if (aim.subtract(here).horizontalDistance() >= this.room) {
            return here;
        }
        double angle = QueenFight.angleTo(aim, here);
        Vec3 best = here;
        for (double turn : TURNS) {
            Vec3 spot = this.fight.inside(aim.add(QueenFight.heading(angle + Math.toRadians(turn)).scale(this.room)));
            if (!this.fight.onFloor(spot)) {
                continue;
            }
            if (spot.subtract(aim).horizontalDistance() > best.subtract(aim).horizontalDistance() + 1.0D) {
                best = this.fight.ground(spot);
            }
            if (best.subtract(aim).horizontalDistance() > this.room - 1.0D) {
                break;
            }
        }
        return best;
    }

    @Override
    Set<QueenTrack> tracks() {
        Set<QueenTrack> tracks = EnumSet.of(QueenTrack.BODY);
        for (QueenHead head : this.heads) {
            tracks.add(QueenTrack.of(head));
        }
        return tracks;
    }

    @Override
    double warning() {
        return BACKS;
    }

    @Override
    boolean fits() {
        return super.fits() && !this.heads.isEmpty() && this.target.distanceTo(this.boss) < REACH
                && this.stand.subtract(this.aim()).horizontalDistance() >= LEAST_ROOM * this.fight.roomy();
    }

    @Override
    protected void script() {
        double away = this.stand.subtract(this.boss.position()).horizontalDistance();
        double arrives = Math.max(BACKS, away / SPEED);
        if (away > 1.0D) {
            this.boss.setStriding(true);
            this.glide(0.0D, arrives, this.stand, MotionPath.Ease.SMOOTH);
            this.at(arrives, () -> this.boss.setStriding(false));
        }
        int stage = Mth.clamp(this.boss.stage(), 1, APART.length);
        Util.shuffle(this.heads, this.fight.random());
        int beams = Math.min(this.heads.size(), stage == 1 ? 2 : 3);
        double first = arrives + AFTER_STEP;
        this.boss.lookAhead();
        for (int i = 0; i < beams; i++) {
            QueenHead head = this.heads.get(i);
            double fires = first + i * APART[stage - 1];
            double rears = Math.max(0.0D, fires - QueenMove.STREAM_SHOT);
            this.at(rears, () -> this.play(QueenTrack.of(head), QueenMove.STREAM, rears));
            this.track(head, fires, LASTS, RADIUS, QueenHit.BEAM);
        }
        this.until(first + (beams - 1) * APART[stage - 1] + LASTS + 0.45D);
    }

    @Override
    protected void everyTick(long now) {
        Vec3 at = this.trackedPoint();
        this.boss.turnTo(QueenFight.angleTo(this.boss.position(), at == null ? this.aim() : at), BODY_TURN);
        for (QueenHead head : this.heads) {
            if (!this.tracking(head)) {
                this.pointHead(head, this.aim());
            }
        }
    }

    @Override
    protected void stop() {
        for (QueenHead head : this.heads) {
            this.boss.endMove(QueenTrack.of(head));
        }
        this.boss.stopPath();
        this.boss.setStriding(false);
    }
}
