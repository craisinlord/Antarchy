package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.EscapePlanner;
import com.craisinlord.antarchy.content.boss.ground.FightFloor;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.boss.ground.GroundSurface;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class AlphaFight {
    private static final double WING_ROOM = 1.5D;
    private static final double EYE_LINE = 2.0D;
    private static final int SKIPPED_TICKS_LIMIT = 10;
    private static final double FOE_RANGE = 48.0D;
    private static final double WALK_AHEAD_TICKS = 6.0D;
    private static final int LONGEST_EXTRA_TELL = 16;
    private static final int EXTRA_TELL_STEP = 8;

    private final AlphaMantisEntity boss;
    private final ServerLevel level;
    private final AlphaEffects effects;
    private final AlphaChooser chooser;
    private final AlphaColony colony;
    private final List<AlphaStrike> strikes = new ArrayList<>();
    private final List<GroundMark> drawings = new ArrayList<>();
    private final List<Cue> cues = new ArrayList<>();

    @Nullable
    private AlphaAttack attack;
    @Nullable
    private FightFloor floor;
    @Nullable
    private Vec3 lastFooting;
    private long lastTick;
    private boolean marksChanged;
    private double aimAngle;
    private float turnSpeed;

    public AlphaFight(AlphaMantisEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.effects = new AlphaEffects(boss);
        this.chooser = new AlphaChooser(this);
        this.colony = new AlphaColony(this);
    }

    public static double angleTo(Vec3 from, Vec3 to) {
        return Math.atan2(to.x - from.x, to.z - from.z);
    }

    public static Vec3 off(Vec3 from, double angle, double ahead, double side) {
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        return from.add(sin * ahead + cos * side, 0.0D, cos * ahead - sin * side);
    }

    public static double flatDistance(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    public AlphaChooser chooser() {
        return this.chooser;
    }

    public AlphaColony colony() {
        return this.colony;
    }

    public AlphaMantisEntity boss() {
        return this.boss;
    }

    AlphaEffects effects() {
        return this.effects;
    }

    ServerLevel level() {
        return this.level;
    }

    RandomSource random() {
        return this.boss.getRandom();
    }

    long now() {
        return this.level.getGameTime();
    }

    public boolean busy() {
        return this.attack != null;
    }

    FightFloor floor() {
        if (this.floor == null) {
            if (this.lastFooting == null || !this.boss.motion().aloft()) {
                this.lastFooting = this.boss.position();
            }
            this.floor = FightFloor.scan(this.level, this.lastFooting);
        }
        return this.floor;
    }

    void lookAgain() {
        this.floor = null;
    }

    public void tick(boolean mayAttack) {
        long now = this.now();
        if (this.lastTick != 0L && now - this.lastTick > SKIPPED_TICKS_LIMIT && this.active()) {
            this.cancel();
        }
        this.lastTick = now;
        this.boss.motion().catchUp();
        for (Cue cue : List.copyOf(this.cues)) {
            if (now >= cue.at() && this.cues.remove(cue)) {
                cue.action().run();
            }
        }
        this.runStrikes(now);
        if (this.attack != null) {
            if (this.attack.advance(now)) {
                this.finish();
            }
        } else if (mayAttack) {
            AlphaAttack next = this.chooser.tick();
            if (next != null) {
                this.start(next);
            }
        }
        if (this.attack != null && this.turnSpeed > 0.0F) {
            this.boss.turnTo(this.aimAngle, this.turnSpeed);
        }
        this.colony.tick(mayAttack);
        if (this.drawings.removeIf(mark -> mark.expired(now))) {
            this.marksChanged = true;
        }
        this.sendMarks();
    }

    private boolean active() {
        return this.attack != null || !this.strikes.isEmpty() || !this.cues.isEmpty();
    }

    void start(AlphaAttack next) {
        this.boss.getNavigation().stop();
        this.attack = next;
        this.turnSpeed = 0.0F;
        if (!this.boss.isActing()) {
            this.boss.startAction(MantisAction.STANCE, this.now());
        }
        if (!this.boss.motion().aloft()) {
            this.boss.stay();
        }
        next.begin(this.now());
        if (next.advance(this.now())) {
            this.finish();
        }
    }

    private void finish() {
        AlphaAttack done = this.attack;
        this.attack = null;
        AlphaAttack next = done == null ? null : done.next();
        while (next != null) {
            this.lookAgain();
            if (next.prepare()) {
                this.start(next);
                return;
            }
            next = next.next();
        }
        if (this.boss.motion().aloft()) {
            this.start(new Landing(this));
            return;
        }
        this.boss.endAction();
        this.chooser.rest();
    }

    public void cancel() {
        AlphaAttack stopped = this.attack;
        this.attack = null;
        if (stopped != null) {
            stopped.stopped();
        }
        this.strikes.clear();
        this.cues.clear();
        this.drawings.clear();
        this.marksChanged = true;
        this.boss.letGo();
        this.boss.hideParts();
        this.boss.endAction();
        this.sendMarks();
    }

    public void hurt(float amount, boolean good) {
        if (this.attack != null) {
            this.attack.hurtWhile(amount, good);
        }
    }

    public boolean hitClaw() {
        return this.attack instanceof BigSwing swing && swing.hitClaw();
    }

    private void runStrikes(long now) {
        for (AlphaStrike strike : List.copyOf(this.strikes)) {
            if (strike.mark.live(now)) {
                for (LivingEntity victim : this.level.getEntitiesOfClass(LivingEntity.class, strike.area(), other -> this.canStrike(strike, other))) {
                    if (strike.touches(victim, now)) {
                        strike.remember(victim, now);
                        this.hit(strike, victim);
                    }
                }
            }
            if (strike.mark.expired(now) && this.strikes.remove(strike)) {
                this.marksChanged = true;
            }
        }
    }

    private boolean canStrike(AlphaStrike strike, LivingEntity other) {
        if (other == strike.source || other.getVehicle() == this.boss) {
            return false;
        }
        return this.boss.canFight(other) || strike.source == this.boss && this.colony.owns(other);
    }

    private void hit(AlphaStrike strike, LivingEntity victim) {
        Vec3 away = awayFrom(strike.mark, victim, this.now());
        if (this.colony.owns(victim)) {
            this.colony.cutDown((MantisEntity) victim, away);
            return;
        }
        if (!victim.hurt(this.level.damageSources().mobAttack(strike.source), strike.damage)) {
            return;
        }
        victim.push(away.x * strike.push, strike.lift, away.z * strike.push);
        victim.hurtMarked = true;
    }

    private static Vec3 awayFrom(GroundMark mark, LivingEntity victim, long now) {
        Vec3 direction;
        if (mark.shape() == GroundMark.Shape.LANE) {
            double ax = Math.sin(mark.angle());
            double az = Math.cos(mark.angle());
            double side = (victim.getX() - mark.x()) * az - (victim.getZ() - mark.z()) * ax < 0.0D ? -1.0D : 1.0D;
            direction = new Vec3(ax * 0.6D + az * side, 0.0D, az * 0.6D - ax * side);
        } else {
            direction = new Vec3(victim.getX() - mark.x(), 0.0D, victim.getZ() - mark.z());
        }
        return direction.lengthSqr() < 1.0E-4D ? Vec3.ZERO : direction.normalize();
    }

    float damage(double share) {
        return (float) (this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * share);
    }

    AlphaStrike strike(GroundMark mark, float damage, double push, @Nullable AlphaStrike sharesVictims) {
        AlphaStrike made = new AlphaStrike(mark, damage, push, 0.35D, this.boss, sharesVictims);
        this.strikes.add(made);
        this.marksChanged = true;
        return made;
    }

    AlphaStrike circle(Vec3 center, double radius, long show, long strike, float damage, double push) {
        return this.strike(GroundMark.circle(center, radius, show, strike), damage, push, null);
    }

    GroundMark laneMark(Vec3 from, double angle, double half, double length, long show, long strike, int hold) {
        return new GroundMark(GroundMark.Shape.LANE, from.x, from.y, from.z, (float) half, (float) length, (float) angle,
                show, strike, hold, 0.0F, -1);
    }

    void end(AlphaStrike strike) {
        if (this.strikes.remove(strike)) {
            this.marksChanged = true;
        }
    }

    void draw(GroundMark mark) {
        this.drawings.add(mark);
        this.marksChanged = true;
    }

    void erase(@Nullable GroundMark mark) {
        if (mark != null && this.drawings.remove(mark)) {
            this.marksChanged = true;
        }
    }

    void cue(long at, Runnable action) {
        this.cues.add(new Cue(at, action));
    }

    boolean staysFair(GroundMark... added) {
        List<GroundMark> before = new ArrayList<>();
        this.strikes.forEach(strike -> before.add(strike.mark));
        this.drawings.stream().filter(GroundMark::dangerous).forEach(before::add);
        List<GroundMark> after = new ArrayList<>(before);
        after.addAll(List.of(added));
        for (Player player : this.level.players()) {
            if (this.boss.canFight(player) && player.position().distanceTo(added[0].center()) < added[0].reach() + 6.0D
                    && !EscapePlanner.staysFair(this.floor(), before, after, player.getX(), player.getZ(), this.now())) {
                return false;
            }
        }
        return true;
    }

    int fairTell(int tell, IntFunction<GroundMark[]> marks) {
        for (int extra = 0; extra <= LONGEST_EXTRA_TELL; extra += EXTRA_TELL_STEP) {
            if (this.staysFair(marks.apply(tell + extra))) {
                return tell + extra;
            }
        }
        return -1;
    }

    private void sendMarks() {
        if (!this.marksChanged) {
            return;
        }
        this.marksChanged = false;
        List<GroundMark> marks = new ArrayList<>();
        this.strikes.forEach(strike -> marks.add(strike.mark));
        marks.addAll(this.drawings);
        this.boss.showMarks(marks);
    }

    void face(double angle, float degreesPerTick) {
        this.aimAngle = angle;
        this.turnSpeed = degreesPerTick;
    }

    void faceFoe(float degreesPerTick) {
        LivingEntity foe = this.foe();
        if (foe != null) {
            this.face(angleTo(this.boss.position(), foe.position()), degreesPerTick);
        }
    }

    double facing() {
        return this.boss.facingAngle();
    }

    void walkTo(Vec3 wanted, double speed) {
        Vec3 from = this.boss.position();
        double distance = flatDistance(from, wanted);
        double angle = angleTo(from, wanted);
        double step = Math.min(distance, speed / 20.0D * WALK_AHEAD_TICKS);
        double open = this.floor().reach(from, angle, step);
        Vec3 to = off(from, angle, open, 0.0D);
        double ticks = Math.max(1.0D, open / (speed / 20.0D));
        this.boss.follow(MantisPath.overGround(MotionPath.from(this.now(), new Vec3(from.x, 0.0D, from.z))
                .to(ticks, new Vec3(to.x, 0.0D, to.z), MotionPath.Ease.LINEAR).build()));
    }

    void slide(Vec3 to, double ticks, MotionPath.Ease ease) {
        Vec3 from = this.boss.position();
        this.boss.follow(MantisPath.overGround(MotionPath.from(this.now(), new Vec3(from.x, 0.0D, from.z))
                .to(ticks, new Vec3(to.x, 0.0D, to.z), ease).build()));
    }

    Vec3 stepToward(Vec3 from, double angle, double wanted) {
        double along = wanted < 0.0D ? angle + Math.PI : angle;
        return off(from, along, this.floor().reach(from, along, Math.abs(wanted)), 0.0D);
    }

    void glide(MotionPath path) {
        this.boss.follow(MantisPath.throughAir(path));
    }

    boolean clearAir(Vec3 from, Vec3 to) {
        Vec3 ahead = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        Vec3 beyond = ahead.lengthSqr() < 1.0E-4D ? Vec3.ZERO : ahead.normalize().scale(WING_ROOM);
        return this.level().clip(new ClipContext(from.add(0.0D, EYE_LINE, 0.0D), to.add(beyond).add(0.0D, EYE_LINE, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.boss)).getType() == HitResult.Type.MISS;
    }

    double headroom(Vec3 at, double limit) {
        double lowest = limit;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                lowest = Math.min(lowest, this.clearAbove(at.x + dx * 1.6D, at.y, at.z + dz * 1.6D, limit));
            }
        }
        return lowest;
    }

    private double clearAbove(double x, double y, double z, double limit) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int rise = 1; rise <= Mth.ceil(limit); rise++) {
            if (!GroundSurface.shape(this.level, pos.set(Mth.floor(x), Mth.floor(y + 0.01D) + rise, Mth.floor(z))).isEmpty()) {
                return rise;
            }
        }
        return limit;
    }

    List<LivingEntity> foes() {
        List<LivingEntity> foes = new ArrayList<>();
        for (Player player : this.level.players()) {
            if (this.boss.canFight(player) && player.distanceToSqr(this.boss) < FOE_RANGE * FOE_RANGE) {
                foes.add(player);
            }
        }
        LivingEntity target = this.boss.getTarget();
        if (target != null && this.boss.canFight(target) && !foes.contains(target)) {
            foes.add(target);
        }
        return foes;
    }

    @Nullable
    LivingEntity foe() {
        LivingEntity target = this.boss.getTarget();
        if (target != null && this.boss.canFight(target)) {
            return target;
        }
        LivingEntity nearest = null;
        for (LivingEntity other : this.foes()) {
            if (nearest == null || other.distanceToSqr(this.boss) < nearest.distanceToSqr(this.boss)) {
                nearest = other;
            }
        }
        return nearest;
    }

    Vec3 footing(LivingEntity foe) {
        double ground = GroundSurface.height(this.level, foe.getBlockX(), foe.getBlockZ(), foe.getY());
        double y = Double.isNaN(ground) || ground > foe.getY() + 1.0D ? this.floor().height(foe.getX(), foe.getZ()) : ground;
        return new Vec3(foe.getX(), y, foe.getZ());
    }

    double rise(LivingEntity foe) {
        return this.footing(foe).y - this.boss.getY();
    }

    boolean roomy(double x, double z, double radius, double height) {
        if (!this.floor().open(x, z) || this.headroom(this.floor().onGround(x, z), height) < height) {
            return false;
        }
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6.0D;
            for (double reach = radius; reach > 2.0D; reach -= 3.0D) {
                Vec3 there = this.floor().onGround(x + Math.sin(angle) * reach, z + Math.cos(angle) * reach);
                if (!this.floor().open(there.x, there.z) || this.clearAbove(there.x, there.y, there.z, 4.0D) < 4.0D) {
                    return false;
                }
            }
        }
        return true;
    }

    void shake(Vec3 at, float strength, int ticks) {
        this.boss.shake(at, strength, ticks);
    }

    public void thud() {
        this.effects.boom(this.boss.position(), 2.4D);
        this.shake(this.boss.position(), 0.6F, 12);
    }

    private record Cue(long at, Runnable action) {
    }
}
