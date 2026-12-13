package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity.AlphaAction;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class AlphaMantisPounce {
    private static final int POUNCE_LOCK_TICK = 10;
    private static final int POUNCE_WINDUP_TICKS = 16;
    private static final double POUNCE_LEAP_SPEED = 1.1D;
    private static final int POUNCE_MIN_LEAP_TICKS = 6;
    private static final int POUNCE_MAX_LEAP_TICKS = 24;
    private static final int POUNCE_OVERSHOOT_TICKS = 10;
    private static final double POUNCE_MAX_STEP = 2.5D;
    private static final double POUNCE_CONTACT_INFLATE = 0.5D;
    private static final double POUNCE_WALL_CONTACT_INFLATE = 1.5D;
    private static final float POUNCE_DAMAGE_MULTIPLIER = 1.4F;
    private static final int POUNCE_RECOVERY_TICKS = 30;
    private static final int POUNCE_WALL_RECOVERY_TICKS = 50;
    private final AlphaMantisEntity alpha;
    private Vec3 pounceStart = Vec3.ZERO;
    private Vec3 pounceEnd = Vec3.ZERO;
    private Vec3 pounceDirection = Vec3.ZERO;
    private int pounceDuration;
    private double pounceArc;

    AlphaMantisPounce(AlphaMantisEntity alpha) {
        this.alpha = alpha;
    }

    boolean hasClearPounceLane(LivingEntity target) {
        Vec3 start = this.alpha.position();
        Vec3 end = target.position();
        double arc = this.pounceArcFor(start, end);
        AABB box = this.alpha.getBoundingBox().deflate(0.1D);
        for (int i = 1; i <= 3; i++) {
            double s = i * 0.25D;
            Vec3 point = this.pounceArcPoint(start, end, arc, s);
            if (!this.alpha.level().noCollision(this.alpha, box.move(point.subtract(start)))) {
                return false;
            }
        }
        return true;
    }

    private double pounceArcFor(Vec3 start, Vec3 end) {
        double horizontal = Math.sqrt((end.x - start.x) * (end.x - start.x) + (end.z - start.z) * (end.z - start.z));
        return 2.0D + horizontal * 0.15D + Math.max(0.0D, end.y - start.y) * 0.25D;
    }

    private Vec3 pounceArcPoint(Vec3 start, Vec3 end, double arc, double s) {
        return new Vec3(
                Mth.lerp(s, start.x, end.x),
                Mth.lerp(s, start.y, end.y) + arc * 4.0D * s * (1.0D - s),
                Mth.lerp(s, start.z, end.z));
    }

    void tickPounceWindup() {
        this.alpha.getNavigation().stop();
        LivingEntity target = this.alpha.getTarget();
        if (this.alpha.actionTicks < POUNCE_LOCK_TICK) {
            if (target == null || !target.isAlive()) {
                this.alpha.enterRecovery(AlphaMantisEntity.FEINT_RECOVERY_TICKS);
                return;
            }
            this.alpha.faceTargetForAttack(target, AlphaMantisEntity.STRIKE_TURN_RATE);
            this.pounceEnd = target.position();
            this.alpha.committedAttackYaw = this.alpha.yBodyRot;
        } else {
            this.alpha.lockAttackYaw();
            if (this.alpha.actionTicks == POUNCE_LOCK_TICK) {
                this.alpha.playSound(AntarchySoundEvents.MANTIS_AMBIENT.get(), 1.5F, 1.5F);
            }
        }
        if (this.alpha.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this.alpha, ParticleTypes.POOF), this.alpha.getX(), this.alpha.getY() + 0.2D, this.alpha.getZ(),
                    2, this.alpha.getBbWidth() * 0.4D, 0.05D, this.alpha.getBbWidth() * 0.4D, 0.01D);
            if (this.alpha.actionTicks >= POUNCE_LOCK_TICK && this.alpha.actionTicks % 2 == 0) {
                serverLevel.sendParticles(GlimmerEchoes.particle(this.alpha, ParticleTypes.CRIT), this.pounceEnd.x, this.pounceEnd.y + 0.1D, this.pounceEnd.z,
                        6, 1.2D, 0.05D, 1.2D, 0.0D);
            }
        }
        if (++this.alpha.actionTicks >= POUNCE_WINDUP_TICKS) {
            this.launchPounce();
        }
    }

    private void launchPounce() {
        this.pounceStart = this.alpha.position();
        Vec3 delta = this.pounceEnd.subtract(this.pounceStart);
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        this.pounceDirection = horizontal > 1.0E-3D ? new Vec3(delta.x / horizontal, 0.0D, delta.z / horizontal) : Vec3.directionFromRotation(0.0F, this.alpha.committedAttackYaw);
        this.pounceDuration = Math.clamp((int) Math.round(horizontal / POUNCE_LEAP_SPEED), POUNCE_MIN_LEAP_TICKS, POUNCE_MAX_LEAP_TICKS);
        this.pounceArc = this.pounceArcFor(this.pounceStart, this.pounceEnd);
        this.alpha.pounceHits.clear();
        this.alpha.action = AlphaAction.POUNCE_LEAP;
        this.alpha.actionTicks = 0;
        this.setPounceVelocity();
        this.alpha.setNoGravity(true);
        this.alpha.playSound(AntarchySoundEvents.MANTIS_ATTACK.get(), 1.5F, 0.7F);
    }

    private void setPounceVelocity() {
        Vec3 velocity;
        if (this.alpha.actionTicks < this.pounceDuration) {
            double s = (this.alpha.actionTicks + 1) / (double) this.pounceDuration;
            velocity = this.pounceArcPoint(this.pounceStart, this.pounceEnd, this.pounceArc, s).subtract(this.alpha.position());
            if (velocity.length() > POUNCE_MAX_STEP) {
                velocity = velocity.normalize().scale(POUNCE_MAX_STEP);
            }
        } else {
            double horizontalSpeed = Math.max(0.2D, POUNCE_LEAP_SPEED - (this.alpha.actionTicks - this.pounceDuration) * 0.1D);
            velocity = new Vec3(this.pounceDirection.x * horizontalSpeed, Math.max(-1.2D, this.alpha.getDeltaMovement().y - 0.2D), this.pounceDirection.z * horizontalSpeed);
        }
        this.alpha.setDeltaMovement(velocity);
        this.alpha.needsSync = true;
    }

    void tickPounceLeap() {
        this.alpha.actionTicks++;
        this.alpha.lockAttackYaw();
        this.alpha.getNavigation().stop();
        this.sweepPounceContact(POUNCE_CONTACT_INFLATE);
        if (this.alpha.actionTicks > 1 && this.alpha.horizontalCollision) {
            this.finishPounce(true);
            return;
        }
        if (this.alpha.actionTicks > this.pounceDuration / 2 && this.alpha.onGround()) {
            this.finishPounce(false);
            return;
        }
        if (this.alpha.actionTicks >= this.pounceDuration + POUNCE_OVERSHOOT_TICKS) {
            this.finishPounce(false);
            return;
        }
        this.setPounceVelocity();
    }

    private void sweepPounceContact(double inflate) {
        if (!(this.alpha.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        AABB sweep = this.alpha.getBoundingBox().expandTowards(this.alpha.getDeltaMovement()).inflate(inflate);
        LivingEntity target = this.alpha.getTarget();
        List<LivingEntity> victims = this.alpha.level().getEntitiesOfClass(LivingEntity.class, sweep, entity -> entity != this.alpha
                && entity.isAlive()
                && !(entity instanceof MantisEntity)
                && !this.alpha.pounceHits.contains(entity.getUUID())
                && (entity == target || (entity instanceof Player player && !player.isCreative() && !player.isSpectator())));
        float damage = (float) this.alpha.getAttributeValue(Attributes.ATTACK_DAMAGE) * POUNCE_DAMAGE_MULTIPLIER;
        for (LivingEntity victim : victims) {
            this.alpha.pounceHits.add(victim.getUUID());
            if (victim.hurtServer(serverLevel, this.alpha.damageSources().mobAttack(this.alpha), damage)) {
                this.alpha.setLastHurtMob(victim);
                victim.knockback(AlphaMantisEntity.KNOCKBACK_STRENGTH * 1.5F, -this.pounceDirection.x, -this.pounceDirection.z, this.alpha.damageSources().mobAttack(this.alpha), damage);
            }
        }
    }

    private void finishPounce(boolean hitWall) {
        if (hitWall) {
            this.sweepPounceContact(POUNCE_WALL_CONTACT_INFLATE);
        }
        Vec3 motion = this.alpha.getDeltaMovement();
        this.alpha.setDeltaMovement(motion.x * 0.2D, Math.min(motion.y, 0.0D), motion.z * 0.2D);
        this.alpha.setNoGravity(false);
        this.alpha.pounceHits.clear();
        if (this.alpha.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this.alpha, ParticleTypes.POOF), this.alpha.getX(), this.alpha.getY() + 0.2D, this.alpha.getZ(),
                    hitWall ? 24 : 12, this.alpha.getBbWidth() * 0.4D, 0.1D, this.alpha.getBbWidth() * 0.4D, 0.04D);
        }
        if (hitWall) {
            this.alpha.playSound(SoundEvents.ANVIL_LAND, 1.0F, 0.6F);
        } else {
            this.alpha.playSound(SoundEvents.GENERIC_SMALL_FALL, 2.0F, 0.6F);
        }
        this.alpha.enterRecovery(hitWall ? POUNCE_WALL_RECOVERY_TICKS : POUNCE_RECOVERY_TICKS);
    }
}
