package com.craisinlord.antarchy.content.entity.nightmare;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class NightmareFight {
    enum Move { NONE, SNAP, PASSES, ROAR, AMBUSH }

    static final double SNAP_GLOW = 0.58;
    static final double SNAP_SLIDE_FROM = 0.2;
    static final double SNAP_BITE = 0.6;
    static final double SNAP_CLIP = 1.0;
    static final double SNAP_REACH = 3.0;
    static final double SNAP_REACH_MAX = 7.0;
    static final double SNAP_STOP_SHORT = 1.8;
    static final double SNAP_FROM = 2.5;
    static final double SNAP_TO = 3.3;
    static final double SNAP_HALF_WIDTH = 1.4;
    static final double SNAP_RANGE = 6.5;
    static final double PASS_WARNING = 1.1;
    static final double PASS_MIN_REAR = 0.35;
    static final double PASS_SPEED = 20.0;
    static final double PASS_SKIM = 8.0;
    static final double PASS_CLIMB = 6.0;
    static final double PASS_HEIGHT = 6.0;
    static final double PASS_LOW = 2.4;
    static final double PASS_HALF_WIDTH = 1.3;
    static final double PASS_BANK = 0.75;
    static final double PASS_TAKEOFF = 0.9;
    static final double PASS_RAKE = 0.6;
    static final double PASS_MIN_RANGE = 9.0;
    static final double ROAR_WINDUP = 1.45;
    static final double ROAR_PEAK = 0.45;
    static final double ROAR_CLIP = 1.5;
    static final double ROAR_REACH = 5.5;
    static final int DREAD_TICKS = 160;
    static final int CLOSE_TICKS_TO_ROAR = 50;
    static final double CLOSE_RANGE = 4.5;
    static final double AMBUSH_EXIT_OPENS = 0.7;
    static final double AMBUSH_VANISH = 1.5;
    static final double AMBUSH_OUT_AFTER_EXIT = 1.1;
    static final double AMBUSH_OUT_CLIP = 1.125;
    static final double AMBUSH_DIST = 6.0;
    static final double AMBUSH_LANE_FROM = 1.0;
    static final double AMBUSH_LANE_TO = 10.8;
    static final double AMBUSH_HALF_WIDTH = 1.2;
    static final double AMBUSH_HIT_FROM = 0.03;
    static final double AMBUSH_HIT_FOR = 0.11;
    static final double AMBUSH_MIN_RANGE = 12.0;
    static final double AMBUSH_MAX_RANGE = 40.0;
    static final double AMBUSH_CHAIN_TURN = 1.6;
    static final float AMBUSH_DAMAGE = 1.15F;
    static final float DREAD_BITE = 1.5F;
    static final double PLAYER_HALF = 0.3;

    private static final long MAX_HUNT_TICKS = 200L;
    private static final Map<UUID, Long> HUNTED = new HashMap<>();

    private final NightmareEntity n;
    Move move = Move.NONE;
    private int t;
    private int snapCooldown = 10;
    private int passCooldown = 60;
    private int roarCooldown = 120;
    private int ambushCooldown = 120;
    private int closeTicks;
    private int approachTick;
    private final Set<UUID> struck = new HashSet<>();
    @Nullable Float pitch;

    private int snapsLeft;
    private Vec3 snapFrom = Vec3.ZERO;
    private Vec3 snapDir = Vec3.ZERO;
    private enum Pass { TAKEOFF, BANK, REAR, DIVE, SKIM, CLIMB, LAND }
    private Pass pass = Pass.TAKEOFF;
    private int passT;
    private int passesLeft;
    private int rearTicks;
    private boolean rakeStarted;
    private Vec3 lineFloor = Vec3.ZERO;
    private Vec3 diveFrom = Vec3.ZERO;
    private Vec3 diveTo = Vec3.ZERO;
    private Vec3 passDir = Vec3.ZERO;
    private Vec3 climbTo = Vec3.ZERO;
    private Vec3 lastPos = Vec3.ZERO;
    private double climbHeight = PASS_HEIGHT;
    @Nullable private LivingEntity prey;
    private boolean chained;
    private double side;
    private Vec3 exit = Vec3.ZERO;
    private Vec3 laneFrom = Vec3.ZERO;
    private Vec3 laneTo = Vec3.ZERO;
    private float exitYaw;
    @Nullable private NightmarePortalEntity entryPortal;
    @Nullable private NightmarePortalEntity exitPortal;

    NightmareFight(NightmareEntity nightmare) {
        this.n = nightmare;
    }

    double sp() {
        return this.n.isPhaseTwo() ? 1.15D : 1.0D;
    }

    int ticks(double seconds) {
        return Math.max(1, (int) Math.round(seconds * 20.0D / this.sp()));
    }

    boolean wantsFlight() {
        return (this.move == Move.PASSES && this.pass != Pass.LAND)
                || (this.move == Move.AMBUSH && this.t >= this.outTick());
    }

    boolean busy() {
        return this.move != Move.NONE;
    }

    void tick(LivingEntity target) {
        if (this.snapCooldown > 0) this.snapCooldown--;
        if (this.passCooldown > 0) this.passCooldown--;
        if (this.roarCooldown > 0) this.roarCooldown--;
        if (this.ambushCooldown > 0) this.ambushCooldown--;
        double hd = Math.sqrt(this.n.horizontalDistanceToSqr(target));
        this.closeTicks = hd <= CLOSE_RANGE ? this.closeTicks + 1 : Math.max(0, this.closeTicks - 1);

        switch (this.move) {
            case SNAP -> this.tickSnap(target);
            case PASSES -> this.tickPasses(target);
            case ROAR -> this.tickRoar(target);
            case AMBUSH -> this.tickAmbush();
            default -> this.choose(target, hd);
        }
    }

    private void choose(LivingEntity target, double hd) {
        this.pitch = null;
        if (!this.n.onGround()) {
            return;
        }
        if (this.ambushCooldown <= 0) {
            LivingEntity far = this.furthestPlayer();
            if (far != null && Math.sqrt(this.n.horizontalDistanceToSqr(far)) >= AMBUSH_MIN_RANGE && !isHunted(this.n, far)) {
                if (this.startAmbush(far, false)) {
                    return;
                }
                this.ambushCooldown = 40;
            } else {
                this.ambushCooldown = 20;
            }
        }
        boolean above = this.n.verticalOffsetTo(target) > 3.0D;
        if (this.passCooldown <= 0 && (hd >= PASS_MIN_RANGE || above) && this.n.hasLineOfSight(target)) {
            if (this.startPasses(target)) {
                return;
            }
            this.passCooldown = 40;
        }
        if (this.roarCooldown <= 0 && this.closeTicks >= CLOSE_TICKS_TO_ROAR) {
            this.startRoar();
            return;
        }
        if (this.snapCooldown <= 0 && hd <= SNAP_RANGE && Math.abs(this.n.verticalOffsetTo(target)) < 2.5D
                && this.n.isInFront(target.position(), 0.5D) && this.n.hasLineOfSight(target)) {
            this.startSnap(target);
            return;
        }
        this.n.getLookControl().setLookAt(target, NightmareEntity.HEAD_YAW_DEGREES, NightmareEntity.HEAD_PITCH_DEGREES);
        if (hd > 4.0D) {
            if (this.n.tickCount - this.approachTick >= 10 || this.n.getNavigation().isDone()) {
                this.approachTick = this.n.tickCount;
                this.n.getNavigation().moveTo(target, NightmareEntity.GROUND_APPROACH_SPEED);
            }
        } else {
            this.n.getNavigation().stop();
            this.n.faceTowardTarget(target, 10.0F);
        }
        if (hd <= 5.0D && target.onGround() && this.n.overheadGapTo(target) > 1.6D) {
            this.n.tryBreakBlocksToTarget();
        }
    }

    @Nullable
    private LivingEntity furthestPlayer() {
        LivingEntity best = null;
        double bestD = -1;
        for (Player player : this.n.level().getEntitiesOfClass(Player.class, this.n.getBoundingBox().inflate(AMBUSH_MAX_RANGE), this.n::canTargetEntity)) {
            double d = this.n.horizontalDistanceToSqr(player);
            if (d <= AMBUSH_MAX_RANGE * AMBUSH_MAX_RANGE && d > bestD) {
                best = player;
                bestD = d;
            }
        }
        return best;
    }

    void cancel() {
        if (this.move == Move.ROAR) {
            this.n.setRoaring(false);
        }
        if (this.move == Move.AMBUSH && this.prey != null) {
            HUNTED.remove(this.prey.getUUID());
        }
        this.closePortals();
        this.move = Move.NONE;
        this.pitch = null;
        this.n.setFaceGlow(false);
        this.n.setInvisible(false);
        this.n.clearActiveSpecialAnimation();
        this.struck.clear();
    }

    private void finish() {
        this.move = Move.NONE;
        this.pitch = null;
        this.n.setFaceGlow(false);
        this.n.clearActiveSpecialAnimation();
        this.struck.clear();
    }

    private void startSnap(LivingEntity target) {
        this.move = Move.SNAP;
        this.snapsLeft = this.n.isPhaseTwo() ? 2 : 1;
        this.beginSnap();
    }

    private void beginSnap() {
        this.t = 0;
        this.struck.clear();
        this.n.getNavigation().stop();
        this.n.setFaceGlow(true);
        this.n.playSound(AntarchySoundEvents.NIGHTMARE_IDLE.get(), 1.2F, 0.75F + this.n.getRandom().nextFloat() * 0.06F);
    }

    private void tickSnap(LivingEntity target) {
        int clip = this.ticks(SNAP_GLOW);
        int lock = Math.min(5, clip - 1);
        int slide = clip + this.ticks(SNAP_SLIDE_FROM);
        int bite = clip + this.ticks(SNAP_BITE);
        int end = clip + this.ticks(SNAP_CLIP);
        if (this.t <= lock) {
            this.n.getNavigation().stop();
            this.n.faceTowardTarget(target, 18.0F);
            this.n.getLookControl().setLookAt(target, NightmareEntity.HEAD_YAW_DEGREES, NightmareEntity.HEAD_PITCH_DEGREES);
            this.stand();
        }
        if (this.t == lock) {
            this.snapFrom = this.n.position();
            Vec3 dir = this.n.getPlaneForward(target.position().subtract(this.n.position()));
            if (dir.lengthSqr() < 1.0E-4D) dir = this.n.getPlaneForward(this.n.getViewVector(1.0F));
            this.snapDir = dir.lengthSqr() < 1.0E-4D ? this.n.toWorld(new Vec3(0, 0, 1)) : dir.normalize();
            this.n.faceDirection(this.snapDir);
        }
        if (this.t > lock && this.t < bite) {
            this.n.faceDirection(this.snapDir);
            if (this.t >= slide) {
                double along = target.position().subtract(this.n.position()).dot(this.snapDir) - SNAP_STOP_SHORT;
                double done = this.n.position().subtract(this.snapFrom).dot(this.snapDir);
                double left = Math.max(SNAP_REACH - done, Math.min(along, SNAP_REACH_MAX - done));
                double speed = Math.max(0.0D, left) / Math.max(1, bite - this.t);
                Vec3 v = this.n.getDeltaMovement();
                Vec3 up = this.n.toWorld(new Vec3(0, 1, 0));
                Vec3 vertical = up.scale(v.dot(up));
                this.n.setDeltaMovement(this.snapDir.scale(speed).add(vertical));
                this.n.needsSync = true;
            } else {
                this.stand();
            }
        }
        if (this.t == clip) {
            this.n.selectSpecialAnimation(this.n.isPhaseTwo() ? NightmareEntity.SPECIAL_ATTACK_P2 : NightmareEntity.SPECIAL_ATTACK);
        }
        if (this.t == bite) {
            this.n.setFaceGlow(false);
            this.stand();
            Vec3 a = this.snapFrom.add(this.snapDir.scale(SNAP_FROM));
            Vec3 b = this.n.position().add(this.snapDir.scale(SNAP_TO));
            this.n.playNightmareBiteSound();
            this.strikeLane(a, b, SNAP_HALF_WIDTH, 1.0F, 1.15D);
            this.mouthBurst(b);
            if (--this.snapsLeft > 0) {
                this.n.clearActiveSpecialAnimation();
                this.beginSnap();
                return;
            }
        }
        if (this.t >= end) {
            this.finish();
            this.snapCooldown = 12 + this.n.getRandom().nextInt(14);
            return;
        }
        this.t++;
    }

    private void stand() {
        Vec3 v = this.n.getDeltaMovement();
        Vec3 up = this.n.toWorld(new Vec3(0, 1, 0));
        this.n.setDeltaMovement(up.scale(v.dot(up)));
    }

    private boolean startPasses(LivingEntity target) {
        this.climbHeight = this.headroom(PASS_HEIGHT);
        if (this.climbHeight < 3.0D) {
            return false;
        }
        this.move = Move.PASSES;
        this.pass = Pass.TAKEOFF;
        this.passT = 0;
        this.passesLeft = this.n.isPhaseTwo() ? 3 : 2;
        this.n.getNavigation().stop();
        this.climbTo = this.n.position().add(this.n.toWorld(new Vec3(0, this.climbHeight, 0)));
        this.n.playSound(AntarchySoundEvents.NIGHTMARE_FLAP.get(), 1.4F, 0.85F);
        return true;
    }

    private double headroom(double want) {
        EntityDimensions dims = this.n.getType().getDimensions();
        Vec3 up = this.n.toWorld(new Vec3(0, 1, 0));
        double best = 0;
        for (double h = 1; h <= want; h += 1) {
            AABB box = dims.makeBoundingBox(this.n.position().add(up.scale(h)));
            if (!this.n.level().noCollision(this.n, box)) {
                break;
            }
            best = h;
        }
        return best;
    }

    private void tickPasses(LivingEntity target) {
        Vec3 up = this.n.toWorld(new Vec3(0, 1, 0));
        double v = PASS_SPEED * this.sp() / 20.0D;
        switch (this.pass) {
            case TAKEOFF -> {
                this.flyToward(this.climbTo, this.ticks(PASS_TAKEOFF) - this.passT);
                this.n.faceTowardTarget(target, 8.0F);
                if (++this.passT >= this.ticks(PASS_TAKEOFF)) {
                    this.next(Pass.BANK);
                    this.passT = this.ticks(PASS_BANK) / 2;
                }
            }
            case BANK -> {
                this.n.setDeltaMovement(this.n.getDeltaMovement().scale(0.6D));
                this.n.faceTowardTarget(target, 15.0F);
                this.pitch = null;
                if (++this.passT >= this.ticks(PASS_BANK)) {
                    this.setLine(target, up, v);
                }
            }
            case REAR -> {
                this.n.setDeltaMovement(this.n.getDeltaMovement().scale(0.4D));
                this.n.faceDirection(this.passDir);
                this.pitch = 22.0F;
                if (++this.passT >= this.rearTicks) {
                    this.next(Pass.DIVE);
                    this.lastPos = this.n.position();
                    this.n.playSound(SoundEvents.PHANTOM_SWOOP, 1.6F, 0.8F);
                }
            }
            case DIVE -> {
                Vec3 dir = this.diveTo.subtract(this.diveFrom);
                double length = dir.length();
                double travelled = this.n.position().subtract(this.diveFrom).dot(dir.normalize());
                this.pitch = null;
                this.n.faceDirection(this.passDir);
                if (!this.rakeStarted && (length - travelled) / v <= this.ticks(PASS_RAKE)) {
                    this.rakeStarted = true;
                    this.n.selectSpecialAnimation(this.n.isPhaseTwo() ? NightmareEntity.SPECIAL_FLY_ATTACK_P2 : NightmareEntity.SPECIAL_FLY_ATTACK);
                }
                this.n.setDeltaMovement(dir.normalize().scale(Math.min(v, Math.max(0.05D, length - travelled))));
                this.n.needsSync = true;
                this.strikePass(up);
                if (travelled >= length - 0.05D) {
                    this.next(Pass.SKIM);
                    this.n.playNightmareBiteSound();
                } else if (this.passT++ > 6 && (this.n.horizontalCollision || this.n.verticalCollision)) {
                    this.pullUp(up);
                }
            }
            case SKIM -> {
                this.n.faceDirection(this.passDir);
                Vec3 want = this.diveTo.add(this.passDir.scale(Math.min(PASS_SKIM, (this.passT + 1) * v)));
                this.n.setDeltaMovement(want.subtract(this.n.position()));
                this.n.needsSync = true;
                this.strikePass(up);
                if (++this.passT * v >= PASS_SKIM || this.n.horizontalCollision) {
                    this.pullUp(up);
                }
            }
            case CLIMB -> {
                int climbTicks = Math.max(1, (int) Math.round(PASS_CLIMB / (v * 0.55D)));
                this.flyToward(this.climbTo, climbTicks - this.passT);
                this.pitch = this.passT < climbTicks / 2 ? -24.0F : null;
                if (this.passT == 0) {
                    this.n.playSound(AntarchySoundEvents.NIGHTMARE_FLAP.get(), 1.3F, 0.9F);
                }
                if (++this.passT >= climbTicks) {
                    this.struck.clear();
                    if (--this.passesLeft > 0 && this.n.hasLineOfSight(target)) {
                        this.next(Pass.BANK);
                    } else {
                        this.next(Pass.LAND);
                    }
                }
            }
            case LAND -> {
                this.pitch = null;
                this.n.faceTowardTarget(target, 6.0F);
                Vec3 vel = this.n.getDeltaMovement();
                this.n.setDeltaMovement(vel.x * 0.8D, vel.y, vel.z * 0.8D);
                if (this.n.onGround() || ++this.passT > 80) {
                    this.n.playSound(SoundEvents.GENERIC_BIG_FALL, 1.0F, 0.6F);
                    this.finish();
                    this.passCooldown = 140 + this.n.getRandom().nextInt(60);
                    this.ambushCooldown = Math.min(this.ambushCooldown, 40);
                }
            }
        }
    }

    private void next(Pass next) {
        this.pass = next;
        this.passT = 0;
    }

    private void setLine(LivingEntity target, Vec3 up, double v) {
        this.lineFloor = target.position();
        Vec3 low = this.lineFloor.add(up.scale(0.3D));
        Vec3 start = this.n.position();
        Vec3 plane = this.n.getPlaneForward(low.subtract(start));
        if (plane.lengthSqr() < 1.0E-4D) {
            this.next(Pass.LAND);
            return;
        }
        this.passDir = plane.normalize();
        Vec3 skimEnd = low.add(this.passDir.scale(PASS_SKIM));
        if (!this.laneClear(start, low) || !this.laneClear(low, skimEnd)) {
            this.next(Pass.LAND);
            return;
        }
        double length = low.subtract(start).length();
        double height = start.subtract(low).dot(up);
        double above = height > PASS_LOW - 0.3D ? 1.0D - (PASS_LOW - 0.3D) / height : 0.0D;
        double ticksToLow = length * above / v;
        this.rearTicks = Math.max(this.ticks(PASS_MIN_REAR), (int) Math.round(PASS_WARNING * 20.0D / this.sp() - ticksToLow));
        this.diveFrom = start;
        this.diveTo = low;
        this.rakeStarted = false;
        this.struck.clear();
        this.next(Pass.REAR);
    }

    private void pullUp(Vec3 up) {
        double room = Math.min(this.climbHeight, this.headroom(this.climbHeight));
        this.climbTo = this.n.position().add(this.passDir.scale(PASS_CLIMB)).add(up.scale(Math.max(1.0D, room)));
        this.next(Pass.CLIMB);
        this.n.clearActiveSpecialAnimation();
    }

    private void strikePass(Vec3 up) {
        Vec3 here = this.n.position();
        double height = here.subtract(this.lineFloor).dot(up);
        if (height <= PASS_LOW) {
            this.strikeLane(this.lastPos, here, PASS_HALF_WIDTH, 1.2F, 1.35D);
        }
        this.lastPos = here;
    }

    private void flyToward(Vec3 point, int ticksLeft) {
        Vec3 delta = point.subtract(this.n.position());
        this.n.setDeltaMovement(delta.scale(1.0D / Math.max(1, ticksLeft)));
        this.n.needsSync = true;
    }

    private boolean laneClear(Vec3 from, Vec3 to) {
        EntityDimensions dims = this.n.getType().getDimensions();
        double length = from.distanceTo(to);
        int samples = Math.max(1, Mth.ceil(length / 2.0D));
        for (int i = 1; i <= samples; i++) {
            Vec3 sample = from.lerp(to, i / (double) samples);
            AABB box = dims.makeBoundingBox(sample).deflate(0.2D);
            if (!this.n.level().hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                    || !this.n.level().noCollision(this.n, box)) {
                return false;
            }
        }
        return true;
    }

    private void startRoar() {
        this.move = Move.ROAR;
        this.t = 0;
        this.n.getNavigation().stop();
        this.n.setFaceGlow(true);
        this.n.playSound(AntarchySoundEvents.NIGHTMARE_IDLE.get(), 1.5F, 0.6F);
    }

    private void tickRoar(LivingEntity target) {
        int clip = this.ticks(ROAR_WINDUP);
        int peak = clip + this.ticks(ROAR_PEAK);
        int end = clip + this.ticks(ROAR_CLIP);
        this.stand();
        this.n.getLookControl().setLookAt(target, NightmareEntity.HEAD_YAW_DEGREES, NightmareEntity.HEAD_PITCH_DEGREES);
        if (this.t < clip) {
            this.n.faceTowardTarget(target, 6.0F);
            if ((this.t & 1) == 0 && this.n.level() instanceof ServerLevel level) {
                Vec3 mouth = this.mouth();
                Vec3 up = this.n.toWorld(new Vec3(0, 1, 0));
                for (int i = 0; i < 4; i++) {
                    double spread = 0.35D + 0.15D * i;
                    level.sendParticles(AntarchyObjects.NIGHTMARE_FIRE_FLAME.get(),
                            mouth.x + (this.n.getRandom().nextDouble() - 0.5D) * spread,
                            mouth.y + this.n.getRandom().nextDouble() * 0.3D,
                            mouth.z + (this.n.getRandom().nextDouble() - 0.5D) * spread,
                            0, up.x, up.y, up.z, 0.05D + 0.03D * this.n.getRandom().nextDouble());
                }
            }
        }
        if (this.t == clip) {
            this.n.setRoaring(true);
            this.n.selectSpecialAnimation(this.n.isPhaseTwo() ? NightmareEntity.SPECIAL_ROAR_P2 : NightmareEntity.SPECIAL_ROAR);
            this.n.playSound(AntarchySoundEvents.NIGHTMARE_ROAR.get(), 2.2F, 0.72F + this.n.getRandom().nextFloat() * 0.06F);
        }
        if (this.t == peak) {
            this.n.setFaceGlow(false);
            this.dreadPulse();
        }
        if (this.t >= end) {
            this.n.setRoaring(false);
            this.finish();
            this.roarCooldown = 240 + this.n.getRandom().nextInt(80);
            this.closeTicks = 0;
            this.snapCooldown = Math.max(this.snapCooldown, 6);
            return;
        }
        this.t++;
    }

    Vec3 mouth() {
        Vec3 fwd = this.n.getPlaneForward(this.n.getViewVector(1.0F));
        return this.n.position().add(fwd.scale(2.3D)).add(this.n.toWorld(new Vec3(0, 2.3D, 0)));
    }

    private void dreadPulse() {
        if (!(this.n.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 head = this.n.position().add(this.n.getPlaneForward(this.n.getViewVector(1.0F)).scale(2.0D));
        for (Player player : level.getEntitiesOfClass(Player.class, this.n.getBoundingBox().inflate(ROAR_REACH + 3.0D), this.n::canTargetEntity)) {
            Vec3 flat = this.n.toLocalPlane(player.position().subtract(head));
            if (flat.length() <= ROAR_REACH + PLAYER_HALF && this.n.hasLineOfSight(player)) {
                player.addEffect(new MobEffectInstance(AntarchyObjects.DREAD.get(), DREAD_TICKS, 0));
            }
        }
        Vec3 m = this.mouth();
        level.sendParticles(AntarchyObjects.NIGHTMARE_FIRE_FLAME.get(), m.x, m.y, m.z, 30, 1.2D, 0.6D, 1.2D, 0.06D);
    }

    private int exitTick() {
        return this.ticks(AMBUSH_EXIT_OPENS);
    }

    private int outTick() {
        return this.exitTick() + this.ticks(AMBUSH_OUT_AFTER_EXIT);
    }

    private boolean startAmbush(LivingEntity prey, boolean chained) {
        if (!(this.n.level() instanceof ServerLevel level)) {
            return false;
        }
        double turn = chained ? this.side + AMBUSH_CHAIN_TURN : 0.0D;
        if (this.findExit(prey, turn) == null) {
            return false;
        }
        this.move = Move.AMBUSH;
        this.t = 0;
        this.prey = prey;
        this.chained = chained;
        this.side = turn;
        this.struck.clear();
        hunt(this.n, prey, this.outTick() + this.ticks(AMBUSH_OUT_CLIP) + 20);
        this.n.getNavigation().stop();
        this.stand();
        Vec3 fwd = this.n.getPlaneForward(this.n.getViewVector(1.0F));
        Vec3 entry = this.n.position().add(fwd.scale(3.45D)).add(this.n.toWorld(new Vec3(0, 0.74D, 0)));
        this.entryPortal = NightmarePortalEntity.spawnAt(level, entry, this.n, this.n.getYRot(), this.n.position(), this.ticks(AMBUSH_VANISH) + 14);
        this.n.selectSpecialAnimation(NightmareEntity.SPECIAL_PORTAL_ENTER);
        this.n.playSound(AntarchySoundEvents.NIGHTMARE_FLAP.get(), 1.4F, 0.8F);
        return true;
    }

    @Nullable
    private Vec3 findExit(LivingEntity prey, double turn) {
        Vec3 away = this.n.getPlaneForward(prey.position().subtract(this.n.position()));
        if (away.lengthSqr() < 1.0E-4D) {
            away = this.n.getPlaneForward(this.n.getViewVector(1.0F));
        }
        away = away.normalize();
        Vec3 right = this.n.getLocalRight(away);
        for (double extra : new double[] {0.0D, 0.6D, -0.6D, 1.2D, -1.2D}) {
            double a = turn + extra;
            Vec3 dir = away.scale(Math.cos(a)).add(right.scale(Math.sin(a)));
            Vec3 base = prey.position().add(dir.scale(AMBUSH_DIST));
            for (int dy : new int[] {0, 1, -1, 2, -2, 3}) {
                Vec3 c = base.add(this.n.toWorld(new Vec3(0, dy, 0)));
                if (this.n.level().noCollision(this.n, this.n.getType().getDimensions().makeBoundingBox(c)) && this.clearView(c, prey)) {
                    return c;
                }
            }
        }
        return null;
    }

    private boolean clearView(Vec3 from, LivingEntity prey) {
        Vec3 eye = from.add(this.n.toWorld(new Vec3(0, 2.0D, 0)));
        return this.n.level().clip(new ClipContext(eye, prey.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.n)).getType() == HitResult.Type.MISS;
    }

    private void tickAmbush() {
        LivingEntity prey = this.prey;
        int exitAt = this.exitTick();
        int vanish = this.ticks(AMBUSH_VANISH);
        int out = this.outTick();
        int end = out + this.ticks(AMBUSH_OUT_CLIP);
        if (this.t < out) {
            this.stand();
        }
        if (this.t == exitAt) {
            if (prey == null || !prey.isAlive() || !this.openExit(prey)) {
                this.abortAmbush();
                return;
            }
        }
        if (this.t == vanish) {
            this.n.setInvisible(true);
            this.n.portalTravelTicks = out - vanish + 1;
        }
        if (this.t == out) {
            this.n.teleportTo(this.exit.x, this.exit.y, this.exit.z);
            this.n.setYRot(this.exitYaw);
            this.n.yBodyRot = this.exitYaw;
            this.n.yHeadRot = this.exitYaw;
            this.n.setDeltaMovement(Vec3.ZERO);
            this.n.setInvisible(false);
            this.n.selectSpecialAnimation(NightmareEntity.SPECIAL_PORTAL_EXIT);
            this.n.playSound(AntarchySoundEvents.NIGHTMARE_ROAR.get(), 1.4F, 1.35F);
        }
        if (this.t >= out) {
            this.n.setDeltaMovement(Vec3.ZERO);
            this.n.setYRot(this.exitYaw);
            this.n.yBodyRot = this.exitYaw;
        }
        int hitFrom = out + Math.max(0, (int) Math.round(AMBUSH_HIT_FROM * 20.0D / this.sp()));
        if (this.t >= hitFrom && this.t <= hitFrom + this.ticks(AMBUSH_HIT_FOR)) {
            if (this.t == hitFrom) {
                this.n.playNightmareBiteSound();
            }
            this.strikeLane(this.laneFrom, this.laneTo, AMBUSH_HALF_WIDTH, AMBUSH_DAMAGE, 1.35D);
        }
        if (this.t >= end) {
            if (prey != null) {
                HUNTED.remove(prey.getUUID());
            }
            this.exitPortal = null;
            this.entryPortal = null;
            if (this.n.isPhaseTwo() && !this.chained && prey != null && prey.isAlive() && this.n.canTargetEntity(prey)) {
                this.n.clearActiveSpecialAnimation();
                if (this.startAmbush(prey, true)) {
                    return;
                }
            }
            this.finish();
            this.ambushCooldown = 200 + this.n.getRandom().nextInt(80);
            return;
        }
        this.t++;
    }

    private boolean openExit(LivingEntity prey) {
        if (!(this.n.level() instanceof ServerLevel level)) {
            return false;
        }
        Vec3 e = this.findExit(prey, this.side);
        if (e == null) {
            return false;
        }
        Vec3 p = prey.position();
        Vec3 d = this.n.getPlaneForward(p.subtract(e));
        if (d.lengthSqr() < 1.0E-4D) {
            return false;
        }
        d = d.normalize();
        Vec3 localD = this.n.toLocalPlane(d);
        this.exitYaw = (float) (Mth.atan2(localD.z, localD.x) * (180.0D / Math.PI)) - 90.0F;
        this.exit = e;
        this.laneFrom = e.add(d.scale(AMBUSH_LANE_FROM));
        this.laneTo = e.add(d.scale(AMBUSH_LANE_TO));
        Vec3 portalAt = e.subtract(d.scale(1.08D)).add(this.n.toWorld(new Vec3(0, 0.74D, 0)));
        this.exitPortal = NightmarePortalEntity.spawnAt(level, portalAt, this.n, this.exitYaw, e,
                this.ticks(AMBUSH_OUT_AFTER_EXIT) + this.ticks(0.7D) + 10);
        if (this.entryPortal != null) {
            this.entryPortal.linkTo(this.exitPortal);
            this.exitPortal.linkTo(this.entryPortal);
        }
        level.playSound(null, e.x, e.y + 1.5D, e.z, AntarchySoundEvents.THORAXIS_NIGHTMARE_WASTES_AMBIENT.get(), SoundSource.HOSTILE, 2.5F, 1.0F);
        level.playSound(null, e.x, e.y + 1.5D, e.z, SoundEvents.PORTAL_TRIGGER, SoundSource.HOSTILE, 0.5F, 0.6F);
        return true;
    }

    private void abortAmbush() {
        if (this.prey != null) {
            HUNTED.remove(this.prey.getUUID());
        }
        this.closePortals();
        this.n.setInvisible(false);
        this.finish();
        this.ambushCooldown = 60;
    }

    void closePortals() {
        if (this.entryPortal != null && this.entryPortal.isAlive()) {
            this.entryPortal.closeNow();
        }
        if (this.exitPortal != null && this.exitPortal.isAlive()) {
            this.exitPortal.closeNow();
        }
        this.entryPortal = null;
        this.exitPortal = null;
    }

    private static boolean isHunted(NightmareEntity n, LivingEntity prey) {
        Long until = HUNTED.get(prey.getUUID());
        if (until == null) {
            return false;
        }
        long now = n.level().getGameTime();
        if (until > now + MAX_HUNT_TICKS) {
            HUNTED.remove(prey.getUUID());
            return false;
        }
        return until > now;
    }

    private static void hunt(NightmareEntity n, LivingEntity prey, int ticks) {
        long now = n.level().getGameTime();
        HUNTED.values().removeIf(until -> until < now - 200 || until > now + MAX_HUNT_TICKS);
        HUNTED.put(prey.getUUID(), now + ticks);
    }

    private void strikeLane(Vec3 a, Vec3 b, double halfWidth, float damageScale, double knockback) {
        AABB area = new AABB(a, b).inflate(halfWidth + 1.0D, 4.0D, halfWidth + 1.0D);
        Vec3 seg = this.n.toLocalPlane(b.subtract(a));
        double segLenSqr = seg.lengthSqr();
        double baseY = this.n.toLocal(a).y;
        for (LivingEntity victim : this.n.level().getEntitiesOfClass(LivingEntity.class, area, this.n::canTargetEntity)) {
            if (this.struck.contains(victim.getUUID())) {
                continue;
            }
            Vec3 rel = victim.position().subtract(a);
            Vec3 flat = this.n.toLocalPlane(rel);
            double u = segLenSqr < 1.0E-6D ? 0.0D : Math.clamp(flat.dot(seg) / segLenSqr, 0.0D, 1.0D);
            double off = flat.subtract(seg.scale(u)).length();
            double dy = this.n.toLocal(victim.position()).y - baseY;
            if (off > halfWidth + victim.getBbWidth() * 0.5D || dy < -2.0D || dy > 4.4D) {
                continue;
            }
            this.struck.add(victim.getUUID());
            float damage = this.n.biteDamage(victim, damageScale);
            if (this.n.level() instanceof ServerLevel level && victim.hurtServer(level, this.n.nightmareDamageSource(), damage)) {
                this.n.applyNightmareStrikeEffects(victim);
                this.n.knockAway(victim, knockback, 0.3D);
            }
        }
    }

    private void mouthBurst(Vec3 at) {
        if (this.n.level() instanceof ServerLevel level) {
            Vec3 up = this.n.toWorld(new Vec3(0, 1.2D, 0));
            level.sendParticles(AntarchyObjects.NIGHTMARE_FIRE_FLAME.get(), at.x + up.x, at.y + up.y, at.z + up.z, 10, 0.5D, 0.3D, 0.5D, 0.02D);
            level.sendParticles(ParticleTypes.SMOKE, at.x + up.x, at.y + up.y, at.z + up.z, 6, 0.4D, 0.2D, 0.4D, 0.02D);
        }
    }
}
