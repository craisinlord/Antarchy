package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import java.util.Comparator;
import java.util.PriorityQueue;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

abstract class EmperorAttack {
    static final double STAB_HALF = 1.2D;
    static final double SMALL_STING_PEAK_SECONDS = 0.25D;
    private static final double STRIKE_PEAK_SECONDS = 0.36D;
    private static final double JAB_COMMIT_SECONDS = 0.45D;
    private static final double JAB_HALF = 1.1D;
    private static final double JAB_LENGTH = 6.4D;
    private static final double JAB_TIP = 5.0D;
    private static final double JAB_LUNGE = 3.0D;
    private static final double JAB_STEP = 3.0D;
    private static final float TURN_RATE = 14.0F;

    protected final EmperorFight fight;
    protected final EmperorScorpionEntity boss;
    protected final SmallScorpions small;
    private final double ticksPerSecond;
    private final PriorityQueue<Event> events = new PriorityQueue<>(Comparator.comparingLong(Event::tick).thenComparingInt(Event::order));
    private long origin;
    private long endTick = Long.MAX_VALUE;
    private int order;
    private boolean turning;
    private boolean tracking;
    private double facing;

    EmperorAttack(EmperorFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
        this.small = fight.small();
        this.ticksPerSecond = EmperorFight.TICKS / this.speed();
    }

    protected abstract EmperorAction action();

    protected abstract void script();

    protected double speed() {
        return this.fight.speed();
    }

    boolean fits() {
        return true;
    }

    boolean interruptible() {
        return true;
    }

    protected void everyTick() {
    }

    protected void stop() {
    }

    final void begin(long now) {
        this.origin = now - Math.round(this.action().from() * this.ticksPerSecond);
        this.show(this.action());
        this.until(this.action().length());
        this.script();
    }

    protected final void show(EmperorAction action) {
        this.boss.startAction(action, this.fight.now() - Math.round(action.from() * this.ticksPerSecond), (float) this.speed());
    }

