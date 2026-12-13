package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ToreterrorJumpAttack {
    private static final int JUMP_LAUNCH_TICK = 10;
    private static final int JUMP_SHAKE_TICKS = 12;
    private static final int JUMP_FLIGHT_TICKS = 12;
    private static final int JUMP_FORCE_DOWN_GRACE_TICKS = 4;
    private static final int JUMP_MAX_AIR_TICKS = 80;
    private static final double JUMP_MAX_HORIZONTAL_RANGE = 22.0D;
    private static final double JUMP_MAX_ASCENT = 8.0D;
    private static final double GRAVITY_PER_TICK = 0.08D;
    private static final double VERTICAL_DRAG = 0.98D;
    private static final int JUMP_RECOVERY_TICKS = 24;
    private static final double JUMP_SHOCKWAVE_FULL_RADIUS = 3.0D;
    private static final double JUMP_SHOCKWAVE_HEIGHT = 2.0D;
    private static final float JUMP_SHOCKWAVE_MIN_DAMAGE_FRACTION = 0.5F;
    private final ToreterrorEntity toreterror;
    private int jumpFlightTotalTicks;

    ToreterrorJumpAttack(ToreterrorEntity toreterror) {
        this.toreterror = toreterror;
    }

    void tickJumpAnimation() {
        this.toreterror.setAnimationState(ToreterrorEntity.ANIM_JUMP_ATTACK);
        int elapsed = ToreterrorEntity.JUMP_TOTAL_TICKS - this.toreterror.jumpAnimTicks;
        if (!this.toreterror.jumpLaunched) {
            this.toreterror.getNavigation().stop();
            Vec3 landing = this.toreterror.jumpLandingPoint;
            if (landing == null) {
                this.finishJump();
                return;
            }
            this.toreterror.turnToward(this.toreterror.horizontalDirectionTo(landing), 12.0F);
            if (elapsed % 5 == 0) {
                this.toreterror.sendGroundRing(landing, ToreterrorEntity.JUMP_SHOCKWAVE_RADIUS);
            }
            if (elapsed >= JUMP_LAUNCH_TICK) {
                this.launchJump(landing);
            }
        } else if (!this.toreterror.shockwaveApplied) {
            this.tickJumpFlight();
        }
        this.toreterror.jumpAnimTicks--;
        if (this.toreterror.jumpAnimTicks <= 0) {
            this.finishJump();
        }
    }

    Vec3 computeLandingPoint(LivingEntity target) {
        Vec3 horizontal = new Vec3(target.getX() - this.toreterror.getX(), 0.0D, target.getZ() - this.toreterror.getZ());
        double distance = horizontal.length();
        if (distance > JUMP_MAX_HORIZONTAL_RANGE) {
            horizontal = horizontal.scale(JUMP_MAX_HORIZONTAL_RANGE / distance);
        }
        double rise = Math.min(target.getY() - this.toreterror.getY(), JUMP_MAX_ASCENT);
        return new Vec3(this.toreterror.getX() + horizontal.x, this.toreterror.getY() + rise, this.toreterror.getZ() + horizontal.z);
    }

    private void launchJump(Vec3 landing) {
        this.toreterror.jumpLaunched = true;
        this.jumpFlightTotalTicks = JUMP_FLIGHT_TICKS;
        this.toreterror.jumpFlightTicks = 0;
        this.toreterror.jumpAirTicks = 0;
        this.toreterror.setDeltaMovement((landing.x - this.toreterror.getX()) / JUMP_FLIGHT_TICKS, launchVelocityFor(landing.y - this.toreterror.getY(), JUMP_FLIGHT_TICKS), (landing.z - this.toreterror.getZ()) / JUMP_FLIGHT_TICKS);
        this.toreterror.needsSync = true;
        this.toreterror.sendGroundRing(landing, ToreterrorEntity.JUMP_SHOCKWAVE_RADIUS);
    }

    private static double launchVelocityFor(double rise, int ticks) {
        double fall = 0.0D;
        double fallVelocity = 0.0D;
        double reach = 0.0D;
        double factor = 1.0D;
        for (int i = 0; i < ticks; i++) {
            fall += fallVelocity;
            fallVelocity = (fallVelocity - GRAVITY_PER_TICK) * VERTICAL_DRAG;
            reach += factor;
            factor *= VERTICAL_DRAG;
        }
        return (rise - fall) / reach;
    }

    private void tickJumpFlight() {
        this.toreterror.jumpFlightTicks++;
        this.toreterror.jumpAirTicks++;
        if (!this.toreterror.onGround() && !this.toreterror.isInWater()) {
            this.toreterror.jumpAirborne = true;
        } else if (this.toreterror.jumpAirborne) {
            this.landJump();
            return;
        }
        if (this.toreterror.jumpAirTicks > JUMP_MAX_AIR_TICKS) {
            this.landJump();
            return;
        }
        Vec3 landing = this.toreterror.jumpLandingPoint;
        Vec3 velocity = this.toreterror.getDeltaMovement();
        int ticksLeft = this.jumpFlightTotalTicks - this.toreterror.jumpFlightTicks;
        if (landing != null && ticksLeft > 0) {
            this.toreterror.setDeltaMovement((landing.x - this.toreterror.getX()) / ticksLeft, velocity.y, (landing.z - this.toreterror.getZ()) / ticksLeft);
            this.toreterror.needsSync = true;
            if (this.toreterror.jumpFlightTicks % 5 == 0) {
                this.toreterror.sendGroundRing(landing, ToreterrorEntity.JUMP_SHOCKWAVE_RADIUS);
            }
        } else if (this.toreterror.jumpFlightTicks >= this.jumpFlightTotalTicks + JUMP_FORCE_DOWN_GRACE_TICKS) {
            this.toreterror.setDeltaMovement(velocity.x * 0.5D, Math.min(velocity.y, -1.5D), velocity.z * 0.5D);
            this.toreterror.needsSync = true;
        } else {
            this.toreterror.setDeltaMovement(velocity.x * 0.5D, velocity.y, velocity.z * 0.5D);
        }
        if (this.toreterror.jumpAnimTicks <= 2) {
            this.toreterror.jumpAnimTicks = 3;
        }
    }

    private void landJump() {
        this.toreterror.shockwaveApplied = true;
        this.toreterror.jumpLandingPoint = null;
        this.toreterror.playSound(AntarchySoundEvents.TORETERROR_JUMP_LAND.get(), 1.2F, 0.9F + this.toreterror.getRandom().nextFloat() * 0.15F);
        this.applyJumpShockwave();
        if (this.toreterror.isGlimmerEcho()) {
            this.toreterror.glimmerPulseTicks = ToreterrorEntity.GLIMMER_PULSE_DELAY_TICKS;
        }
        this.toreterror.jumpShakeTicks = JUMP_SHAKE_TICKS;
        this.toreterror.getEntityData().set(ToreterrorEntity.JUMP_SHAKING, true);
    }

    private void finishJump() {
        this.toreterror.jumpAnimTicks = 0;
        this.toreterror.jumpLandingPoint = null;
        this.toreterror.jumpCooldown = this.toreterror.scaledCooldown(140 + this.toreterror.getRandom().nextInt(80));
        this.toreterror.beginRecovery(JUMP_RECOVERY_TICKS);
    }

    private void applyJumpShockwave() {
        if (!(this.toreterror.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        AABB shockArea = this.toreterror.getBoundingBox().inflate(ToreterrorEntity.JUMP_SHOCKWAVE_RADIUS, JUMP_SHOCKWAVE_HEIGHT, ToreterrorEntity.JUMP_SHOCKWAVE_RADIUS);
        List<LivingEntity> victims = this.toreterror.level().getEntitiesOfClass(LivingEntity.class, shockArea, this.toreterror::canTargetEntity);
        float damage = (float) AntarchySettings.toreterrorJumpAttackDamage() * this.toreterror.glimmerEchoDamageMultiplier();
        double knockback = AntarchySettings.toreterrorJumpAttackKnockback();
        for (LivingEntity victim : victims) {
            double distance = this.toreterror.horizontalDistanceTo(victim);
            if (distance > ToreterrorEntity.JUMP_SHOCKWAVE_RADIUS || !this.toreterror.hasLineOfSight(victim)) {
                continue;
            }
            double outer = (distance - JUMP_SHOCKWAVE_FULL_RADIUS) / (ToreterrorEntity.JUMP_SHOCKWAVE_RADIUS - JUMP_SHOCKWAVE_FULL_RADIUS);
            float falloff = 1.0F - (1.0F - JUMP_SHOCKWAVE_MIN_DAMAGE_FRACTION) * (float) Math.clamp(outer, 0.0D, 1.0D);
            if (victim.hurtServer(serverLevel, AntarchyDamageSources.toreterrorJump(serverLevel, this.toreterror), damage * falloff)) {
                Vec3 knockDir = victim.position().subtract(this.toreterror.position()).normalize().add(0, 0.4D, 0);
                victim.push(knockDir.x * knockback, 0.5D, knockDir.z * knockback);
                victim.syncVelocity = true;
            }
        }
        this.toreterror.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 0.75F);
        if (this.toreterror.isGlimmerEcho()) {
            GlimmerEchoes.burst(serverLevel, this.toreterror.position().add(0.0D, 0.5D, 0.0D), 2.0D, 43);
            return;
        }
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, this.toreterror.getX(), this.toreterror.getY() + 0.5D, this.toreterror.getZ(), 3, 1.0D, 0.3D, 1.0D, 0.0D);
        serverLevel.sendParticles(ParticleTypes.SPLASH, this.toreterror.getX(), this.toreterror.getY() + 0.5D, this.toreterror.getZ(), 40, 2.0D, 0.5D, 2.0D, 0.2D);
    }
}
