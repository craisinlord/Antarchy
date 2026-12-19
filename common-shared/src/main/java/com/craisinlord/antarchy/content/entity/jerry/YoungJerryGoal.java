package com.craisinlord.antarchy.content.entity.jerry;

import com.craisinlord.antarchy.content.entity.JerryEntity;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public final class YoungJerryGoal extends Goal {
    private static final int LEAP_TICKS = 11;
    private static final int LONGEST_LEAP = 40;
    private static final double LEAP_MIN = 1.2D;
    private static final double LEAP_PAST = 1.2D;
    private static final double LEAP_CLIMB = 2.5D;
    private static final int AIMS_BEFORE = 3;
    private static final double LEAD_TICKS = 7.0D;
    private static final double RIDER_RANGE = 5.5D;
    private static final double BOARD_RANGE = 5.0D;
    private static final double CLIMB_SPEED = 0.2D;
    private static final double CHASE = 1.6D;
    private static final float BOARDS = 0.25F;

    private final JerryEntity jerry;
    private LivingEntity target;
    private JerryEntity carrier;
    private JerryTurns turns;
    private Vec3 ahead = Vec3.ZERO;
    private int ticks;
    private int repath;

    public YoungJerryGoal(JerryEntity jerry) {
        this.jerry = jerry;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity found = this.jerry.getTarget();
        return !this.jerry.isAdultStage() && found != null && found.isAlive() && this.jerry.host() == null && this.jerry.move() != JerryMove.SWALLOW;
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public boolean isInterruptable() {
        return this.jerry.move() == JerryMove.NONE;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.repath = 0;
        this.ticks = 0;
        this.jerry.setAggressive(true);
    }

    @Override
    public void stop() {
        if (this.turns != null) {
            this.turns.done(this.jerry);
        }
        this.carrier = null;
        this.jerry.setAggressive(false);
        this.jerry.getNavigation().stop();
        if (this.jerry.move() != JerryMove.SWALLOW) {
            this.jerry.begin(JerryMove.NONE);
        }
    }

    @Override
    public void tick() {
        this.target = this.jerry.getTarget();
        if (this.target == null) {
            return;
        }
        this.turns = JerryTurns.against(this.target);
        this.ticks++;
        switch (this.jerry.move()) {
            case CROUCH -> this.crouch();
            case LEAP -> this.leap();
            case TUMBLE -> this.tumble();
            default -> this.hunt();
        }
    }

    private void begin(JerryMove move) {
        this.ticks = 0;
        this.jerry.begin(move);
    }

    private void hunt() {
        Vec3 way = this.jerry.toLocal(this.target.position().subtract(this.jerry.position()));
        double distance = way.horizontalDistance();
        this.jerry.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
        boolean sees = this.jerry.getSensing().hasLineOfSight(this.target);
        boolean rides = this.jerry.isPassenger();
        boolean inRange = rides ? distance < RIDER_RANGE && way.y < -1.0D
                : distance > LEAP_MIN && distance < this.range() && Math.abs(way.y) < LEAP_CLIMB && this.jerry.onGround();
        if (sees && inRange && this.jerry.rested() && this.reaches() && this.turns.freeSlot(this.target) >= 0
                && this.turns.claim(this.jerry, this.warning() + LEAP_TICKS + 4)) {
            this.crouchFor(null);
            return;
        }
        if (rides) {
            this.jerry.face(this.target.position());
            return;
        }
        if (this.jerry.horizontalCollision && way.y > 1.5D && distance < 12.0D) {
            this.climb(way, distance);
            return;
        }
        if (--this.repath > 0) {
            return;
        }
        this.repath = 12 + this.jerry.getRandom().nextInt(6);
        if (this.jerry.onGround() && this.jerry.getRandom().nextFloat() < BOARDS && this.board()) {
            return;
        }
        if (sees && distance < this.range() + 1.0D) {
            this.circle(way);
        } else {
            this.jerry.getNavigation().moveTo(this.target, distance > this.range() + 1.0D ? CHASE : 1.0D);
        }
    }

    private boolean reaches() {
        if (this.jerry.isPassenger()) {
            return true;
        }
        Vec3 soon = this.turns.ahead(this.jerry, this.target, this.warning() + LEAD_TICKS).subtract(this.jerry.position());
        return this.jerry.toLocal(soon).horizontalDistance() < this.range() + LEAP_PAST;
    }

    private void climb(Vec3 way, double distance) {
        double share = distance < 0.01D ? 0.0D : 0.1D / distance;
        this.jerry.getNavigation().stop();
        this.jerry.setDeltaMovement(way.x * share, CLIMB_SPEED, way.z * share);
    }

    private void circle(Vec3 way) {
        double angle = Math.atan2(-way.z, -way.x) + (this.jerry.getId() % 2 == 0 ? 0.6D : -0.6D);
        double radius = this.range() - 0.7D;
        Vec3 spot = this.target.position().add(this.jerry.toWorld(new Vec3(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius)));
        if (!this.jerry.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0D)) {
            this.jerry.getNavigation().moveTo(this.target, 1.0D);
        }
    }

    private boolean board() {
        if (this.jerry.getStage() != JerryEntity.Stage.INFANT || !this.jerry.rested()) {
            return false;
        }
        List<JerryEntity> near = this.jerry.level().getEntitiesOfClass(JerryEntity.class, this.jerry.getBoundingBox().inflate(BOARD_RANGE),
                other -> other.takesRiders() && this.jerry.getSensing().hasLineOfSight(other));
        if (near.isEmpty()) {
            return false;
        }
        this.crouchFor(near.get(0));
        return true;
    }

    private void crouchFor(JerryEntity alpha) {
        this.carrier = alpha;
        this.jerry.getNavigation().stop();
        this.jerry.playIdle(0.9F, 1.3F);
        this.begin(JerryMove.CROUCH);
    }

    private void crouch() {
        if (this.ticks <= this.warning() - AIMS_BEFORE) {
            this.ahead = this.turns.ahead(this.jerry, this.target, LEAD_TICKS + AIMS_BEFORE);
            this.jerry.face((this.carrier != null ? this.carrier : this.target).position());
        }
        if (this.ticks < this.warning()) {
            return;
        }
        Vec3 aim;
        if (this.carrier == null) {
            aim = this.aimAtTarget();
        } else if (this.carrier.takesRiders()) {
            aim = this.carrier.position().add(this.jerry.toWorld(this.carrier.getDeltaMovement().scale(6.0D).add(0.0D, 0.6D, 0.0D)));
        } else {
            this.carrier = null;
            this.begin(JerryMove.NONE);
            return;
        }
        this.jerry.stopRiding();
        JerryThrow.go(this.jerry, aim, LEAP_TICKS);
        this.jerry.playSound(SoundEvents.SLIME_JUMP, 0.7F, 1.0F);
        this.begin(JerryMove.LEAP);
    }

    private Vec3 aimAtTarget() {
        Vec3 way = this.jerry.toLocal(this.ahead.subtract(this.jerry.position()));
        double distance = Math.max(0.01D, way.horizontalDistance());
        boolean rides = this.jerry.isPassenger();
        double length = Math.min(distance, (rides ? RIDER_RANGE : this.range()) + 0.8D) + (rides ? 0.3D : LEAP_PAST);
        return this.jerry.position().add(this.jerry.toWorld(new Vec3(way.x / distance * length, Math.min(LEAP_CLIMB, way.y), way.z / distance * length)));
    }

    private void leap() {
        if (this.carrier != null) {
            if (this.carrier.takesRiders() && this.jerry.getBoundingBox().inflate(0.35D).intersects(this.carrier.getBoundingBox())
                    && this.jerry.startRiding(this.carrier)) {
                this.jerry.playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.6F, 1.0F);
                this.land(15);
                return;
            }
        } else if (this.jerry.getBoundingBox().inflate(0.12D).intersects(this.target.getBoundingBox()) && this.jerry.grip().grab(this.target)) {
            return;
        }
        if (this.ticks > 2 && this.jerry.onGround() || this.ticks > LONGEST_LEAP || this.jerry.isInWater()) {
            this.jerry.playSound(SoundEvents.SLIME_SQUISH, 0.6F, 1.0F);
            this.land(14);
        }
    }

    private void tumble() {
        if (this.ticks > 2 && this.jerry.onGround() || this.ticks > LONGEST_LEAP || this.jerry.isInWater()) {
            this.land(0);
        }
    }

    private void land(int rest) {
        this.turns.done(this.jerry);
        this.carrier = null;
        this.repath = 0;
        if (rest > 0) {
            this.jerry.rest(rest);
        }
        this.begin(JerryMove.NONE);
    }

    private double range() {
        return this.jerry.getStage() == JerryEntity.Stage.INFANT ? 4.2D : 5.2D;
    }

    private int warning() {
        return this.jerry.getStage() == JerryEntity.Stage.INFANT ? 14 : 15;
    }
}
