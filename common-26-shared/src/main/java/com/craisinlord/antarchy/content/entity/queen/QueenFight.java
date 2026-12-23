package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.EscapePlanner;
import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.antarchy.content.entity.royal.RoyalBlackHoleEntity;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.slab.TurningSlabEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class QueenFight implements QueenCagePlates.Listener {
    public static final double TICKS = 20.0D;
    static final int REACTION_TICKS = 10;
    static final int WARNING_GAP_TICKS = 8;
    private static final int STOMP_GRACE_TICKS = 30;
    private static final double[] SPEEDS = {1.1D, 1.18D, 1.28D};
    private static final double SLOWED_PACE = 0.45D;
    private static final double HASTED_PACE = 1.5D;
    private static final int SKIPPED_TICKS_LIMIT = 10;
    private static final double FOE_RANGE = 64.0D;
    private static final double RESCAN_DISTANCE = 18.0D;
    private static final double FLOOR_LEAD = 16.0D;
    private static final double FLOOR_DRIFT = 24.0D;
    private static final int FLOOR_RESCAN_COOLDOWN_TICKS = 40;
    private static final int MANTICORE_COUNT_TICKS = 20;
    private static final int LEFTOVER_PRUNE_TICKS = 20;
    private static final float HIT_SCALE = 1.4F;
    private static final double PLATE_REACH = 5.0D;
    private static final double DOOR_REACH = 1.9D;
    private static final double DOOR_RISE = 1.8D;
    private static final int DOOR_REST_TICKS = 40;
    private static final int BURN_TICKS = 100;
    private static final int BURN_CATCHES_TICKS = 12;
    private static final int BURN_EVERY_TICKS = 10;
    private static final int MOST_BURNING = 2;
    private static final int BURNING_STAGE = 2;
    private static final double FLAME_HEIGHT = 1.0D;
    private static final double WAVE_MATTERS = 28.0D;
    private static final double OPEN_WAVE_SLACK = 4.0D;
    private static final double FLOOR_RISE = 1.0D;
    private static final double TUNED_SCALE = 0.7D;
    private static final double ROOM_FOR_HEADS = 23.0D;
    private static final double COLLAPSED = 0.5D;
    private static final double COLLAPSED_AHEAD = 14.7D;
    private static final double COLLAPSED_SIDE_UP = 3.3D;
    private static final double COLLAPSED_OUT = 2.6D;
    private static final float SLOWED_HEAD_RADIUS = 8.0F;
    private static final double SLOWED_HEAD_MIDDLE = 4.0D;
    private static final int SLOWED_HEAD_RISE = 12;
    private static final int SLOWED_HEAD_HANGS = 22;
    private static final double HEAD_DOOR_HEIGHT = 17.0D;
    private static final int HEAD_DOOR_WAIT = 12;

    private final QueenEntity boss;
    private final ServerLevel level;
    private final QueenEffects effects;
    private final QueenChooser chooser;
    private final QueenStride stride;
    private final QueenHabits habits;
    private final QueenDefeat defeat;
    private final List<QueenAttack> running = new ArrayList<>();
    private final List<QueenStrike> strikes = new ArrayList<>();
    private final List<Leftover> leftovers = new ArrayList<>();
    private final List<SeveredHead> severed = new ArrayList<>();
    private final Map<UUID, Long> stompedUntil = new HashMap<>();
    private final List<QueenTearEntity> ring = new ArrayList<>();
    private final List<WayBack> wayBacks = new ArrayList<>();
    private final List<Timed> timed = new ArrayList<>();
    private final FightFloor[] floors = new FightFloor[2];
    private final Vec3[] scanned = new Vec3[2];
    private final long[] scannedAt = {Long.MIN_VALUE / 2, Long.MIN_VALUE / 2};
    private final List<Door> doors = new ArrayList<>();
    private final List<Fire> fires = new ArrayList<>();
    @Nullable
    private QueenCageLayout cage;
    private long cageFrom = Long.MIN_VALUE / 2;
    @Nullable
    private QueenCageLayout foughtIn;
    private long steadyFrom;
    private final QueenMarksEntity[] faceMarks = new QueenMarksEntity[2];
    private int manticores;
    private long manticoresCountedAt = Long.MIN_VALUE / 2;
    private long lastTick;
    private long lastWarning = Long.MIN_VALUE / 2;
    private long slowedUntil;
    private long wavesUntil;
    private final double[] scannedY = new double[2];
    @Nullable
    private FrozenMoment frozen;
    private boolean marksChanged;

    public QueenFight(QueenEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
        this.effects = new QueenEffects(this);
        this.chooser = new QueenChooser(this);
        this.stride = new QueenStride(this);
        this.habits = new QueenHabits(this);
        this.defeat = new QueenDefeat(this);
    }

    public QueenChooser chooser() {
        return this.chooser;
    }

    public QueenDefeat defeat() {
        return this.defeat;
    }

    QueenEntity boss() {
        return this.boss;
    }

    QueenEffects effects() {
        return this.effects;
    }

    QueenHabits habits() {
        return this.habits;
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

    public double speed() {
        double base = SPEEDS[Math.clamp(this.boss.stage(), 1, SPEEDS.length) - 1];
        if (this.boss.hasted()) {
            base *= HASTED_PACE;
        }
        return this.slowed() ? base * SLOWED_PACE : base;
    }

    boolean slowed() {
        return this.now() < this.slowedUntil;
    }

    void slow(int ticks) {
        this.slowedUntil = Math.max(this.slowedUntil, this.now() + ticks);
    }

    double up() {
        return this.boss.upsideDown() ? -1.0D : 1.0D;
    }

    @Nullable
    QueenCageLayout cage() {
        long now = this.now();
        if (now != this.cageFrom) {
            this.cageFrom = now;
            this.cage = this.boss.cage();
        }
        return this.cage;
    }

    @Nullable
    QueenCagePlates plates() {
        QueenCageLayout cage = this.cage();
        return cage == null ? null : QueenCagePlates.of(this.level, cage);
    }

    Vec3 inside(Vec3 at) {
        QueenCageLayout cage = this.cage();
        return cage == null ? at : cage.standingInside(at);
    }

    Vec3 awayFromWall(Vec3 at) {
        QueenCageLayout cage = this.cage();
        if (cage == null) {
            return at;
        }
        Vec3 out = new Vec3(at.x - cage.centerX(), 0.0D, at.z - cage.centerZ());
        double far = out.length();
        return far <= ROOM_FOR_HEADS ? at : at.subtract(out.scale(1.0D - ROOM_FOR_HEADS / far));
    }

    double roomy() {
        return this.cage() == null ? this.boss.cageScale() / TUNED_SCALE : 1.0D;
    }

    double upOf(LivingEntity entity) {
        return this.cage() == null ? this.up() : GravityApi.isGravityInverted(entity) ? -1.0D : 1.0D;
    }

    double upAt(Vec3 at) {
        return this.cage() == null ? this.up() : at.y >= 0.0D ? 1.0D : -1.0D;
    }

    int plateUnder(LivingEntity entity) {
        QueenCageLayout cage = this.cage();
        return cage == null || Math.abs(entity.getY()) > PLATE_REACH ? -1 : cage.plateIndex(entity.getBlockX(), entity.getBlockZ());
    }

    int herPlate() {
        QueenCageLayout cage = this.cage();
        return cage == null ? -1 : cage.plateNear(this.boss.getX(), this.boss.getZ());
    }

    Vec3 crack(Vec3 at) {
        QueenCageLayout cage = this.cage();
        return cage == null ? at : cage.crackNear(new Vec3(at.x, 0.0D, at.z));
    }

    @Nullable
    Vec3 crackBetween(Vec3 from, Vec3 to, double share) {
        return this.cage() == null || this.upAt(from) == this.upAt(to) ? null : this.crack(from.lerp(to, 0.5D + share * 0.5D));
    }

    MotionPath.Builder route(long start, Vec3 from, double ticks, Vec3 to, MotionPath.Ease ease) {
        MotionPath.Builder path = MotionPath.from(start, from);
        Vec3 crack = this.crackBetween(from, to, 0.5D);
        if (crack != null) {
            path.to(ticks * 0.6D, crack, MotionPath.Ease.LINEAR);
        }
        return path.to(ticks, to, ease);
    }

    void turnUnder(Vec3 at, long tick) {
        QueenCagePlates plates = this.plates();
        if (plates == null) {
            return;
        }
        int plate = plates.cage().plateIndex(Mth.floor(at.x), Mth.floor(at.z));
        if (plate != this.herPlate()) {
            plates.warnTurn(plate, tick);
        }
    }

    FightFloor floor() {
        return this.floor(this.up());
    }

    FightFloor floor(double side) {
        int slot = side < 0.0D ? 0 : 1;
        Vec3 bossAt = this.boss.position();
        Vec3 center = bossAt;
        LivingEntity target = this.target();
        if (target != null) {
            Vec3 lead = new Vec3(target.getX() - bossAt.x, 0.0D, target.getZ() - bossAt.z).scale(0.5D);
            if (lead.horizontalDistance() > FLOOR_LEAD) {
                lead = lead.normalize().scale(FLOOR_LEAD);
            }
            center = bossAt.add(lead);
        }
        long now = this.now();
        FightFloor floor = this.floors[slot];
        Vec3 scanned = this.scanned[slot];
        boolean rescan = floor == null || scanned == null || now >= this.steadyFrom && (this.scannedAt[slot] < this.steadyFrom
                || scanned.subtract(bossAt).horizontalDistance() > FLOOR_DRIFT
                || this.cage() == null && Math.abs(this.scannedY[slot] - this.boss.standingY()) > FLOOR_RISE && now - this.scannedAt[slot] >= FLOOR_RESCAN_COOLDOWN_TICKS
                || scanned.subtract(center).horizontalDistance() > RESCAN_DISTANCE && now - this.scannedAt[slot] >= FLOOR_RESCAN_COOLDOWN_TICKS);
        if (rescan) {
            this.scanned[slot] = center;
            this.scannedAt[slot] = now;
            this.scannedY[slot] = this.boss.standingY();
            Vec3 footing = this.cage() == null ? this.boss.footing(center) : new Vec3(center.x, side, center.z);
            this.floors[slot] = FightFloor.scan(this.level, footing, side < 0.0D);
        }
        return this.floors[slot];
    }

    int manticores() {
        long now = this.now();
        if (now - this.manticoresCountedAt >= MANTICORE_COUNT_TICKS) {
            this.manticores = ManticoreEntity.countSummonedBy(this.level, this.boss.getUUID());
            this.manticoresCountedAt = now;
        }
        return this.manticores;
    }

    int manticoreRoom() {
        return Math.min(this.boss.manticoreCap(), this.boss.stage() + 1) - this.manticores();
    }

    void recountManticores() {
        this.manticoresCountedAt = Long.MIN_VALUE / 2;
    }

    Vec3 ground(Vec3 at) {
        return this.ground(at, this.up());
    }

    Vec3 ground(Vec3 at, double side) {
        QueenCageLayout cage = this.cage();
        if (cage != null && (side != this.up() || cage.onGrid(Mth.floor(at.x), Mth.floor(at.z)))) {
            return new Vec3(at.x, side, at.z);
        }
        if (cage == null) {
            double near = GroundSurface.height(this.level, Mth.floor(at.x), Mth.floor(at.z), at.y, side < 0.0D);
            if (!Double.isNaN(near)) {
                return new Vec3(at.x, near, at.z);
            }
            if (!this.level.getFluidState(BlockPos.containing(at)).isEmpty()) {
                return at;
            }
        }
        FightFloor floor = this.floor(side);
        return floor.open(at.x, at.z) ? floor.onGround(at.x, at.z) : this.boss.footing(at);
    }

    Vec3 landing(Vec3 at) {
        Vec3 open = this.floor().nearestOpen(at.x, at.z);
        return open == null ? this.ground(at) : open;
    }

    boolean onFloor(Vec3 at) {
        return this.onFloor(at, this.up());
    }

    boolean onFloor(Vec3 at, double side) {
        return this.floor(side).open(at.x, at.z);
    }

    Vec3 forward() {
        return this.boss.facing();
    }

    Vec3 right() {
        Vec3 forward = this.forward();
        return new Vec3(-forward.z, 0.0D, forward.x).scale(this.up());
    }

    Vec3 body(double ahead, double up, double out) {
        return this.place(QueenPose.lean(this.boss, new Vec3(out, up, ahead), this.now()));
    }

    private Vec3 place(Vec3 local) {
        local = local.scale(this.boss.cageScale());
        return this.boss.position().add(this.forward().scale(local.z)).add(this.right().scale(local.x)).add(0.0D, local.y * this.up(), 0.0D);
    }

    Vec3 mouth(QueenHead head) {
        return this.place(QueenPose.mouth(this.boss, head, this.now()));
    }

    Vec3 throat(QueenHead head) {
        return this.place(QueenPose.throat(this.boss, head, this.now()));
    }

    Vec3 lookOf(QueenHead head) {
        return QueenPose.turned(this.boss, head, this.now()) ? this.direction(QueenPose.headWay(this.boss, head, this.now())) : this.boss.facing();
    }

    Vec3 direction(Vec3 local) {
        return this.forward().scale(local.z).add(this.right().scale(local.x)).add(0.0D, local.y * this.up(), 0.0D);
    }

    Vec3 local(Vec3 world) {
        Vec3 away = world.subtract(this.boss.position()).scale(1.0D / this.boss.cageScale());
        return new Vec3(away.dot(this.right()), away.y * this.up(), away.dot(this.forward()));
    }

    Vec3 neck(QueenHead head) {
        return this.body(head.neckAhead(), head.neckUp(), head.neckOut());
    }

    void face(Vec3 at) {
        this.boss.turnTo(angleTo(this.boss.position(), at), 360.0F);
    }

    static double angleTo(Vec3 from, Vec3 to) {
        return Math.atan2(to.x - from.x, to.z - from.z);
    }

    static Vec3 heading(double angle) {
        return new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
    }

    static Vec3 flat(Vec3 from, Vec3 to) {
        Vec3 difference = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        return difference.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : difference.normalize();
    }

    @Nullable
    LivingEntity target() {
        LivingEntity target = this.boss.getTarget();
        return target != null && this.boss.canTargetEntity(target) ? target : null;
    }

    List<LivingEntity> foes() {
        List<LivingEntity> foes = new ArrayList<>();
        for (Player player : this.level.players()) {
            if (this.boss.canTargetEntity(player) && player.distanceToSqr(this.boss) < FOE_RANGE * FOE_RANGE
                    && (this.cage() != null || this.boss.withinLeash(player))) {
                foes.add(player);
            }
        }
        LivingEntity target = this.target();
        if (target != null && !foes.contains(target)) {
            foes.add(target);
        }
        return foes;
    }

    public boolean busy() {
        return !this.running.isEmpty();
    }

    public boolean busy(QueenTrack track) {
        for (QueenAttack attack : this.running) {
            if (attack.uses(track)) {
                return true;
            }
        }
        return false;
    }

    List<QueenAttack> running() {
        return this.running;
    }

    boolean canWarnAt(long tick) {
        return Math.abs(tick - this.lastWarning) >= WARNING_GAP_TICKS && (this.cage() == null
                || this.strikes.stream().noneMatch(strike -> strike.isShown() && !strike.mark.expired(this.now())
                        && Math.abs(tick - strike.mark.show()) < WARNING_GAP_TICKS));
    }

    boolean waving() {
        return this.now() < this.wavesUntil;
    }

    void wave(Vec3 center, double reach, double speedPerTick) {
        long now = this.now();
        this.roll(center, now, now + Mth.ceil(Math.min(reach, WAVE_MATTERS) / speedPerTick), side -> QueenWaves.out(side, reach, now, speedPerTick));
    }

    void closingWave(Vec3 center, double speedPerTick) {
        long now = this.now();
        this.roll(center, now, now + Mth.ceil(QueenWaves.WALL / speedPerTick), side -> QueenWaves.in(side, now, speedPerTick));
    }

    private void roll(Vec3 center, long now, long until, Function<Vec3, GroundMark> ring) {
        this.wavesUntil = Math.max(this.wavesUntil, until);
        boolean caged = this.cage() != null;
        double side = this.up();
        QueenStrike strike = new QueenStrike(ring.apply(caged ? new Vec3(center.x, side, center.z) : center), side, QueenHit.WAVE, null).wave(caged ? 0.0D : OPEN_WAVE_SLACK);
        this.strike(caged ? strike : strike.shown());
        this.effects.sound(SoundEvents.WARDEN_SONIC_BOOM, center, 4.0F, 0.5F);
    }

    void burn(Vec3 at, double side) {
        QueenCagePlates plates = this.plates();
        int plate = plates == null || this.boss.stage() < BURNING_STAGE ? -1 : plates.cage().plateIndex(Mth.floor(at.x), Mth.floor(at.z));
        if (plate < 0 || !plates.free(plate) || plates.has(plate, QueenCagePlates.Rune.HEAVY)) {
            return;
        }
        this.fires.removeIf(fire -> fire.plate() == plate && fire.side() == side);
        while (this.fires.size() >= MOST_BURNING) {
            this.fires.removeFirst();
        }
        this.fires.add(new Fire(plate, side, this.now(), this.now() + BURN_TICKS));
        this.marksChanged = true;
        this.effects.sound(SoundEvents.FIRECHARGE_USE, at, 2.5F, 0.6F);
    }

    boolean burning(int plate, double side) {
        return this.fires.stream().anyMatch(fire -> fire.plate() == plate && fire.side() == side);
    }

    private void tickFires(long now) {
        QueenCagePlates plates = this.plates();
        if (this.fires.isEmpty()) {
            return;
        }
        if (this.fires.removeIf(fire -> now >= fire.until() || plates == null || plates.broken(fire.plate()) || plates.moving(fire.plate()))) {
            this.marksChanged = true;
        }
        if (now % BURN_EVERY_TICKS != 0L) {
            return;
        }
        for (LivingEntity foe : this.foes()) {
            double side = this.upOf(foe);
            int plate = this.plateUnder(foe);
            for (Fire fire : List.copyOf(this.fires)) {
                if (fire.plate() == plate && fire.side() == side && now >= fire.from() + BURN_CATCHES_TICKS && (foe.getY() - side) * side < FLAME_HEIGHT) {
                    this.hurt(foe, QueenHit.FLAME, Vec3.ZERO);
                }
            }
        }
    }

    public void tick() {
        long now = this.now();
        if (this.lastTick != 0L && now - this.lastTick > SKIPPED_TICKS_LIMIT) {
            this.cancel();
        }
        this.lastTick = now;
        QueenCageLayout left = this.foughtIn;
        if (!Objects.equals(left, this.cage())) {
            this.foughtIn = this.cage();
            if (this.busy()) {
                this.cancel();
            }
            if (left != null) {
                this.abandon(left);
            }
        }
        this.tickCage(now);
        this.habits.tick();
        for (QueenAttack attack : List.copyOf(this.running)) {
            if (this.running.contains(attack) && attack.advance(now) && this.running.remove(attack)) {
                attack.end();
                this.chooser.finished(attack);
            }
        }
        this.severed.removeIf(head -> head.tick(now));
        if (!this.busy(QueenTrack.BODY) && !this.boss.gliding() && !this.severing()) {
            this.stride.tick(now);
        }
        this.tickWayBacks(now);
        this.timed.removeIf(entry -> {
            if (now < entry.at() && !entry.entity().isRemoved()) {
                return false;
            }
            retire(entry.entity());
            return true;
        });
        if (now % LEFTOVER_PRUNE_TICKS == 0L) {
            this.leftovers.removeIf(leftover -> leftover.entity().isRemoved());
        }
        if (!this.boss.gliding() && !this.severing()) {
            this.chooser.tick(now);
        }
        this.runStrikes(now);
        this.tickFires(now);
        this.sendMarks();
    }

    private void abandon(QueenCageLayout left) {
        this.closeDoors();
        QueenCagePlates plates = QueenCagePlates.of(this.level, left);
        plates.settleAll();
        plates.listen(null);
    }

    void start(QueenAttack attack) {
        if (attack.uses(QueenTrack.BODY)) {
            this.stride.halt();
        }
        attack.begin(this.now());
        this.running.add(attack);
        if (attack.dangerous()) {
            this.lastWarning = attack.firstWarning();
        }
    }

    public void cancel() {
        this.endSevering();
        for (QueenAttack attack : this.running) {
            attack.end();
        }
        this.running.clear();
        this.wayBacks.clear();
        this.wavesUntil = 0L;
        this.marksChanged |= !this.fires.isEmpty();
        this.fires.clear();
        this.closeDoors();
        QueenCagePlates plates = this.plates();
        if (plates != null) {
            plates.settleAll();
        }
        for (int face = 0; face < this.faceMarks.length; face++) {
            this.clearFaceMarks(face);
        }
        this.stride.halt();
        if (!this.strikes.isEmpty()) {
            this.strikes.clear();
            this.marksChanged = true;
        }
        this.sendMarks();
    }

    void cancel(Predicate<QueenAttack> which) {
        for (QueenAttack attack : List.copyOf(this.running)) {
            if (which.test(attack)) {
                this.running.remove(attack);
                attack.end();
            }
        }
    }

    void cancelInterruptible() {
        this.cancel(QueenAttack::interruptible);
    }

    void leave(Entity entity, @Nullable QueenHead.Law law) {
        this.leftovers.add(new Leftover(this.orient(entity), law));
    }

    void hold(RoyalBlackHoleEntity hole) {
        this.level.addFreshEntity(hole);
        this.leave(hole, QueenHead.Law.GRAVITY);
    }

    boolean holding() {
        return this.leftovers.stream().anyMatch(leftover -> leftover.entity() instanceof RoyalBlackHoleEntity && !leftover.entity().isRemoved());
    }

    public void clearLeftovers() {
        for (Leftover leftover : this.leftovers) {
            retire(leftover.entity());
        }
        this.leftovers.clear();
        this.ring.clear();
    }

    public void releaseLaws() {
        this.leftovers.removeIf(leftover -> {
            if (leftover.law() == null) {
                return false;
            }
            retire(leftover.entity());
            return true;
        });
    }

    void retireLater(Entity entity, int ticks) {
        this.timed.add(new Timed(entity, this.now() + ticks));
    }

    void watchWayBack(QueenTearEntity tear, QueenHead head, long until) {
        this.wayBacks.add(new WayBack(tear, head, until));
        if (!this.ring.contains(tear)) {
            this.leave(tear, QueenHead.Law.SPACE);
        }
    }

    private void tickWayBacks(long now) {
        this.wayBacks.removeIf(wayBack -> {
            QueenTearEntity tear = wayBack.tear();
            if (tear.isRemoved() || tear.shutting() || this.boss.broken(wayBack.head())) {
                return true;
            }
            if (now >= wayBack.until()) {
                if (!this.ring.contains(tear)) {
                    tear.shut();
                }
                return true;
            }
            FoldedBeam.stepThrough(this, tear, wayBack.head());
            return tear.shutting();
        });
    }

    List<QueenTearEntity> ring() {
        this.ring.removeIf(tear -> tear.isRemoved() || tear.shutting());
        return this.ring;
    }

    void addToRing(QueenTearEntity tear) {
        this.ring.add(tear);
        this.leave(tear, QueenHead.Law.SPACE);
    }

    static void retire(Entity entity) {
        if (entity.isRemoved()) {
            return;
        }
        if (entity instanceof QueenHeadEntity head) {
            head.vanish();
        } else if (entity instanceof QueenTearEntity tear) {
            tear.shut();
        } else if (entity instanceof QueenShellEntity shell) {
            shell.pop();
        } else if (entity instanceof RoyalBlackHoleEntity hole) {
            hole.dismiss();
        } else {
            entity.discard();
        }
    }

    <T extends Entity> T orient(T entity) {
        boolean upsideDown = this.upAt(entity.position()) < 0.0D;
        if (entity instanceof QueenTearEntity tear) {
            tear.setUpsideDown(upsideDown);
        } else if (entity instanceof QueenJawsEntity jaws) {
            jaws.setUpsideDown(upsideDown);
        } else if (entity instanceof QueenShellEntity shell) {
            shell.setUpsideDown(upsideDown);
        }
        GlimmerEchoes.markSummon(this.boss, entity);
        return entity;
    }

    void freeze(@Nullable FrozenMoment moment) {
        this.frozen = moment;
    }

    public void thaw() {
        if (this.frozen != null) {
            this.frozen.thaw();
        }
    }

    public boolean storesHits() {
        return this.frozen != null && this.frozen.storing();
    }

    public void storeHit(DamageSource source, float amount) {
        if (this.frozen != null) {
            this.frozen.store(source, amount);
        }
    }

    public void breakHead(QueenHead head) {
        QueenHead.Law law = head.law();
        this.cancel(attack -> attack.uses(QueenTrack.of(head)) || attack.law() == law);
        this.leftovers.removeIf(leftover -> {
            if (leftover.law() != law) {
                return false;
            }
            retire(leftover.entity());
            return true;
        });
        if (head == QueenHead.CENTER) {
            return;
        }
        this.cancelInterruptible();
        this.stride.halt();
        this.boss.breakHead(head);
        this.boss.holdOn(head);
        this.severed.add(new SeveredHead(this, head));
    }

    boolean severing() {
        return !this.severed.isEmpty();
    }

    Vec3 neckNow(QueenHead head) {
        QueenMove move = this.boss.move(QueenTrack.BODY);
        double played = this.boss.moveTime(QueenTrack.BODY, this.now());
        if (move == QueenMove.FALL && move.playing(played) && played >= COLLAPSED) {
            return this.body(COLLAPSED_AHEAD, COLLAPSED_SIDE_UP, COLLAPSED_OUT * head.side());
        }
        return this.neck(head);
    }

    void sever(QueenHead head) {
        this.boss.breakHead(head);
        this.boss.letGo(head);
        boolean under = this.boss.upsideDown();
        Vec3 neck = this.neckNow(head);
        Vec3 rest = HeadRest.near(this.level, this.ground(this.mouth(head).lerp(neck, 0.35D).add(this.right().scale(head.side() * 3.0D))), under);
        float yaw = this.boss.worldYaw() + (float) head.side() * 25.0F;
        QueenHeadEntity piece;
        if (head.law() == QueenHead.Law.TIME) {
            Vec3 top = this.open(neck, neck.add(this.right().scale(head.side() * 4.0D)).add(this.forward().scale(3.0D)).add(0.0D, 6.0D * this.up(), 0.0D));
            QueenShellEntity slow = QueenShellEntity.spawn(this.level, QueenShellEntity.Kind.SLOW, top.add(0.0D, SLOWED_HEAD_MIDDLE * this.up(), 0.0D), SLOWED_HEAD_RADIUS, null);
            this.leave(slow, null);
            this.retireLater(slow, SLOWED_HEAD_RISE + SLOWED_HEAD_HANGS);
            this.effects.sound(SoundEvents.BEACON_DEACTIVATE, top, 4.0F, 0.5F);
            piece = QueenHeadEntity.fall(this.level, this.boss, head, neck, top, rest, yaw, SLOWED_HEAD_RISE, SLOWED_HEAD_HANGS, 0);
        } else {
            Vec3 above = this.open(rest.add(0.0D, 2.0D * this.up(), 0.0D), rest.add(0.0D, HEAD_DOOR_HEIGHT * this.up(), 0.0D));
            QueenTearEntity door = QueenTearEntity.open(this.level, above, QueenFight.angleTo(neck, rest), QueenTearEntity.Size.DOOR, HEAD_DOOR_WAIT + 12);
            this.leave(door, null);
            piece = QueenHeadEntity.fall(this.level, this.boss, head, above, above, rest, yaw, 0, 0, HEAD_DOOR_WAIT);
        }
        this.leave(piece, null);
        this.effects.smoke(neck);
        this.effects.burst(neck, 5.0D);
        this.effects.sound(AntarchySoundEvents.QUEEN_HURT.get(), neck, 5.0F, 0.5F);
        this.effects.sound(SoundEvents.GENERIC_EXPLODE.value(), neck, 4.0F, 0.5F);
        this.effects.shake(1.3F, 18);
    }

    private Vec3 open(Vec3 from, Vec3 to) {
        Vec3 hit = this.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.boss)).getLocation();
        double way = hit.distanceTo(from);
        return way >= to.distanceTo(from) - 0.01D ? to : from.lerp(hit, Math.max(0.0D, way - 2.0D) / Math.max(way, 0.01D));
    }

    private void endSevering() {
        for (SeveredHead ending : List.copyOf(this.severed)) {
            ending.finish();
        }
        this.severed.clear();
    }

    private void showFaceMarks(QueenCageLayout cage, int face, List<GroundMark> marks, List<GroundMark> drawn) {
        if (marks.isEmpty() && drawn.isEmpty()) {
            this.clearFaceMarks(face);
            return;
        }
        boolean underside = face == 0;
        if (this.faceMarks[face] == null || this.faceMarks[face].isRemoved()) {
            this.faceMarks[face] = QueenMarksEntity.place(this.level,
                    new Vec3(cage.centerX() + 0.5D, underside ? -1.0D : 1.0D, cage.centerZ() + 0.5D), underside);
        }
        this.faceMarks[face].show(marks, drawn);
    }

    private void clearFaceMarks(int face) {
        if (this.faceMarks[face] != null) {
            this.faceMarks[face].discard();
            this.faceMarks[face] = null;
        }
    }

    public void redrawMarks() {
        this.marksChanged = true;
    }

    private void tickCage(long now) {
        QueenCagePlates plates = this.plates();
        if (plates == null) {
            return;
        }
        plates.listen(this);
        if (plates.moving()) {
            this.steadyFrom = now + 1L;
        }
        this.doors.removeIf(door -> {
            if (door.near().isRemoved() || door.near().shutting() || door.far().isRemoved() || door.far().shutting()) {
                door.near().shut();
                door.far().shut();
                return true;
            }
            for (Player player : this.level.players()) {
                if (!this.boss.canTargetEntity(player) || player.isPassenger() || now < this.boss.doorReady(player)) {
                    continue;
                }
                QueenTearEntity into = enters(player, door.near()) ? door.far() : enters(player, door.far()) ? door.near() : null;
                if (into != null) {
                    this.step(player, into, now);
                }
            }
            return false;
        });
    }

    private static boolean enters(Player player, QueenTearEntity tear) {
        return player.getBoundingBox().getCenter().distanceTo(tear.center()) < DOOR_REACH;
    }

    private void step(Player player, QueenTearEntity into, long now) {
        Vec3 out = into.center().subtract(0.0D, DOOR_RISE * this.upAt(into.center()), 0.0D);
        QueenCagePlates.putOnSide(player, this.upAt(out) < 0.0D);
        player.teleportTo(out.x, out.y, out.z);
        this.boss.holdDoor(player, now + DOOR_REST_TICKS);
        this.effects.sound(AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get(), out, 2.0F, 1.0F);
    }

    void leap(Vec3 from, Vec3 toward, @Nullable LivingEntity target) {
        ManticoreEntity manticore = AntarchyObjects.MANTICORE.get().create(this.level, EntitySpawnReason.MOB_SUMMONED);
        if (manticore == null) {
            return;
        }
        boolean under = this.upAt(from) < 0.0D;
        Vec3 at = from.add(toward.scale(1.5D));
        manticore.snapTo(at.x, at.y, at.z, (float) -Math.toDegrees(angleTo(Vec3.ZERO, toward)), 0.0F);
        if (under) {
            QueenEntity.hangFromCeiling(manticore);
        }
        manticore.finalizeSpawn(this.level, this.level.getCurrentDifficultyAt(BlockPos.containing(at)), EntitySpawnReason.MOB_SUMMONED, null);
        manticore.markQueenSummoned(this.boss.getUUID());
        GlimmerEchoes.markSummon(this.boss, manticore);
        if (target != null && target.isAlive()) {
            manticore.setTarget(target);
        }
        GravityApi.setWorldVelocity(manticore, toward.scale(0.7D).add(0.0D, under ? -0.25D : 0.25D, 0.0D));
        this.level.addFreshEntity(manticore);
        this.recountManticores();
    }

    void openDoors(int plate, QueenTearEntity near, QueenTearEntity far) {
        this.openDoors(plate, plate, near, far);
    }

    void openDoors(int entrancePlate, int exitPlate, QueenTearEntity near, QueenTearEntity far) {
        this.leave(near, QueenHead.Law.SPACE);
        this.leave(far, QueenHead.Law.SPACE);
        this.doors.add(new Door(entrancePlate, exitPlate, near, far));
    }

    private void closeDoors() {
        for (Door door : this.doors) {
            door.near().shut();
            door.far().shut();
        }
        this.doors.clear();
    }

    @Override
    public void turned(int plate) {
        this.clearTile(plate);
    }

    @Override
    public void broke(int plate) {
        this.clearTile(plate);
    }

    private void clearTile(int plate) {
        this.marksChanged |= this.fires.removeIf(fire -> fire.plate() == plate);
        for (Door door : this.doors) {
            if (door.entrancePlate() == plate || door.exitPlate() == plate) {
                door.near().shut();
                door.far().shut();
            }
        }
    }

    private record Door(int entrancePlate, int exitPlate, QueenTearEntity near, QueenTearEntity far) {
    }

    private record Fire(int plate, double side, long from, long until) {
    }

    private record Leftover(Entity entity, @Nullable QueenHead.Law law) {
    }

    private record Timed(Entity entity, long at) {
    }

    private record WayBack(QueenTearEntity tear, QueenHead head, long until) {
    }

    void strike(QueenStrike strike) {
        this.strikes.add(strike);
        this.marksChanged = true;
    }

    void withdrawLive(Predicate<QueenStrike> which) {
        if (this.strikes.removeIf(which)) {
            this.marksChanged = true;
        }
    }

    boolean staysFair(List<GroundMark> adding, double attackSide) {
        long now = this.now();
        for (LivingEntity foe : this.foes()) {
            if (!(foe instanceof Player)) {
                continue;
            }
            double side = this.upOf(foe);
            if (attackSide != side) {
                continue;
            }
            List<GroundMark> known = this.strikes.stream().filter(strike -> strike.side() == side && !strike.mark.expired(now))
                    .map(strike -> strike.mark).toList();
            List<GroundMark> after = new ArrayList<>(known);
            after.addAll(adding);
            if (!EscapePlanner.staysFair(this.floor(side), known, after, foe.getX(), foe.getZ(), now, REACTION_TICKS)) {
                return false;
            }
        }
        return true;
    }

    private void runStrikes(long now) {
        List<QueenStrike> due = List.copyOf(this.strikes);
        for (int i = due.size() - 1; i >= 0; i--) {
            QueenStrike strike = due.get(i);
            if (!this.strikes.contains(strike)) {
                continue;
            }
            strike.land(now);
            if (strike.hit != null && strike.mark.live(now)) {
                for (LivingEntity victim : this.level.getEntitiesOfClass(LivingEntity.class, strike.area(), victim -> this.canHit(strike, victim))) {
                    if (this.strikes.contains(strike) && strike.touches(victim, now)) {
                        strike.remember(victim);
                        this.hit(strike, victim);
                    }
                }
            }
            if (strike.hit != null && now == strike.mark.strike()) {
                this.habits.landed(strike);
            }
            if (strike.mark.expired(now) && this.strikes.remove(strike) && (strike.isShown() || strike.isWave())) {
                this.marksChanged = true;
            }
        }
    }

    private boolean canHit(QueenStrike strike, LivingEntity entity) {
        if (!this.boss.canTargetEntity(entity)) {
            return false;
        }
        QueenCagePlates plates = this.plates();
        if (plates == null) {
            return true;
        }
        if (!this.boss.withinLeash(entity) || this.upOf(entity) != strike.side()
                || entity.getVehicle() instanceof TurningSlabEntity) {
            return false;
        }
        int plate = plates.cage().plateIndex(entity.getBlockX(), entity.getBlockZ());
        if (plate >= 0 && (plates.broken(plate) || plates.moving(plate))) {
            return false;
        }
        int floor = GroundSurface.floorBlock(this.level, entity.getBlockX(), entity.getBlockZ(), strike.mark.y(), strike.side() < 0.0D);
        return QueenStrike.onMarkedPlane(strike.mark, floor, strike.side() < 0.0D);
    }

    void hit(QueenStrike strike, LivingEntity victim) {
        if (strike.hit == QueenHit.DROP || strike.hit == QueenHit.WAVE) {
            long now = this.now();
            if (now < this.stompedUntil.getOrDefault(victim.getUUID(), 0L)) {
                return;
            }
            this.stompedUntil.put(victim.getUUID(), now + STOMP_GRACE_TICKS);
        }
        this.hurt(victim, strike.hit, this.awayFrom(strike.mark, victim));
    }

    void hurt(LivingEntity victim, QueenHit hit, Vec3 away) {
        DamageSource source = hit.magic ? this.level.damageSources().indirectMagic(this.boss, this.boss) : this.level.damageSources().mobAttack(this.boss);
        float damage = (float) this.boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * hit.damage * HIT_SCALE * this.boss.glimmerEchoDamageMultiplier();
        if (!victim.hurtServer(this.level, source, BossArmor.soften(this.level, victim, source, damage)) || hit.knockback <= 0.0D) {
            return;
        }
        this.boss.shove(victim, away.scale(hit.knockback), 0.3D);
    }

    private Vec3 awayFrom(GroundMark mark, LivingEntity victim) {
        Vec3 direction;
        if (mark.shape() == GroundMark.Shape.LANE) {
            double sin = Math.sin(mark.angle());
            double cos = Math.cos(mark.angle());
            double across = (victim.getX() - mark.x()) * cos - (victim.getZ() - mark.z()) * sin;
            double side = across < 0.0D ? -1.0D : 1.0D;
            direction = new Vec3(sin * 0.5D + cos * side, 0.0D, cos * 0.5D - sin * side);
        } else {
            direction = new Vec3(victim.getX() - mark.x(), 0.0D, victim.getZ() - mark.z());
        }
        return direction.lengthSqr() < 1.0E-4D ? Vec3.ZERO : direction.normalize();
    }

    private void sendMarks() {
        if (!this.marksChanged) {
            return;
        }
        this.marksChanged = false;
        List<GroundMark> topside = new ArrayList<>();
        List<GroundMark> underside = new ArrayList<>();
        List<GroundMark> drawnTopside = new ArrayList<>();
        List<GroundMark> drawnUnderside = new ArrayList<>();
        for (QueenStrike strike : this.strikes) {
            if (strike.isShown()) {
                (strike.side() < 0.0D ? underside : topside).add(strike.drawn());
            } else if (strike.isWave()) {
                (strike.side() < 0.0D ? drawnUnderside : drawnTopside).add(strike.drawn());
            }
        }
        for (Fire fire : this.fires) {
            Vec3 middle = this.plates().middle(fire.plate());
            (fire.side() < 0.0D ? drawnUnderside : drawnTopside)
                    .add(GroundMark.trap(new Vec3(middle.x, fire.side(), middle.z), QueenCageLayout.PLATE * 0.5D, fire.from(), fire.until()));
        }
        QueenCageLayout cage = this.cage();
        if (cage == null) {
            this.clearFaceMarks(0);
            this.clearFaceMarks(1);
            this.boss.showMarks(this.up() < 0.0D ? underside : topside);
            return;
        }
        this.boss.showMarks(List.of());
        this.showFaceMarks(cage, 0, underside, drawnUnderside);
        this.showFaceMarks(cage, 1, topside, drawnTopside);
    }
}
