package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity.QueenLandingStage;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class QueenGroundAssault {
    private static final int LANDING_TELEGRAPH_TICKS = 30;
    private static final int LANDING_DESCENT_TIMEOUT_TICKS = 120;
    private static final int LANDING_IMPACT_TICKS = 18;
    private static final int GROUND_COMBAT_TICKS = 240;
    private static final int GROUND_CHARGE_WINDUP_TICKS = 28;
    private static final int GROUND_CHARGE_AIM_LOCK_TICKS = 18;
    private static final double GROUND_CHARGE_LANE_HALF_WIDTH = 5.5D;
    private static final double GROUND_CHARGE_LANE_LENGTH = 24.0D;
    private static final int GROUND_CHARGE_DURATION_TICKS = 14;
    private static final int GROUND_CHARGE_COOLDOWN_MIN = 80;
    private static final int GROUND_CHARGE_COOLDOWN_VARIANCE = 40;
    private static final double GROUND_CHARGE_SPEED = 1.45D;
    private static final int TAKEOFF_TICKS = 30;
    private static final int LANDING_COOLDOWN_MIN = 220;
    private static final int LANDING_COOLDOWN_VARIANCE = 80;
    private static final double GROUND_CHARGE_MIN_DISTANCE = 22.0D;
    private static final double GROUND_CHARGE_HIT_INFLATE = 1.5D;
    private static final double GROUND_CHARGE_DAMAGE_SCALE = 1.1D;
    private static final double GROUND_CHARGE_KNOCKBACK = 2.2D;
    private static final int ELEVATED_TARGET_TAKEOFF_TICKS = 40;
    private static final int LANDING_STOMP_IMPACT_DELAY_TICKS = 6;
    private final QueenEntity queen;
    private boolean landingStompPending;
    private int queenLandingStageTicks;
    private int queenGroundChargeCooldownTicks;
    @Nullable
    private Vec3 queenLandingWaypoint;
    @Nullable
    private Vec3 queenGroundChargeDirection;
    private final Set<UUID> queenGroundChargeHits = new HashSet<>();

    QueenGroundAssault(QueenEntity queen) {
        this.queen = queen;
    }

    void tickQueenLandingSequence(LivingEntity target) {
        if (this.queen.queenLandingStage == QueenLandingStage.AERIAL && !this.queen.isRoyalFlying()) {
            this.queen.setRoyalFlying(true);
        }
        if (this.queen.queenLandingStage == QueenLandingStage.AERIAL && this.queen.isRoyalFlying()
                && !this.queen.isQueenAbilityTelegraphActive()
                && !this.queen.royalEffects.active("momentum_lock")
                && this.queen.queenLandingCooldownTicks-- <= 0) {
            this.beginQueenLanding(target);
        }

        switch (this.queen.queenLandingStage) {
            case TELEGRAPH -> {
                this.queen.getNavigation().stop();
                this.queen.setDeltaMovement(this.queen.getDeltaMovement().scale(0.72D));
                this.tickQueenLandingIndicator();
                if (--this.queenLandingStageTicks <= 0) {
                    this.queen.queenLandingStage = QueenLandingStage.DESCENT;
                    this.queenLandingStageTicks = LANDING_DESCENT_TIMEOUT_TICKS;
                    this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_FLY_LOOP.get(), 0.72F);
                }
            }
            case DESCENT -> {
                Vec3 landing = this.queenLandingWaypoint;
                if (landing == null) {
                    this.resetQueenLandingSequence();
                    return;
                }
                this.queen.setRoyalFlying(true);
                this.queen.getMoveControl().setWantedPosition(landing.x, landing.y, landing.z, 1.15D);
                this.tickQueenLandingIndicator();
                boolean reachedLanding = this.queen.position().distanceToSqr(landing) <= 2.25D
                        || this.queen.onGround() && this.queen.position().distanceToSqr(landing) <= 36.0D;
                if (reachedLanding) {
                    this.queen.setRoyalFlying(false);
                    this.queen.queenLandingStage = QueenLandingStage.IMPACT;
                    this.queenLandingStageTicks = LANDING_IMPACT_TICKS;
                    this.queen.triggerAnim("body_action", "stomp");
                    this.landingStompPending = true;
                } else if (--this.queenLandingStageTicks <= 0) {
                    this.resetQueenLandingSequence();
                    this.queen.queenLandingCooldownTicks = this.queen.scaledRoyalCooldown(QueenEntity.LANDING_TIMEOUT_COOLDOWN_TICKS);
                }
            }
            case IMPACT -> {
                this.queen.getNavigation().stop();
                this.queen.setDeltaMovement(Vec3.ZERO);
                if (this.landingStompPending
                        && this.queenLandingStageTicks <= LANDING_IMPACT_TICKS - LANDING_STOMP_IMPACT_DELAY_TICKS) {
                    this.landingStompPending = false;
                    this.queen.performGravityStomp((ServerLevel) this.queen.level(), target, false);
                }
                if (--this.queenLandingStageTicks <= 0) {
                    this.queen.queenLandingStage = QueenLandingStage.GROUND_COMBAT;
                    this.queenLandingStageTicks = GROUND_COMBAT_TICKS;
                    this.queenGroundChargeCooldownTicks = 20;
                    this.queenLandingWaypoint = null;
                }
            }
            case GROUND_COMBAT -> {
                if (!this.queen.royalEffects.active("momentum_lock")) {
                    this.tickQueenGroundCharge(target);
                }
                if (--this.queenLandingStageTicks <= 0
                        || this.queen.royalElevatedTargetTicks() >= ELEVATED_TARGET_TAKEOFF_TICKS) {
                    this.beginQueenTakeoff();
                }
            }
            case TAKEOFF -> {
                if (--this.queenLandingStageTicks <= 0) {
                    this.queen.queenLandingStage = QueenLandingStage.AERIAL;
                    this.queen.queenLandingCooldownTicks = this.queen.scaledRoyalCooldown(LANDING_COOLDOWN_MIN
                            + this.queen.getRandom().nextInt(LANDING_COOLDOWN_VARIANCE + 1));
                }
            }
            case AERIAL -> {
            }
        }
    }

    private void beginQueenLanding(LivingEntity target) {
        this.queenLandingWaypoint = this.findQueenLandingPoint(target);
        if (this.queenLandingWaypoint == null) {
            this.queen.queenLandingCooldownTicks = 100;
            return;
        }
        this.queen.queenLandingStage = QueenLandingStage.TELEGRAPH;
        this.queenLandingStageTicks = LANDING_TELEGRAPH_TICKS;
        this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 1.08F);
    }

    @Nullable
    private Vec3 findQueenLandingPoint(LivingEntity target) {
        Vec3 away = this.queen.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
        double baseAngle = away.lengthSqr() > 1.0E-4D
                ? Math.atan2(away.z, away.x) : this.queen.getRandom().nextDouble() * Mth.TWO_PI;
        boolean inverted = GravityApi.isGravityInverted(this.queen);
        double[] radii = {20.0D, 23.0D, 17.0D, 14.0D, 10.0D};
        for (int angleIndex = 0; angleIndex < 12; angleIndex++) {
            double angle = baseAngle + angleIndex * Mth.TWO_PI / 12.0D;
            for (double radius : radii) {
                double x = target.getX() + Math.cos(angle) * radius;
                double z = target.getZ() + Math.sin(angle) * radius;
                double y = inverted
                        ? this.queen.ceilingYAbove(x, z, target.getY() - 1.0D) - 0.1D
                        : this.queen.groundYBelow(x, z, target.getY() + 1.0D) + 0.1D;
                Vec3 candidate = new Vec3(x, y, z);
                AABB box = this.queen.getBoundingBox().move(
                        candidate.x - this.queen.getX(), candidate.y - this.queen.getY(), candidate.z - this.queen.getZ());
                if (this.queen.royalBoxClear(box)) {
                    return candidate;
                }
            }
        }
        double fallbackY = inverted
                ? this.queen.ceilingYAbove(target.getX(), target.getZ(), target.getY() - 1.0D) - 0.1D
                : this.queen.groundYBelow(target.getX(), target.getZ(), target.getY() + 1.0D) + 0.1D;
        Vec3 fallback = new Vec3(target.getX(), fallbackY, target.getZ());
        AABB fallbackBox = this.queen.getBoundingBox().move(
                fallback.x - this.queen.getX(), fallback.y - this.queen.getY(), fallback.z - this.queen.getZ());
        if (this.queen.royalBoxClear(fallbackBox)) {
            return fallback;
        }
        return null;
    }

    private void tickQueenLandingIndicator() {
        if (!(this.queen.level() instanceof ServerLevel level) || this.queenLandingWaypoint == null
                || this.queen.tickCount % 2 != 0) {
            return;
        }
        double progress = this.queen.queenLandingStage == QueenLandingStage.TELEGRAPH
                ? 1.0D - this.queenLandingStageTicks / (double) LANDING_TELEGRAPH_TICKS : 1.0D;
        double radius = Mth.lerp(progress, 4.0D, QueenEntity.GRAVITY_STOMP_RADIUS);
        Vec3 indicator = this.queenLandingWaypoint.add(GravityRotationUtil.vecPlayerToWorld(
                0.0D, 0.2D, 0.0D, GravityApi.getGravityDirection(this.queen)));
        for (int index = 0; index < 40; index++) {
            double angle = Mth.TWO_PI * index / 40.0D;
            level.sendParticles(this.queen.royalParticle(ParticleTypes.REVERSE_PORTAL),
                    this.queenLandingWaypoint.x + Math.cos(angle) * radius,
                    indicator.y,
                    this.queenLandingWaypoint.z + Math.sin(angle) * radius,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    void beginQueenTakeoff() {
        this.clearQueenGroundCharge();
        this.queen.queenLandingStage = QueenLandingStage.TAKEOFF;
        this.queenLandingStageTicks = TAKEOFF_TICKS;
        this.queen.triggerAnim("wing_action", "wing_gust");
        this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_FLY_LOOP.get(), 0.9F);
        if (this.queen.level() instanceof ServerLevel level) {
            this.queen.spawnQueenWingPressure(level);
            level.sendParticles(this.queen.royalParticle(ParticleTypes.REVERSE_PORTAL),
                    this.queen.getX(), this.queen.getY() + this.queen.getBbHeight() * 0.4D, this.queen.getZ(),
                    60, 7.0D, 1.0D, 7.0D, 0.12D);
        }
        this.queen.setRoyalFlying(true);
        this.queen.addGravityAwareImpulse(this.queen, GravityRotationUtil.vecPlayerToWorld(
                0.0D, 0.42D, 0.0D, GravityApi.getGravityDirection(this.queen)));
        this.queen.needsSync = true;
    }

    void resetQueenLandingSequence() {
        this.clearQueenGroundCharge();
        this.landingStompPending = false;
        if (this.queen.queenLandingStage != QueenLandingStage.AERIAL) {
            this.queen.setRoyalFlying(true);
        }
        this.queen.queenLandingStage = QueenLandingStage.AERIAL;
        this.queenLandingStageTicks = 0;
        this.queenLandingWaypoint = null;
        if (this.queen.queenLandingCooldownTicks <= 0) {
            this.queen.queenLandingCooldownTicks = 100;
        }
    }

    private void tickQueenGroundCharge(LivingEntity target) {
        if (this.queen.queenGroundChargeWindupTicks > 0) {
            this.queen.getNavigation().stop();
            this.queen.setDeltaMovement(this.queen.getDeltaMovement().scale(0.45D));
            if (this.queen.queenGroundChargeWindupTicks > GROUND_CHARGE_AIM_LOCK_TICKS) {
                this.queen.getLookControl().setLookAt(target, 90.0F, 90.0F);
                Vec3 aim = target.position().subtract(this.queen.position()).multiply(1.0D, 0.0D, 1.0D);
                if (aim.lengthSqr() > 1.0E-4D) {
                    this.queenGroundChargeDirection = aim.normalize();
                    float yaw = (float) (Mth.atan2(-aim.x, aim.z) * Mth.RAD_TO_DEG);
                    this.queen.setYRot(Mth.rotLerp(0.35F, this.queen.getYRot(), yaw));
                    this.queen.yBodyRot = this.queen.getYRot();
                }
            } else if (this.queenGroundChargeDirection != null && this.queen.tickCount % 2 == 0
                    && this.queen.level() instanceof ServerLevel level) {
                this.spawnQueenChargeLane(level, this.queenGroundChargeDirection);
            }
            if (--this.queen.queenGroundChargeWindupTicks <= 0) {
                if (this.queenGroundChargeDirection != null) {
                    this.queen.queenGroundChargeTicks = GROUND_CHARGE_DURATION_TICKS;
                    this.queenGroundChargeHits.clear();
                } else {
                    this.finishQueenGroundCharge();
                }
            }
            return;
        }
        if (this.queen.queenGroundChargeTicks > 0 && this.queenGroundChargeDirection != null) {
            Vec3 direction = this.queenGroundChargeDirection;
            Vec3 movement = this.queen.getDeltaMovement();
            this.queen.setDeltaMovement(direction.x * GROUND_CHARGE_SPEED, movement.y,
                    direction.z * GROUND_CHARGE_SPEED);
            this.queen.setYRot((float) (Mth.atan2(-direction.x, direction.z) * Mth.RAD_TO_DEG));
            this.queen.yBodyRot = this.queen.getYRot();
            this.queen.needsSync = true;
            if (this.queen.level() instanceof ServerLevel level) {
                this.applyQueenGroundChargeHits(level, direction);
            }
            if (--this.queen.queenGroundChargeTicks <= 0) {
                this.finishQueenGroundCharge();
            }
            return;
        }
        if (this.queenGroundChargeCooldownTicks-- > 0
                || target.position().multiply(1.0D, 0.0D, 1.0D)
                .distanceToSqr(this.queen.position().multiply(1.0D, 0.0D, 1.0D))
                < GROUND_CHARGE_MIN_DISTANCE * GROUND_CHARGE_MIN_DISTANCE) {
            return;
        }
        this.queenGroundChargeDirection = target.position().subtract(this.queen.position())
                .multiply(1.0D, 0.0D, 1.0D).normalize();
        this.queen.queenGroundChargeWindupTicks = GROUND_CHARGE_WINDUP_TICKS;
        this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 1.12F);
        if (this.queen.level() instanceof ServerLevel level) {
            level.sendParticles(this.queen.royalParticle(QueenEntity.ACCEL_DUST), this.queen.getX(), this.queen.getY() + this.queen.getBbHeight() * 0.35D, this.queen.getZ(),
                    32, this.queen.getBbWidth() * 0.2D, 0.6D, this.queen.getBbWidth() * 0.2D, 0.04D);
        }
    }

    private void applyQueenGroundChargeHits(ServerLevel level, Vec3 direction) {
        float damage = (float) (this.queen.royalAttackDamage() * GROUND_CHARGE_DAMAGE_SCALE);
        DamageSource source = this.queen.damageSources().mobAttack(this.queen);
        AABB hitBox = this.queen.getBoundingBox().inflate(GROUND_CHARGE_HIT_INFLATE);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, hitBox,
                entity -> entity.isAlive() && entity != this.queen && this.queen.canDamageWithRoyalAttack(entity))) {
            Vec3 offset = living.position().subtract(this.queen.position()).multiply(1.0D, 0.0D, 1.0D);
            double lateral = Math.abs(offset.x * direction.z - offset.z * direction.x);
            if (offset.dot(direction) < -this.queen.getBbWidth() * 0.15D
                    || lateral > GROUND_CHARGE_LANE_HALF_WIDTH + living.getBbWidth() * 0.5D
                    || !this.queenGroundChargeHits.add(living.getUUID())) {
                continue;
            }
            living.hurtServer(level, source, damage);
            if (!(living instanceof RoyalBossEntity)) {
                Vec3 lift = GravityRotationUtil.vecPlayerToWorld(
                        0.0D, 0.55D, 0.0D, GravityApi.getGravityDirection(living));
                this.queen.addGravityAwareImpulse(living, direction.scale(GROUND_CHARGE_KNOCKBACK).add(lift));
                living.needsSync = true;
                living.syncVelocity = true;
            }
            level.sendParticles(this.queen.royalParticle(ParticleTypes.CRIT), living.getX(), living.getY() + living.getBbHeight() * 0.5D,
                    living.getZ(), 16, 0.5D, 0.6D, 0.5D, 0.1D);
        }
        if (!this.queen.isGlimmerEcho() && this.queen.queenGroundChargeTicks % 4 == 0) {
            Vec3 front = this.queen.position().add(direction.scale(this.queen.getBbWidth() * 0.5D + 1.0D));
            RoyalBlockDestruction.destroySphere(level, this.queen, front.add(0.0D, 2.0D, 0.0D), 3.5D, 24, 60.0D, 0.1F);
        }
    }

    private void spawnQueenChargeLane(ServerLevel level, Vec3 direction) {
        Vec3 side = new Vec3(-direction.z, 0.0D, direction.x);
        Vec3 start = this.queen.position().add(GravityRotationUtil.vecPlayerToWorld(
                0.0D, 0.2D, 0.0D, GravityApi.getGravityDirection(this.queen)));
        double length = this.queen.getBbWidth() * 0.5D + GROUND_CHARGE_LANE_LENGTH;
        for (int segment = 0; segment <= 14; segment++) {
            Vec3 along = start.add(direction.scale(length * segment / 14.0D));
            for (int edge = -1; edge <= 1; edge += 2) {
                Vec3 point = along.add(side.scale(edge * GROUND_CHARGE_LANE_HALF_WIDTH));
                level.sendParticles(this.queen.royalParticle(QueenEntity.ACCEL_DUST), point.x, point.y, point.z,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private void finishQueenGroundCharge() {
        this.queen.queenGroundChargeTicks = 0;
        this.queen.queenGroundChargeWindupTicks = 0;
        this.queenGroundChargeDirection = null;
        this.queenGroundChargeCooldownTicks = this.queen.scaledRoyalCooldown(GROUND_CHARGE_COOLDOWN_MIN
                + this.queen.getRandom().nextInt(GROUND_CHARGE_COOLDOWN_VARIANCE + 1));
    }

    private void clearQueenGroundCharge() {
        this.queenGroundChargeHits.clear();
        this.queenGroundChargeCooldownTicks = 0;
        this.queen.queenGroundChargeWindupTicks = 0;
        this.queen.queenGroundChargeTicks = 0;
        this.queenGroundChargeDirection = null;
    }
}
