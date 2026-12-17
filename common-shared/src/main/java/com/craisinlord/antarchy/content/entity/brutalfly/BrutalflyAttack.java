package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

abstract class BrutalflyAttack {
    private static final float TURN_RATE = 9.0F;
    private static final float STEER_RATE = 30.0F;
    private static final double STILL = 1.0E-3D;
    private static final double LOOK_AHEAD = 8.0D;

    protected final BrutalflyFight fight;
    protected final BrutalflyEntity boss;
    private final PriorityQueue<Event> events = new PriorityQueue<>(Comparator.comparingLong(Event::tick).thenComparingInt(Event::order));
    private long origin;
    private long endTick = Long.MAX_VALUE;
    private int order;
    private boolean turning;
    private boolean tracking;
    private boolean steering;
    private double facing;
    @Nullable
    private BrutalflyAttack follow;

    BrutalflyAttack(BrutalflyFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    protected abstract BrutalflyAction action();

    protected abstract void script();

    boolean fits() {
        return true;
    }

    boolean interruptible() {
        return true;
    }

    protected void everyTick(long now) {
    }

    protected void stop() {
    }

    boolean filler() {
        return false;
    }

    final BrutalflyAttack then(BrutalflyAttack next) {
        if (this.follow == null) {
            this.follow = next;
        } else {
            this.follow.then(next);
        }
        return this;
    }

    @Nullable
    final BrutalflyAttack follow() {
        return this.follow;
    }

    void bossHurt(DamageSource source) {
    }

    final void begin(long now) {
        this.origin = now;
        this.show(this.action(), 0.0D);
        this.until(this.action().length());
        this.script();
    }

    protected final void show(BrutalflyAction action, double from) {
        this.boss.startAction(action, this.tick(from));
    }

    protected final void showAt(double time, BrutalflyAction action) {
        this.at(time, () -> this.show(action, time));
    }

    final boolean advance(long now) {
        while (!this.events.isEmpty() && this.events.peek().tick() <= now && now < this.endTick) {
            this.events.poll().action().run();
        }
        if (now >= this.endTick) {
            return true;
        }
        this.everyTick(now);
        LivingEntity quarry = this.tracking ? this.quarry() : null;
        if (quarry != null) {
            this.facing = BossGeometry.angleTo(this.boss.position(), quarry.position());
        }
        if (this.turning) {
            this.boss.turnTo(this.facing, TURN_RATE);
        } else if (this.steering) {
            Vec3 velocity = this.boss.pathVelocity();
            if (velocity.horizontalDistanceSqr() > STILL) {
                this.boss.turnTo(Math.atan2(velocity.x, velocity.z), STEER_RATE);
            }
        }
        return false;
    }

    protected final void until(double time) {
        this.endTick = this.tick(time);
    }

    protected final void endNow() {
        this.endTick = this.fight.now();
    }

    protected final double elapsed() {
        return this.seconds(this.fight.now());
    }

    protected final double seconds(long tick) {
        return (tick - this.origin) / BrutalflyFight.TICKS;
    }

    protected final void at(double time, Runnable action) {
        this.events.add(new Event(this.tick(time), this.order++, action));
    }

    protected final long tick(double time) {
        return this.origin + Math.round(time * BrutalflyFight.TICKS);
    }

    protected final int span(double seconds) {
        return Math.max(1, (int) Math.round(seconds * BrutalflyFight.TICKS));
    }

    @Nullable
    protected LivingEntity quarry() {
        return this.fight.target();
    }

    protected final double aim() {
        LivingEntity target = this.quarry();
        return target == null ? this.boss.facingAngle() : BossGeometry.angleTo(this.boss.position(), target.position());
    }

    protected final void steer() {
        this.steering = true;
        this.tracking = false;
        this.turning = false;
    }

    protected final void track() {
        this.steering = false;
        this.tracking = true;
        this.turning = true;
        this.facing = this.boss.facingAngle();
    }

    protected final void face(double angle) {
        this.steering = false;
        this.tracking = false;
        this.turning = true;
        this.facing = angle;
    }

    protected final void hold() {
        this.steering = false;
        this.tracking = false;
        this.turning = false;
    }

    protected final Vec3 ground() {
        return this.fight.onFloor(this.boss.position());
    }

    protected final Vec3 local(double ahead, double right) {
        return this.fight.onFloor(BossGeometry.off(this.boss.position(), this.boss.facingAngle(), ahead, -right));
    }

    protected final void glide(double from, double to, Vec3 end, MotionPath.Ease ease) {
        long start = Math.max(this.fight.now(), this.tick(from));
        this.boss.followPath(MotionPath.from(start, this.boss.position()).to(Math.max(1L, this.tick(to) - start), end, ease).build());
    }

    protected final BrutalflyFlight fly(List<Vec3> through, double speed, double endSpeed) {
        BrutalflyFlight flight = BrutalflyFlight.plan(this.fight.now(), this.boss.position(), this.boss.pathVelocity(), through, speed, endSpeed);
        this.boss.followPath(flight.path());
        this.steer();
        return flight;
    }

    protected final Vec3 air(Vec3 at, double height) {
        return new Vec3(at.x, this.fight.floorHeight(at) + height, at.z);
    }

    protected final Vec3 inSky(Vec3 at, double height) {
        return this.air(this.fight.inSky(at), height);
    }

    protected final List<Vec3> orbit(Vec3 center, double radius, double from, double turn, double height, double step) {
        int count = Math.max(2, (int) Math.ceil(Math.abs(turn) / step));
        List<Vec3> points = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            points.add(this.inSky(BossGeometry.off(center, from + turn * i / count, radius), height));
        }
        return points;
    }

