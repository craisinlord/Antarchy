package com.craisinlord.antarchy.content.entity.worm;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.WormEntity;
import com.craisinlord.antarchy.content.util.WormTow;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class WormHunt {
    private static final double DIG_SPEED = 0.35D;
    private static final double ROAM_SPEED = 0.1D;
    private static final int MEMORY = 200;
    private static final double HEIGHT_HEARD = 6.0D;
    private static final double LUNGE = 5.0D;
    private static final double REACH_UP = 1.5D;
    private static final double TOPPLE_NEAR = 0.8D;
    private static final double TOPPLE_FAR = 5.2D;
    private static final float TOPPLE_SHARE = 5.0F / 7.0F;
    private static final double THROW = 1.01D;
    private static final double HEADROOM = 4.5D;
    private static final double LEAP = 8.0D;
    private static final double LEAP_WIDE = 0.6D;
    private static final int LEAP_GAPE = 16;
    private static final int LEAP_AIR = 18;
    private static final double CUT_OFF_SPEED = 0.5D;
    private static final double RUNNING = 0.24D;
    private static final int STRIDE = 12;
    private static final double CLIMB_OUT = 4.38D;
    private static final double CHASE = 1.3D;
    private static final double SLAM_REACH = 2.9D;
    private static final int QUIET = 60;
    private static final float[] CLIMBS = {0.0F, 35.0F, -35.0F, 70.0F, -70.0F, 110.0F, -110.0F, 180.0F};
    private static final float[] TURNS = {0.0F, 35.0F, 70.0F, 105.0F, -35.0F, -70.0F, -105.0F};

    private final WormEntity worm;
    private final WormSnap snap;
    private final WormGrub grub;
    private final WormMeal meal;
    private final WormRide ride;
    private final WormPartEntity[] parts = new WormPartEntity[WormShape.POINTS];
    final Set<LivingEntity> struck = new HashSet<>();
    @Nullable
    Vec3 noise;
    private int noiseAge;
    @Nullable
    private Vec3 roam;
    int rest;
    private int side = 1;
    @Nullable
    private LivingEntity thrown;
    private int thrownTicks;
    @Nullable
    private Entity runner;
    private Vec3 pace = Vec3.ZERO;
    private int strides;
    private boolean leaping;
    private int leapRest;
    private int waited;
    private boolean climbing;
    private int quiet = QUIET;
    @Nullable
    private Vec3 home;
    @Nullable
    private Vec3 slamAt;

    public WormHunt(WormEntity worm) {
        this.worm = worm;
        this.snap = new WormSnap(this, worm);
        this.grub = new WormGrub(this, worm);
        this.meal = new WormMeal(this, worm);
        this.ride = new WormRide(this, worm);
    }

    WormGrub grub() {
        return this.grub;
    }

    public WormMeal meal() {
        return this.meal;
    }

    public WormRide ride() {
        return this.ride;
    }

    public boolean isScared() {
        return this.grub.isScared();
    }

    public void hurtBy(Vec3 from) {
        if (this.worm.getGrowthStage() == WormEntity.GrowthStage.SMALL) {
            this.grub.scare(from);
            return;
        }
        this.snap.duck();
        this.feel(from);
    }

    public void hear(Vec3 at) {
        this.hear(at, null);
    }

    public void hear(Vec3 at, @Nullable Entity maker) {
        if (this.worm.getGrowthStage() == WormEntity.GrowthStage.SMALL || Math.abs(at.y - this.worm.getY()) > HEIGHT_HEARD) {
            return;
        }
        if (maker != null && maker == this.runner && this.noise != null && this.noiseAge > 0 && this.noiseAge <= STRIDE) {
            Vec3 moved = at.subtract(this.noise).multiply(1.0D, 0.0D, 1.0D).scale(1.0D / this.noiseAge);
            boolean running = moved.length() > RUNNING && moved.length() < 1.0D;
            this.strides = running ? this.strides + 1 : 0;
            this.pace = moved;
        } else if (maker != this.runner || this.noiseAge > STRIDE) {
            this.strides = 0;
        }
        this.runner = maker;
        this.feel(at);
    }

    public void feel(Vec3 at) {
        this.noise = at;
        this.noiseAge = 0;
        this.quiet = 0;
    }

    public boolean shows(WormPartEntity part) {
        for (WormPartEntity mine : this.parts) {
            if (mine == part) {
                return true;
            }
        }
        return false;
    }

    public void tick() {
        this.cushion();
        if (this.worm.isPassenger()) {
            this.ride.drop();
            this.surface();
            return;
        }
        if (this.worm.isNoAi()) {
            return;
        }
        if (this.noise != null && ++this.noiseAge > MEMORY) {
            this.noise = null;
        }
        if (this.rest > 0) {
            this.rest--;
        }
        if (this.leapRest > 0) {
            this.leapRest--;
        }
        if (!this.worm.isLarge()) {
            this.worm.goalSelector().setControlFlag(Goal.Flag.MOVE, true);
        }
        this.tickShift();
        if (!this.ride.tick()) {
            switch (this.worm.getGrowthStage()) {
                case SMALL -> {
                    if (!this.meal.tick(this.grub.watch())) {
                        this.grub.tick();
                    }
                }
                case MEDIUM -> {
                    if (!this.meal.tick(this.noise != null || this.worm.getTarget() != null)) {
                        this.snap.tick();
                    }
                }
                case LARGE -> this.tickLarge();
            }
        }
        this.placeParts();
    }

    private void tickShift() {
        WormAct act = this.worm.act();
        if (act == WormAct.SINK && this.worm.actTicks() >= act.ticks) {
            this.worm.setAct(WormAct.BURIED);
        } else if (act == WormAct.RISE && this.worm.actTicks() >= act.ticks) {
            this.worm.setOnGround(true);
            this.worm.setAct(WormAct.SURFACE);
        }
    }

    private void tickLarge() {
        int clock = this.worm.actTicks();
        switch (this.worm.act()) {
            case SURFACE -> this.tickSurface();
            case DIVE -> {
                if (clock >= WormAct.DIVE.ticks) {
                    this.goUnder(3.5D);
                }
            }
            case BURIED -> this.tickBuried();
            case GAPE -> {
                if (this.leaping) {
                    this.aimLeap();
                    if (clock >= LEAP_GAPE) {
                        this.struck.clear();
                        this.leaping = false;
                        this.noise = null;
                        this.sound(AntarchySoundEvents.MOLEWORM_ATTACK.get(), 1.4F, 0.95F);
                        this.sound(this.worm.dirtSound(), 2.0F, 0.6F);
                        this.worm.setAct(WormAct.BREACH);
                    }
                    break;
                }
                this.aim();
                if (clock >= WormAct.GAPE.ticks) {
                    this.struck.clear();
                    this.sound(AntarchySoundEvents.MOLEWORM_ATTACK.get(), 1.4F, 0.8F);
                    this.sound(this.worm.dirtSound(), 2.0F, 0.6F);
                    this.worm.setAct(WormAct.BURST);
                }
            }
            case BURST -> {
                this.aim();
                if (clock <= 6) {
                    this.strikeBurst();
                }
                if (clock >= WormAct.BURST.ticks) {
                    this.worm.setAct(WormAct.TOPPLE);
                }
            }
            case TOPPLE -> {
                if (clock >= 16 && clock <= 18) {
                    this.strikeLine(TOPPLE_NEAR, TOPPLE_FAR, 0.55D, 1.4D, this.damage() * TOPPLE_SHARE);
                }
                if (clock == 17) {
                    this.sound(this.worm.dirtSound(), 2.0F, 0.5F);
                }
                if (clock >= WormAct.TOPPLE.ticks) {
                    this.sound(AntarchySoundEvents.MOLEWORM_DIG.get(), 1.0F, 0.75F);
                    this.worm.setAct(WormAct.RETREAT);
                }
            }
            case BREACH -> {
                if (clock >= 2 && clock <= 7) {
                    this.strikeLine(0.0D, 1.6D, LEAP_WIDE, 2.0D, this.damage());
                }
                if (clock >= 18 && clock <= 23) {
                    this.strikeLine(LEAP - 1.2D, LEAP, LEAP_WIDE, 2.0D, this.damage());
                }
                if (clock == 20) {
                    this.sound(this.worm.dirtSound(), 2.0F, 0.5F);
                    this.sound(AntarchySoundEvents.MOLEWORM_DIG.get(), 1.0F, 0.75F);
                }
                if (clock >= WormAct.BREACH.ticks) {
                    this.rest = 20;
                    this.leapRest = 60;
                    this.goUnder(LEAP);
                }
            }
            case CLIMB -> {
                if (clock >= WormAct.CLIMB.ticks) {
                    Vec3 out = this.forward(this.worm.position(), CLIMB_OUT);
                    Vec3 floor = this.stand(out);
                    boolean level = floor != null && Math.abs(floor.y - out.y) <= 0.6D;
                    this.worm.setPos(level ? floor : out);
                    this.worm.setOnGround(level);
                    this.waited = 0;
                    this.rest = 10;
                    this.worm.setAct(WormAct.SURFACE);
                }
            }
            case SLAM -> {
                if (clock <= 6 && this.slamAt != null && this.flatDistance(this.slamAt) > 0.4D) {
                    this.worm.face(Mth.approachDegrees(this.worm.getYRot(), this.yawTo(this.slamAt), 35.0F));
                }
                if (clock == 22 || clock == 23) {
                    this.strikeLine(0.0D, SLAM_REACH, 0.55D, 1.6D, this.damage() * TOPPLE_SHARE);
                }
                if (clock == 23) {
                    this.sound(this.worm.breakSound(WormLoam.floorState(this.worm.level(), this.worm.position())), 2.0F, 0.5F);
                }
                if (clock >= WormAct.SLAM.ticks) {
                    this.rest = 12;
                    this.worm.setOnGround(true);
                    this.worm.setAct(WormAct.SURFACE);
                }
            }
            case RETREAT -> {
                if (clock >= WormAct.RETREAT.ticks) {
                    this.rest = 12;
                    this.worm.setAct(WormAct.BURIED);
                }
            }
            default -> this.surface();
        }
    }

    void surface() {
        if (this.worm.act() != WormAct.SURFACE) {
            this.worm.setAct(WormAct.SURFACE);
        }
        this.hideParts();
    }

    void goUnder(double far) {
        Vec3 in = this.find(this.forward(this.worm.position(), far));
        if (in != null) {
            this.worm.setPos(in);
        }
        this.waited = 0;
        this.worm.setAct(WormAct.BURIED);
    }

    private void tickSurface() {
        boolean chasing = this.noise != null && this.isBeyond(this.noise);
        this.worm.goalSelector().setControlFlag(Goal.Flag.MOVE, this.quiet >= QUIET && this.home == null);
        if (!this.worm.onGround() || this.worm.isInWater()) {
            if (this.noise != null) {
                this.crawlTo(this.noise, CHASE);
            }
            return;
        }
        if (this.noise != null && !chasing || this.quiet >= QUIET) {
            Vec3 here = this.find(this.worm.position());
            if (here != null && Math.abs(here.y - this.worm.getY()) <= 0.6D) {
                this.enter(here);
                return;
            }
        }
        if (this.noise != null) {
            this.home = null;
            double up = this.noise.y - this.worm.getY();
            if (this.rest <= 0 && this.flatDistance(this.noise) <= SLAM_REACH && up > -1.5D && up < 1.5D && !this.isCrowded()) {
                this.stop();
                this.slamAt = this.noise;
                this.noise = null;
                this.struck.clear();
                this.sound(AntarchySoundEvents.MOLEWORM_ATTACK.get(), 1.2F, 1.0F);
                this.worm.setAct(WormAct.SLAM);
                return;
            }
            if (this.flatDistance(this.noise) < 1.6D && Math.abs(up) < 1.5D) {
                this.worm.getNavigation().stop();
                return;
            }
            if (++this.quiet < QUIET || chasing && this.flatDistance(this.noise) > SLAM_REACH) {
                this.crawlTo(this.noise, CHASE);
                return;
            }
            this.noise = null;
        }
        if (++this.quiet >= QUIET && this.worm.tickCount % 40 == 0) {
            this.home = this.nearestLoam();
        }
        if (this.home != null) {
            this.crawlTo(this.home, 1.0D);
        }
    }

    @Nullable
    Vec3 loamHere() {
        Vec3 here = this.find(this.worm.position());
        return here != null && Math.abs(here.y - this.worm.getY()) <= 0.6D ? here : null;
    }

    boolean goHome() {
        if (this.worm.tickCount % 40 == 0) {
            this.home = this.nearestLoam();
        }
        if (this.home == null) {
            return false;
        }
        this.crawlTo(this.home, 1.0D);
        return true;
    }

    void calm() {
        this.noise = null;
        this.quiet = QUIET;
        this.rest = 40;
    }

    void emerge() {
        float yaw = this.worm.getRandom().nextFloat() * 360.0F;
        if (this.climbOut(yaw)) {
            this.quiet = 0;
            this.home = this.forward(this.worm.position(), 9.0D);
        }
    }

    void enter(Vec3 here) {
        this.stop();
        this.home = null;
        this.worm.setTarget(null);
        if (this.worm.tickCount <= 5) {
            this.worm.setPos(here);
            this.worm.setAct(WormAct.BURIED);
        } else {
            this.sound(AntarchySoundEvents.MOLEWORM_DIG.get(), 1.0F, 0.8F);
            this.worm.setAct(switch (this.worm.getGrowthStage()) {
                case SMALL -> WormAct.SINK;
                case MEDIUM -> WormAct.DUCK;
                case LARGE -> WormAct.DIVE;
            });
        }
    }

    void stop() {
        this.worm.getNavigation().stop();
        this.worm.setDeltaMovement(Vec3.ZERO);
    }

    void crawlTo(Vec3 to, double speed) {
        if (this.worm.tickCount % 10 == 0) {
            this.worm.getNavigation().moveTo(to.x, to.y, to.z, speed);
        }
        if (this.worm.getNavigation().isDone()) {
            this.worm.getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
        }
    }

    public boolean isClimbing() {
        double up = this.noise == null ? -1.0D : this.noise.y - this.worm.getY();
        this.climbing = up > 1.0D || this.climbing && !this.worm.onGround() && up > -0.5D;
        return this.climbing;
    }

    @Nullable
    private Vec3 nearestLoam() {
        for (int far = 2; far <= 24; far += 2) {
            for (int i = 0; i < 12; i++) {
                Vec3 at = this.worm.position().add(direction(i * 30.0F).scale(far));
                Vec3 loam = this.find(at);
                if (loam != null) {
                    return loam;
                }
            }
        }
        return null;
    }

    private boolean isBeyond(Vec3 at) {
        return !this.isLevel(at) || this.isOffLoam(at) || this.isLow(at);
    }

    boolean isLevel(Vec3 at) {
        return Math.abs(at.y - this.worm.getY()) <= REACH_UP;
    }

    private boolean isOffLoam(Vec3 at) {
        return WormLoam.surface(this.worm.level(), at.x, at.y, at.z) == null;
    }

    private boolean isLow(Vec3 at) {
        return !WormLoam.isRoomy(this.worm.level(), at, HEADROOM);
    }

    boolean climbOut(float want) {
        for (float turn : CLIMBS) {
            Vec3 way = direction(want + turn);
            Vec3 end = this.worm.position().add(way.scale(CLIMB_OUT));
            boolean free = this.stand(end) != null || this.stand(end.subtract(0.0D, 4.0D, 0.0D)) != null;
            for (int far = 1; far <= 6 && free; far++) {
                Vec3 at = this.worm.position().add(way.scale(far));
                free = WormLoam.isClear(this.worm.level(), at.add(0.0D, 0.1D, 0.0D)) && WormLoam.isClear(this.worm.level(), at.add(0.0D, 1.1D, 0.0D));
            }
            if (free) {
                this.worm.face(want + turn);
                this.sound(AntarchySoundEvents.MOLEWORM_DIG.get(), 1.2F, 0.75F);
                this.worm.setAct(WormAct.CLIMB);
                return true;
            }
        }
        return false;
    }

    private boolean isRunning() {
        return this.noise != null && this.strides >= 3 && this.noiseAge <= STRIDE;
    }

    private Vec3 runnerIn(int ticks) {
        return this.noise.add(this.pace.scale(this.noiseAge + ticks));
    }

    private boolean cutOff() {
        if (this.leapRest > 0 || this.rest > 0 || !this.isRunning()) {
            return false;
        }
        Vec3 to = this.runnerIn(LEAP_GAPE + LEAP_AIR);
        double far = this.flatDistance(to);
        if (far >= LEAP - 1.2D && far <= LEAP + 0.8D && !this.isCrowded() && this.canLeap(this.yawTo(to))) {
            this.worm.face(this.yawTo(to));
            this.leaping = true;
            this.sound(AntarchySoundEvents.MOLEWORM_AMBIENT.get(), 1.6F, 0.95F);
            this.worm.setAct(WormAct.GAPE);
            return true;
        }
        Vec3 spot = to.subtract(this.worm.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(far - LEAP).add(this.worm.position());
        return this.flatDistance(spot) > 0.1D && this.dig(spot, CUT_OFF_SPEED);
    }

    private void aimLeap() {
        if (!this.isRunning()) {
            return;
        }
        float yaw = this.yawTo(this.runnerIn(LEAP_GAPE - Math.min(LEAP_GAPE, this.worm.actTicks()) + LEAP_AIR));
        float turned = Mth.approachDegrees(this.worm.getYRot(), yaw, 12.0F);
        if (this.canLeap(turned)) {
            this.worm.face(turned);
        }
    }

    private boolean canLeap(float yaw) {
        Vec3 from = this.worm.position();
        Vec3 way = direction(yaw);
        Vec3 land = this.find(from.add(way.scale(LEAP)));
        if (land == null || Math.abs(land.y - from.y) > 0.6D) {
            return false;
        }
        for (float[] row : WormShape.BREACH) {
            int head = row.length - 2;
            Vec3 at = from.add(way.x * row[head], row[head + 1], way.z * row[head]);
            if (row[head + 1] > 0.4D && !(WormLoam.isClear(this.worm.level(), at) && WormLoam.isClear(this.worm.level(), at.add(0.0D, 0.7D, 0.0D)))) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    Vec3 stand(Vec3 at) {
        return WormLoam.ground(this.worm.level(), at.x, at.y, at.z);
    }

    private void tickBuried() {
        if (this.find(this.worm.position()) == null) {
            this.surface();
            return;
        }
        if (this.noise == null) {
            this.wander();
            return;
        }
        this.roam = null;
        if (this.cutOff()) {
            return;
        }
        double far = this.flatDistance(this.noise);
        boolean low = this.isLow(this.noise) || far <= LUNGE && this.isLow(this.worm.position());
        boolean atEdge = this.isAtEdge(far);
        this.waited = low || !atEdge && this.isBeyond(this.noise) ? this.waited + 1 : 0;
        boolean moved = !(low && far < 6.5D) && far > 0.5D && !atEdge && this.dig(this.noise, DIG_SPEED);
        boolean inReach = !low && far <= LUNGE && this.isLevel(this.noise);
        if (!inReach && this.waited >= (low ? 20 : 60) && this.rest <= 0 && this.waited % 10 == 0 && this.climbOut(this.yawTo(this.noise))) {
            return;
        }
        if (moved && !(inReach && this.waited >= 60) || low || this.rest > 0) {
            return;
        }
        if (!inReach || this.isCrowded()) {
            return;
        }
        if (far > 1.0D) {
            this.worm.face(this.yawTo(this.noise));
        }
        this.noise = null;
        this.sound(AntarchySoundEvents.MOLEWORM_AMBIENT.get(), 1.6F, 0.85F);
        this.worm.setAct(WormAct.GAPE);
    }

    private boolean isAtEdge(double far) {
        return far <= LUNGE && this.isLevel(this.noise) && WormLoam.surface(this.worm.level(), this.noise.x, this.noise.y, this.noise.z) == null
                && this.find(this.worm.position().add(direction(this.yawTo(this.noise)).scale(DIG_SPEED + 0.6D))) == null;
    }

    void wander() {
        if (this.roam != null) {
            if (this.flatDistance(this.roam) < 0.5D || !this.dig(this.roam, ROAM_SPEED)) {
                this.roam = null;
                this.rest = 60 + this.worm.getRandom().nextInt(120);
            }
            return;
        }
        if (this.rest <= 0) {
            double turn = this.worm.getRandom().nextDouble() * Math.PI * 2.0D;
            double far = 3.0D + this.worm.getRandom().nextDouble() * 6.0D;
            this.roam = this.worm.position().add(Math.cos(turn) * far, 0.0D, Math.sin(turn) * far);
        }
    }

    boolean dig(Vec3 to, double speed) {
        Vec3 from = this.worm.position();
        double step = Math.min(speed, this.flatDistance(to));
        float want = this.yawTo(to);
        for (float turn : TURNS) {
            float yaw = want + turn * this.side;
            Vec3 next = this.find(from.add(direction(yaw).scale(step)));
            if (next == null || step >= speed && this.find(from.add(direction(yaw).scale(step + 0.6D))) == null) {
                continue;
            }
            if (Math.abs(turn) > 90.0F) {
                if (next.distanceToSqr(to) > from.distanceToSqr(to) && this.flatDistance(to) <= LUNGE) {
                    return false;
                }
                if (this.worm.getRandom().nextInt(20) == 0) {
                    this.side = -this.side;
                }
            }
            this.worm.face(yaw);
            this.worm.setPos(next);
            if (this.worm.tickCount % (speed > 0.2D ? 8 : 24) == 0) {
                this.sound(AntarchySoundEvents.MOLEWORM_DIG.get(), speed > 0.2D ? 0.8F : 0.35F, 0.8F);
            }
            return true;
        }
        return false;
    }

    private boolean isCrowded() {
        return !this.worm.level().getEntitiesOfClass(WormEntity.class, this.worm.getBoundingBox().inflate(16.0D),
                other -> other != this.worm && other.act().isAmbush()).isEmpty();
    }

    void aim() {
        if (this.noise != null && this.flatDistance(this.noise) > 0.6D) {
            this.worm.face(Mth.approachDegrees(this.worm.getYRot(), this.yawTo(this.noise), 20.0F));
        }
    }

    private void strikeBurst() {
        Vec3 at = this.worm.position();
        for (LivingEntity victim : this.near(new AABB(at, at).inflate(2.5D, 0.0D, 2.5D).expandTowards(0.0D, 4.5D, 0.0D))) {
            if (this.flatDistance(victim.position()) > 1.0D + victim.getBbWidth() * 0.5D || !this.struck.add(victim)
                    || !this.worm.strike(victim, this.damage())) {
                continue;
            }
            Vec3 motion = victim.getDeltaMovement();
            this.worm.fling(victim, new Vec3(motion.x * 0.4D, THROW, motion.z * 0.4D));
            this.thrown = victim;
            this.thrownTicks = 60;
        }
    }

    void strikeLine(double near, double far, double wide, double high, float damage) {
        Vec3 at = this.worm.position();
        Vec3 way = this.worm.forwardFlat();
        for (LivingEntity victim : this.near(new AABB(at, at).inflate(10.0D, 0.0D, 10.0D).expandTowards(0.0D, high, 0.0D))) {
            Vec3 to = victim.position().subtract(at).multiply(1.0D, 0.0D, 1.0D);
            double along = WormTow.clamp(to.dot(way), near, far);
            if (to.distanceTo(way.scale(along)) <= wide + victim.getBbWidth() * 0.5D && this.struck.add(victim)) {
                this.worm.strike(victim, damage);
            }
        }
    }

    private List<LivingEntity> near(AABB box) {
        return this.worm.level().getEntitiesOfClass(LivingEntity.class, box, victim -> victim.isAlive() && !(victim instanceof WormEntity));
    }

    float damage() {
        return (float) this.worm.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private void cushion() {
        if (this.thrown == null) {
            return;
        }
        this.thrown.resetFallDistance();
        if (--this.thrownTicks <= 0 || this.thrownTicks < 50 && this.thrown.onGround()) {
            this.thrown = null;
        }
    }

    @Nullable
    float[] row() {
        float[][] shape = switch (this.worm.act()) {
            case BURST -> WormShape.BURST;
            case TOPPLE -> WormShape.TOPPLE;
            case RETREAT -> WormShape.RETREAT;
            case BREACH -> WormShape.BREACH;
            case CLIMB -> WormShape.CLIMB_OUT;
            case DIVE -> WormShape.DIVE;
            case SLAM, SURFACE, RUN -> WormShape.SLAM;
            default -> null;
        };
        if (shape == null) {
            return null;
        }
        int clock = this.worm.act().isAbove() ? 0 : Math.max(0, this.worm.actTicks() - this.worm.act().blend);
        return shape[Math.min(clock, shape.length - 1)];
    }

    private void placeParts() {
        float[] now = this.worm.isLarge() ? this.row() : null;
        if (now == null) {
            this.hideParts();
            return;
        }
        for (int i = 0; i < this.parts.length; i++) {
            Vec3 at = this.forward(this.worm.position(), now[i * 2]).add(0.0D, now[i * 2 + 1] - WormPartEntity.SIZE * 0.5D, 0.0D);
            WormPartEntity part = this.parts[i];
            if (part != null && !part.isRemoved()) {
                part.setPos(at);
                continue;
            }
            part = WormPartEntity.create(this.worm.level());
            this.parts[i] = part;
            if (part != null) {
                part.belongTo(this.worm);
                part.setPos(at);
                this.worm.level().addFreshEntity(part);
            }
        }
    }

    public void hideParts() {
        for (int i = 0; i < this.parts.length; i++) {
            if (this.parts[i] != null) {
                this.parts[i].discard();
                this.parts[i] = null;
            }
        }
    }

    @Nullable
    Vec3 find(Vec3 at) {
        return WormLoam.surface(this.worm.level(), at.x, this.worm.getY(), at.z);
    }

    Vec3 forward(Vec3 from, double far) {
        return from.add(this.worm.forwardFlat().scale(far));
    }

    double flatDistance(Vec3 to) {
        return Math.hypot(to.x - this.worm.getX(), to.z - this.worm.getZ());
    }

    float yawTo(Vec3 to) {
        return (float) (Mth.atan2(to.z - this.worm.getZ(), to.x - this.worm.getX()) * Mth.RAD_TO_DEG) - 90.0F;
    }

    static Vec3 direction(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw);
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        this.worm.playSound(sound, volume * this.worm.loudness(), pitch * this.worm.shrillness() * (0.95F + this.worm.getRandom().nextFloat() * 0.1F));
    }
}
