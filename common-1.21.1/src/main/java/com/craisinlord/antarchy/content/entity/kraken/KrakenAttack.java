package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.boss.MotionPath;
import java.util.Comparator;
import java.util.PriorityQueue;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

abstract class KrakenAttack {
    private static final float TURN_RATE = 9.0F;

    protected final KrakenFight fight;
    protected final KrakenEntity boss;
    private final PriorityQueue<Event> events = new PriorityQueue<>(Comparator.comparingLong(Event::tick).thenComparingInt(Event::order));
    private final double ticksPerSecond;
    private long origin;
    private long endTick = Long.MAX_VALUE;
    private int order;
    @Nullable
    private LivingEntity tracked;
    private boolean turning;
    private float facing;

    KrakenAttack(KrakenFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
        this.ticksPerSecond = KrakenFight.TICKS / this.speed();
    }

    protected abstract KrakenAction action();

    protected abstract void script();

    protected double speed() {
        return this.fight.speed();
    }

    boolean fits() {
        return true;
    }

    protected void everyTick(long now) {
    }

    protected void stop() {
    }

    final void begin(long now) {
        this.origin = now;
        if (this.action() != KrakenAction.NONE) {
            this.boss.startAction(this.action(), now, (float) this.speed());
        }
        this.until(this.action().length());
        this.script();
    }

    final boolean advance(long now) {
        while (!this.events.isEmpty() && this.events.peek().tick() <= now && now < this.endTick) {
            this.events.poll().action().run();
        }
        if (now < this.endTick) {
            this.everyTick(now);
        }
        if (this.tracked != null) {
            if (this.fight.canHit(this.tracked)) {
                this.facing = KrakenFight.yawTo(this.boss.base(), this.tracked.position());
            } else {
                this.tracked = null;
            }
        }
        if (this.turning) {
            this.boss.turnTo(this.facing, TURN_RATE);
        }
        return now >= this.endTick;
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

    protected final void atTick(long tick, Runnable action) {
        this.events.add(new Event(tick, this.order++, action));
    }

    protected final long tick(double time) {
        return this.origin + Math.round(time * this.ticksPerSecond);
    }

    protected final double time() {
        return (this.fight.now() - this.origin) / this.ticksPerSecond;
    }

    protected final int span(double time) {
        return Math.max(1, (int) Math.round(time * this.ticksPerSecond));
    }

    protected final void face(float yaw) {
        this.tracked = null;
        this.turning = true;
        this.facing = yaw;
    }

    protected final void track(@Nullable LivingEntity target) {
        this.tracked = target;
        this.turning = target != null;
        if (target != null) {
            this.facing = KrakenFight.yawTo(this.boss.base(), target.position());
        }
    }

    protected final void hold() {
        this.tracked = null;
        this.turning = false;
    }

    protected final MotionPath.Builder pathNow() {
        return MotionPath.from(this.fight.now(), this.boss.base());
    }

    protected final double ticksBetween(double from, double to) {
        return Math.max(1.0D, this.tick(to) - this.tick(from));
    }

    protected final Vec3 lean(Vec3 from, double forward, double up) {
        Vec3 ahead = KrakenFight.ahead(this.boss.facingYaw());
        return from.add(ahead.x * forward, up, ahead.z * forward);
    }

    protected final void sound(SoundEvent sound, float volume, float pitch) {
        this.boss.sound(sound, volume, pitch);
    }

    protected final void soundAt(Vec3 at, SoundEvent sound, float volume, float pitch) {
        this.fight.soundAt(at, sound, volume, pitch);
    }

    private record Event(long tick, int order, Runnable action) {
    }
}
