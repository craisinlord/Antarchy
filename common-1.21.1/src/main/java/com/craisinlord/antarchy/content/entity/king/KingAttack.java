package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

abstract class KingAttack {
    protected final KingFight fight;
    protected final KingEntity boss;
    @Nullable
    protected final LivingEntity target;
    private final double ticksPerSecond;
    private final double speed;
    private final PriorityQueue<Event> events = new PriorityQueue<>(Comparator.comparingLong(Event::tick).thenComparingInt(Event::order));
    private final List<Entity> props = new ArrayList<>();
    private long origin;
    private long endTick = Long.MAX_VALUE;
    private int order;
    @Nullable
    private Set<KingTrack> usedTracks;

    KingAttack(KingFight fight, @Nullable LivingEntity target) {
        this.fight = fight;
        this.boss = fight.boss();
        this.target = target;
        this.speed = this.pace();
        this.ticksPerSecond = KingFight.TICKS / this.speed;
    }

    abstract Set<KingTrack> tracks();

    abstract double warning();

    protected abstract void script();

    protected double pace() {
        return this.fight.speed();
    }

    boolean fits() {
        return this.target != null;
    }

    boolean interruptible() {
        return true;
    }

    boolean dangerous() {
        return true;
    }

    @Nullable
    KingHead head() {
        return null;
    }

    protected void everyTick(long now) {
    }

    protected void stop() {
    }

    final void begin(long now) {
        this.origin = now;
        this.script();
    }

    final boolean advance(long now) {
        while (!this.events.isEmpty() && this.events.peek().tick() <= now && now < this.endTick) {
            this.events.poll().action().run();
        }
        this.everyTick(now);
        return now >= this.endTick;
    }

    final void end() {
        this.stop();
        for (Entity prop : this.props) {
            KingFight.retire(prop);
        }
        this.props.clear();
    }

    final long firstWarning() {
        return this.origin + Math.round(this.warning() * this.ticksPerSecond);
    }

    final long firstWarning(long startingAt) {
        return startingAt + Math.round(this.warning() * this.ticksPerSecond);
    }

    final boolean uses(KingTrack track) {
        if (this.usedTracks == null) {
            this.usedTracks = this.tracks();
        }
        return this.usedTracks.contains(track);
    }

    protected final void until(double time) {
        this.endTick = this.tick(time);
    }

    protected final void at(double time, Runnable action) {
        this.events.add(new Event(this.tick(time), this.order++, action));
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

    protected final double speed() {
        return this.speed;
    }

    protected final void play(KingTrack track, KingMove move, double from) {
        this.boss.startMove(track, move, this.tick(from), (float) this.speed);
    }

    protected final <T extends Entity> T prop(T entity) {
        this.props.add(entity);
        return entity;
    }

    protected final Vec3 ground(Vec3 at) {
        return this.fight.ground(at);
    }

    protected final Vec3 aim() {
        return this.target == null ? this.ground(this.boss.position().add(this.boss.facing().scale(20.0D))) : this.ground(this.target.position());
    }

    protected final void face(Vec3 at) {
        this.fight.face(at);
    }

    protected final GroundMark circle(Vec3 at, double radius, double show, double strike, double hold) {
        Vec3 floor = this.ground(at);
        return new GroundMark(GroundMark.Shape.CIRCLE, floor.x, floor.y, floor.z, (float) radius, 0.0F, 0.0F,
                Math.min(this.fight.now(), this.tick(show)), this.tick(strike), hold <= 0.0D ? 0 : this.span(hold), 0.0F, -1);
    }

    protected final GroundMark lane(Vec3 from, Vec3 to, double half, double show, double strike, double hold) {
        Vec3 floor = this.ground(from);
        double length = Math.max(0.5D, to.subtract(from).horizontalDistance());
        return new GroundMark(GroundMark.Shape.LANE, floor.x, floor.y, floor.z, (float) half, (float) length, (float) KingFight.angleTo(from, to),
                Math.min(this.fight.now(), this.tick(show)), this.tick(strike), hold <= 0.0D ? 0 : this.span(hold), 0.0F, -1);
    }

    protected final GroundMark front(Vec3 from, Vec3 to, double half, double show, double strike, double seconds) {
        Vec3 floor = this.ground(from);
        double length = Math.max(0.5D, to.subtract(from).horizontalDistance());
        int hold = this.span(seconds);
        return new GroundMark(GroundMark.Shape.LANE, floor.x, floor.y, floor.z, (float) half, (float) length, (float) KingFight.angleTo(from, to),
                Math.min(this.fight.now(), this.tick(show)), this.tick(strike), hold, (float) (length / hold), -1);
    }

    protected final GroundMark square(Vec3 center, double half, double show, double strike, double hold) {
        Vec3 floor = this.ground(center);
        Vec3 from = floor.add(0.0D, 0.0D, -half);
        return new GroundMark(GroundMark.Shape.LANE, from.x, floor.y, from.z, (float) half, (float) (half * 2.0D), 0.0F,
                Math.min(this.fight.now(), this.tick(show)), this.tick(strike), hold <= 0.0D ? 0 : this.span(hold), 0.0F, -1);
    }

    protected final KingStrike marked(GroundMark mark, KingHit hit, @Nullable Runnable onLand) {
        KingStrike strike = new KingStrike(mark, hit, onLand).shown();
        strike.owner = this;
        this.fight.strike(strike);
        return strike;
    }

    protected final void fly(double from, double to, Vec3 end, MotionPath.Ease ease, double arc) {
        long start = this.tick(from);
        this.boss.setFlying(true);
        this.boss.followPath(MotionPath.from(start, this.boss.position()).arc(Math.max(1L, this.tick(to) - start), end, ease, arc).build());
    }

    protected final KingEffects effects() {
        return this.fight.effects();
    }

    protected final KingStrike strike(GroundMark mark, KingHit hit, @Nullable Runnable onLand) {
        KingStrike strike = new KingStrike(mark, hit, onLand);
        strike.owner = this;
        this.fight.strike(strike);
        return strike;
    }

    protected final void sound(SoundEvent sound, Vec3 at, float volume, float pitch) {
        this.fight.effects().sound(sound, at, volume, pitch);
    }

    protected static Set<KingTrack> tracks(KingTrack... tracks) {
        Set<KingTrack> set = EnumSet.noneOf(KingTrack.class);
        set.addAll(List.of(tracks));
        return set;
    }

    private record Event(long tick, int order, Runnable action) {
    }
}
