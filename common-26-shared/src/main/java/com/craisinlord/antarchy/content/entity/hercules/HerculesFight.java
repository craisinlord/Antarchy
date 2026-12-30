package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossFightCore;
import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class HerculesFight {
    static final double HORN_DOWN = 6.7D;
    static final double HORN_LEVEL = 7.3D;
    static final double DIG_AHEAD = 6.1D;
    private static final double FOE_RANGE = 48.0D;
    private static final int MAX_STANDING = 3;
    private static final int ROCK_LIFETIME = 1200;
    private static final int FLOOR_STALE_TICKS = 60;
    private static final double JAB_RADIUS = 2.0D;
    private static final double LANE_PUSH_FORWARD = 0.5D;
    private static final float LAST_STAGE_DAMAGE = 1.2F;
    private static final double RING_PIECE = 1.6D;
    private static final double OUTER_RING = 7.0D;
    private static final double INNER_RING = 4.0D;
    private static final int RING_TELL = 18;
    private static final int RING_STEP = 8;

    private final HerculesBeetleEntity boss;
    private final ServerLevel level;
    private final HerculesEffects effects;
    private final HerculesTerrain terrain;
    private final HerculesChooser chooser;
    private final BossFightCore core = new BossFightCore();
    private final List<HerculesStrike> strikes = new ArrayList<>();
    private final List<HerculesRockEntity> rocks = new ArrayList<>();

    @Nullable
    private HerculesAttack attack;
    @Nullable
    private FightFloor floor;
    @Nullable
    private Vec3 lastFooting;
    private long scannedAt;
    private double aimAngle;
    private float turnSpeed;

    public HerculesFight(HerculesBeetleEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.effects = new HerculesEffects(boss);
        this.terrain = new HerculesTerrain(boss, level);
        this.chooser = new HerculesChooser(this);
    }

    static double angleTo(Vec3 from, Vec3 to) {
        return BossGeometry.angleTo(from, to);
    }

    static Vec3 direction(double angle) {
        return BossGeometry.direction(angle);
    }

    static Vec3 off(Vec3 from, double angle, double ahead, double side) {
        return BossGeometry.off(from, angle, ahead, side);
    }

    static double flatDistance(Vec3 a, Vec3 b) {
        return BossGeometry.flatDistance(a, b);
    }

    public HerculesChooser chooser() {
        return this.chooser;
    }

    HerculesBeetleEntity boss() {
        return this.boss;
    }

    HerculesEffects effects() {
        return this.effects;
    }

    HerculesTerrain terrain() {
        return this.terrain;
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

    FightFloor floor() {
        if (this.floor == null) {
            if (this.lastFooting == null || !this.boss.motion().aloft()) {
                this.lastFooting = this.boss.position();
            }
            this.floor = FightFloor.scan(this.level, this.lastFooting);
            this.scannedAt = this.now();
            for (HerculesRockEntity rock : this.rocks) {
                if (rock.stance().placed) {
                    this.closeCells(this.floor, rock);
                }
            }
        }
        return this.floor;
    }

    void lookAgain() {
        this.floor = null;
    }

    void lookAgainIfStale() {
        if (this.floor == null || this.lastFooting == null || this.now() - this.scannedAt > FLOOR_STALE_TICKS
                || this.boss.position().distanceToSqr(this.lastFooting) > 1.0D) {
            this.lookAgain();
        }
    }

    private void closeCells(FightFloor scanned, HerculesRockEntity rock) {
        boolean ledge = rock.shape() == HerculesRockShape.LEDGE;
        double halfWidth = ledge ? HerculesRockEntity.LEDGE_HALF_WIDTH : HerculesRockEntity.SLAB_HALF_WIDTH;
        double halfDepth = ledge ? HerculesRockEntity.LEDGE_DEPTH * 0.5D : HerculesRockEntity.SLAB_HALF_THICKNESS;
        for (double side = -halfWidth; side <= halfWidth; side += 0.5D) {
            for (double deep = -halfDepth; deep <= halfDepth; deep += 0.5D) {
                Vec3 cell = off(rock.base(), rock.angle(), deep, side);
                scanned.close(cell.x, cell.z);
            }
        }
    }

    public void tick(boolean mayAttack) {
        long now = this.now();
        if (this.core.skipped(now) && this.active()) {
            this.cancel();
        }
        this.core.runCues(now);
        this.runStrikes(now);
        if (this.attack != null) {
            if (this.attack.advance(now)) {
                this.finish();
            }
        } else if (mayAttack) {
            HerculesAttack next = this.chooser.tick();
            if (next != null) {
                this.start(next);
            }
        }
        if (this.attack != null && this.turnSpeed > 0.0F) {
            this.boss.turnTo(this.aimAngle, this.turnSpeed);
        }
        this.rocks.removeIf(HerculesRockEntity::isRemoved);
        if (this.attack == null) {
            this.expireRocks(now);
        }
        this.core.expireDrawings(now);
        this.sendMarks();
    }

    private void expireRocks(long now) {
        boolean gone = false;
        for (HerculesRockEntity rock : List.copyOf(this.rocks)) {
            if (rock.stance().placed && now - rock.poseStart() > ROCK_LIFETIME) {
                rock.crumble();
                gone = true;
            }
        }
        if (gone) {
            this.rocks.removeIf(HerculesRockEntity::isRemoved);
            this.lookAgain();
        }
    }

    public boolean active() {
        return this.attack != null || !this.strikes.isEmpty() || this.core.hasCues() || !this.rocks.isEmpty();
    }

    void start(HerculesAttack next) {
        this.boss.getNavigation().stop();
        this.attack = next;
        this.turnSpeed = 0.0F;
        this.terrain.forgetDug();
        this.boss.stay();
        next.begin(this.now());
        if (next.advance(this.now())) {
            this.finish();
        }
    }

    private void finish() {
        this.attack = null;
        this.boss.endAction();
        this.chooser.rest();
    }

    public void cancel() {
        this.attack = null;
        this.strikes.clear();
        this.core.clearCues();
        this.core.clearDrawings();
        this.rocks.forEach(HerculesRockEntity::crumble);
        this.rocks.clear();
        this.terrain.forgetDug();
        this.boss.endAction();
        this.sendMarks();
    }

    private void runStrikes(long now) {
        for (HerculesStrike strike : List.copyOf(this.strikes)) {
            if (this.boss.isDeadOrDying() || this.strikes.isEmpty()) {
                return;
            }
            if (strike.mark.live(now)) {
                for (LivingEntity victim : this.level.getEntitiesOfClass(LivingEntity.class, strike.area(), this.boss::canHarm)) {
                    if (strike.touches(victim)) {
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

    private void hit(HerculesStrike strike, LivingEntity victim) {
        DamageSource source = AntarchyDamageSources.herculesBeetleObliteration(this.level, this.boss);
        if (!victim.hurtServer(this.level, source, this.boss.pierce(victim, source, strike.damage))) {
            return;
        }
        Vec3 away = BossGeometry.awayFrom(strike.mark, victim, LANE_PUSH_FORWARD);
        victim.push(away.x * strike.push, strike.lift, away.z * strike.push);
        EntityMotionSync.mark(victim);
    }

    float slamDamage() {
        return (float) this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * this.stageDamage();
    }

    float runDamage() {
        return (float) AntarchySettings.herculesBeetleChargeDamage() * this.boss.glimmerEchoDamageMultiplier() * this.stageDamage();
    }

    private float stageDamage() {
        return this.boss.stage() >= 3 ? LAST_STAGE_DAMAGE : 1.0F;
    }

    HerculesStrike circle(Vec3 center, double radius, long show, long strike, float damage, double push, @Nullable Runnable onLand) {
        return this.round(center, radius, show, strike, damage, push, true, onLand);
    }

    HerculesStrike unmarked(Vec3 center, double radius, long show, long strike, float damage, double push, @Nullable Runnable onLand) {
        return this.round(center, radius, show, strike, damage, push, false, onLand);
    }

    private HerculesStrike round(Vec3 center, double radius, long show, long strike, float damage, double push, boolean marked, @Nullable Runnable onLand) {
        HerculesStrike made = new HerculesStrike(GroundMark.circle(center, radius, show, strike), damage, push, 0.45D, marked, null);
        this.strikes.add(made);
        this.core.marksChanged();
        if (onLand != null) {
            this.cue(strike, onLand);
        }
        return made;
    }

    HerculesStrike lane(Vec3 from, double angle, double half, double length, long show, long strike, int hold, float damage, Supplier<Vec3> body) {
        GroundMark mark = new GroundMark(GroundMark.Shape.LANE, from.x, from.y, from.z, (float) half, (float) length, (float) angle,
                show, strike, hold, 0.0F, -1);
        HerculesStrike made = new HerculesStrike(mark, damage, 1.1D, 0.5D, false, body);
        this.strikes.add(made);
        this.core.marksChanged();
        return made;
    }

    void draw(GroundMark mark) {
        this.core.draw(mark);
    }

    void cue(long at, Runnable action) {
        this.core.cue(at, action);
    }

    boolean staysFair(GroundMark added) {
        List<GroundMark> before = new ArrayList<>();
        this.strikes.forEach(strike -> before.add(strike.mark));
        return BossFightCore.staysFair(this.level, this::floor, this.boss::canHarm, before, new GroundMark[]{added},
                added.reach(), false, this.now(), -1);
    }

    private void sendMarks() {
        if (!this.core.takeMarksChanged()) {
            return;
        }
        List<GroundMark> marks = new ArrayList<>();
        this.strikes.stream().filter(strike -> strike.marked).forEach(strike -> marks.add(strike.mark));
        marks.addAll(this.core.drawings());
        this.boss.showMarks(marks);
    }

    void face(double angle, float degreesPerTick) {
        this.aimAngle = angle;
        this.turnSpeed = degreesPerTick;
    }

    double facing() {
        return this.boss.facingAngle();
    }

    Vec3 spot() {
        Vec3 at = this.boss.pathEnd();
        return new Vec3(at.x, this.floor().height(at.x, at.z), at.z);
    }

    Vec3 ahead(double distance) {
        Vec3 at = this.boss.position();
        Vec3 there = off(at, this.facing(), distance, 0.0D);
        return this.floor().onGround(there.x, there.z);
    }

    void walk(Vec3 to, long from, long until, MotionPath.Ease ease) {
        Vec3 at = this.boss.position();
        this.boss.follow(HerculesPath.overGround(MotionPath.from(from, new Vec3(at.x, 0.0D, at.z))
                .to(until - from, new Vec3(to.x, 0.0D, to.z), ease).build()));
    }

    Vec3 stepToward(double angle, double wanted) {
        Vec3 from = this.spot();
        if (wanted >= 0.0D) {
            return off(from, angle, this.floor().reach(from, angle, wanted), 0.0D);
        }
        return off(from, angle + Math.PI, this.floor().reach(from, angle + Math.PI, -wanted), 0.0D);
    }

    HerculesRockEntity rock(HerculesRockShape shape, BlockState[] blocks, Vec3 at, double angle) {
        HerculesRockEntity rock = HerculesRockEntity.create(this.level, this.boss, shape, blocks, at, angle);
        this.rocks.add(rock);
        this.level.addFreshEntity(rock);
        return rock;
    }

    void raiseLedge(Vec3 edge, double angle) {
        Vec3 ground = this.floor().onGround(edge.x, edge.z);
        Vec3 middle = off(ground, angle, HerculesRockEntity.LEDGE_DEPTH * 0.5D, 0.0D);
        HerculesRockEntity ledge = this.rock(HerculesRockShape.LEDGE, this.terrain.slice(this.floor().onGround(middle.x, middle.z), angle, 5, 3), ground, angle);
        ledge.lie(ground, angle);
        this.trimOldest(HerculesRockShape.LEDGE);
    }

    void trimOldest(HerculesRockShape shape) {
        List<HerculesRockEntity> standing = this.placed(shape);
        while (standing.size() > MAX_STANDING) {
            standing.removeFirst().crumble();
        }
        this.lookAgain();
    }

    List<HerculesRockEntity> placed(HerculesRockShape shape) {
        List<HerculesRockEntity> found = new ArrayList<>();
        for (HerculesRockEntity rock : this.rocks) {
            if (!rock.isRemoved() && rock.shape() == shape && rock.stance().placed) {
                found.add(rock);
            }
        }
        found.sort(Comparator.comparingLong(HerculesRockEntity::poseStart));
        return found;
    }

    List<LivingEntity> foes() {
        return BossFightCore.foes(this.level, this.boss.position(), FOE_RANGE, this.boss::canHarm, this.boss.getTarget());
    }

    @Nullable
    LivingEntity aim() {
        List<LivingEntity> foes = this.foes();
        if (foes.isEmpty()) {
            return null;
        }
        LivingEntity target = this.boss.getTarget();
        if (target != null && foes.contains(target) && this.random().nextInt(3) != 0) {
            return target;
        }
        return foes.get(this.random().nextInt(foes.size()));
    }

    Vec3 aimSpot() {
        LivingEntity foe = this.aim();
        Vec3 wanted = foe != null ? foe.position() : off(this.boss.position(), this.facing(), 8.0D, 0.0D);
        return this.onFloor(wanted);
    }

    Vec3 targetSpot() {
        LivingEntity target = this.boss.getTarget();
        return target != null && this.boss.canHarm(target) ? this.onFloor(target.position()) : this.aimSpot();
    }

    private Vec3 onFloor(Vec3 wanted) {
        Vec3 open = this.floor().nearestOpen(wanted.x, wanted.z);
        return open == null ? wanted : open;
    }

    Vec3 roomySpot(Vec3 wanted, double radius) {
        Vec3 best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                double distance = Math.hypot(dx, dz);
                double x = wanted.x + dx;
                double z = wanted.z + dz;
                if (distance < bestDistance && this.roomy(x, z, radius)) {
                    bestDistance = distance;
                    best = this.floor().onGround(x, z);
                }
            }
        }
        return best == null ? this.onFloor(wanted) : best;
    }

    private boolean roomy(double x, double z, double radius) {
        if (!this.floor().open(x, z) || this.terrain.headroom(x, z, this.floor().height(x, z), 4.0D) < 4.0D) {
            return false;
        }
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4.0D;
            if (!this.floor().open(x + Math.sin(angle) * radius, z + Math.cos(angle) * radius)) {
                return false;
            }
        }
        return true;
    }

    void closingRing(Vec3 center, long show) {
        double turn = this.random().nextDouble() * Math.PI * 2.0D;
        this.ring(center, turn, OUTER_RING, 9, show, show + RING_TELL);
        this.ring(center, turn + Math.PI / 5.0D, INNER_RING, 5, show + RING_STEP, show + RING_STEP + RING_TELL);
        this.ring(center, turn, 0.0D, 1, show + RING_STEP * 2, show + RING_STEP * 2 + RING_TELL);
    }

    private void ring(Vec3 center, double turn, double radius, int count, long show, long strike) {
        this.cue(strike, () -> this.boss.soundAt(center, BlockSounds.vanilla("block.rooted_dirt.break"), 2.2F, 0.6F));
        for (int i = 0; i < count; i++) {
            Vec3 wanted = off(center, turn + i * Math.PI * 2.0D / count, radius, 0.0D);
            if (!this.floor().open(wanted.x, wanted.z)) {
                continue;
            }
            Vec3 spot = this.floor().onGround(wanted.x, wanted.z);
            double size = radius == 0.0D ? RING_PIECE + 0.4D : RING_PIECE;
            if (!this.staysFair(GroundMark.circle(spot, size, show, strike))) {
                continue;
            }
            this.cue(show, () -> this.effects.dust(spot, size));
            this.unmarked(spot, size, show, strike, this.slamDamage() * 0.5F, 0.7D, () -> {
                this.terrain.shred(spot, size + 0.3D, 3);
                if (radius == 0.0D) {
                    this.effects.burst(spot, 1.4D);
                } else {
                    this.effects.pop(spot);
                }
                this.shake(spot, 0.3F, 5);
            });
        }
        this.cue(strike, this::lookAgain);
    }

    public void jab(LivingEntity target, int lead) {
        double ground = GroundSurface.height(this.level, target.getBlockX(), target.getBlockZ(), target.getY());
        Vec3 spot = new Vec3(target.getX(), Double.isNaN(ground) ? target.getY() : ground, target.getZ());
        this.unmarked(spot, JAB_RADIUS, this.now(), this.now() + lead, this.slamDamage() * 0.7F, 0.9D, () -> {
            this.effects.burst(spot, 1.0D);
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_ATTACK.get(), 1.2F, 1.1F);
        });
    }

    public void thud() {
        Vec3 at = this.boss.position();
        this.effects.burst(at, 2.8D);
        this.shake(at, 1.0F, 16);
    }

    void shake(Vec3 at, float strength, int ticks) {
        this.boss.shake(at, strength, ticks);
    }
}
