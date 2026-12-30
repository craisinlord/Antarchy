package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.antarchy.content.boss.BossFightCore;
import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class AlphaFight {
    private static final double WING_ROOM = 1.5D;
    private static final double EYE_LINE = 2.0D;
    private static final double FOE_RANGE = 48.0D;
    private static final double WALK_AHEAD_TICKS = 6.0D;
    private static final int LONGEST_EXTRA_TELL = 16;
    private static final int EXTRA_TELL_STEP = 8;
    private static final double LANE_PUSH_FORWARD = 0.6D;
    private static final double STRIKE_LIFT = 0.35D;
    private static final int FLOOR_STALE_TICKS = 60;
    private static final double FLOOR_DRIFT_SQR = 16.0D;

    private final AlphaMantisEntity boss;
    private final ServerLevel level;
    private final AlphaEffects effects;
    private final AlphaChooser chooser;
    private final AlphaColony colony;
    private final BossFightCore core = new BossFightCore();
    private final List<AlphaStrike> strikes = new ArrayList<>();

    @Nullable
    private AlphaAttack attack;
    @Nullable
    private FightFloor floor;
    @Nullable
    private Vec3 lastFooting;
    @Nullable
    private Vec3 scannedFrom;
    private long scannedAt;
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
        return BossGeometry.angleTo(from, to);
    }

    public static Vec3 off(Vec3 from, double angle, double ahead, double side) {
        return BossGeometry.off(from, angle, ahead, side);
    }

    public static double flatDistance(Vec3 a, Vec3 b) {
        return BossGeometry.flatDistance(a, b);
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
            this.scannedFrom = this.boss.position();
            this.scannedAt = this.now();
        }
        return this.floor;
    }

    void lookAgain() {
        this.floor = null;
    }

    void lookAgainIfStale() {
        if (this.floor == null || this.scannedFrom == null || this.now() - this.scannedAt > FLOOR_STALE_TICKS
                || this.boss.position().distanceToSqr(this.scannedFrom) > FLOOR_DRIFT_SQR) {
            this.lookAgain();
        }
    }

    public void tick(boolean mayAttack) {
        long now = this.now();
        if (this.core.skipped(now) && (this.attack != null || !this.strikes.isEmpty())) {
            this.cancel();
        }
        this.boss.motion().catchUp();
        this.runStrikes(now);
        if (!this.boss.isAlive()) {
            return;
        }
        if (this.attack != null) {
            this.advance(this.attack, now);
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
        this.core.expireDrawings(now);
        this.sendMarks();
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
        this.advance(next, this.now());
    }

    private void advance(AlphaAttack current, long now) {
        if (current.advance(now) && this.attack == current) {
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
        this.attack = null;
        this.strikes.clear();
        this.core.clearDrawings();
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
                    if (!this.boss.isAlive()) {
                        return;
                    }
                    if (strike.touches(victim, now)) {
                        strike.remember(victim);
                        this.hit(strike, victim);
                    }
                }
            }
            if (strike.mark.expired(now) && this.strikes.remove(strike)) {
                this.core.marksChanged();
            }
        }
    }

    private boolean canStrike(AlphaStrike strike, LivingEntity other) {
        if (other == strike.source || other.getVehicle() == this.boss) {
            return false;
        }
        return this.boss.canFight(other) || strike.source == this.boss && !strike.sparesColony() && other.isAlive() && this.colony.owns(other);
    }

    private void hit(AlphaStrike strike, LivingEntity victim) {
        Vec3 away = BossGeometry.awayFrom(strike.mark, victim, LANE_PUSH_FORWARD);
        if (this.colony.owns(victim)) {
            this.colony.cutDown((MantisEntity) victim, away);
            return;
        }
        if (!this.wound(victim, strike.source, strike.damage)) {
            return;
        }
        victim.push(away.x * strike.push, STRIKE_LIFT, away.z * strike.push);
        EntityMotionSync.mark(victim);
    }

    boolean wound(LivingEntity victim, MantisEntity by, float damage) {
        DamageSource source = this.level.damageSources().mobAttack(by);
        return victim.hurtServer(this.level, source, BossArmor.atLeast(this.level, victim, source, damage, AlphaMantisEntity.LEAST_LANDED));
    }

    float damage(double share) {
        return (float) (this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * share);
    }

    AlphaStrike strike(GroundMark mark, float damage, double push, @Nullable AlphaStrike sharesVictims) {
        AlphaStrike made = new AlphaStrike(mark, damage, push, this.boss, sharesVictims);
        this.strikes.add(made);
        this.core.marksChanged();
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
            this.core.marksChanged();
        }
    }

    void draw(GroundMark mark) {
        this.core.draw(mark);
    }

    void erase(@Nullable GroundMark mark) {
        this.core.erase(mark);
    }

    boolean staysFair(GroundMark... added) {
        List<GroundMark> before = new ArrayList<>();
        this.strikes.forEach(strike -> before.add(strike.mark));
        this.core.drawings().stream().filter(GroundMark::dangerous).forEach(before::add);
        return BossFightCore.staysFair(this.level, this::floor, this.boss::canFight, before, added, added[0].reach(), false, this.now(), -1);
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
        if (!this.core.takeMarksChanged()) {
            return;
        }
        List<GroundMark> marks = new ArrayList<>();
        this.strikes.stream().filter(AlphaStrike::shown).forEach(strike -> marks.add(strike.mark));
        marks.addAll(this.core.drawings());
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
        return BossFightCore.foes(this.level, this.boss.position(), FOE_RANGE, this.boss::canFight, this.boss.getTarget());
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
                if (!this.floor().open(there.x, there.z) || this.clearAbove(there.x, there.y, there.z, height) < height) {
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
}
