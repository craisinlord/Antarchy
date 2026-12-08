package com.craisinlord.antarchy.content.entity.nightmare;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class NightmarePortalAttack {
    private static final int PORTAL_UNSEEN_TICKS = 40;
    private static final double AMBUSH_MAX_RANGE_SQR = 144.0D;
    private static final int PORTAL_TOTAL_TICKS = 79;
    private static final int PORTAL_EXIT_OPEN_TICK = 34;
    private static final int PORTAL_ENTER_TICK = 20;
    private static final int PORTAL_HIDE_TICK = 55;
    private static final int PORTAL_TELEPORT_TICK = 56;
    private static final int PORTAL_REAPPEAR_TICK = 57;
    private static final int PORTAL_TRAVEL_INVULNERABLE_TICKS = PORTAL_REAPPEAR_TICK - PORTAL_HIDE_TICK;
    private static final int PORTAL_LIFETIME_TICKS = 89;
    private static final int PORTAL_SEARCH_RETRY_TICKS = 10;
    private static final double PORTAL_RANGE = 72.0D;
    private static final double PORTAL_MIN_RANGE_SQR = 81.0D;
    private static final double PORTAL_ENTRY_EXIT_MIN_RANGE_SQR = 64.0D;
    private static final double PORTAL_EXIT_OFFSET = 6.0D;
    private static final double PORTAL_EXIT_SIDE_OFFSET = 4.0D;
    private static final double PORTAL_EXIT_AIR_HEIGHT = 2.5D;
    private static final int[] PORTAL_EXIT_HEIGHT_ORDER = {0, 1, -1, 2, -2, 3, 4, -3};
    private final NightmareEntity nightmare;
    @Nullable
    private NightmarePortalEntity entryPortal;
    @Nullable
    private NightmarePortalEntity exitPortal;

    NightmarePortalAttack(NightmareEntity nightmare) {
        this.nightmare = nightmare;
    }

    boolean canStartPortalAttack(LivingEntity target) {
        if (!this.nightmare.isPhaseTwo() || this.nightmare.isCombatLocked() || this.nightmare.portalCooldown > 0 || this.nightmare.portalSearchRetryTicks > 0 || this.nightmare.isAttackBusy() || this.nightmare.roarTicks > 0) {
            return false;
        }
        if (this.nightmare.distanceToSqr(target) > PORTAL_RANGE * PORTAL_RANGE) {
            return false;
        }
        if (this.nightmare.portalAttackTicks > 0) {
            return false;
        }
        boolean seen = this.nightmare.unseenTargetTicks == 0;
        if (seen && this.nightmare.horizontalDistanceToSqr(target) < PORTAL_MIN_RANGE_SQR) {
            return false;
        }
        if (!seen && this.nightmare.unseenTargetTicks < PORTAL_UNSEEN_TICKS) {
            return false;
        }
        if (this.findPortalExitPos(target, this.getPortalEntryPosition()) == null) {
            this.nightmare.portalSearchRetryTicks = PORTAL_SEARCH_RETRY_TICKS;
            return false;
        }
        return true;
    }

    void startPortalAttack(LivingEntity target) {
        Vec3 entryPos = this.getPortalEntryPosition();
        if (!(this.nightmare.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        this.clearNightmarePortals();
        this.nightmare.portalExitPos = null;
        this.nightmare.portalAttackTicks = PORTAL_TOTAL_TICKS;
        this.nightmare.portalTravelTicks = 0;
        this.nightmare.attackAnimationTicks = 0;
        this.nightmare.attackHitApplied = false;
        this.nightmare.attackCooldown = 24;
        this.nightmare.portalCooldown = 180 + this.nightmare.getRandom().nextInt(100);
        this.nightmare.setInvisible(false);
        this.nightmare.clearActiveSpecialAnimation();
        this.nightmare.getNavigation().stop();
        this.entryPortal = NightmarePortalEntity.spawnAt(serverLevel, entryPos, this.nightmare, this.nightmare.position(), PORTAL_LIFETIME_TICKS);
    }

    private void openPortalExit(@Nullable LivingEntity target) {
        Vec3 exitPos = target != null ? this.findPortalExitPos(target, this.getPortalEntryPosition()) : null;
        if (exitPos == null || !(this.nightmare.level() instanceof ServerLevel serverLevel)) {
            this.cancelPortalAttack();
            return;
        }
        this.nightmare.portalExitPos = exitPos;
        this.exitPortal = NightmarePortalEntity.spawnAt(serverLevel, exitPos, this.nightmare, this.nightmare.position(), PORTAL_LIFETIME_TICKS - PORTAL_EXIT_OPEN_TICK);
        serverLevel.playSound(null, exitPos.x, exitPos.y, exitPos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 0.6F, 1.1F);
        if (this.entryPortal != null) {
            this.entryPortal.linkTo(this.exitPortal);
            this.exitPortal.linkTo(this.entryPortal);
        }
    }

    private void cancelPortalAttack() {
        this.nightmare.portalAttackTicks = 0;
        this.nightmare.portalTravelTicks = 0;
        this.nightmare.portalExitPos = null;
        this.nightmare.portalCooldown = Math.max(this.nightmare.portalCooldown, 40);
        if (this.entryPortal != null) {
            this.entryPortal.closeNow();
        }
        if (this.exitPortal != null) {
            this.exitPortal.closeNow();
        }
        this.entryPortal = null;
        this.exitPortal = null;
        this.nightmare.flyingToTarget = false;
        this.nightmare.clearActiveSpecialAnimation();
        this.nightmare.setInvisible(false);
    }

    void tickPortalAttack(@Nullable LivingEntity target) {
        this.nightmare.getNavigation().stop();
        this.nightmare.setDeltaMovement(this.nightmare.getDeltaMovement().scale(0.55D));
        if (target != null) {
            this.nightmare.getLookControl().setLookAt(target, NightmareEntity.HEAD_YAW_DEGREES, NightmareEntity.HEAD_PITCH_DEGREES);
            this.nightmare.faceTowardTarget(target, 12.0F);
        }
        int elapsed = PORTAL_TOTAL_TICKS - this.nightmare.portalAttackTicks;
        if (elapsed == PORTAL_ENTER_TICK) {
            this.nightmare.selectSpecialAnimation(NightmareEntity.SPECIAL_PORTAL_ENTER);
            this.nightmare.flyingToTarget = false;
            this.nightmare.setDeltaMovement(Vec3.ZERO);
            this.nightmare.hasImpulse = true;
        }
        if (elapsed == PORTAL_EXIT_OPEN_TICK) {
            this.openPortalExit(target);
            if (this.nightmare.portalAttackTicks <= 0) {
                return;
            }
        }
        if (elapsed >= PORTAL_ENTER_TICK && elapsed < PORTAL_REAPPEAR_TICK) {
            this.nightmare.flyingToTarget = false;
            this.nightmare.getMoveControl().setWantedPosition(this.nightmare.getX(), this.nightmare.getY(), this.nightmare.getZ(), 0.0D);
            this.nightmare.setDeltaMovement(Vec3.ZERO);
        }
        if (elapsed == PORTAL_HIDE_TICK) {
            this.nightmare.portalTravelTicks = Math.max(this.nightmare.portalTravelTicks, PORTAL_TRAVEL_INVULNERABLE_TICKS);
            this.nightmare.setInvisible(true);
            this.nightmare.setDeltaMovement(Vec3.ZERO);
            this.nightmare.hasImpulse = true;
        }
        if (elapsed == PORTAL_TELEPORT_TICK && this.nightmare.portalExitPos != null) {
            if (!this.nightmare.level().noCollision(this.nightmare, this.nightmare.getType().getDimensions().makeBoundingBox(this.nightmare.portalExitPos))) {
                this.cancelPortalAttack();
                return;
            }
            this.executePortalTeleport(target);
        }
        if (elapsed == PORTAL_REAPPEAR_TICK) {
            this.nightmare.setInvisible(false);
            this.nightmare.selectSpecialAnimation(NightmareEntity.SPECIAL_PORTAL_EXIT);
            if (target != null) {
                this.nightmare.faceTowardTarget(target, 180.0F);
            }
        }
        if (--this.nightmare.portalAttackTicks <= 0) {
            this.finishPortalAttack(target);
        }
    }

    private void finishPortalAttack(@Nullable LivingEntity target) {
        this.nightmare.portalAttackTicks = 0;
        this.nightmare.portalExitPos = null;
        this.entryPortal = null;
        this.exitPortal = null;
        this.nightmare.setInvisible(false);
        this.nightmare.clearActiveSpecialAnimation();
        boolean canAmbush = target != null
                && this.nightmare.distanceToSqr(target) <= AMBUSH_MAX_RANGE_SQR
                && this.nightmare.hasLineOfSight(target);
        this.nightmare.flyingToTarget = target != null && !this.nightmare.onGround() && this.nightmare.forcedGroundTicks <= 0;
        if (this.nightmare.flyingToTarget) {
            this.nightmare.landingCooldown = 0;
            this.nightmare.flightGoalTick = this.nightmare.tickCount;
            this.nightmare.takeoffCommitTicks = NightmareEntity.TAKEOFF_COMMIT_TICKS;
        }
        if (canAmbush) {
            this.nightmare.startAttack(target, true);
        }
    }

    private void executePortalTeleport(@Nullable LivingEntity target) {
        if (this.nightmare.portalExitPos == null) {
            return;
        }
        this.nightmare.level().playSound(null, this.nightmare.getX(), this.nightmare.getY(), this.nightmare.getZ(), SoundEvents.PORTAL_TRAVEL, SoundSource.HOSTILE, 0.22F, 0.96F + this.nightmare.getRandom().nextFloat() * 0.08F);
        this.nightmare.portalTravelTicks = PORTAL_TRAVEL_INVULNERABLE_TICKS;
        this.nightmare.setPortalCooldown();
        this.nightmare.setInvisible(true);
        this.nightmare.teleportTo(this.nightmare.portalExitPos.x, this.nightmare.portalExitPos.y, this.nightmare.portalExitPos.z);
        this.nightmare.level().playSound(null, this.nightmare.getX(), this.nightmare.getY(), this.nightmare.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.3F, 0.92F + this.nightmare.getRandom().nextFloat() * 0.08F);
        if (target != null) {
            this.nightmare.faceTowardTarget(target, 180.0F);
        }
        this.nightmare.setDeltaMovement(Vec3.ZERO);
        this.nightmare.hasImpulse = true;
    }

    private Vec3 getPortalEntryPosition() {
        Vec3 forward = this.nightmare.getPlaneForward(this.nightmare.getViewVector(1.0F));
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = this.nightmare.toWorld(new Vec3(0.0D, 0.0D, 1.0D));
        }
        return this.nightmare.position().add(forward.scale(1.6D));
    }

    @Nullable
    private Vec3 findPortalExitPos(LivingEntity target, Vec3 entryPos) {
        Vec3 forward = this.nightmare.getPlaneForward(target.getLookAngle());
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = this.nightmare.getPlaneForward(this.nightmare.getViewVector(1.0F));
        }
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = this.nightmare.toWorld(new Vec3(0.0D, 0.0D, 1.0D));
        }
        forward = forward.normalize();
        Vec3 right = this.nightmare.getLocalRight(forward);
        Vec3 airOffset = this.nightmare.toWorld(new Vec3(0.0D, PORTAL_EXIT_AIR_HEIGHT, 0.0D));
        Vec3[] candidates = new Vec3[] {
                target.position().subtract(forward.scale(PORTAL_EXIT_OFFSET)),
                target.position().subtract(forward.scale(PORTAL_EXIT_OFFSET)).add(airOffset),
                target.position().subtract(forward.scale(PORTAL_EXIT_OFFSET)).add(right.scale(PORTAL_EXIT_SIDE_OFFSET)),
                target.position().subtract(forward.scale(PORTAL_EXIT_OFFSET)).subtract(right.scale(PORTAL_EXIT_SIDE_OFFSET)),
                target.position().subtract(forward.scale(PORTAL_EXIT_OFFSET)).add(right.scale(PORTAL_EXIT_SIDE_OFFSET)).add(airOffset),
                target.position().subtract(forward.scale(PORTAL_EXIT_OFFSET)).subtract(right.scale(PORTAL_EXIT_SIDE_OFFSET)).add(airOffset)
        };
        for (Vec3 candidate : candidates) {
            Vec3 adjusted = this.findValidPortalPosition(candidate);
            if (adjusted != null
                    && adjusted.distanceToSqr(this.nightmare.position()) <= PORTAL_RANGE * PORTAL_RANGE
                    && adjusted.distanceToSqr(entryPos) >= PORTAL_ENTRY_EXIT_MIN_RANGE_SQR
                    && this.hasClearSightFrom(adjusted, target)) {
                return adjusted;
            }
        }
        return null;
    }

    @Nullable
    private Vec3 findValidPortalPosition(Vec3 base) {
        EntityDimensions dimensions = this.nightmare.getType().getDimensions();
        for (int yOffset : PORTAL_EXIT_HEIGHT_ORDER) {
            Vec3 candidate = base.add(this.nightmare.toWorld(new Vec3(0.0D, yOffset, 0.0D)));
            AABB box = dimensions.makeBoundingBox(candidate);
            if (this.nightmare.level().noCollision(this.nightmare, box)) {
                return candidate;
            }
        }
        return null;
    }

    private boolean hasClearSightFrom(Vec3 position, LivingEntity target) {
        Vec3 eye = position.add(this.nightmare.toWorld(new Vec3(0.0D, this.nightmare.getEyeHeight(), 0.0D)));
        return this.nightmare.level().clip(new ClipContext(eye, target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.nightmare)).getType() == HitResult.Type.MISS;
    }

    void clearNightmarePortals() {
        if (this.entryPortal != null && this.entryPortal.isAlive()) {
            this.entryPortal.discard();
        }
        if (this.exitPortal != null && this.exitPortal.isAlive()) {
            this.exitPortal.discard();
        }
        this.entryPortal = null;
        this.exitPortal = null;
    }
}
