package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class QueenStride {
    private static final double WALK_SPEED = 3.4D;
    private static final double CLOSE_ENOUGH = 15.0D;
    private static final double STEP_SECONDS = 1.0D;
    private static final float TURN_DEGREES = 4.0F;
    private static final double UNDERFOOT = 5.0D;
    private static final double DEAD_ZONE = Math.cos(Math.toRadians(5.0D));
    private static final double AIRBORNE = 1.5D;
    private static final double PROWL_SHARE = 0.8D;
    private static final double PROWL_NEAREST = 11.0D;
    private static final double PROWL_FURTHEST = 14.5D;
    private static final double PROWL_LEAST_TURN = Math.toRadians(35.0D);
    private static final double PROWL_MOST_TURN = Math.toRadians(80.0D);
    private static final double ARRIVED = 1.0D;
    private static final int PROWL_TRIES = 4;
    private static final int FOOTFALL_TICKS = 13;
    private static final double FOOT_OUT = 4.0D;
    private static final int REST_TICKS = 16;
    private static final int REST_SPREAD = 24;
    private static final double CLIMB = 3.5D;
    private static final double DESCEND = 6.0D;
    private static final double WADE = 4.0D;
    private static final double[] AROUND = {0.0D, Math.toRadians(35.0D), Math.toRadians(-35.0D), Math.toRadians(70.0D), Math.toRadians(-70.0D)};
    private static final double ROAM = 12.0D;
    private static final double ROAM_SHARE = 0.6D;
    private static final int ROAM_REST_TICKS = 80;
    private static final int ROAM_REST_SPREAD = 160;

    private final QueenFight fight;
    private long stepEnds;
    private long restUntil;
    @Nullable
    private Vec3 spot;
    private double way = 1.0D;
    private boolean walking;

    QueenStride(QueenFight fight) {
        this.fight = fight;
    }

    void tick(long now) {
        QueenEntity boss = this.fight.boss();
        LivingEntity target = this.fight.target();
        if (target == null && !boss.isDeadOrDying() && !boss.engaged() && this.fight.cage() == null) {
            this.roam(now);
            return;
        }
        if (target == null || boss.isDeadOrDying()) {
            this.halt();
            return;
        }
        if (this.planted(now)) {
            this.halt();
            return;
        }
        double away = target.position().subtract(boss.position()).horizontalDistance();
        if (away > UNDERFOOT && boss.facing().dot(QueenFight.flat(boss.position(), target.position())) < DEAD_ZONE) {
            boss.turnTo(QueenFight.angleTo(boss.position(), target.position()), TURN_DEGREES);
        }
        this.footfall(now);
        if (now < this.stepEnds) {
            return;
        }
        Vec3 from = boss.position();
        if (Math.abs(from.y - this.fight.ground(from).y) > AIRBORNE) {
            this.halt();
            return;
        }
        Vec3 toward = QueenFight.flat(from, target.position());
        double gap = target.position().subtract(from).horizontalDistance() - CLOSE_ENOUGH * this.fight.roomy();
        double speed = this.fight.speed() * WALK_SPEED;
        double reach = Math.min(gap, speed * STEP_SECONDS);
        if (gap <= 0.5D) {
            Vec3 spot = this.prowl(now, from, target.position());
            if (spot == null) {
                this.halt();
                return;
            }
            speed *= PROWL_SHARE;
            toward = QueenFight.flat(from, spot);
            reach = Math.min(spot.subtract(from).horizontalDistance(), speed * STEP_SECONDS);
        } else {
            this.spot = null;
        }
        Vec3 end = this.step(from, toward, reach);
        if (end == null) {
            this.spot = null;
            this.halt();
            return;
        }
        this.walk(now, from, end, reach / speed);
    }

    private void walk(long now, Vec3 from, Vec3 end, double seconds) {
        QueenEntity boss = this.fight.boss();
        long ticks = Math.max(1L, Math.round(seconds * QueenFight.TICKS));
        boss.followPath(MotionPath.from(now, from).to(ticks, end, MotionPath.Ease.LINEAR).build());
        if (this.fight.cage() == null) {
            boss.stoodAt(end.y);
        }
        this.stepEnds = now + ticks;
        this.walking = true;
        boss.setStriding(true);
    }

    private void footfall(long now) {
        if (this.walking && now % FOOTFALL_TICKS == 0L) {
            double out = now / FOOTFALL_TICKS % 2L == 0L ? FOOT_OUT : -FOOT_OUT;
            this.fight.effects().step(this.fight.ground(this.fight.boss().position().add(this.fight.right().scale(out))));
        }
    }

    @Nullable
    private Vec3 step(Vec3 from, Vec3 toward, double reach) {
        if (this.fight.cage() != null) {
            Vec3 next = this.fight.inside(from.add(toward.scale(reach)));
            return this.fight.onFloor(next) ? this.fight.ground(next) : null;
        }
        double angle = Math.atan2(toward.x, toward.z);
        for (double turn : AROUND) {
            Vec3 end = this.fight.boss().footing(from.add(QueenFight.heading(angle + turn).scale(reach)));
            if (this.footed(from, end)) {
                return end;
            }
        }
        return null;
    }

    private boolean footed(Vec3 from, Vec3 end) {
        double up = this.fight.up();
        double rise = (end.y - from.y) * up;
        return rise <= CLIMB && rise >= -DESCEND
                && !this.fight.level().getFluidState(BlockPos.containing(end.add(0.0D, 0.1D * up, 0.0D))).is(FluidTags.LAVA)
                && this.fight.level().getFluidState(BlockPos.containing(end.add(0.0D, WADE * up, 0.0D))).isEmpty();
    }

    private void roam(long now) {
        QueenEntity boss = this.fight.boss();
        if (this.spot != null && this.walking) {
            boss.turnTo(QueenFight.angleTo(boss.position(), this.spot), TURN_DEGREES);
        }
        this.footfall(now);
        if (now < this.stepEnds) {
            return;
        }
        Vec3 from = boss.position();
        if (now < this.restUntil || boss.isFlying() || Math.abs(from.y - this.fight.ground(from).y) > AIRBORNE) {
            this.halt();
            return;
        }
        if (this.spot == null) {
            BlockPos home = boss.encounterHome();
            Vec3 middle = home == null ? from : Vec3.atBottomCenterOf(home);
            double angle = this.fight.random().nextDouble() * Math.PI * 2.0D;
            this.spot = middle.add(QueenFight.heading(angle).scale(Math.sqrt(this.fight.random().nextDouble()) * ROAM));
        }
        double speed = WALK_SPEED * ROAM_SHARE;
        double left = this.spot.subtract(from).horizontalDistance();
        double reach = Math.min(left, speed * STEP_SECONDS);
        Vec3 end = left < ARRIVED ? null : this.step(from, QueenFight.flat(from, this.spot), reach);
        if (end == null) {
            this.spot = null;
            this.restUntil = now + ROAM_REST_TICKS + this.fight.random().nextInt(ROAM_REST_SPREAD);
            this.halt();
            return;
        }
        this.walk(now, from, end, reach / speed);
    }

    private boolean planted(long now) {
        QueenEntity boss = this.fight.boss();
        for (QueenHead head : QueenHead.values()) {
            QueenTrack track = QueenTrack.of(head);
            QueenMove move = boss.move(track);
            boolean aims = move == QueenMove.SHOOT || move.aims() || move == QueenMove.PORTAL || move == QueenMove.PLUNGE || move == QueenMove.PINNED;
            if (aims && move.playing(boss.moveTime(track, now))) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private Vec3 prowl(long now, Vec3 from, Vec3 target) {
        if (this.spot != null && this.spot.subtract(from).horizontalDistance() < ARRIVED) {
            this.spot = null;
            this.restUntil = now + REST_TICKS + this.fight.random().nextInt(REST_SPREAD);
            this.way = this.fight.random().nextInt(3) == 0 ? -this.way : this.way;
        }
        if (this.spot != null || now < this.restUntil) {
            return this.spot;
        }
        for (int i = 0; i < PROWL_TRIES; i++) {
            double turn = Mth.lerp(this.fight.random().nextDouble(), PROWL_LEAST_TURN, PROWL_MOST_TURN) * this.way;
            double away = Mth.lerp(this.fight.random().nextDouble(), PROWL_NEAREST, PROWL_FURTHEST) * this.fight.roomy();
            Vec3 next = this.fight.awayFromWall(target.add(QueenFight.heading(QueenFight.angleTo(target, from) + turn).scale(away)));
            if ((this.fight.cage() == null || this.fight.onFloor(next)) && next.subtract(from).horizontalDistance() > ARRIVED * 3.0D) {
                this.spot = next;
                return next;
            }
            this.way = -this.way;
        }
        this.restUntil = now + REST_TICKS;
        return null;
    }

    void halt() {
        this.stepEnds = 0L;
        if (this.walking) {
            this.walking = false;
            this.fight.boss().setStriding(false);
            this.fight.boss().stopPath();
        }
    }
}
