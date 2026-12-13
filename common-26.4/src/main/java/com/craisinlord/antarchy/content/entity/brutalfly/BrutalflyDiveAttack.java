package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity.FightPhase;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class BrutalflyDiveAttack {
    private static final int DIVE_TELEGRAPH_TICKS = 22;
    private static final int DIVE_LOCK_REMAINING = 8;
    private static final int DIVE_STRIKE_TICKS = 12;
    private static final int DIVE_MAX_TICKS = 26;
    private static final int DIVE_FIRST_CONTACT_TICK = 6;
    private static final int DIVE_RECOVERY_TICKS = 26;
    private static final int DIVE_STAGGER_TICKS = 44;
    private static final int DIVE_RETRY_TICKS = 20;
    private static final int DIVE_CANCEL_COOLDOWN_TICKS = 40;
    private static final double DIVE_MIN_RANGE_SQR = 20.25D;
    private static final double DIVE_MAX_RANGE_SQR = 256.0D;
    private static final double DIVE_MAX_VERTICAL = 10.0D;
    private static final double DIVE_MIN_SPEED = 0.7D;
    private static final double DIVE_MAX_SPEED = 1.4D;
    private static final double DIVE_OVERSHOOT = 7.0D;
    private static final double DIVE_OVERSHOOT_RISE = 1.5D;
    private static final double DIVE_STRIKE_HEIGHT = 0.6D;
    private static final double DIVE_BLOCKED_MOVE_RATIO = 0.35D;
    private static final float DIVE_DAMAGE_MULTIPLIER = 1.25F;
    private static final float DIVE_KNOCKBACK = 1.8F;
    private final BrutalflyEntity brutalfly;
    private int diveStageTicks;
    private int diveActiveTicks;
    private double diveSpeed;
    private boolean diveOvershooting;
    private Vec3 diveStrikePoint = Vec3.ZERO;
    private Vec3 diveOvershootPoint = Vec3.ZERO;
    private Vec3 diveLastPosition = Vec3.ZERO;

    BrutalflyDiveAttack(BrutalflyEntity brutalfly) {
        this.brutalfly = brutalfly;
    }

    boolean canStartDive(LivingEntity target) {
        if (this.brutalfly.diveCooldown > 0 || this.brutalfly.noSightTicks > 0) {
            return false;
        }
        double dx = target.getX() - this.brutalfly.getX();
        double dz = target.getZ() - this.brutalfly.getZ();
        double horizontalSqr = dx * dx + dz * dz;
        if (horizontalSqr < DIVE_MIN_RANGE_SQR || horizontalSqr > DIVE_MAX_RANGE_SQR
                || Math.abs(target.getY() - this.brutalfly.getY()) > DIVE_MAX_VERTICAL) {
            return false;
        }
        Vec3 strike = target.position().add(0.0D, DIVE_STRIKE_HEIGHT, 0.0D);
        if (!this.brutalfly.hasLineOfSight(target) || !this.brutalfly.flight.isFlightRouteClear(this.brutalfly.position(), strike, 1.5D)) {
            this.brutalfly.diveCooldown = DIVE_RETRY_TICKS;
            return false;
        }
        return true;
    }

    void startDive() {
        this.brutalfly.diveStage = BrutalflyEntity.DIVE_TELEGRAPH;
        this.diveStageTicks = DIVE_TELEGRAPH_TICKS;
        this.brutalfly.diveCooldown = this.brutalfly.scaledCooldown(this.brutalfly.getFightPhase().nextDiveCooldown(this.brutalfly.getRandom())) + DIVE_TELEGRAPH_TICKS + DIVE_MAX_TICKS;
        this.brutalfly.diveHits.clear();
        this.diveOvershooting = false;
        this.brutalfly.getNavigation().stop();
        this.brutalfly.playSound(SoundEvents.PHANTOM_SWOOP, 3.0F, 0.8F);
    }

    void tickDive(@Nullable LivingEntity target) {
        switch (this.brutalfly.diveStage) {
            case BrutalflyEntity.DIVE_TELEGRAPH -> this.tickDiveTelegraph(target);
            case BrutalflyEntity.DIVE_ACTIVE -> this.tickDiveActive();
            default -> this.tickDiveRecovery();
        }
    }

    private void tickDiveTelegraph(@Nullable LivingEntity target) {
        this.diveStageTicks--;
        if (this.diveStageTicks >= DIVE_LOCK_REMAINING && target == null) {
            this.cancelDive();
            return;
        }
        if (this.diveStageTicks == DIVE_LOCK_REMAINING && target != null) {
            Vec3 strike = target.position().add(0.0D, DIVE_STRIKE_HEIGHT, 0.0D);
            if (!this.brutalfly.flight.isFlightRouteClear(this.brutalfly.position(), strike, 1.5D)) {
                this.cancelDive();
                return;
            }
            this.diveStrikePoint = strike;
            this.brutalfly.yawLocked = true;
            this.brutalfly.lockedYaw = this.brutalfly.yawTowards(strike);
            Vec3 horizontal = new Vec3(strike.x - this.brutalfly.getX(), 0.0D, strike.z - this.brutalfly.getZ());
            Vec3 heading = horizontal.lengthSqr() < 1.0E-4D ? this.brutalfly.getViewVector(0.0F) : horizontal.normalize();
            this.diveOvershootPoint = strike.add(heading.x * DIVE_OVERSHOOT, DIVE_OVERSHOOT_RISE, heading.z * DIVE_OVERSHOOT);
            this.brutalfly.playSound(SoundEvents.PHANTOM_BITE, 2.0F, 0.7F);
        }
        if (this.diveStageTicks % 4 == 0 && this.brutalfly.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this.brutalfly, ParticleTypes.CLOUD), this.brutalfly.getX(), this.brutalfly.getY() + this.brutalfly.getBbHeight() * 0.3D, this.brutalfly.getZ(),
                    6, this.brutalfly.getBbWidth() * 0.5D, 0.2D, this.brutalfly.getBbWidth() * 0.5D, 0.02D);
        }
        if (this.diveStageTicks <= 0) {
            this.brutalfly.diveStage = BrutalflyEntity.DIVE_ACTIVE;
            this.diveActiveTicks = 0;
            this.diveLastPosition = this.brutalfly.position();
            double distance = this.brutalfly.position().distanceTo(this.diveStrikePoint);
            this.diveSpeed = Math.clamp(distance / DIVE_STRIKE_TICKS, DIVE_MIN_SPEED, DIVE_MAX_SPEED);
            this.brutalfly.setAnimationState(BrutalflyEntity.ANIM_SWIPE);
            this.brutalfly.animationTicks = BrutalflyEntity.SWIPE_TICKS;
            return;
        }
        if (this.brutalfly.flight.isFlightPointClear(this.brutalfly.getX(), this.brutalfly.getY() + 1.0D, this.brutalfly.getZ())) {
            this.brutalfly.getMoveControl().setWantedPosition(this.brutalfly.getX(), this.brutalfly.getY() + 1.0D, this.brutalfly.getZ(), 0.3D);
        }
    }

    private void cancelDive() {
        this.brutalfly.diveStage = BrutalflyEntity.DIVE_NONE;
        this.brutalfly.yawLocked = false;
        this.brutalfly.diveCooldown = Math.max(this.brutalfly.diveCooldown - DIVE_MAX_TICKS, DIVE_CANCEL_COOLDOWN_TICKS);
    }

    private void tickDiveActive() {
        this.diveActiveTicks++;
        Vec3 position = this.brutalfly.position();
        double moved = position.distanceTo(this.diveLastPosition);
        if (this.diveActiveTicks > 2 && moved < this.diveSpeed * DIVE_BLOCKED_MOVE_RATIO) {
            this.finishDive(true);
            return;
        }
        Vec3 sweep = position.subtract(this.diveLastPosition);
        this.diveLastPosition = position;

        Vec3 destination = this.diveOvershooting ? this.diveOvershootPoint : this.diveStrikePoint;
        Vec3 toDestination = destination.subtract(position);
        double remaining = toDestination.length();
        if (!this.diveOvershooting && remaining <= this.diveSpeed * 1.2D) {
            this.diveOvershooting = true;
            destination = this.diveOvershootPoint;
            toDestination = destination.subtract(position);
            remaining = toDestination.length();
        }
        if (this.diveActiveTicks >= DIVE_FIRST_CONTACT_TICK) {
            this.performDiveContact(sweep);
        }
        if ((this.diveOvershooting && remaining <= this.diveSpeed) || this.diveActiveTicks >= DIVE_MAX_TICKS) {
            this.finishDive(false);
            return;
        }
        this.brutalfly.setDeltaMovement(toDestination.normalize().scale(this.diveSpeed));
    }

    private void performDiveContact(Vec3 sweep) {
        AABB swept = this.brutalfly.getBoundingBox().expandTowards(sweep.reverse()).inflate(0.8D, 0.4D, 0.8D);
        float damage = (float) this.brutalfly.getAttributeValue(Attributes.ATTACK_DAMAGE) * DIVE_DAMAGE_MULTIPLIER;
        boolean finalPhase = this.brutalfly.getFightPhase() == FightPhase.PHASE_THREE;
        Vec3 heading = this.brutalfly.getDeltaMovement();
        for (LivingEntity target : this.brutalfly.level().getEntitiesOfClass(LivingEntity.class, swept, this.brutalfly::isAttackableBySwing)) {
            if (!this.brutalfly.diveHits.add(target.getId())) {
                continue;
            }
            DamageSource diveSource = this.brutalfly.damageSources().mobAttack(this.brutalfly);
            if (!(this.brutalfly.level() instanceof ServerLevel serverLevel) || !target.hurtServer(serverLevel, diveSource, damage)) {
                continue;
            }
            if (finalPhase) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1, false, true));
            }
            target.knockback(DIVE_KNOCKBACK, -heading.x, -heading.z, diveSource, damage);
            target.setDeltaMovement(target.getDeltaMovement().add(GravityRotationUtil.vecPlayerToWorld(0.0D, 0.3D, 0.0D, GravityApi.getGravityDirection(this.brutalfly))));
            this.brutalfly.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.7F);
        }
    }

    private void finishDive(boolean hitTerrain) {
        this.brutalfly.diveStage = BrutalflyEntity.DIVE_RECOVERY;
        this.diveStageTicks = hitTerrain ? DIVE_STAGGER_TICKS : DIVE_RECOVERY_TICKS;
        this.brutalfly.diveHits.clear();
        Vec3 velocity = this.brutalfly.getDeltaMovement();
        this.brutalfly.setDeltaMovement(velocity.scale(hitTerrain ? 0.1D : 0.45D));
        if (hitTerrain) {
            this.brutalfly.playSound(SoundEvents.PHANTOM_HURT, 2.5F, 0.6F);
            if (this.brutalfly.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(GlimmerEchoes.particle(this.brutalfly, ParticleTypes.POOF), this.brutalfly.getX(), this.brutalfly.getY() + this.brutalfly.getBbHeight() * 0.5D, this.brutalfly.getZ(),
                        16, this.brutalfly.getBbWidth() * 0.6D, this.brutalfly.getBbHeight() * 0.4D, this.brutalfly.getBbWidth() * 0.6D, 0.05D);
            }
        }
    }

    private void tickDiveRecovery() {
        if (--this.diveStageTicks <= 0) {
            this.brutalfly.diveStage = BrutalflyEntity.DIVE_NONE;
            this.brutalfly.yawLocked = false;
            this.brutalfly.spitCooldown = Math.max(this.brutalfly.spitCooldown, 10);
            LivingEntity target = this.brutalfly.getTarget();
            if (target != null) {
                this.brutalfly.orbitAngle = Math.atan2(this.brutalfly.getZ() - target.getZ(), this.brutalfly.getX() - target.getX());
                this.brutalfly.orbitRate = 0.0D;
                this.brutalfly.orbitPoint = null;
            }
            return;
        }
        if (this.diveStageTicks <= DIVE_RECOVERY_TICKS && this.brutalfly.flight.isFlightPointClear(this.brutalfly.getX(), this.brutalfly.getY() + 0.6D, this.brutalfly.getZ())) {
            this.brutalfly.getMoveControl().setWantedPosition(this.brutalfly.getX(), this.brutalfly.getY() + 0.6D, this.brutalfly.getZ(), 0.3D);
        }
    }
}
