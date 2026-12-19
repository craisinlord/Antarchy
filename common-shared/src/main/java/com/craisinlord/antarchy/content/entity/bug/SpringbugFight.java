package com.craisinlord.antarchy.content.entity.bug;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.SpitBugEntity;
import com.craisinlord.antarchy.content.entity.SpitBugProjectileEntity;
import com.craisinlord.antarchy.content.entity.SpringbugEntity;
import com.craisinlord.antarchy.content.util.BlockSounds;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class SpringbugFight {
    private static final double HANG = 4.5D;
    private static final double BODY = 1.1D;
    private static final double CRAWL_SPEED = 0.295D;
    private static final double CARRY_SPEED = 0.2D;
    private static final double LOWEST_CEILING = 7.5D;
    private static final double HIGHEST_CEILING = 17.0D;
    private static final double LOWEST_GRAB = 6.0D;
    private static final double HIGHEST_GRAB = 10.5D;
    private static final double NEAREST = 4.0D;
    private static final double FARTHEST = 8.0D;
    private static final double FOLLOWS_TO = 5.5D;
    private static final double LOSES_TOUCH = 15.0D;
    private static final int COIL_TICKS = 19;
    private static final int GOOPED_EXTRA = 10;
    private static final int CROUCH_TICKS = 14;
    private static final int QUICK_TICKS = 7;
    private static final int RE_AIM_TICKS = 6;
    private static final int BOUNCES = 3;
    private static final int BOUNCE_TICKS = 12;
    private static final double BOUNCE_REACH = 11.0D;
    private static final int LEAP_TICKS = 38;
    private static final double HIGHEST_LEAP = 14.4D;
    private static final double LOWEST_LEAP = 5.0D;
    private static final int REST_TICKS = 19;
    private static final int BACK_TICKS = 40;
    private static final int STUCK_TICKS = 40;
    private static final int FREE_FROM_GOO_TICKS = 60;
    private static final int RIGHTING_TICKS = 10;
    private static final int GRAB_WARNING = 24;
    private static final int GRAB_CLOSES = 28;
    private static final int GRAB_ENDS = 38;
    private static final double GRAB_AHEAD = 1.0D;
    private static final double GRAB_REACH = 1.7D;
    private static final double CLAW_REACH = 8.5D;
    private static final int HOLD_TICKS = 60;
    private static final int PASS_AFTER = 16;
    private static final int GRABS_AGAIN = 300;
    private static final int PASS_TICKS = 160;
    private static final int HITS_TO_FREE = 3;
    private static final int LIFT_TICKS = 16;
    private static final int AIRLIFT_TICKS = 150;
    private static final int HITS_TO_DROP = 2;
    private static final int ARROWS_TO_FALL = 3;
    private static final int ARROW_MEMORY = 120;
    private static final double BOUNCE_UP = 0.92D;
    private static final int BOUNCE_AGAIN = 10;
    private static final int BOUNCE_SAFE = 120;
    private static final double TEAM_RANGE = 24.0D;
    private static final double CROWD_RANGE = 40.0D;
    private static final int CROWD_TICKS = 10;
    private static final int GIVES_UP = 60;

    private static final float STOMP_POWER = 4.0F;
    private static final float RICOCHET_POWER = 3.0F;
    private static final float THROW_POWER = 3.0F;
    private static final float MOST_THROW_DAMAGE = 6.0F;

    private enum Plan {
        STOMP(1.8D, STOMP_POWER),
        LEAP(1.8D, STOMP_POWER),
        RICOCHET(1.5D, RICOCHET_POWER),
        GRAB(0.0D, 0.0F),
        BOUND(0.0D, 0.0F),
        HOME(0.0D, 0.0F),
        FALL(0.0D, 0.0F),
        RIGHT(0.0D, 0.0F);

        private final double reach;
        private final float power;

        Plan(double reach, float power) {
            this.reach = reach;
            this.power = power;
        }

        boolean hurts() {
            return this.power > 0.0F;
        }
    }

    private final SpringbugEntity bug;
    private final BugFlight flight = new BugFlight();
    private final Set<Entity> struck = new HashSet<>();
    private final ArrayDeque<Integer> arrows = new ArrayDeque<>();
    private final Map<Entity, Integer> bounced = new WeakHashMap<>();

    private int clock;
    private int age;
    private int windup;
    private int wait = 20;
    private int rest;
    private int bounces;
    private int airTicks;
    private int still;
    private int lost;
    private int intentAge;
    private int crowdUntil;
    private int hitsInside;
    private int hitsWhileCarrying;
    private int slippery;
    private int noGrab;
    private boolean moving;
    private Plan plan = Plan.HOME;
    @Nullable
    private LivingEntity crowdTarget;
    private List<SpringbugEntity> crowd = List.of();
    @Nullable
    private Plan intent;
    @Nullable
    private Vec3 goal;
    private Vec3 aim = Vec3.ZERO;
    @Nullable
    private SpitBugEntity partner;

    public SpringbugFight(SpringbugEntity bug) {
        this.bug = bug;
    }

    public boolean busy() {
        return this.bug.state() != SpringbugState.GROUND || this.target() != null;
    }

    public boolean onItsBack() {
        return this.bug.state() == SpringbugState.BACK;
    }

    @Nullable
    public Vec3 stompSpot() {
        return this.bug.state() == SpringbugState.COIL && this.plan == Plan.STOMP ? this.aim : null;
    }

    public int ticksToStomp() {
        return Math.max(1, this.windup - this.age + BugFlight.fallTicks(Math.abs(this.bug.getY() - this.aim.y)));
    }

    public boolean attacking() {
        return switch (this.bug.state()) {
            case COIL, AIR -> this.plan.hurts();
            case GRAB -> true;
            case HOLD, CARRY -> this.held() != null && !(this.held() instanceof SpitBugEntity);
            default -> false;
        };
    }

    public void bump() {
        if (this.onItsBack()) {
            this.bug.playSound(BlockSounds.vanilla("block.slime_block.fall"), 1.0F, 0.8F);
            this.set(SpringbugState.KICK);
        }
    }

    public void loseBuddy(SpitBugEntity buddy) {
        if (this.held() == buddy) {
            this.dropBuddy(buddy, true);
        }
    }

    public void tick() {
        this.clock++;
        this.age++;
        this.wait = Math.max(0, this.wait - 1);
        this.slippery = Math.max(0, this.slippery - 1);
        this.noGrab = Math.max(0, this.noGrab - 1);
        LivingEntity target = this.target();
        if (this.clock % 20 == 1) {
            this.partner = this.findPartner();
        }
        switch (this.bug.state()) {
            case GROUND -> this.ground(target);
            case LAND -> {
                if (this.age >= 12) {
                    this.set(SpringbugState.GROUND);
                }
            }
            case CROUCH, CROUCH_QUICK, COIL -> this.windUp(target);
            case AIR -> this.fly();
            case PERCH, CRAWL -> this.stalk(target);
            case GRAB -> this.grab(target);
            case HOLD, CARRY -> this.carry(target);
            case BACK -> this.lieOnBack();
            case KICK -> this.kick();
            case STUCK -> this.struggle();
        }
        this.keepBouncersSafe();
        this.hide();
    }

    private void ground(@Nullable LivingEntity target) {
        if (this.held() != null) {
            this.bug.letGo();
        }
        this.bug.setSurface(Direction.DOWN);
        if (this.rest > 0) {
            this.rest--;
            this.bug.getNavigation().stop();
            if (target != null) {
                this.faceTo(target.position(), 8.0F);
            }
            return;
        }
        if (!this.bug.onGround() && !this.bug.isInWater()) {
            return;
        }
        if (target == null) {
            if (this.clock % 40 == 0 && !this.bug.isInWater()) {
                this.goHome(this.bug.position(), 0.0D, CROUCH_TICKS);
            }
            return;
        }
        double far = BugFlight.flat(this.bug.position(), target.position());
        if (this.clock % 10 == 0 && far < 24.0D && this.goHome(target.position(), 6.0D, CROUCH_TICKS)) {
            return;
        }
        if (this.wait <= 0 && this.clock % 5 == 0 && far < 22.0D && this.canSee(target) && this.myTurn(target)) {
            this.bug.getNavigation().stop();
            if (this.headroom() - HANG >= LOWEST_LEAP && far > 2.5D) {
                this.wind(Plan.LEAP, COIL_TICKS, target.position());
                return;
            }
            if (far < 15.0D) {
                this.bounces = 0;
                this.wind(Plan.RICOCHET, COIL_TICKS, target.position());
                return;
            }
        }
        if (far > 5.0D) {
            this.bug.chase(target, 1.1D);
        } else {
            this.bug.getNavigation().stop();
            this.faceTo(target.position(), 10.0F);
        }
    }

    private void windUp(@Nullable LivingEntity target) {
        if (this.plan == Plan.HOME) {
            if (this.goal != null && this.age <= RE_AIM_TICKS) {
                this.faceTo(this.goal, 30.0F);
            }
        } else if (this.plan != Plan.STOMP && target != null && this.age <= RE_AIM_TICKS) {
            this.aim = target.position();
            this.faceTo(this.aim, 30.0F);
        }
        if (this.age < this.windup) {
            return;
        }
        this.bug.playSound(AntarchySoundEvents.SPRINGBUG_JUMP.get(), 1.0F, this.plan == Plan.STOMP ? 0.85F : 0.95F + this.random().nextFloat() * 0.1F);
        switch (this.plan) {
            case STOMP -> {
                this.launch(Plan.STOMP, Vec3.ZERO);
                this.bug.setSurface(Direction.DOWN);
            }
            case LEAP -> {
                double top = Math.min(this.headroom() - HANG - 0.5D, HIGHEST_LEAP);
                int ticks = Math.min(LEAP_TICKS, 2 * BugFlight.fallTicks(top) - 1);
                this.launch(Plan.LEAP, BugFlight.aim(this.bug.position(), this.aim, ticks, this.up()));
            }
            case RICOCHET -> this.bounce();
            default -> this.jumpHome();
        }
    }

    private void bounce() {
        this.bounces++;
        Vec3 from = this.bug.position();
        boolean hanging = this.bug.surface() == Direction.UP;
        if (this.bounces >= BOUNCES) {
            this.goal = this.findPerch(this.aim, 0.0D);
            if (this.goal != null) {
                this.flyTo(Plan.RICOCHET, this.goal);
                return;
            }
        }
        if (this.bug.surface() == Direction.DOWN) {
            Vec3 way = BugFlight.flat(from, this.aim) < 1.0D ? BugFlight.facing(this.bug.getYRot()) : BugFlight.flatWay(from, this.aim);
            double far = Math.min(BOUNCE_REACH, BugFlight.flat(from, this.aim) + 4.0D);
            this.launch(Plan.RICOCHET, BugFlight.aim(from, from.add(way.scale(far)), BOUNCE_TICKS, this.up()));
        } else {
            int ticks = Math.max(BOUNCE_TICKS, (int) (from.distanceTo(this.aim) / 1.1D));
            if (hanging) {
                ticks = Math.max(6, Math.min(ticks, BugFlight.fallTicks((from.y - this.aim.y) * this.up())));
            }
            this.launch(Plan.RICOCHET, BugFlight.aim(from, this.aim, ticks, this.up()));
        }
        this.goal = null;
        this.bug.setSurface(Direction.DOWN);
    }

    private void jumpHome() {
        if (this.goal == null || !this.fits(this.goal)) {
            this.goal = this.findPerch(this.bug.position(), 0.0D);
        }
        if (this.goal == null) {
            this.set(SpringbugState.GROUND);
            return;
        }
        this.flyTo(Plan.HOME, this.goal);
    }

    private void flyTo(Plan plan, Vec3 perch) {
        double rise = Math.max(0.5D, (perch.y - this.bug.getY()) * this.up());
        int ticks = Math.max(6, BugFlight.fallTicks(rise));
        this.launch(plan, BugFlight.aim(this.bug.position(), perch, ticks, this.up()));
        this.airTicks = ticks;
        this.bug.setSurface(Direction.UP);
    }

    private void fly() {
        this.bug.impulse();
        Direction hit = this.flight.step(this.bug, this.up());
        if (this.plan.hurts()) {
            this.strikeInTheAir();
            if (this.plan == Plan.FALL) {
                return;
            }
        }
        boolean wantsCeiling = this.goal != null && this.bug.surface() == Direction.UP && this.plan != Plan.FALL;
        if (wantsCeiling && (hit == Direction.UP || this.age >= this.airTicks - 1)) {
            Double height = this.ceilingAt(this.bug.getX(), this.bug.getZ(), this.bug.getY(), 1.5D);
            if (height != null) {
                this.grip(height);
                return;
            }
            this.bug.setSurface(Direction.DOWN);
            this.goal = null;
        }
        if (hit == Direction.DOWN || this.age > 200) {
            this.land();
        } else if (hit != null && hit != Direction.UP && this.plan == Plan.RICOCHET && !wantsCeiling && this.bounces < BOUNCES) {
            this.bug.setSurface(hit);
            this.bug.playSound(SoundEvents.RAVAGER_STEP, 0.8F, 0.9F);
            this.wind(Plan.RICOCHET, COIL_TICKS, this.aim);
        } else if (this.bug.isInWater() && this.age > 10) {
            this.calmDown();
        }
    }

    private void land() {
        this.dust(1.0D);
        this.bug.playSound(SoundEvents.RAVAGER_STEP, 1.0F, 0.8F);
        if (this.plan == Plan.FALL) {
            this.set(SpringbugState.BACK);
            return;
        }
        this.bug.setSurface(Direction.DOWN);
        if (this.slippery <= 0 && this.plan != Plan.RIGHT && Goo.puddleUnder(this.bug) != null) {
            this.bug.playSound(BlockSounds.vanilla("block.honey_block.fall"), 1.0F, 0.7F);
            this.rest = 0;
            this.set(SpringbugState.STUCK);
            return;
        }
        LivingEntity target = this.target();
        if (this.plan == Plan.BOUND) {
            this.rest = 0;
            if (this.goHome(target != null ? target.position() : this.bug.position(), target != null ? 6.0D : 0.0D, QUICK_TICKS)) {
                return;
            }
        } else if (this.plan == Plan.RICOCHET && this.bounces < BOUNCES && target != null) {
            this.wind(Plan.RICOCHET, COIL_TICKS, target.position());
            return;
        }
        this.rest = this.plan == Plan.RIGHT ? 4 : REST_TICKS;
        this.wait = 30 + this.random().nextInt(30);
        this.set(SpringbugState.LAND);
    }

    private void strikeInTheAir() {
        double reach = this.plan.reach;
        AABB box = BugFlight.box(this.bug.position(), reach, HANG);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isPrey)) {
            if (BugFlight.flat(victim.position(), this.bug.position()) > reach + victim.getBbWidth() * 0.5D || !this.struck.add(victim)) {
                continue;
            }
            boolean shielded = victim.isBlocking();
            if (this.bug.strike(victim, this.damage(this.plan.power))) {
                Vec3 push = BugFlight.flatWay(this.bug.position(), victim.position());
                victim.push(push.x * 0.5D, 0.25D, push.z * 0.5D);
                EntityMotionSync.mark(victim);
            } else if (shielded) {
                this.topple(victim);
                return;
            }
        }
    }

    private void stalk(@Nullable LivingEntity target) {
        if (!this.holdsOn()) {
            return;
        }
        if (target == null) {
            this.intent = null;
            this.set(SpringbugState.PERCH);
            return;
        }
        if (this.helpPartner(target)) {
            return;
        }
        Vec3 here = this.bug.position();
        double far = BugFlight.flat(here, target.position());
        if (this.intent == null && this.wait <= 0 && far < 14.0D && this.clock % 5 == 0 && this.canSee(target) && this.myTurn(target)) {
            this.intent = this.choose(target);
            this.intentAge = 0;
        }
        if (this.intent != null) {
            this.stalkFor(target, far);
            return;
        }
        if (this.partner != null && this.partner.isAlive() && this.partner.fight().drinking()) {
            Vec3 friend = this.partner.position();
            Vec3 safe = friend.add(BugFlight.flatWay(target.position(), friend).scale(4.0D));
            if (BugFlight.flat(here, safe) < 1.0D || !this.crawl(safe, CRAWL_SPEED)) {
                this.hang(target);
            }
            return;
        }
        this.lost = far > LOSES_TOUCH ? this.lost + 1 : 0;
        if (far > FARTHEST || far < NEAREST - 1.0D) {
            this.moving = true;
        } else if (far >= NEAREST && far <= FOLLOWS_TO) {
            this.moving = false;
        }
        Vec3 to = far > NEAREST ? target.position() : here.add(BugFlight.flatWay(target.position(), here).scale(4.0D));
        if (!this.moving || !this.crawl(to, CRAWL_SPEED)) {
            this.hang(target);
            this.lost += far > FARTHEST ? 2 : 0;
        }
        if (this.lost > 30) {
            this.bound();
        }
    }

    private Plan choose(LivingEntity target) {
        double ceiling = this.room(target.position(), HIGHEST_CEILING);
        float roll = this.random().nextFloat();
        if (roll < 0.35F && this.noGrab <= 0 && ceiling >= LOWEST_GRAB && ceiling <= HIGHEST_GRAB && !target.isPassenger() && !this.someoneCarries(target)) {
            return Plan.GRAB;
        }
        return roll > 0.82F ? Plan.RICOCHET : Plan.STOMP;
    }

    private void stalkFor(LivingEntity target, double far) {
        this.intentAge++;
        if (this.intentAge > GIVES_UP && far < BOUNCE_REACH + 3.0D && this.myTurn(target) && this.canSee(target)) {
            this.intent = Plan.RICOCHET;
        } else if (this.intentAge > GIVES_UP || !this.myTurn(target)) {
            this.intent = null;
            this.wait = 20;
            if (far > FARTHEST) {
                this.bound();
            }
            return;
        }
        if (this.intent == Plan.RICOCHET) {
            this.intent = null;
            this.bounces = 0;
            this.wind(Plan.RICOCHET, COIL_TICKS, target.position());
        } else if (this.intent == Plan.GRAB) {
            if (far < GRAB_AHEAD + 0.6D) {
                this.intent = null;
                this.noGrab = GRABS_AGAIN;
                this.set(SpringbugState.GRAB);
                this.bug.playSound(AntarchySoundEvents.SPRINGBUG_IDLE.get(), 1.2F, 0.6F);
            } else if (!this.crawl(target.position().add(BugFlight.flatWay(target.position(), this.bug.position()).scale(GRAB_AHEAD)), CRAWL_SPEED)) {
                this.intent = Plan.STOMP;
            }
        } else if (far < 1.0D) {
            this.intent = null;
            Vec3 spot = this.bug.position();
            Double floor = this.floorUnder(spot);
            this.wind(Plan.STOMP, COIL_TICKS + (SpitBugProjectileEntity.isGooped(target) ? GOOPED_EXTRA : 0),
                    new Vec3(spot.x, floor == null ? target.getY() : floor, spot.z));
        } else if (!this.crawl(target.position(), CRAWL_SPEED)) {
            this.wait = 10;
            this.bound();
        }
    }

    private void grab(@Nullable LivingEntity target) {
        if (!this.holdsOn()) {
            return;
        }
        if (target != null && this.age <= GRAB_WARNING / 2) {
            this.faceTo(target.position(), 12.0F);
        }
        if (this.age == GRAB_WARNING) {
            this.bug.playSound(AntarchySoundEvents.SPRINGBUG_JUMP.get(), 1.0F, 1.2F);
        }
        if (this.age >= GRAB_WARNING && this.age < GRAB_CLOSES && this.scoop()) {
            return;
        }
        if (this.age >= GRAB_ENDS) {
            this.wait = 30 + this.random().nextInt(30);
            this.set(SpringbugState.PERCH);
        }
    }

    private boolean scoop() {
        Vec3 spot = this.bug.position().add(BugFlight.facing(this.bug.getYRot()).scale(GRAB_AHEAD));
        AABB below = this.bug.getBoundingBox().inflate(2.0D, CLAW_REACH, 2.0D);
        for (LivingEntity prey : this.level().getEntitiesOfClass(LivingEntity.class, below, this::isPrey)) {
            double down = this.up() > 0 ? this.bug.getY() + HANG - prey.getBoundingBox().maxY : prey.getBoundingBox().minY - this.bug.getY();
            if (BugFlight.flat(spot, prey.position()) > GRAB_REACH || down > CLAW_REACH || prey.getBbHeight() > 3.0F || prey.isPassenger() || prey.isBlocking()) {
                continue;
            }
            if (this.bug.take(prey)) {
                this.hitsInside = 0;
                this.set(SpringbugState.HOLD);
                return true;
            }
        }
        return false;
    }

    private void carry(@Nullable LivingEntity target) {
        Entity held = this.held();
        if (held == null || !held.isAlive()) {
            this.bug.letGo();
            this.wait = 30;
            this.set(SpringbugState.PERCH);
            return;
        }
        if (!this.holdsOn()) {
            return;
        }
        int ticks = this.bug.heldTicks();
        if (held instanceof SpitBugEntity buddy) {
            this.airlift(buddy, target, ticks);
            return;
        }
        SpitBugProjectileEntity goo = ticks >= PASS_AFTER && ticks < PASS_TICKS ? this.gooForPassing() : null;
        if (goo != null) {
            if (BugFlight.flat(this.bug.position(), goo.position()) < 0.9D) {
                this.letGoOfPrey(held, 0.0D);
                if (held instanceof LivingEntity living) {
                    this.partner.fight().passed(living);
                }
                return;
            }
            if (this.crawl(goo.position(), CARRY_SPEED)) {
                this.set(SpringbugState.CARRY);
                return;
            }
        }
        this.set(SpringbugState.HOLD);
        if (ticks >= HOLD_TICKS) {
            if (held instanceof LivingEntity living) {
                this.bug.strike(living, Math.min(MOST_THROW_DAMAGE, this.damage(THROW_POWER)));
            }
            this.letGoOfPrey(held, 0.6D);
        }
    }

    private void letGoOfPrey(Entity held, double force) {
        this.bug.letGo();
        held.setDeltaMovement(0.0D, -this.up() * force, 0.0D);
        EntityMotionSync.mark(held);
        this.bounced.put(held, this.clock);
        this.bug.playSound(AntarchySoundEvents.SPRINGBUG_JUMP.get(), 1.0F, 0.8F);
        this.wait = 60;
        this.set(SpringbugState.PERCH);
    }

    @Nullable
    private SpitBugProjectileEntity gooForPassing() {
        if (this.partner == null || !this.partner.isAlive() || this.partner.isPassenger()) {
            return null;
        }
        SpitBugProjectileEntity nearest = null;
        for (SpitBugProjectileEntity goo : Goo.puddles(this.level(), this.bug.position(), 16.0D)) {
            if (nearest == null || BugFlight.flat(goo.position(), this.bug.position()) < BugFlight.flat(nearest.position(), this.bug.position())) {
                nearest = goo;
            }
        }
        return nearest;
    }

    @Nullable
    private SpitBugEntity findPartner() {
        SpitBugEntity nearest = null;
        for (SpitBugEntity other : this.level().getEntitiesOfClass(SpitBugEntity.class, this.bug.getBoundingBox().inflate(TEAM_RANGE), LivingEntity::isAlive)) {
            if (nearest == null || this.bug.distanceToSqr(other) < this.bug.distanceToSqr(nearest)) {
                nearest = other;
            }
        }
        return nearest;
    }

    private boolean helpPartner(LivingEntity target) {
        SpitBugEntity friend = this.partner;
        if (friend == null || !friend.isAlive() || friend.isPassenger() || this.intent != null || !(friend.fight().wantsRescue() || friend.fight().wantsLift())) {
            return false;
        }
        double ceiling = this.room(friend.position(), HIGHEST_CEILING);
        if (ceiling < LOWEST_CEILING || ceiling >= HIGHEST_CEILING) {
            return false;
        }
        if (BugFlight.flat(this.bug.position(), friend.position()) > 0.8D) {
            return this.crawl(friend.position(), CRAWL_SPEED);
        }
        if (!this.bug.take(friend)) {
            return false;
        }
        friend.fight().liftedOff();
        this.hitsWhileCarrying = 0;
        this.set(SpringbugState.HOLD);
        this.bug.playSound(AntarchySoundEvents.SPRINGBUG_IDLE.get(), 1.0F, 1.3F);
        return true;
    }

    private void airlift(SpitBugEntity buddy, @Nullable LivingEntity target, int ticks) {
        if (ticks < LIFT_TICKS) {
            return;
        }
        if (target == null || ticks > AIRLIFT_TICKS) {
            this.dropBuddy(buddy, false);
            return;
        }
        Vec3 here = this.bug.position();
        double far = BugFlight.flat(here, target.position());
        if (buddy.fight().dazed()) {
            if (far < 14.0D && this.crawl(here.add(BugFlight.flatWay(target.position(), here).scale(4.0D)), CARRY_SPEED)) {
                this.set(SpringbugState.CARRY);
            } else {
                this.dropBuddy(buddy, false);
            }
        } else if (far > 2.0D && this.crawl(target.position(), CARRY_SPEED)) {
            this.set(SpringbugState.CARRY);
        } else {
            this.set(SpringbugState.HOLD);
            this.faceTo(target.position(), 8.0F);
        }
    }

    private void dropBuddy(SpitBugEntity buddy, boolean hard) {
        this.bug.letGo();
        buddy.fight().dropped(hard);
        this.wait = 40;
        this.set(SpringbugState.PERCH);
    }

    private void topple(@Nullable Entity from) {
        boolean hanging = this.bug.surface() == Direction.UP && this.bug.state() != SpringbugState.AIR;
        this.bug.letGo();
        this.intent = null;
        this.goal = null;
        this.arrows.clear();
        Vec3 away = from == null ? Vec3.ZERO : BugFlight.flatWay(from.position(), this.bug.position()).scale(0.15D);
        this.launch(Plan.FALL, away.add(0.0D, hanging ? 0.0D : this.up() * 0.25D, 0.0D));
        this.bug.setSurface(Direction.UP);
        this.bug.playSound(AntarchySoundEvents.SPRINGBUG_HURT.get(), 1.2F, 0.7F);
    }

    private void lieOnBack() {
        this.bounceOffBelly();
        if (this.age >= BACK_TICKS) {
            this.wait = 20;
            this.set(SpringbugState.KICK);
        }
    }

    private void kick() {
        if (this.age < 3) {
            return;
        }
        this.launch(Plan.RIGHT, new Vec3(0.0D, this.up() * BugFlight.GRAVITY * RIGHTING_TICKS * 0.5D, 0.0D));
        this.bug.setSurface(Direction.DOWN);
        this.bug.playSound(AntarchySoundEvents.SPRINGBUG_JUMP.get(), 0.9F, 1.0F);
    }

    private void struggle() {
        if (this.age % 16 == 10) {
            this.bug.playSound(SoundEvents.HONEY_BLOCK_SLIDE, 0.9F, 0.8F);
        }
        if (this.age >= STUCK_TICKS) {
            this.slippery = FREE_FROM_GOO_TICKS;
            this.set(SpringbugState.GROUND);
        }
    }

    private void bounceOffBelly() {
        for (LivingEntity jumper : this.level().getEntitiesOfClass(LivingEntity.class, this.bug.getBoundingBox().inflate(0.35D), this::canBounce)) {
            Integer last = this.bounced.get(jumper);
            if (last != null && this.clock - last < BOUNCE_AGAIN) {
                continue;
            }
            Vec3 motion = jumper.getDeltaMovement();
            jumper.setDeltaMovement(motion.x, this.up() * BOUNCE_UP, motion.z);
            EntityMotionSync.mark(jumper);
            this.bounced.put(jumper, this.clock);
            this.bug.playSound(BlockSounds.vanilla("block.slime_block.fall"), 1.0F, 1.1F);
        }
    }

    private boolean canBounce(LivingEntity entity) {
        return entity.isAlive() && entity != this.bug && !(entity instanceof SpringbugEntity) && !entity.onGround() && !entity.isPassenger()
                && !entity.isSpectator() && !(entity instanceof Player player && player.getAbilities().flying);
    }

    private void keepBouncersSafe() {
        for (Iterator<Map.Entry<Entity, Integer>> all = this.bounced.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<Entity, Integer> one = all.next();
            int since = this.clock - one.getValue();
            one.getKey().fallDistance = 0.0F;
            if (since > BOUNCE_SAFE || since > BOUNCE_AGAIN && one.getKey().onGround()) {
                all.remove();
            }
        }
    }

    public void hit(@Nullable Entity attacker, boolean arrow, boolean melee, boolean fullStrength) {
        SpringbugState state = this.bug.state();
        if (state == SpringbugState.BACK || state == SpringbugState.KICK
                || state == SpringbugState.AIR && (this.plan == Plan.FALL || this.plan == Plan.RIGHT)) {
            return;
        }
        Entity held = this.held();
        if (held != null && held == attacker) {
            if (++this.hitsInside >= HITS_TO_FREE) {
                this.bounced.put(held, this.clock);
                this.topple(null);
            }
            return;
        }
        if (arrow) {
            this.arrows.addLast(this.clock);
            while (this.clock - this.arrows.peekFirst() > ARROW_MEMORY) {
                this.arrows.removeFirst();
            }
        }
        if (held instanceof SpitBugEntity buddy) {
            if (++this.hitsWhileCarrying >= HITS_TO_DROP) {
                this.dropBuddy(buddy, true);
            }
            return;
        }
        if (this.arrows.size() >= ARROWS_TO_FALL || melee && (state == SpringbugState.AIR || state == SpringbugState.STUCK && fullStrength)) {
            this.topple(attacker);
        } else if (held == null && this.bug.surface() != Direction.DOWN && state != SpringbugState.AIR && (arrow || melee)) {
            this.bound();
        }
    }

    private void wind(Plan plan, int ticks, Vec3 aim) {
        this.plan = plan;
        this.windup = ticks;
        this.aim = aim;
        this.set(SpringbugState.COIL);
        this.bug.playSound(AntarchySoundEvents.SPRINGBUG_IDLE.get(), 1.0F, 1.3F);
    }

    private boolean goHome(Vec3 near, double away, int crouch) {
        Vec3 perch = this.findPerch(near, away);
        if (perch == null) {
            return false;
        }
        this.goal = perch;
        this.plan = Plan.HOME;
        this.windup = crouch;
        this.bug.getNavigation().stop();
        this.set(crouch == QUICK_TICKS ? SpringbugState.CROUCH_QUICK : SpringbugState.CROUCH);
        return true;
    }

    private void launch(Plan plan, Vec3 velocity) {
        this.plan = plan;
        this.struck.clear();
        this.airTicks = Integer.MAX_VALUE;
        this.flight.launch(velocity);
        this.set(SpringbugState.AIR);
        this.age = 0;
    }

    private void bound() {
        this.intent = null;
        this.goal = null;
        this.lost = 0;
        this.launch(Plan.BOUND, Vec3.ZERO);
        this.bug.setSurface(Direction.DOWN);
        this.bug.playSound(AntarchySoundEvents.SPRINGBUG_JUMP.get(), 0.8F, 1.1F);
    }

    private void calmDown() {
        this.goal = null;
        this.intent = null;
        this.bug.setSurface(Direction.DOWN);
        this.set(SpringbugState.GROUND);
    }

    private void grip(double height) {
        this.bug.setPos(this.bug.getX(), height, this.bug.getZ());
        this.bug.setDeltaMovement(Vec3.ZERO);
        this.bug.setSurface(Direction.UP);
        this.goal = null;
        this.lost = 0;
        this.dust(0.4D);
        this.bug.playSound(SoundEvents.RAVAGER_STEP, 0.7F, 1.2F);
        this.wait = Math.max(this.wait, 15 + this.random().nextInt(25));
        this.set(SpringbugState.PERCH);
    }

    private boolean holdsOn() {
        if (this.clock % 4 != 0 || this.ceilingAt(this.bug.getX(), this.bug.getZ(), this.bug.getY(), 0.6D) != null) {
            return true;
        }
        if (this.held() instanceof SpitBugEntity buddy) {
            this.dropBuddy(buddy, false);
        }
        this.bug.letGo();
        this.bound();
        return false;
    }

    private void hang(LivingEntity target) {
        this.faceTo(target.position(), 6.0F);
        this.set(SpringbugState.PERCH);
    }

    private void faceTo(Vec3 spot, float most) {
        BugFlight.face(this.bug, spot.subtract(this.bug.position()), most);
    }

    private boolean crawl(Vec3 to, double speed) {
        Vec3 here = this.bug.position();
        Vec3 way = BugFlight.flatWay(here, to);
        double step = Math.min(speed, BugFlight.flat(here, to));
        for (int side : new int[]{0, 35, -35, 70, -70}) {
            Vec3 turned = way.yRot((float) Math.toRadians(side));
            Vec3 next = here.add(turned.scale(step));
            Double height = this.ceilingAt(next.x, next.z, here.y, 2.0D);
            if (height == null) {
                continue;
            }
            this.bug.setPos(next.x, here.y + Math.max(-0.5D, Math.min(0.5D, height - here.y)), next.z);
            BugFlight.face(this.bug, turned, 20.0F);
            if (this.held() == null) {
                this.set(SpringbugState.CRAWL);
            }
            if (this.clock % 8 == 0) {
                this.bug.playSound(SoundEvents.SPIDER_STEP, 0.35F, 0.7F);
                this.dust(0.15D);
            }
            return true;
        }
        return false;
    }

    @Nullable
    private Double ceilingAt(double x, double z, double feet, double slack) {
        double top = this.up() > 0 ? feet + HANG : feet;
        for (double off = 0.0D; off <= slack; off += 0.5D) {
            for (int way = -1; way <= 1; way += 2) {
                Double height = this.hangsFrom(BlockPos.containing(x, top + this.up() * 0.1D + way * off, z), x, z);
                if (height != null && Math.abs(height - feet) <= slack + 0.6D) {
                    return height;
                }
            }
        }
        return null;
    }

    @Nullable
    private Double hangsFrom(BlockPos block, double x, double z) {
        Direction face = this.up() > 0 ? Direction.DOWN : Direction.UP;
        if (!this.level().getBlockState(block).isFaceSturdy(this.level(), block, face)) {
            return null;
        }
        double height = this.up() > 0 ? block.getY() - HANG - 0.01D : block.getY() + 1.01D;
        return this.fits(new Vec3(x, height, z)) ? height : null;
    }

    private boolean fits(Vec3 feet) {
        Vec3 from = this.up() > 0 ? feet : feet.add(0.0D, 0.6D, 0.0D);
        return this.level().noCollision(this.bug, BugFlight.box(from, BODY, HANG - 0.6D));
    }

    @Nullable
    private Vec3 findPerch(Vec3 near, double away) {
        Vec3 here = this.bug.position();
        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;
        double start = this.random().nextDouble() * Math.PI * 2.0D;
        for (int ring = 0; ring < 3; ring++) {
            double far = Math.max(0.0D, away + (ring == 0 ? 0.0D : ring == 1 ? -2.5D : 2.5D));
            int spots = far < 0.5D ? 1 : 10;
            for (int i = 0; i < spots; i++) {
                double angle = start + i * Math.PI * 2.0D / spots;
                Vec3 perch = this.perchOver(near.x + Math.cos(angle) * far, near.y, near.z + Math.sin(angle) * far);
                if (perch == null) {
                    continue;
                }
                double jump = BugFlight.flat(here, perch);
                double score = jump + ring * 1.5D;
                if (jump > 14.0D || (perch.y - here.y) * this.up() < 0.5D || score >= bestScore
                        || !this.clear(here.add(0.0D, HANG * 0.5D, 0.0D), perch.add(0.0D, HANG * 0.5D, 0.0D))) {
                    continue;
                }
                best = perch;
                bestScore = score;
            }
        }
        return best;
    }

    @Nullable
    private Vec3 perchOver(double x, double floor, double z) {
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int height = 2; height <= (int) HIGHEST_CEILING; height++) {
            block.set((int) Math.floor(x), (int) Math.floor(floor) + this.up() * height, (int) Math.floor(z));
            if (this.level().getBlockState(block).getCollisionShape(this.level(), block).isEmpty()) {
                continue;
            }
            Double hang = height < LOWEST_CEILING ? null : this.hangsFrom(block, x, z);
            return hang == null ? null : new Vec3(x, hang, z);
        }
        return null;
    }

    private double headroom() {
        Vec3 feet = this.bug.position();
        return this.room(this.up() > 0 ? feet : feet.add(0.0D, this.bug.getBbHeight(), 0.0D), 22.0D);
    }

    private double room(Vec3 feet, double most) {
        Vec3 from = feet.add(0.0D, this.up() * 0.5D, 0.0D);
        HitResult hit = this.level().clip(new ClipContext(from, feet.add(0.0D, this.up() * most, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.bug));
        return hit.getType() == HitResult.Type.MISS ? most : hit.getLocation().distanceTo(feet);
    }

    @Nullable
    private Double floorUnder(Vec3 feet) {
        HitResult hit = this.level().clip(new ClipContext(feet, feet.add(0.0D, -this.up() * 24.0D, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.bug));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation().y;
    }

    private boolean clear(Vec3 from, Vec3 to) {
        return this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.bug)).getType() == HitResult.Type.MISS;
    }

    private boolean canSee(LivingEntity target) {
        return this.bug.getSensing().hasLineOfSight(target);
    }

    private List<SpringbugEntity> crowd(LivingEntity target) {
        if (target != this.crowdTarget || this.clock >= this.crowdUntil) {
            this.crowdTarget = target;
            this.crowdUntil = this.clock + CROWD_TICKS;
            this.crowd = this.level().getEntitiesOfClass(SpringbugEntity.class, target.getBoundingBox().inflate(CROWD_RANGE), other -> other != this.bug);
        }
        return this.crowd;
    }

    private boolean myTurn(LivingEntity target) {
        return this.crowd(target).stream().noneMatch(other -> hunts(other, target) && other.fight().attacking());
    }

    private boolean someoneCarries(LivingEntity target) {
        return this.crowd(target).stream().anyMatch(other -> hunts(other, target) && other.isVehicle());
    }

    private static boolean hunts(SpringbugEntity bug, LivingEntity target) {
        return bug.isAlive() && bug.getTarget() == target;
    }

    private boolean isPrey(LivingEntity entity) {
        return entity != this.bug && entity.isAlive() && !entity.isSpectator() && entity.getVehicle() != this.bug
                && !(entity instanceof SpringbugEntity) && !(entity instanceof SpitBugEntity)
                && (entity == this.bug.getTarget() || entity instanceof Player player && !player.getAbilities().invulnerable);
    }

    @Nullable
    private LivingEntity target() {
        LivingEntity target = this.bug.getTarget();
        return target != null && target.isAlive() && target.level() == this.bug.level() ? target : null;
    }

    @Nullable
    private Entity held() {
        return this.bug.getFirstPassenger();
    }

    private float damage(float power) {
        return (float) AntarchySettings.springbugPounceDamage() * power;
    }

    private void set(SpringbugState state) {
        if (this.bug.state() != state) {
            this.bug.setState(state);
            this.age = 0;
        }
    }

    private void hide() {
        this.still = this.bug.state() == SpringbugState.PERCH && this.intent == null ? this.still + 1 : 0;
        this.bug.setCamouflaged(this.still > 10);
    }

    private void dust(double size) {
        boolean hanging = this.bug.surface() == Direction.UP && this.plan != Plan.FALL;
        double y = hanging == this.up() > 0 ? this.bug.getY() + (hanging ? HANG : this.bug.getBbHeight()) : this.bug.getY();
        int out = hanging == this.up() > 0 ? 1 : -1;
        BlockPos block = BlockPos.containing(this.bug.getX(), y + out * 0.5D, this.bug.getZ());
        BlockState state = this.level().getBlockState(block);
        if (!state.isAir()) {
            this.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), this.bug.getX(), y - out * 0.1D, this.bug.getZ(),
                    (int) Math.ceil(30.0D * size), 1.3D, 0.1D, 1.3D, 0.1D);
        }
    }

    private RandomSource random() {
        return this.bug.getRandom();
    }

    private int up() {
        return this.bug.up();
    }

    private ServerLevel level() {
        return (ServerLevel) this.bug.level();
    }
}
