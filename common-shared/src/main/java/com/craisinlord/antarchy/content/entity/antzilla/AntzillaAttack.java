package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.Comparator;
import java.util.PriorityQueue;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

abstract class AntzillaAttack {
    private static final float TURN_RATE = 6.0F;
    private static final double WALK_STEP = 2.0D;

    protected final AntzillaFight fight;
    protected final AntzillaEntity boss;
    private final PriorityQueue<Event> events = new PriorityQueue<>(Comparator.comparingLong(Event::tick).thenComparingInt(Event::order));
    private long origin;
    private long endTick = Long.MAX_VALUE;
    private boolean ranToEnd;
    private int order;
    private boolean turning;
    private boolean tracking;
    private double facing;

    AntzillaAttack(AntzillaFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    protected abstract AntzillaAction action();

    protected abstract void script();

    protected double startAt() {
        return 0.0D;
    }

    boolean fits() {
        return true;
    }

    boolean interruptible() {
        return true;
    }

    boolean restsAfter() {
        return true;
    }

    protected void everyTick(long now) {
    }

    void partHit(String hitPart, float amount) {
    }

    void partBroken(AntzillaPart part) {
    }

    protected final boolean ranToEnd() {
        return this.ranToEnd;
    }

    protected void stop() {
    }

    final void begin(long now) {
        this.origin = now - Math.round(this.startAt() * AntzillaFight.TICKS);
        this.show(this.action());
        this.until(this.action().length());
        this.script();
    }

    protected final void show(AntzillaAction action) {
        this.boss.startAction(action, this.origin);
    }

    final boolean advance(long now) {
        while (!this.events.isEmpty() && this.events.peek().tick() <= now && now < this.endTick) {
            this.events.poll().action().run();
        }
        if (now >= this.endTick) {
            this.ranToEnd = true;
            return true;
        }
        this.everyTick(now);
        LivingEntity quarry = this.quarry();
        if (this.tracking && quarry != null) {
            this.facing = AntzillaFight.angleTo(this.boss.position(), quarry.position());
        }
        if (this.turning) {
            this.boss.turnTo(this.facing, TURN_RATE);
        }
        return false;
    }

    protected final void until(double time) {
        this.endTick = this.tick(time);
    }

    protected final void finishNow() {
        this.endTick = this.fight.now();
        this.events.clear();
    }

    protected final void at(double time, Runnable action) {
        this.events.add(new Event(this.tick(time), this.order++, action));
    }

    protected final long tick(double time) {
        return this.origin + Math.round(time * AntzillaFight.TICKS);
    }

    protected final double time() {
        return (this.fight.now() - this.origin) / AntzillaFight.TICKS;
    }

    protected final int span(double seconds) {
        return Math.max(1, (int) Math.round(seconds * AntzillaFight.TICKS));
    }

    @Nullable
    protected LivingEntity quarry() {
        return this.fight.target();
    }

    protected final double aim(Vec3 from) {
        LivingEntity target = this.quarry();
        return target == null ? this.boss.facingAngle() : AntzillaFight.angleTo(from, target.position());
    }

    protected final void track() {
        this.tracking = true;
        this.turning = true;
        this.facing = this.boss.facingAngle();
    }

    protected final void face(double angle) {
        this.tracking = false;
        this.turning = true;
        this.facing = angle;
    }

    protected final void hold() {
        this.tracking = false;
        this.turning = false;
    }

    protected final Vec3 ground() {
        return this.fight.onFloor(this.boss.position());
    }

    protected final Vec3 local(double right, double ahead) {
        return this.fight.onFloor(AntzillaFight.local(this.boss.position(), this.boss.facingAngle(), right, ahead));
    }

    protected final void glide(double from, double to, Vec3 end, MotionPath.Ease ease) {
        long start = Math.max(this.fight.now(), this.tick(from));
        this.boss.followPath(MotionPath.from(start, this.boss.position()).to(Math.max(1L, this.tick(to) - start), end, ease).build());
    }

    protected final MotionPath walk(double time, Vec3 from, Vec3 end, double speed) {
        double distance = end.subtract(from).horizontalDistance();
        MotionPath.Builder path = MotionPath.from(this.tick(time), this.boss.position());
        int steps = Math.max(1, (int) Math.ceil(distance / WALK_STEP));
        for (int i = 1; i <= steps; i++) {
            double part = i / (double) steps;
            Vec3 point = i == steps ? end : this.fight.onFloor(from.add(end.subtract(from).scale(part)));
            path.to(Math.max(1L, Math.round(distance * part / speed * AntzillaFight.TICKS)), point, MotionPath.Ease.LINEAR);
        }
        return path.build();
    }

    protected final void close(double from, double to, double keepGap, double longest) {
        Vec3 here = this.ground();
        LivingEntity quarry = this.quarry();
        double angle = this.aim(here);
        double gap = quarry == null ? 0.0D : quarry.position().subtract(here).horizontalDistance() - keepGap;
        double step = Math.min(longest, Math.max(0.0D, gap));
        if (step > 0.25D) {
            this.glide(from, to, this.fight.advance(here, angle, step), MotionPath.Ease.SMOOTH);
        }
    }

    protected final GroundMark lane(Vec3 from, double angle, double half, double length, double show, double strike, double hold) {
        return new GroundMark(GroundMark.Shape.LANE, from.x, from.y, from.z, (float) half, (float) length, (float) angle,
                this.shown(show), this.tick(strike), this.held(hold), 0.0F, -1);
    }

    protected final GroundMark circle(Vec3 at, double radius, double show, double strike, double hold) {
        return new GroundMark(GroundMark.Shape.CIRCLE, at.x, at.y, at.z, (float) radius, 0.0F, 0.0F,
                this.shown(show), this.tick(strike), this.held(hold), 0.0F, -1);
    }

    protected final GroundMark band(Vec3 at, double inner, double outer, double show, double strike, double hold) {
        return new GroundMark(GroundMark.Shape.BAND, at.x, at.y, at.z, (float) inner, (float) outer, 0.0F,
                this.shown(show), this.tick(strike), this.held(hold), 0.0F, -1);
    }

    protected final GroundMark wedge(Vec3 at, double radius, double halfAngle, double angle, double show, double strike, double hold, double spin) {
        return GroundMark.wedge(at, radius, halfAngle, angle, this.shown(show), this.tick(strike), this.held(hold), spin);
    }

    protected final GroundMark ring(Vec3 at, double radius, double strike, double speed) {
        return GroundMark.acidRing(at, radius, this.tick(strike), speed / AntzillaFight.TICKS);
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
