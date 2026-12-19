package com.craisinlord.antarchy.content.entity.queen;

import java.util.Map;
import java.util.EnumMap;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

abstract class QueenAttack {
    static final double CHARGE = 1.7D;
    private static final double FROM_MOUTH = 12.0D;
    private static final int CHARGE_GAP_TICKS = 10;
    private static final double AIM_UP = 0.9D;
    private static final double HEAD_TURN = 8.0D;
    protected final QueenFight fight;
    protected final QueenEntity boss;
    @Nullable
    protected final LivingEntity target;
    @Nullable
    private Vec3 lastAim;
    private final double side;
    private final double ticksPerSecond;
    private final double speed;
    private final PriorityQueue<Event> events = new PriorityQueue<>(Comparator.comparingLong(Event::tick).thenComparingInt(Event::order));
    private final List<QueenStrike> strikes = new ArrayList<>();
    private final List<Entity> props = new ArrayList<>();
    private final List<TrackingBeam> tracked = new ArrayList<>();
    private final List<WindUp> windUps = new ArrayList<>();
    private final Map<QueenHead, Long> charged = new EnumMap<>(QueenHead.class);
    private long origin;
    private long endTick = Long.MAX_VALUE;
    private int order;
    private boolean dropped;

    QueenAttack(QueenFight fight, @Nullable LivingEntity target) {
        this.fight = fight;
        this.boss = fight.boss();
        this.target = target;
        this.side = target == null ? fight.up() : fight.upOf(target);
        this.speed = this.pace();
        this.ticksPerSecond = QueenFight.TICKS / this.speed;
    }

    abstract Set<QueenTrack> tracks();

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

    boolean jumps() {
        return false;
    }

    double settles() {
        return 0.6D;
    }

    boolean exclusive() {
        return false;
    }

    @Nullable
    QueenHead.Law law() {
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
        while (!this.events.isEmpty() && this.events.peek().tick() <= now && now < this.endTick && !this.dropped) {
            this.events.poll().action().run();
        }
        if (!this.dropped) {
            this.everyTick(now);
            this.tracked.removeIf(beam -> beam.tick(now));
            this.windUps.removeIf(this::holdWindUp);
        }
        return this.dropped || now >= this.endTick;
    }

    final void end() {
        if (!this.strikes.isEmpty()) {
            this.fight.withdrawLive(this.strikes::contains);
            this.strikes.clear();
        }
        this.stop();
        for (Entity prop : this.props) {
            QueenFight.retire(prop);
        }
        this.props.clear();
    }

    final long began() {
        return this.origin;
    }

    final long firstWarning() {
        return this.origin + Math.round(this.warning() * this.ticksPerSecond);
    }

    final long firstWarning(long startingAt) {
        return startingAt + Math.round(this.warning() * this.ticksPerSecond);
    }

    final boolean uses(QueenTrack track) {
        return this.tracks().contains(track);
    }

    final boolean usesHead() {
        for (QueenTrack track : this.tracks()) {
            if (track != QueenTrack.BODY) {
                return true;
            }
        }
        return false;
    }

    protected final void until(double time) {
        this.endTick = this.tick(time);
    }

