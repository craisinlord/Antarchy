package com.craisinlord.antarchy.content.entity.bug;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.SpitBugEntity;
import com.craisinlord.antarchy.content.entity.SpitBugProjectileEntity;
import com.craisinlord.antarchy.content.entity.SpringbugEntity;
import com.craisinlord.antarchy.content.util.BlockSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class SpitBugFight {
    private static final int SPIT_TICKS = 20;
    private static final int SPIT_RELEASE = 8;
    private static final int LOB_TICKS = 28;
    private static final int BOMB_TICKS = 22;
    private static final int BOMB_EVERY = 50;
    private static final double LOB_RANGE = 18.0D;
    private static final double CLOSE = 4.0D;
    private static final double COMFORTABLE = 12.0D;
    private static final int SKID_TICKS = 22;
    private static final double SKATE_SPEED = 0.55D;
    private static final double SKATE_REACH = 1.1D;
    private static final double SKATE_RANGE = 22.0D;
    private static final double GOO_GAP = 4.6D;
    private static final double ROAD_STEP = 4.2D;
    private static final double ROAD_START = 2.4D;
    private static final int ROAD_TICKS = 18;
    private static final int ROAD_PAUSE = 8;
    private static final int ROAD_SHOTS = 4;
    private static final int DUCK_TICKS = 19;
    private static final double RECOIL_FAR = 6.0D;
    private static final double RECOIL_LEAST = 3.0D;
    private static final int RECOIL_AIR_TICKS = 13;
    private static final double RECOIL_SPLASH = 1.8D;
    private static final int GULP_TICKS = 40;
    private static final int SWOLLEN_FROM = 8;
    private static final double DRINK_RANGE = 8.0D;
    private static final int SWEEP_TICKS = 20;
    private static final int SPEW_TICKS = 28;
    private static final double SPEW_RANGE = 9.0D;
    private static final double SPEW_PUDDLES = 7.4D;
    private static final double SWEEP = 1.0D;
    private static final double SPEW_HALF_ANGLE = 0.16D;
    private static final int HITS_TO_POP = 3;
    private static final int POP_DAZE = 60;
    private static final int POP_NO_SPIT = 160;
    private static final double POP_RANGE = 5.0D;
    private static final int POP_GOOP_TICKS = 100;
    private static final int FALL_DAZE = 55;
    private static final int RESCUE_AFTER = 40;
    private static final int MOST_PUDDLES = 8;
    private static final double TEAM_RANGE = 24.0D;
    private static final int OUT_OF_REACH_TICKS = 80;
    private static final double OUT_OF_REACH = 9.0D;
    private static final float SKATE_POWER = 1.2F;
    private static final float SPEW_POWER = 1.0F;
    private static final float RECOIL_POWER = 0.8F;

    private final SpitBugEntity bug;
    private final BugFlight flight = new BugFlight();
    private final BugTrack track = new BugTrack();
    private final Set<Entity> struck = new HashSet<>();
    private final ArrayDeque<SpitBugProjectileEntity> goo = new ArrayDeque<>();
    private final List<Vec3> road = new ArrayList<>();

    private int clock;
    private int age;
    private int wait = 20;
    private int noSpit;
    private int noRecoil;
    private int noGulp = 100;
    private int dazeFor;
    private int shots;
    private int roadShots;
    private int shotTicks = LOB_TICKS;
    private int hits;
    private int lastHit = -100;
    private int outOfReach;
    private int noLift;
    private float sweepFrom;
    private Vec3 aim = Vec3.ZERO;
    @Nullable
    private SpringbugEntity partner;
    @Nullable
    private SpringbugEntity rescuing;
    @Nullable
    private Vec3 answeredStomp;

    public SpitBugFight(SpitBugEntity bug) {
        this.bug = bug;
    }

    public boolean busy() {
        return this.bug.state() != SpitBugState.NONE || this.target() != null;
    }

    public boolean drinking() {
        return this.bug.state() == SpitBugState.GULP || this.bug.state() == SpitBugState.SPEW;
    }

    public boolean dazed() {
        return this.bug.state() == SpitBugState.DAZED;
    }

    public boolean wantsRescue() {
        return this.dazed() && this.age >= RESCUE_AFTER && this.clock - this.lastHit >= RESCUE_AFTER && !this.bug.isPassenger();
    }

    public boolean wantsLift() {
        return this.outOfReach > OUT_OF_REACH_TICKS && this.noLift <= 0 && !this.bug.isPassenger()
                && (this.bug.state() == SpitBugState.NONE || this.bug.state() == SpitBugState.SPIT);
    }

    public void liftedOff() {
        this.outOfReach = 0;
        this.hits = 0;
        this.wait = 30;
        this.noLift = 700;
        this.bug.getNavigation().stop();
        if (this.bug.state() == SpitBugState.SPIT) {
            this.set(SpitBugState.NONE);
        }
    }

    public void dropped(boolean hard) {
        this.hits = 0;
        this.bug.fallDistance = 0.0F;
        if (hard) {
            this.daze(FALL_DAZE);
        }
    }

    public void passed(LivingEntity prey) {
        if (this.bug.state() == SpitBugState.NONE || this.bug.state() == SpitBugState.SPIT) {
            this.bug.setTarget(prey);
            if (!this.skate(prey.position())) {
                this.wait = 0;
            }
        }
    }

    public void tick() {
        this.clock++;
        this.age++;
        this.wait = Math.max(0, this.wait - 1);
        this.noSpit = Math.max(0, this.noSpit - 1);
        this.noRecoil = Math.max(0, this.noRecoil - 1);
        this.noGulp = Math.max(0, this.noGulp - 1);
        this.noLift = Math.max(0, this.noLift - 1);
        LivingEntity target = this.target();
        this.track.tick(target);
        this.watchReach(target);
        if (this.clock % 10 == 1) {
            this.partner = this.findPartner();
        }
        switch (this.bug.state()) {
            case NONE -> {
                if (target != null && this.bug.getVehicle() instanceof SpringbugEntity) {
                    this.bombard(target);
                } else if (target != null) {
                    this.think(target);
                }
            }
            case SPIT -> this.spit(target);
            case SKID -> this.skid();
            case SLIDE -> this.slide();
            case DUCK -> this.duck(target);
            case RECOIL -> {
                this.bug.impulse();
                if (this.flight.step(this.bug, this.bug.up()) == Direction.DOWN || this.age > 60 || this.bug.isInWater()) {
                    this.bug.playSound(BlockSounds.vanilla("block.slime_block.fall"), 0.8F, 1.0F);
                    this.rest(25);
                }
            }
            case GULP -> this.gulp(target);
            case SPEW -> this.spew();
            case DAZED -> {
                if (this.age >= this.dazeFor) {
                    this.rest(20);
                }
            }
        }
    }

    private boolean layRoad(LivingEntity target, boolean canThrow) {
        if (this.skate(target.position())) {
            this.roadShots = 0;
            return true;
        }
        Vec3 spot = canThrow && this.noSpit <= 0 ? this.nextRoadSpot(target.position()) : null;
        if (spot == null) {
            this.roadShots = 0;
            return false;
        }
        this.lob(spot, ROAD_TICKS);
        this.roadShots--;
        return true;
    }

    private void watchReach(@Nullable LivingEntity target) {
        if (target == null || this.bug.isPassenger()) {
            this.outOfReach = 0;
        } else if (this.bug.distanceTo(target) > OUT_OF_REACH || Math.abs(target.getY() - this.bug.getY()) > 4.0D) {
            this.outOfReach++;
        } else {
            this.outOfReach = Math.max(0, this.outOfReach - 2);
        }
    }

    private void think(LivingEntity target) {
        double far = this.bug.distanceTo(target);
        boolean sees = this.bug.getSensing().hasLineOfSight(target);
        if (this.helpPartner(target)) {
            return;
        }
        if (far < CLOSE && sees && this.noRecoil <= 0 && this.bug.onGround()) {
            if (this.roomBehind(target) >= RECOIL_LEAST) {
                this.bug.getNavigation().stop();
                this.set(SpitBugState.DUCK);
                this.bug.playSound(AntarchySoundEvents.SPIT_BUG_IDLE.get(), 1.0F, 0.7F);
                return;
            }
            this.noRecoil = 40;
            this.wait = Math.max(this.wait, 40);
        }
        if (this.wait <= 0) {
            if (this.roadShots > 0 && this.layRoad(target, sees && far < LOB_RANGE)) {
                return;
            }
            float roll = this.random().nextFloat();
            if (this.noGulp <= 0 && roll < 0.35F && far < SPEW_RANGE + 3.0D && sees && this.drinks().size() >= 2) {
                this.startGulp();
                return;
            }
            if (roll < 0.7F && far > CLOSE && this.skate(target.position())) {
                return;
            }
            if (this.noSpit <= 0 && far < LOB_RANGE && sees) {
                if (this.shots % 3 == 2) {
                    this.roadShots = ROAD_SHOTS;
                    if (this.layRoad(target, true)) {
                        return;
                    }
                }
                Vec3 lead = this.random().nextBoolean() ? this.track.speed().scale(SPIT_RELEASE + LOB_TICKS) : Vec3.ZERO;
                this.lob(target.position().add(lead), LOB_TICKS);
                return;
            }
        }
        if (far > COMFORTABLE || !sees) {
            this.bug.chase(target, 1.0D);
        } else {
            this.bug.getNavigation().stop();
            this.faceTo(target.position(), 12.0F);
        }
    }

    @Nullable
    private SpringbugEntity findPartner() {
        SpringbugEntity nearest = null;
        for (SpringbugEntity other : this.level().getEntitiesOfClass(SpringbugEntity.class, this.bug.getBoundingBox().inflate(TEAM_RANGE), LivingEntity::isAlive)) {
            boolean needsHelp = other.fight().onItsBack() && (nearest == null || !nearest.fight().onItsBack());
            if (nearest == null || needsHelp || this.bug.distanceToSqr(other) < this.bug.distanceToSqr(nearest) && other.fight().onItsBack() == nearest.fight().onItsBack()) {
                nearest = other;
            }
        }
        return nearest;
    }

    private boolean helpPartner(LivingEntity target) {
        SpringbugEntity friend = this.partner;
        if (friend == null || !friend.isAlive()) {
            return false;
        }
        if (friend.fight().onItsBack() && this.skate(friend.position())) {
            this.rescuing = friend;
            return true;
        }
        Vec3 stomp = friend.fight().stompSpot();
        if (stomp == null || stomp.equals(this.answeredStomp) || this.noSpit > 0 || friend.getTarget() != target) {
            return false;
        }
        this.answeredStomp = stomp;
        int ticks = friend.fight().ticksToStomp() - SPIT_RELEASE;
        if (ticks < 12 || BugFlight.flat(this.bug.position(), stomp) > LOB_RANGE) {
            return false;
        }
        Vec3 heading = this.track.speed();
        Vec3 side = heading.lengthSqr() > 0.0025D ? heading.normalize() : BugFlight.flatWay(this.bug.position(), stomp).yRot((float) (Math.PI * 0.5D * (this.random().nextBoolean() ? 1.0D : -1.0D)));
        this.lob(new Vec3(stomp.x, target.getY(), stomp.z).add(side.scale(3.4D)), ticks);
        return true;
    }

    private void bombard(LivingEntity target) {
        this.faceTo(target.position(), 20.0F);
        if (this.wait <= 0 && this.noSpit <= 0 && BugFlight.flat(this.bug.position(), target.position()) < 7.0D) {
            this.lob(target.position(), BOMB_TICKS);
        }
    }

    private void lob(Vec3 spot, int ticks) {
        this.aim = spot;
        this.shotTicks = ticks;
        this.bug.getNavigation().stop();
        this.set(SpitBugState.SPIT);
        this.bug.playSound(AntarchySoundEvents.SPIT_BUG_IDLE.get(), 0.9F, 0.8F);
    }

    private void spit(@Nullable LivingEntity target) {
        boolean carried = this.bug.isPassenger();
        if (carried && target != null && this.age < SPIT_RELEASE) {
            this.aim = target.position();
        }
        this.faceTo(this.aim, 30.0F);
        if (this.age == SPIT_RELEASE) {
            Vec3 mouth = this.mouth();
            SpitBugProjectileEntity glob = this.bug.newGoo();
            glob.launch(mouth, SpitBugProjectileEntity.throwTo(mouth, this.aim, this.roomForArc(mouth, this.shotTicks)));
            this.level().addFreshEntity(glob);
            this.remember(glob);
            this.shots++;
            this.bug.playSound(AntarchySoundEvents.SPIT_BUG_SPIT.get(), 1.0F, 0.85F + this.random().nextFloat() * 0.15F);
        }
        if (this.age >= SPIT_TICKS) {
            this.rest(carried ? BOMB_EVERY - SPIT_TICKS : this.roadShots > 0 ? ROAD_PAUSE : 35 + this.random().nextInt(20));
        }
    }

    private int roomForArc(Vec3 mouth, int ticks) {
        for (int shorter = ticks; shorter > 12; shorter -= 4) {
            double top = SpitBugProjectileEntity.throwTo(mouth, this.aim, shorter).y * shorter * 0.25D + 0.5D;
            if (top <= 0.5D || this.clear(mouth, mouth.add(0.0D, top, 0.0D))) {
                return shorter;
            }
        }
        return Math.min(ticks, 12);
    }

    private Vec3 mouth() {
        return this.bug.position()
                .add(0.0D, this.bug.getBbHeight() * 0.5D, 0.0D)
                .add(BugFlight.facing(this.bug.getYRot()).scale(1.5D));
    }

    private void remember(SpitBugProjectileEntity glob) {
        this.goo.removeIf(Entity::isRemoved);
        this.goo.addLast(glob);
        while (this.goo.size() > MOST_PUDDLES) {
            this.goo.removeFirst().dryUp();
        }
    }

    private void puddle(Vec3 near) {
        Vec3 floor = this.floorUnder(near.add(0.0D, this.bug.up(), 0.0D), 6.0D);
        if (floor == null) {
            return;
        }
        SpitBugProjectileEntity splat = this.bug.newGoo();
        splat.splat(floor);
        this.level().addFreshEntity(splat);
        this.remember(splat);
    }

    private boolean skate(Vec3 to) {
        if (!this.bug.onGround() || this.bug.isPassenger()) {
            return false;
        }
        List<Vec3> found = this.findRoad(this.bug.position(), to);
        if (found.isEmpty()) {
            return false;
        }
        this.road.clear();
        this.road.addAll(found);
        this.rescuing = null;
        this.struck.clear();
        this.bug.getNavigation().stop();
        this.set(SpitBugState.SKID);
        this.bug.playSound(AntarchySoundEvents.SPIT_BUG_IDLE.get(), 1.0F, 1.25F);
        return true;
    }

    private List<Vec3> findRoad(Vec3 from, Vec3 to) {
        List<Vec3> way = this.roadTowards(from, to);
        if (way.isEmpty()) {
            return way;
        }
        Vec3 last = way.get(way.size() - 1);
        if (BugFlight.flat(last, to) > 3.2D || BugFlight.flat(last, from) < 2.5D) {
            return List.of();
        }
        if (BugFlight.flat(last, to) < 2.2D) {
            way.set(way.size() - 1, new Vec3(to.x, last.y, to.z));
        }
        return way;
    }

    @Nullable
    private Vec3 nextRoadSpot(Vec3 to) {
        Vec3 here = this.bug.position();
        List<Vec3> way = this.roadTowards(here, to);
        Vec3 end = way.isEmpty() ? here : way.get(way.size() - 1);
        double left = BugFlight.flat(end, to);
        if (left < 2.5D) {
            return null;
        }
        Vec3 spot = end.add(BugFlight.flatWay(end, to).scale(Math.min(left, way.isEmpty() ? ROAD_START : ROAD_STEP)));
        return this.floorUnder(spot.add(0.0D, this.bug.up(), 0.0D), 4.0D);
    }

    private List<Vec3> roadTowards(Vec3 from, Vec3 to) {
        List<Vec3> all = new ArrayList<>();
        for (SpitBugProjectileEntity one : Goo.puddles(this.level(), from, SKATE_RANGE)) {
            all.add(one.position());
        }
        all.sort(Comparator.comparingDouble(spot -> BugFlight.flat(spot, from)));
        if (all.isEmpty() || BugFlight.flat(all.get(0), from) > 3.0D) {
            return new ArrayList<>();
        }
        int[] previous = new int[all.size()];
        boolean[] seen = new boolean[all.size()];
        ArrayDeque<Integer> open = new ArrayDeque<>();
        open.add(0);
        previous[0] = -1;
        seen[0] = true;
        int best = 0;
        while (!open.isEmpty()) {
            int one = open.poll();
            if (BugFlight.flat(all.get(one), to) < BugFlight.flat(all.get(best), to)) {
                best = one;
            }
            for (int next = 0; next < all.size(); next++) {
                if (!seen[next] && BugFlight.flat(all.get(one), all.get(next)) < GOO_GAP && Math.abs(all.get(one).y - all.get(next).y) < 1.3D) {
                    seen[next] = true;
                    previous[next] = one;
                    open.add(next);
                }
            }
        }
        List<Vec3> way = new ArrayList<>();
        way.add(all.get(best));
        for (int one = best; one >= 0; one = previous[one]) {
            if (one != best && BugFlight.flat(all.get(one), from) > 1.0D) {
                way.add(0, all.get(one));
            }
        }
        return way;
    }

    private void skid() {
        this.faceTo(this.road.get(0), 20.0F);
        if (this.age % 4 == 0) {
            this.splash(this.bug.position(), 5, 0.9D);
            this.bug.playSound(BlockSounds.vanilla("block.slime_block.step"), 0.6F, 1.4F);
        }
        if (this.age >= SKID_TICKS) {
            this.set(SpitBugState.SLIDE);
            this.bug.playSound(BlockSounds.vanilla("block.slime_block.place"), 1.0F, 0.7F);
        }
    }

    private void slide() {
        Vec3 here = this.bug.position();
        Vec3 next = this.road.get(0);
        double left = BugFlight.flat(here, next);
        double speed = this.road.size() == 1 ? Math.max(0.2D, Math.min(SKATE_SPEED, left * 0.35D)) : SKATE_SPEED;
        Vec3 way = BugFlight.flatWay(here, next);
        this.bug.impulse();
        this.bug.move(MoverType.SELF, way.scale(Math.min(speed, left)).add(0.0D, -0.3D * this.bug.up(), 0.0D));
        this.faceTo(next, 30.0F);
        this.bug.fallDistance = 0.0F;
        if (this.age % 2 == 0) {
            this.splash(this.bug.position(), 3, 0.5D);
        }
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, this.bug.getBoundingBox().inflate(0.3D), this::isPrey)) {
            if (BugFlight.flat(victim.position(), this.bug.position()) <= SKATE_REACH + victim.getBbWidth() * 0.5D && this.struck.add(victim)
                    && this.bug.strike(victim, this.damage(SKATE_POWER))) {
                victim.push(way.x * 0.7D, 0.25D, way.z * 0.7D);
                EntityMotionSync.mark(victim);
            }
        }
        if (this.rescuing != null && this.bug.getBoundingBox().inflate(0.6D).intersects(this.rescuing.getBoundingBox())) {
            this.rescuing.fight().bump();
            this.rescuing = null;
            this.rest(25);
            return;
        }
        if (left < 0.4D) {
            this.road.remove(0);
        }
        if (this.road.isEmpty() || this.age > 70 || this.age > 2 && this.bug.position().distanceToSqr(here) < 1.0E-4D) {
            this.rescuing = null;
            this.rest(25);
        }
    }

    private double roomBehind(LivingEntity target) {
        Vec3 from = this.bug.position().add(0.0D, this.bug.getBbHeight() * 0.4D, 0.0D);
        Vec3 back = BugFlight.flatWay(target.position(), this.bug.position());
        HitResult hit = this.level().clip(new ClipContext(from, from.add(back.scale(RECOIL_FAR + 1.5D)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.bug));
        double room = hit.getType() == HitResult.Type.MISS ? RECOIL_FAR : Math.min(RECOIL_FAR, hit.getLocation().distanceTo(from) - 1.5D);
        return room >= RECOIL_LEAST && this.floorUnder(from.add(back.scale(room)), 5.0D) == null ? 0.0D : room;
    }

    private void duck(@Nullable LivingEntity target) {
        if (target == null) {
            this.rest(20);
            return;
        }
        if (this.age < DUCK_TICKS - 5) {
            this.faceTo(target.position(), 15.0F);
        }
        if (this.age < DUCK_TICKS) {
            return;
        }
        Vec3 ahead = BugFlight.facing(this.bug.getYRot());
        Vec3 spot = this.bug.position().add(ahead.scale(2.0D));
        this.puddle(spot);
        this.splash(spot, 30, 0.8D);
        this.bug.playSound(AntarchySoundEvents.SPIT_BUG_SPIT.get(), 1.2F, 0.7F);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, this.bug.getBoundingBox().inflate(3.0D, 0.5D, 3.0D), this::isPrey)) {
            if (BugFlight.flat(victim.position(), spot) <= RECOIL_SPLASH && this.bug.strike(victim, this.damage(RECOIL_POWER))) {
                SpitBugProjectileEntity.applyGooped(victim, 60);
            }
        }
        double back = Math.max(1.0D, this.roomBehind(target));
        this.flight.launch(BugFlight.aim(this.bug.position(), this.bug.position().add(ahead.scale(-back)), RECOIL_AIR_TICKS, this.bug.up()));
        this.noRecoil = 100;
        this.set(SpitBugState.RECOIL);
    }

    private List<SpitBugProjectileEntity> drinks() {
        List<SpitBugProjectileEntity> near = Goo.puddles(this.level(), this.bug.position(), DRINK_RANGE);
        near.sort(Comparator.comparingDouble(this.bug::distanceToSqr));
        return near.size() > 3 ? near.subList(0, 3) : near;
    }

    private void startGulp() {
        this.hits = 0;
        this.noGulp = 260;
        this.bug.getNavigation().stop();
        this.set(SpitBugState.GULP);
    }

    private void gulp(@Nullable LivingEntity target) {
        if (target != null && this.age < GULP_TICKS - 6) {
            this.faceTo(target.position(), 6.0F);
        }
        if (this.age == 6 || this.age == 14 || this.age == 24) {
            List<SpitBugProjectileEntity> left = this.drinks();
            if (!left.isEmpty()) {
                Vec3 from = left.get(0).position();
                Vec3 mouth = this.mouth();
                for (int i = 0; i <= 8; i++) {
                    Vec3 at = from.lerp(mouth, i / 8.0D);
                    this.level().sendParticles(ParticleTypes.ITEM_SLIME, at.x, at.y + 0.2D, at.z, 2, 0.1D, 0.1D, 0.1D, 0.0D);
                }
                left.get(0).discard();
            }
            this.bug.playSound(AntarchySoundEvents.SPIT_BUG_IDLE.get(), 0.9F, 0.6F + this.age * 0.02F);
            this.bug.playSound(SoundEvents.SLIME_SQUISH, 1.0F, 0.6F + this.age * 0.02F);
        }
        if (this.age >= GULP_TICKS) {
            this.sweepFrom = this.bug.getYRot();
            this.struck.clear();
            this.set(SpitBugState.SPEW);
        }
    }

    private void spew() {
        if (this.age <= SWEEP_TICKS) {
            double turn = SWEEP - 2.0D * SWEEP * this.age / SWEEP_TICKS;
            Vec3 way = BugFlight.facing(this.sweepFrom).yRot((float) turn);
            BugFlight.face(this.bug, way, 60.0F);
            this.hose(way);
            if (this.age % 6 == 1) {
                this.bug.playSound(AntarchySoundEvents.SPIT_BUG_SPIT.get(), 1.0F, 0.8F + this.age * 0.01F);
            }
            if (this.age == 3 || this.age == 10 || this.age == 17) {
                Vec3 mouth = this.mouth();
                HitResult wall = this.level().clip(new ClipContext(mouth, mouth.add(way.scale(SPEW_PUDDLES)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.bug));
                this.puddle(wall.getType() == HitResult.Type.MISS ? mouth.add(way.scale(SPEW_PUDDLES - 1.5D)) : wall.getLocation().subtract(way));
            }
        } else if (this.age >= SPEW_TICKS) {
            this.rest(50);
        }
    }

    private void hose(Vec3 way) {
        Vec3 mouth = this.mouth();
        for (double far = 0.5D; far < SPEW_RANGE - 1.0D; far += 0.7D) {
            Vec3 at = mouth.add(way.scale(far)).add(0.0D, -this.bug.up() * far * 0.1D, 0.0D);
            this.level().sendParticles(ParticleTypes.ITEM_SLIME, at.x, at.y, at.z, 2, 0.1D + far * 0.05D, 0.15D, 0.1D + far * 0.05D, 0.02D);
        }
        Vec3 here = this.bug.position();
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, this.bug.getBoundingBox().inflate(SPEW_RANGE, 1.0D, SPEW_RANGE), this::isPrey)) {
            Vec3 to = new Vec3(victim.getX() - here.x, 0.0D, victim.getZ() - here.z);
            double ahead = to.dot(way);
            double aside = Math.abs(to.x * way.z - to.z * way.x);
            if (ahead > 0.0D && to.length() < SPEW_RANGE && aside < 0.5D + ahead * Math.tan(SPEW_HALF_ANGLE) + victim.getBbWidth() * 0.5D
                    && this.bug.hasLineOfSight(victim) && this.struck.add(victim) && this.bug.strike(victim, this.damage(SPEW_POWER))) {
                SpitBugProjectileEntity.applyGooped(victim, 80);
                victim.push(way.x * 0.4D, 0.1D, way.z * 0.4D);
                EntityMotionSync.mark(victim);
            }
        }
    }

    private void pop() {
        this.splash(this.bug.position().add(0.0D, 1.2D, 0.0D), 80, 1.5D);
        this.bug.playSound(BlockSounds.vanilla("block.slime_block.break"), 1.5F, 0.6F);
        this.bug.playSound(AntarchySoundEvents.SPIT_BUG_HURT.get(), 1.2F, 0.7F);
        for (LivingEntity near : this.level().getEntitiesOfClass(LivingEntity.class, this.bug.getBoundingBox().inflate(POP_RANGE),
                other -> other != this.bug && other.isAlive() && !(other instanceof Player) && !(other instanceof SpitBugEntity))) {
            SpitBugProjectileEntity.applyGooped(near, POP_GOOP_TICKS);
        }
        this.noSpit = POP_NO_SPIT;
        this.daze(POP_DAZE);
    }

    private void daze(int ticks) {
        this.dazeFor = ticks;
        this.bug.getNavigation().stop();
        this.set(SpitBugState.DAZED);
        this.age = 0;
    }

    public void hit(boolean heavyArrow, boolean melee) {
        this.lastHit = this.clock;
        if (this.bug.getVehicle() instanceof SpringbugEntity carrier) {
            if (++this.hits >= HITS_TO_POP) {
                carrier.fight().loseBuddy(this.bug);
            }
            return;
        }
        if (this.bug.state() == SpitBugState.GULP && this.age >= SWOLLEN_FROM) {
            if (heavyArrow || melee && ++this.hits >= HITS_TO_POP) {
                this.pop();
            }
        }
    }

    private boolean isPrey(LivingEntity entity) {
        return entity != this.bug && entity.isAlive() && !entity.isSpectator()
                && !(entity instanceof SpitBugEntity) && !(entity instanceof SpringbugEntity)
                && (entity == this.bug.getTarget() || entity instanceof Player player && !player.getAbilities().invulnerable);
    }

    private void splash(Vec3 at, int count, double wide) {
        this.level().sendParticles(ParticleTypes.ITEM_SLIME, at.x, at.y + 0.1D, at.z, count, wide, 0.2D, wide, 0.1D);
    }

    @Nullable
    private Vec3 floorUnder(Vec3 from, double deep) {
        HitResult hit = this.level().clip(new ClipContext(from, from.add(0.0D, -this.bug.up() * deep, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.bug));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    private boolean clear(Vec3 from, Vec3 to) {
        return this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.bug)).getType() == HitResult.Type.MISS;
    }

    private void faceTo(Vec3 spot, float most) {
        BugFlight.face(this.bug, spot.subtract(this.bug.position()), most);
    }

    private float damage(float power) {
        return this.bug.baseDamage() * power;
    }

    private void rest(int ticks) {
        this.wait = ticks;
        this.bug.setDeltaMovement(Vec3.ZERO);
        this.set(SpitBugState.NONE);
    }

    private void set(SpitBugState state) {
        if (this.bug.state() != state) {
            this.bug.setState(state);
            this.age = 0;
        }
    }

    @Nullable
    private LivingEntity target() {
        LivingEntity target = this.bug.getTarget();
        return target != null && target.isAlive() && target.level() == this.bug.level() ? target : null;
    }

    private RandomSource random() {
        return this.bug.getRandom();
    }

    private ServerLevel level() {
        return (ServerLevel) this.bug.level();
    }
}