    protected final double way(Vec3 center) {
        Vec3 velocity = this.boss.pathVelocity();
        Vec3 out = this.boss.position().subtract(center);
        double spin = out.z * velocity.x - out.x * velocity.z;
        return spin < 0.0D ? -1.0D : 1.0D;
    }

    protected final double lineTo(Vec3 target) {
        Vec3 here = this.boss.position();
        Vec3 velocity = this.boss.pathVelocity();
        Vec3 ahead = velocity.horizontalDistanceSqr() > STILL ? here.add(velocity.multiply(1.0D, 0.0D, 1.0D).normalize().scale(LOOK_AHEAD)) : here;
        return BossGeometry.angleTo(ahead, target);
    }

    protected final Vec3 quarrySpot() {
        LivingEntity quarry = this.quarry();
        return this.fight.onFloor(quarry == null ? this.boss.home() : quarry.position());
    }

    protected final void overlay(BrutalflyOverlay overlay, double from) {
        this.at(from, () -> this.boss.showOverlay(overlay, this.tick(from)));
    }

    protected final GroundMark circle(Vec3 at, double radius, double show, double strike, double hold) {
        return new GroundMark(GroundMark.Shape.CIRCLE, at.x, at.y, at.z, (float) radius, 0.0F, 0.0F,
                this.shown(show), this.tick(strike), this.held(hold), 0.0F, -1);
    }

    protected final GroundMark lane(Vec3 from, double angle, double half, double length, double show, double strike, double hold) {
        return new GroundMark(GroundMark.Shape.LANE, from.x, from.y, from.z, (float) half, (float) length, (float) angle,
                this.shown(show), this.tick(strike), this.held(hold), 0.0F, -1);
    }

    protected final GroundMark wedge(Vec3 at, double radius, double halfAngle, double angle, double show, double strike, double hold) {
        return GroundMark.wedge(at, radius, halfAngle, angle, this.shown(show), this.tick(strike), this.held(hold), 0.0D);
    }

    private long shown(double show) {
        return Math.min(this.fight.now(), this.tick(show));
    }

    private int held(double hold) {
        return hold <= 0.0D ? 0 : this.span(hold);
    }

    protected final void sound(SoundEvent sound, float volume, float pitch) {
        this.boss.sound(sound, volume, pitch);
    }

    private record Event(long tick, int order, Runnable action) {
    }
}