    final boolean advance(long now) {
        while (!this.events.isEmpty() && this.events.peek().tick() <= now && now < this.endTick) {
            this.events.poll().action().run();
        }
        this.everyTick();
        if (this.tracking && this.quarry() != null) {
            this.facing = EmperorFight.angleTo(this.boss.position(), this.quarry().position());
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

    protected final void after(double seconds, Runnable action) {
        this.at(this.time() + seconds, action);
    }

    protected final long tick(double time) {
        return this.origin + Math.round(time * this.ticksPerSecond);
    }

    protected final double time() {
        return (this.fight.now() - this.origin) / this.ticksPerSecond;
    }

    protected final int span(double seconds) {
        return Math.max(1, (int) Math.round(seconds * this.ticksPerSecond));
    }

    @Nullable
    protected LivingEntity quarry() {
        return this.fight.target();
    }

    protected final void track() {
        this.face(this.boss.facingAngle());
        this.tracking = true;
    }

    protected final double commit(double hit, double seconds) {
        return hit - seconds * this.speed();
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

    protected final void glide(double from, double to, Vec3 end, MotionPath.Ease ease) {
        long start = this.tick(from);
        this.boss.followPath(MotionPath.from(start, this.boss.position()).to(Math.max(1L, this.tick(to) - start), end, ease).build());
    }

    protected final GroundMark lane(Vec3 from, double angle, double half, double length, double show, double strike, double hold) {
        return laneMark(from, angle, half, length, Math.min(this.fight.now(), this.tick(show)), this.tick(strike), hold <= 0.0D ? 0 : this.span(hold));
    }

    static GroundMark laneMark(Vec3 from, double angle, double half, double length, long show, long strike, int hold) {
        return new GroundMark(GroundMark.Shape.LANE, from.x, from.y, from.z, (float) half, (float) length, (float) angle, show, strike, hold, 0.0F, -1);
    }

    protected final GroundMark circle(Vec3 at, double radius, double show, double strike, double hold) {
        return new GroundMark(GroundMark.Shape.CIRCLE, at.x, at.y, at.z, (float) radius, 0.0F, 0.0F,
                Math.min(this.fight.now(), this.tick(show)), this.tick(strike), hold <= 0.0D ? 0 : this.span(hold), 0.0F, -1);
    }

    protected final void stab(double strike, double tell, double half, double length, double lunge) {
        this.sting(strike, 1.0F);
        this.at(strike - tell, () -> {
            Vec3 from = this.ground();
            double angle = this.aim(from);
            this.face(angle);
            this.boss.creak();
            if (lunge > 0.0D) {
                Vec3 to = this.fight.advance(from, angle, lunge);
                long start = this.tick(strike - 0.12D);
                this.boss.followPath(MotionPath.from(start, from)
                        .to(Math.max(1L, this.tick(strike) - start), to, MotionPath.Ease.IN)
                        .to(this.tick(strike + 0.3D) - start, to, MotionPath.Ease.LINEAR)
                        .to(this.tick(strike + 1.0D) - start, from, MotionPath.Ease.SMOOTH).build());
            }
            GroundMark mark = this.lane(from, angle, half, length, strike - tell, strike, 0.0D);
            this.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.STING, () -> this.stung(EmperorFight.off(from, angle, 5.0D + lunge))));
        });
    }

    protected final void jab(double watch, double hit) {
        this.jab(watch, hit, JAB_LUNGE);
    }

    protected final void jab(double watch, double hit, double longest) {
        this.sting(hit, 1.0F);
        this.at(watch, () -> {
            this.track();
            Vec3 from = this.ground();
            long now = this.fight.now();
            this.boss.followPath(MotionPath.from(now, from)
                    .to(Math.max(1L, this.tick(this.commit(hit, JAB_COMMIT_SECONDS)) - now), this.reaching(from, JAB_STEP), MotionPath.Ease.SMOOTH).build());
        });
        this.at(this.commit(hit, JAB_COMMIT_SECONDS), () -> {
            Vec3 from = this.ground();
            double angle = this.aim(from);
            LivingEntity quarry = this.quarry();
            double gap = quarry == null ? 0.0D : quarry.position().subtract(from).horizontalDistance() - JAB_TIP;
            double lunge = Math.min(longest, Math.max(0.0D, gap));
            Vec3 to = this.fight.advance(from, angle, lunge);
            this.face(angle);
            this.boss.creak();
            this.boss.followPath(MotionPath.from(this.fight.now(), from).to(Math.max(1L, this.tick(hit) - this.fight.now()), to, MotionPath.Ease.IN).build());
            GroundMark mark = this.lane(from, angle, JAB_HALF, JAB_LENGTH + lunge, this.commit(hit, JAB_COMMIT_SECONDS), hit, 0.0D);
            this.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.JAB, () -> this.stung(EmperorFight.off(to, angle, JAB_TIP))));
        });
    }

    private Vec3 reaching(Vec3 from, double longest) {
        LivingEntity quarry = this.quarry();
        double gap = quarry == null ? 0.0D : quarry.position().subtract(from).horizontalDistance() - JAB_TIP - 1.0D;
        return this.fight.advance(from, this.aim(from), Math.min(longest, Math.max(0.0D, gap)));
    }

    protected final void stung(Vec3 at) {
        this.fight.effects().slam(at, 0.9D);
        this.fight.effects().venom(at, 0.4D);
        this.boss.shake(0.3F, 5);
    }

    protected final void strikeSound(double hit, float volume, float pitch) {
        this.at(this.commit(hit, STRIKE_PEAK_SECONDS / pitch), () -> this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ATTACK.get(), volume, pitch));
    }

    protected final void sting(double hit, float pitch) {
        this.strikeSound(hit, 1.4F, pitch * (0.95F + this.fight.random().nextFloat() * 0.1F));
    }

    protected final double aim(Vec3 from) {
        LivingEntity target = this.quarry();
        return target == null ? this.boss.facingAngle() : EmperorFight.angleTo(from, target.position());
    }

    protected final void dart(ScorpionEntity scorpion, double strike, double tell, double length, double run) {
        this.at(strike - tell, () -> {
            LivingEntity victim = this.fight.smallTarget();
            if (victim == null || !this.small.ready(scorpion)) {
                return;
            }
            double angle = EmperorFight.angleTo(scorpion.position(), victim.position());
            this.small.dart(scorpion, angle, length, this.tick(strike), this.span(run), true, null);
        });
    }

    protected final void sound(SoundEvent sound, float volume, float pitch) {
        this.boss.sound(sound, volume, pitch);
    }

    @Nullable
    protected final Vec3 openNear(Vec3 spot, double slack) {
        Vec3 open = this.fight.floor().nearestOpen(spot.x, spot.z);
        return open == null || open.subtract(spot).horizontalDistance() > slack ? null : open;
    }

    private record Event(long tick, int order, Runnable action) {
    }
}
