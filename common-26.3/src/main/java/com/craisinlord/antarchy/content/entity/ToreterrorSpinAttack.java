package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ToreterrorSpinAttack {
    private static final int SPIN_LOOP_MIN_TICKS = 200;
    private static final int SPIN_LOOP_MAX_TICKS = 300;
    private static final int SPIN_END_TOTAL_TICKS = 10;
    private static final int SPIN_HIT_INTERVAL = 5;
    private static final int SPIN_STUCK_FAIL_LIMIT = 10;
    private static final int SPIN_RECOVERY_TICKS = 28;
    private static final double SPIN_LEASH_RANGE_SQR = 400.0D;
    private static final double SPIN_RADIUS = 2.5D;
    private static final double SPIN_MOVE_SPEED = 0.65D;
    private final ToreterrorEntity toreterror;
    private int spinLoopTotalTicks;
    private Vec3 spinDirection = Vec3.ZERO;
    private int spinStrafeSign = 1;
    private int spinStuckTicks;
    private Vec3 spinProgressAnchor = Vec3.ZERO;
    private int spinProgressTicks;

    ToreterrorSpinAttack(ToreterrorEntity toreterror) {
        this.toreterror = toreterror;
    }

    void tickSpinSequence() {
        this.toreterror.getNavigation().stop();
        if (this.toreterror.spinStartTicks > 0) {
            this.tickSpinStart();
            return;
        }
        if (this.toreterror.spinLoopTicks > 0) {
            this.tickSpinLoop();
            return;
        }
        this.tickSpinEnd();
    }

    private void tickSpinStart() {
        this.toreterror.setAnimationState(ToreterrorEntity.ANIM_SPIN_START);
        this.toreterror.setDeltaMovement(this.toreterror.getDeltaMovement().scale(0.75D));
        LivingEntity target = this.toreterror.getTarget();
        if (target != null) {
            Vec3 towardTarget = this.toreterror.horizontalDirectionTo(target.position());
            if (towardTarget.lengthSqr() > 1.0E-4D) {
                this.spinDirection = towardTarget;
                this.lookInDirection(towardTarget);
            }
        }
        this.toreterror.spinStartTicks--;
    }

    private void tickSpinLoop() {
        this.toreterror.setAnimationState(ToreterrorEntity.ANIM_SPIN_LOOP);
        LivingEntity target = this.toreterror.getTarget();
        if (target == null || !target.isAlive()) {
            this.beginSpinEnd();
            return;
        }

        this.updateSpinDirection(target);
        if (!this.moveDuringSpin(target)) {
            this.spinStuckTicks++;
            if (this.spinStuckTicks >= SPIN_STUCK_FAIL_LIMIT) {
                this.beginSpinEnd();
                return;
            }
        } else {
            this.spinStuckTicks = 0;
        }

        this.spinProgressTicks++;
        if (this.spinProgressTicks >= 20) {
            if (this.toreterror.position().distanceToSqr(this.spinProgressAnchor) < 4.0D) {
                this.beginSpinEnd();
                return;
            }
            this.spinProgressAnchor = this.toreterror.position();
            this.spinProgressTicks = 0;
        }

        int elapsed = this.spinLoopTotalTicks - this.toreterror.spinLoopTicks;
        if (elapsed % SPIN_HIT_INTERVAL == 0) {
            this.applySpinDamage();
        }

        this.lookInDirection(this.spinDirection);
        this.toreterror.spinLoopTicks--;
        if (this.toreterror.spinLoopTicks <= 0) {
            this.beginSpinEnd();
        }
    }

    private void tickSpinEnd() {
        this.toreterror.setAnimationState(ToreterrorEntity.ANIM_SPIN_END);
        this.toreterror.setDeltaMovement(this.toreterror.getDeltaMovement().multiply(0.7D, 1.0D, 0.7D));
        this.toreterror.spinEndTicks--;
        if (this.toreterror.spinEndTicks <= 0) {
            this.stopSpinSequence();
            this.toreterror.spinCooldown = this.toreterror.scaledCooldown(340 + this.toreterror.getRandom().nextInt(80));
            this.toreterror.spinHitCooldowns.clear();
            this.toreterror.beginRecovery(SPIN_RECOVERY_TICKS);
        }
    }

    private void updateSpinDirection(LivingEntity target) {
        Vec3 towardTarget = this.toreterror.horizontalDirectionTo(target.position());
        if (towardTarget.lengthSqr() <= 1.0E-4D) {
            return;
        }
        if (this.toreterror.distanceToSqr(target) > SPIN_LEASH_RANGE_SQR) {
            this.spinDirection = towardTarget;
            return;
        }
        Vec3 forward = this.spinDirection.lengthSqr() > 1.0E-4D ? this.spinDirection.normalize() : towardTarget;
        Vec3 combined = forward.scale(0.99D).add(towardTarget.scale(0.01D));
        this.spinDirection = combined.lengthSqr() > 1.0E-4D ? combined.normalize() : towardTarget;
    }

    private boolean moveDuringSpin(LivingEntity target) {
        Vec3 direction = this.spinDirection.lengthSqr() > 1.0E-4D ? this.spinDirection.normalize() : Vec3.ZERO;
        if (direction == Vec3.ZERO) {
            return false;
        }

        if (this.trySpinMoves(direction, false)) {
            return true;
        }

        this.playSpinRicochetSound();
        return this.trySpinRicochetTowardTarget(target, direction);
    }

    private void playSpinRicochetSound() {
        if (this.toreterror.spinRicochetCooldown > 0) {
            return;
        }
        this.toreterror.spinRicochetCooldown = 6;
        this.toreterror.playSound(AntarchySoundEvents.TORETERROR_RICOCHET.get(), 1.0F, 0.95F + this.toreterror.getRandom().nextFloat() * 0.1F);
    }

    private boolean trySpinRicochetTowardTarget(LivingEntity target, Vec3 fallbackDirection) {
        this.spinStrafeSign *= -1;
        Vec3 towardTarget = this.toreterror.horizontalDirectionTo(target.position());
        if (towardTarget.lengthSqr() <= 1.0E-4D) {
            towardTarget = fallbackDirection;
        }

        if (this.trySpinMoves(towardTarget, true)) {
            this.spinDirection = towardTarget.normalize();
            return true;
        }

        Vec3 slightRight = rotateHorizontal(towardTarget, 18.0D);
        if (this.trySpinMoves(slightRight, true)) {
            this.spinDirection = towardTarget.normalize();
            return true;
        }

        Vec3 slightLeft = rotateHorizontal(towardTarget, -18.0D);
        if (this.trySpinMoves(slightLeft, true)) {
            this.spinDirection = towardTarget.normalize();
            return true;
        }

        return false;
    }

    private boolean trySpinMoves(Vec3 baseDirection, boolean bounced) {
        Vec3[] attempts = new Vec3[]{
                baseDirection,
                rotateHorizontal(baseDirection, 28.0D * this.spinStrafeSign),
                rotateHorizontal(baseDirection, -28.0D * this.spinStrafeSign),
                rotateHorizontal(baseDirection, 52.0D * this.spinStrafeSign),
                rotateHorizontal(baseDirection, -52.0D * this.spinStrafeSign)
        };
        for (Vec3 attempt : attempts) {
            if (this.trySpinMove(attempt, 0.0D, 0.0D) || this.trySpinMove(attempt, 1.0D, 0.42D) || this.trySpinMove(attempt, -1.0D, -0.28D)) {
                this.spinDirection = attempt.normalize();
                if (bounced) {
                    this.spinStrafeSign *= -1;
                }
                return true;
            }
        }
        return false;
    }

    private boolean trySpinMove(Vec3 direction, double yOffset, double verticalVelocity) {
        Vec3 horizontalMove = new Vec3(direction.x * SPIN_MOVE_SPEED, 0.0D, direction.z * SPIN_MOVE_SPEED);
        AABB movedBox = this.toreterror.getBoundingBox().move(horizontalMove.x, yOffset, horizontalMove.z);
        if (!this.toreterror.level().noCollision(this.toreterror, movedBox)) {
            return false;
        }
        if (!this.hasSpinSupport(movedBox)) {
            return false;
        }

        this.toreterror.setDeltaMovement(horizontalMove.x, verticalVelocity, horizontalMove.z);
        this.toreterror.needsSync = true;
        return true;
    }

    private boolean hasSpinSupport(AABB box) {
        double probeY = box.minY - 0.2D;
        double[][] probes = new double[][]{
                {box.getCenter().x, box.getCenter().z},
                {box.minX + 0.25D, box.minZ + 0.25D},
                {box.minX + 0.25D, box.maxZ - 0.25D},
                {box.maxX - 0.25D, box.minZ + 0.25D},
                {box.maxX - 0.25D, box.maxZ - 0.25D}
        };

        for (double[] probe : probes) {
            BlockPos supportPos = BlockPos.containing(probe[0], probeY, probe[1]);
            if (this.toreterror.level().loadedAndEntityCanStandOnFace(supportPos, this.toreterror, Direction.UP)) {
                return true;
            }
            BlockPos lowerSupportPos = supportPos.below();
            if (this.toreterror.level().loadedAndEntityCanStandOnFace(lowerSupportPos, this.toreterror, Direction.UP)) {
                return true;
            }
        }
        return false;
    }

    private void lookInDirection(Vec3 direction) {
        this.toreterror.turnToward(direction, 30.0F);
    }

    private static Vec3 rotateHorizontal(Vec3 direction, double degrees) {
        if (direction.lengthSqr() <= 1.0E-4D) {
            return Vec3.ZERO;
        }
        double radians = Math.toRadians(degrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        double x = direction.x * cos - direction.z * sin;
        double z = direction.x * sin + direction.z * cos;
        return new Vec3(x, 0.0D, z).normalize();
    }

    private void beginSpinEnd() {
        this.toreterror.spinStartTicks = 0;
        this.toreterror.spinLoopTicks = 0;
        if (this.toreterror.spinEndTicks <= 0) {
            this.toreterror.spinEndTicks = SPIN_END_TOTAL_TICKS;
        }
    }

    void stopSpinSequence() {
        this.toreterror.spinStartTicks = 0;
        this.toreterror.spinLoopTicks = 0;
        this.toreterror.spinEndTicks = 0;
        this.spinLoopTotalTicks = 0;
        this.spinDirection = Vec3.ZERO;
        this.spinStrafeSign = 1;
        this.spinStuckTicks = 0;
        this.spinProgressAnchor = Vec3.ZERO;
        this.spinProgressTicks = 0;
    }

    void startSpinSequence(LivingEntity target) {
        this.toreterror.spinStartTicks = ToreterrorEntity.SPIN_START_TOTAL_TICKS;
        this.spinLoopTotalTicks = SPIN_LOOP_MIN_TICKS + this.toreterror.getRandom().nextInt(SPIN_LOOP_MAX_TICKS - SPIN_LOOP_MIN_TICKS + 1);
        this.toreterror.spinLoopTicks = this.spinLoopTotalTicks;
        this.toreterror.spinEndTicks = 0;
        this.spinStuckTicks = 0;
        this.spinProgressAnchor = this.toreterror.position();
        this.spinProgressTicks = 0;
        this.spinStrafeSign = this.toreterror.getRandom().nextBoolean() ? 1 : -1;
        this.toreterror.spinHitCooldowns.clear();
        this.spinDirection = target == null ? Vec3.ZERO : this.toreterror.horizontalDirectionTo(target.position());
        this.toreterror.playSound(AntarchySoundEvents.TORETERROR_SPIN.get(), 0.66F, 0.95F + this.toreterror.getRandom().nextFloat() * 0.1F);
    }

    private void applySpinDamage() {
        if (!(this.toreterror.level() instanceof ServerLevel)) {
            return;
        }
        AABB spinArea = this.toreterror.getBoundingBox().inflate(SPIN_RADIUS, SPIN_RADIUS, SPIN_RADIUS);
        List<LivingEntity> victims = this.toreterror.level().getEntitiesOfClass(LivingEntity.class, spinArea, this.toreterror::canTargetEntity);
        float damage = (float) AntarchySettings.toreterrorSpinDamage() * this.toreterror.glimmerEchoDamageMultiplier();
        double knockback = AntarchySettings.toreterrorSpinKnockback();
        for (LivingEntity victim : victims) {
            UUID id = victim.getUUID();
            if (this.toreterror.spinHitCooldowns.getOrDefault(id, 0) > 0 || !this.toreterror.hasLineOfSight(victim)) {
                continue;
            }
            if (victim.hurtServer((ServerLevel) this.toreterror.level(), AntarchyDamageSources.toreterrorSpin((ServerLevel) this.toreterror.level(), this.toreterror), damage)) {
                this.toreterror.spinHitCooldowns.put(id, 20);
                Vec3 knockDir = victim.position().subtract(this.toreterror.position()).normalize();
                victim.push(knockDir.x * knockback, 0.35D, knockDir.z * knockback);
                victim.syncVelocity = true;
            }
        }
    }
}
