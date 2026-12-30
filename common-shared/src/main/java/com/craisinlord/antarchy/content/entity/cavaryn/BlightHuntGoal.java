package com.craisinlord.antarchy.content.entity.cavaryn;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class BlightHuntGoal<T extends Mob & PackBug> extends Goal {
    private static final int REAR_TICKS = 15;
    private static final int AIM_UNTIL = 9;
    private static final int FLIGHT_TICKS = 9;
    private static final int LONGEST_FLIGHT = 16;
    private static final int SLIDE_TICKS = 8;
    private static final int OPEN_TICKS = 20;
    private static final int OPEN_TICKS_AFTER_HIT = 12;
    private static final int SNAP_TICKS = 14;
    private static final int SNAP_HIT = 5;
    private static final int STAMP_TICKS = 20;
    private static final int STAMP_LANDS = 12;
    private static final int BOWLED_TICKS = 26;
    private static final int EGG_RUN_TICKS = 200;
    private static final float RUNS_FOR_EGGS = 0.5F;
    private static final int EGG_SEARCH_TICKS = 10;
    private static final int LONGEST_EGG_WAIT = 60;
    private static final int RING_WAIT_TICKS = 20;
    private static final double RING = 5.0D;
    private static final double RING_TURN = 0.04D;
    private static final double RING_PACE = 0.75D;
    private static final double KEEP_UP_PACE = 1.15D;
    private static final double RUNNING = 0.2D;
    private static final double LUNGE_MIN = 2.0D;
    private static final double LUNGE_MAX = 7.5D;
    private static final double LUNGE_PAST = 1.0D;
    private static final double LUNGE_CLIMB = 2.2D;
    private static final double LEAD_SHARE = 0.85D;
    private static final double JUMP = 0.36D;

    private final T bug;
    private LivingEntity target;
    private PackTurns pack;
    private int ticks;
    private int wait;
    private int snapWait;
    private Vec3 aim = Vec3.ZERO;
    private Vec3 push = Vec3.ZERO;
    private boolean hit;
    private boolean triedEggs;
    private int eggWait = EGG_SEARCH_TICKS;
    private int searchEggsAt;
    private BlockPos eggs;
    private int runTicks;
    private int stamps;
    private int repath;
    private long ringAgain;
    private boolean bowled;

    public BlightHuntGoal(T bug) {
        this.bug = bug;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity found = this.bug.getTarget();
        return found != null && found.isAlive() && this.bug.canAttack(found);
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse() || this.bug.move() == BugMove.LUNGE;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.target = this.bug.getTarget();
        this.wait = 10 + this.bug.getRandom().nextInt(16);
        this.ticks = 0;
        this.repath = 0;
        this.ringAgain = 0L;
        this.bug.setAggressive(true);
    }

    @Override
    public void stop() {
        if (this.pack != null) {
            this.pack.leave(this.bug);
        }
        this.eggs = null;
        this.bug.setMove(BugMove.NONE);
        this.bug.letClimb(true);
        this.bug.setAggressive(false);
        this.bug.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity current = this.bug.getTarget();
        if (current != null) {
            this.target = current;
        }
        if (this.target == null) {
            return;
        }
        long now = this.bug.level().getGameTime();
        this.pack = PackTurns.against(this.target, now);
        this.pack.blightHere(this.bug, now);
        this.ticks++;
        this.wait = Math.max(0, this.wait - 1);
        this.snapWait = Math.max(0, this.snapWait - 1);
        boolean crashed = this.bug.move() == BugMove.CRASH;
        if (crashed && !this.bowled) {
            this.ticks = 0;
            this.eggs = null;
            this.bug.letClimb(false);
            this.bug.getNavigation().stop();
        }
        this.bowled = crashed;
        switch (this.bug.move()) {
            case CRASH -> this.lieThere();
            case REAR -> this.rear();
            case LUNGE -> this.lunge();
            case SKID -> this.skid();
            case SNAP -> this.snap();
            case STAMP -> this.stamp();
            default -> {
                if (this.eggs != null) {
                    this.runForEggs();
                } else {
                    this.hunt(now);
                }
            }
        }
    }

    private void begin(BugMove move) {
        this.ticks = 0;
        this.bug.setMove(move);
        this.bug.letClimb(move == BugMove.NONE);
    }

    private void hunt(long now) {
        Vec3 away = this.bug.toLocal(this.target.position().subtract(this.bug.position()));
        double distance = away.horizontalDistance();
        boolean sees = this.bug.getSensing().hasLineOfSight(this.target);
        this.bug.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
        if (this.wantsEggs(now)) {
            this.begin(BugMove.NONE);
            return;
        }
        if (sees && this.snapWait <= 0 && this.inReach() && this.pack.claimSnap(now)) {
            this.bug.getNavigation().stop();
            this.begin(BugMove.SNAP);
            return;
        }
        boolean level = Math.abs(away.y) < LUNGE_CLIMB;
        if (sees && level && this.wait <= 0 && distance > LUNGE_MIN && distance < LUNGE_MAX && this.bug.onGround()
                && this.clearRun(this.target.position()) && this.pack.claimLunge(this.bug, now, REAR_TICKS + FLIGHT_TICKS + 4)) {
            this.bug.getNavigation().stop();
            this.aim = this.target.position();
            this.hit = false;
            this.begin(BugMove.REAR);
            this.bug.playSound(AntarchySoundEvents.CRAWLING_BLIGHT_GROWL.get(), 1.2F, 1.15F);
            return;
        }
        boolean circling = sees && level && distance < LUNGE_MAX + 1.5D;
        this.bug.letClimb(!circling);
        if (--this.repath > 0) {
            return;
        }
        this.repath = 5;
        if (circling && now >= this.ringAgain) {
            if (this.circle(now)) {
                return;
            }
            this.ringAgain = now + RING_WAIT_TICKS;
        }
        this.bug.letClimb(true);
        this.bug.getNavigation().moveTo(this.target, KEEP_UP_PACE);
    }

    private boolean circle(long now) {
        Vec3 out = this.bug.toLocal(this.bug.position().subtract(this.target.position()));
        double own = Math.atan2(out.z, out.x);
        double turn = this.target.getId() % 2 == 0 ? RING_TURN : -RING_TURN;
        double wanted = this.pack.ringAngle(this.bug, own, now, turn) + turn * 12.0D;
        double step = Math.IEEEremainder(wanted - own, Math.PI * 2.0D);
        double angle = own + Math.max(-0.9D, Math.min(0.9D, step));
        double pace = this.pack.targetSpeed() > RUNNING ? KEEP_UP_PACE : RING_PACE;
        for (double radius = RING; radius >= 3.0D; radius -= 1.0D) {
            Vec3 spot = this.target.position().add(this.bug.toWorld(new Vec3(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius)));
            if (this.bug.getNavigation().moveTo(spot.x, spot.y, spot.z, pace) && this.bug.getNavigation().getPath() != null
                    && this.bug.getNavigation().getPath().canReach()) {
                return true;
            }
        }
        return false;
    }

    private void rear() {
        if (this.ticks <= AIM_UNTIL) {
            this.aim = this.pack.ahead(this.target, (REAR_TICKS - this.ticks + FLIGHT_TICKS) * LEAD_SHARE);
        }
        this.face(this.aim);
        if (this.ticks < REAR_TICKS) {
            return;
        }
        Vec3 way = this.bug.toLocal(this.aim.subtract(this.bug.position()));
        double distance = Math.max(0.01D, way.horizontalDistance());
        double length = Math.min(LUNGE_MAX, Math.max(LUNGE_MIN, distance)) + LUNGE_PAST;
        this.push = new Vec3(way.x / distance * length / FLIGHT_TICKS, 0.0D, way.z / distance * length / FLIGHT_TICKS);
        double lift = JUMP + Math.max(0.0D, Math.min(LUNGE_CLIMB, way.y)) * 0.13D;
        this.bug.setDeltaMovement(this.bug.toWorld(new Vec3(this.push.x, lift, this.push.z)));
        this.begin(BugMove.LUNGE);
    }

    private void lunge() {
        Vec3 motion = this.bug.toLocal(this.bug.getDeltaMovement());
        this.bug.setDeltaMovement(this.bug.toWorld(new Vec3(this.push.x, motion.y, this.push.z)));
        this.face(this.bug.position().add(this.bug.toWorld(this.push)));
        this.tryHit();
        if (this.ticks >= 4 && (this.bug.onGround() || this.bug.horizontalCollision) || this.ticks >= LONGEST_FLIGHT) {
            this.begin(BugMove.SKID);
        }
    }

    private void skid() {
        if (this.ticks <= SLIDE_TICKS) {
            this.push = this.push.scale(0.72D);
            Vec3 motion = this.bug.toLocal(this.bug.getDeltaMovement());
            this.bug.setDeltaMovement(this.bug.toWorld(new Vec3(this.push.x, motion.y, this.push.z)));
        }
        if (this.ticks <= 3) {
            this.tryHit();
        }
        if (this.ticks >= (this.hit ? OPEN_TICKS_AFTER_HIT : OPEN_TICKS)) {
            this.wait = 24 + this.bug.getRandom().nextInt(14);
            this.snapWait = 6;
            this.repath = 0;
            this.begin(BugMove.NONE);
        }
    }

    private void snap() {
        this.face(this.target.position());
        if (this.ticks == SNAP_HIT && this.inReach()) {
            this.bug.bite(this.target);
        }
        if (this.ticks >= SNAP_TICKS) {
            this.snapWait = 16;
            this.repath = 0;
            this.begin(BugMove.NONE);
        }
    }

    private boolean wantsEggs(long now) {
        if (this.triedEggs || this.bug.servesPlayer() || this.bug.tickCount % EGG_SEARCH_TICKS != 0 || this.bug.tickCount < this.searchEggsAt
                || this.bug.getHealth() > this.bug.getMaxHealth() * RUNS_FOR_EGGS || this.pack.eggRunOn(now)) {
            return false;
        }
        BlockPos found = CavarynEggs.nearest(this.bug.level(), this.bug.blockPosition());
        if (found == null) {
            this.eggWait = Math.min(LONGEST_EGG_WAIT, this.eggWait * 2);
            this.searchEggsAt = this.bug.tickCount + this.eggWait;
            return false;
        }
        this.eggWait = EGG_SEARCH_TICKS;
        if (!this.pack.claimEggRun(this.bug, now, EGG_RUN_TICKS)) {
            return false;
        }
        this.eggs = found;
        this.runTicks = 0;
        this.stamps = 0;
        this.repath = 0;
        this.triedEggs = true;
        this.bug.playSound(AntarchySoundEvents.CRAWLING_BLIGHT_HURT.get(), 1.1F, 1.2F);
        return true;
    }

    private void runForEggs() {
        Vec3 spot = Vec3.atBottomCenterOf(this.eggs);
        if (++this.runTicks > EGG_RUN_TICKS || !CavarynEggs.isEgg(this.bug.level(), this.eggs)) {
            this.giveUpEggs();
            return;
        }
        this.bug.letClimb(false);
        this.bug.getLookControl().setLookAt(spot.x, spot.y, spot.z);
        if (this.bug.position().distanceTo(spot) < 1.9D) {
            this.bug.getNavigation().stop();
            this.begin(BugMove.STAMP);
            return;
        }
        if (--this.repath <= 0) {
            this.repath = 10;
            this.bug.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.1D);
        }
    }

    private void lieThere() {
        if (this.ticks >= BOWLED_TICKS && this.bug.onGround()) {
            this.wait = 10 + this.bug.getRandom().nextInt(10);
            this.repath = 0;
            this.begin(BugMove.NONE);
        }
    }

    private void stamp() {
        if (!CavarynEggs.isEgg(this.bug.level(), this.eggs)) {
            this.giveUpEggs();
            return;
        }
        this.face(Vec3.atBottomCenterOf(this.eggs));
        if (this.ticks % STAMP_TICKS != STAMP_LANDS) {
            return;
        }
        this.stamps++;
        if (this.stamps < 3) {
            CavarynEggs.crack(this.bug.level(), this.eggs, this.stamps);
            return;
        }
        CavarynEggs.wake(this.bug.level(), this.eggs, this.target);
        this.giveUpEggs();
    }

    private void giveUpEggs() {
        this.eggs = null;
        this.pack.leave(this.bug);
        this.wait = 20;
        this.repath = 0;
        this.begin(BugMove.NONE);
    }

    private void tryHit() {
        if (!this.hit && this.bug.getBoundingBox().inflate(0.25D).intersects(this.target.getBoundingBox())) {
            this.hit = true;
            this.bug.bite(this.target);
        }
    }

    private boolean inReach() {
        return this.bug.getBoundingBox().inflate(0.45D, 0.3D, 0.45D).intersects(this.target.getBoundingBox());
    }

    private boolean clearRun(Vec3 to) {
        Vec3 up = this.bug.toWorld(new Vec3(0.0D, 0.8D, 0.0D));
        return this.bug.level().clip(new ClipContext(this.bug.position().add(up), to.add(up), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this.bug)).getType() == HitResult.Type.MISS;
    }

    private void face(Vec3 spot) {
        Vec3 way = this.bug.toLocal(spot.subtract(this.bug.position()));
        if (way.horizontalDistanceSqr() < 1.0E-4D) {
            return;
        }
        float wanted = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90.0F;
        float yaw = Mth.approachDegrees(this.bug.getYRot(), wanted, 24.0F);
        this.bug.setYRot(yaw);
        this.bug.setYBodyRot(yaw);
        this.bug.setYHeadRot(yaw);
    }
}