    protected final void drop() {
        this.dropped = true;
        this.events.clear();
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

    protected final void play(QueenTrack track, QueenMove move, double from) {
        this.boss.startMove(track, move, this.tick(from), (float) this.speed);
    }

    protected final void touchDown(double lands) {
        double from = lands - QueenMove.SLAM;
        this.at(from, () -> {
            this.boss.setFlying(false);
            this.play(QueenTrack.BODY, QueenMove.LAND, from);
        });
    }

    protected final <T extends Entity> T prop(T entity) {
        this.props.add(this.fight.orient(entity));
        return entity;
    }

    protected final void release(Entity entity) {
        this.props.remove(entity);
    }

    protected final Vec3 mouth(QueenHead head) {
        return this.fight.mouth(head);
    }

    protected final Vec3 ground(Vec3 at) {
        return this.fight.ground(at, this.side);
    }

    protected final Vec3 aim() {
        if (this.targetHere()) {
            this.lastAim = this.ground(this.target.position());
        }
        return this.lastAim != null ? this.lastAim : this.ground(this.boss.position().add(this.boss.facing().scale(20.0D)));
    }

    protected final boolean targetHere() {
        return this.target != null && this.target.isAlive() && this.target.level() == this.fight.level();
    }

    protected final double up() {
        return this.side;
    }

    protected final boolean across() {
        return this.side != this.fight.up();
    }

    protected final boolean onFloor(Vec3 at) {
        return this.fight.onFloor(at, this.side);
    }

    protected final FightFloor floor() {
        return this.fight.floor(this.side);
    }

    protected final void face(Vec3 at) {
        this.fight.face(at);
    }

    protected final void glide(double from, double to, Vec3 end, MotionPath.Ease ease) {
        long start = this.tick(from);
        this.boss.followPath(MotionPath.from(start, this.boss.position()).to(Math.max(1L, this.tick(to) - start), end, ease).build());
    }

    protected final GroundMark circle(Vec3 at, double radius, double show, double strike, double hold) {
        Vec3 floor = this.ground(at);
        return new GroundMark(GroundMark.Shape.CIRCLE, floor.x, floor.y, floor.z, (float) radius, 0.0F, 0.0F,
                Math.max(this.fight.now(), this.tick(show)), this.tick(strike), hold <= 0.0D ? 0 : this.span(hold), 0.0F, -1);
    }

    protected final GroundMark lane(Vec3 from, Vec3 to, double half, double show, double strike, double hold) {
        Vec3 floor = this.ground(from);
        double length = Math.max(0.5D, to.subtract(from).horizontalDistance());
        return new GroundMark(GroundMark.Shape.LANE, floor.x, floor.y, floor.z, (float) half, (float) length, (float) QueenFight.angleTo(from, to),
                Math.max(this.fight.now(), this.tick(show)), this.tick(strike), hold <= 0.0D ? 0 : this.span(hold), 0.0F, -1);
    }

    protected final GroundMark front(Vec3 from, Vec3 to, double half, double show, double strike, double seconds) {
        Vec3 floor = this.ground(from);
        double length = Math.max(0.5D, to.subtract(from).horizontalDistance());
        int hold = this.span(seconds);
        return new GroundMark(GroundMark.Shape.LANE, floor.x, floor.y, floor.z, (float) half, (float) length, (float) QueenFight.angleTo(from, to),
                Math.max(this.fight.now(), this.tick(show)), this.tick(strike), hold, (float) (length / hold), -1);
    }

    protected final QueenStrike strike(GroundMark mark, QueenHit hit, @Nullable Runnable onLand) {
        QueenStrike strike = new QueenStrike(mark, this.side, hit, onLand);
        this.strikes.add(strike);
        this.fight.strike(strike);
        return strike;
    }

    protected final boolean beam(Vec3 from, Vec3 to, double half, double show, double fire, double hold,
                                 QueenHead head, QueenHit hit) {
        if (to.subtract(from).horizontalDistanceSqr() < 0.25D) {
            return false;
        }
        GroundMark lane = this.lane(from, to, half, show, fire, hold);
        if (lane.strike() - lane.show() < QueenFight.REACTION_TICKS || !this.fair(lane)) {
            return false;
        }
        this.strike(lane, hit, () -> {
            this.prop(QueenBeamEntity.fire(this.fight.level(), from, to, head, lane.first(), lane.strike() + lane.hold()));
            this.sound(AntarchySoundEvents.QUEEN_BEAM_SHOOT.get(), from, 3.0F, 0.9F + head.ordinal() * 0.08F);
        }).beam(from, to);
        this.charge(head, from, fire);
        return true;
    }

    protected final void track(QueenHead head, double fires, double lasts, double radius, QueenHit hit) {
        double starts = Math.max(this.time(), fires - CHARGE);
        this.at(starts, () -> {
            this.tracked.add(new TrackingBeam(this, head, this.tick(fires), this.tick(fires + lasts), radius, hit));
            this.whine(head);
        });
    }

    protected final void windUp(QueenHead head, double fires) {
        this.at(Math.max(this.time(), fires - CHARGE), () -> {
            Vec3 throat = this.fight.throat(head);
            long until = this.tick(fires);
            this.windUps.add(new WindUp(head, until, this.prop(QueenBeamEntity.charge(this.fight.level(), throat, throat, head, 1.0F, until, until))));
            this.whine(head);
        });
    }

    private boolean holdWindUp(WindUp windUp) {
        if (this.fight.now() >= windUp.fires()) {
            this.release(windUp.light());
            QueenFight.retire(windUp.light());
            return true;
        }
        Vec3 throat = this.fight.throat(windUp.head());
        windUp.light().aim(throat, throat);
        return false;
    }

    private void whine(QueenHead head) {
        this.sound(SoundEvents.WARDEN_SONIC_CHARGE, this.mouth(head), 2.5F, 0.9F + head.ordinal() * 0.15F);
    }

    protected final boolean tracking(QueenHead head) {
        return this.tracked.stream().anyMatch(beam -> beam.head == head);
    }

    @Nullable
    protected final Vec3 trackedPoint() {
        return this.tracked.isEmpty() ? null : this.tracked.getFirst().spot();
    }

    protected void pointHead(QueenHead head, Vec3 at) {
        Vec3 want = QueenPose.aimAngles(this.boss, head, this.fight.local(at.add(0.0D, AIM_UP * this.up(), 0.0D)));
        Vec3 is = this.boss.lookThrough(head);
        this.boss.lookThrough(head, is.x + Mth.clamp(want.x - is.x, -HEAD_TURN, HEAD_TURN), is.y + Mth.clamp(want.y - is.y, -HEAD_TURN, HEAD_TURN));
    }

    protected final boolean fair(GroundMark... marks) {
        return this.fight.staysFair(List.of(marks), this.side);
    }

    protected final void sound(SoundEvent sound, Vec3 at, float volume, float pitch) {
        this.fight.effects().sound(sound, at, volume, pitch);
    }

    protected final void roar(Vec3 at, float volume, float pitch) {
        this.sound(AntarchySoundEvents.QUEEN_ROAR.get(), at, volume, pitch);
        this.fight.effects().roar();
    }

    private void charge(QueenHead head, Vec3 from, double fire) {
        double starts = Math.max(this.time(), fire - CHARGE / this.speed);
        if (this.mouth(head).distanceTo(from) > FROM_MOUTH) {
            this.at(starts, () -> this.fight.effects().charge(head, from));
        }
        long lands = this.tick(fire);
        Long last = this.charged.put(head, lands);
        if (last == null || lands - last >= CHARGE_GAP_TICKS) {
            this.windUp(head, fire);
        }
    }

    protected static Set<QueenTrack> tracks(QueenTrack... tracks) {
        Set<QueenTrack> set = EnumSet.noneOf(QueenTrack.class);
        set.addAll(List.of(tracks));
        return set;
    }

    private record WindUp(QueenHead head, long fires, QueenBeamEntity light) {
    }

    private record Event(long tick, int order, Runnable action) {
    }
}
