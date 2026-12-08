package com.craisinlord.antarchy.content.entity.flying_squirrel;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class SquirrelShoulderRide {
    private static final int SHOULDER_CLIMB_TICKS = 20;
    private static final int SHOULDER_SNEAK_GRACE_TICKS = 10;
    private static final int SHOULDER_INTERACT_COOLDOWN_TICKS = 8;
    private static final double SHOULDER_X_OFFSET = 0.0D;
    private static final double SHOULDER_FORWARD_OFFSET = 0.0475D;
    private static final double SHOULDER_HEAD_Y_OFFSET = 0.26D;
    private final FlyingSquirrelEntity squirrel;

    SquirrelShoulderRide(FlyingSquirrelEntity squirrel) {
        this.squirrel = squirrel;
    }

    void startShoulderMountSequence(Player player) {
        if (player.isSpectator()) {
            return;
        }
        this.squirrel.shoulderPlayerId = player.getUUID();
        this.squirrel.shoulderClimbStartPos = this.squirrel.position();
        this.squirrel.climbingToShoulderTicks = SHOULDER_CLIMB_TICKS;
        this.squirrel.shoulderSneakGraceTicks = SHOULDER_SNEAK_GRACE_TICKS;
        this.squirrel.setOrderedToSit(false);
        this.squirrel.setClimbingTrunk(false);
        this.squirrel.stopGliding("start_shoulder_mount");
        this.squirrel.setNoGravity(true);
        this.squirrel.cancelTravel();
        this.squirrel.setTarget(null);
        this.squirrel.stopRiding();
    }

    void dismountShoulder() {
        Player shoulderPlayer = this.squirrel.getShoulderPlayer();
        if (shoulderPlayer != null) {
            Vec3 dismountPos = shoulderPlayer.position().add(0.0D, 0.1D, 0.0D);
            this.squirrel.setPos(dismountPos.x, dismountPos.y, dismountPos.z);
        }
        this.clearShoulderMountState();
        this.squirrel.setNoGravity(false);
        this.squirrel.wanderCooldown = 20 + this.squirrel.getRandom().nextInt(30);
    }

    private void clearShoulderMountState() {
        this.squirrel.getEntityData().set(FlyingSquirrelEntity.SHOULDER_PLAYER_DATA, Optional.empty());
        this.squirrel.shoulderPlayerId = null;
        this.squirrel.shoulderClimbStartPos = null;
        this.squirrel.climbingToShoulderTicks = 0;
        this.squirrel.shoulderSneakGraceTicks = 0;
        this.squirrel.shoulderInteractCooldownTicks = SHOULDER_INTERACT_COOLDOWN_TICKS;
        this.squirrel.setClimbingTrunk(false);
    }

    void glideOffShoulder() {
        Player player = this.squirrel.getShoulderPlayer();
        if (player == null) {
            this.dismountShoulder();
            return;
        }

        Vec3 launchPos = this.getShoulderRidePos(player);
        this.clearShoulderMountState();
        this.squirrel.setPos(launchPos.x, launchPos.y, launchPos.z);
        this.squirrel.fallDistance = 0.0F;

        BlockPos glideTarget = this.squirrel.glideTargets.findFallGlideTarget();
        if (glideTarget == null) {
            glideTarget = this.squirrel.glideTargets.findBestGlideTarget();
        }
        if (glideTarget == null) {
            glideTarget = this.squirrel.glideTargets.findForcedFallLanding();
        }

        if (glideTarget != null) {
            this.squirrel.startGliding(glideTarget, "shoulder_dismount_glide");
            return;
        }

        this.squirrel.setNoGravity(false);
        this.squirrel.wanderCooldown = 20 + this.squirrel.getRandom().nextInt(30);
    }

    void tickClimbingToShoulder(Player player) {
        if (this.squirrel.shoulderClimbStartPos == null) {
            this.squirrel.shoulderClimbStartPos = this.squirrel.position();
        }

        this.squirrel.cancelTravel();
        this.squirrel.setTarget(null);
        this.squirrel.setClimbingTrunk(true);
        this.squirrel.setDeltaMovement(Vec3.ZERO);
        this.squirrel.fallDistance = 0.0F;

        int ticksRemaining = this.squirrel.climbingToShoulderTicks - 1;
        double progress = 1.0D - (double)Math.max(ticksRemaining, 0) / (double)SHOULDER_CLIMB_TICKS;
        Vec3 midClimbPos = this.getShoulderClimbMidpoint(player);
        Vec3 targetPos = this.getShoulderRidePos(player);
        Vec3 nextPos;
        if (progress < 0.65D) {
            nextPos = this.squirrel.shoulderClimbStartPos.lerp(midClimbPos, progress / 0.65D);
        } else {
            nextPos = midClimbPos.lerp(targetPos, (progress - 0.65D) / 0.35D);
        }
        this.squirrel.setPos(nextPos.x, nextPos.y, nextPos.z);
        float climbYaw = player.getYHeadRot() + 180.0F;
        this.squirrel.setYRot(climbYaw);
        this.squirrel.setXRot(player.getXRot());
        this.squirrel.yBodyRot = climbYaw;
        this.squirrel.yHeadRot = climbYaw;
        this.squirrel.climbingToShoulderTicks = ticksRemaining;

        if (this.squirrel.climbingToShoulderTicks <= 0) {
            this.finishShoulderMount(player);
        }
    }

    private void finishShoulderMount(Player player) {
        this.squirrel.climbingToShoulderTicks = 0;
        this.squirrel.shoulderClimbStartPos = null;
        this.squirrel.shoulderPlayerId = null;
        this.squirrel.shoulderSneakGraceTicks = SHOULDER_SNEAK_GRACE_TICKS;
        this.squirrel.setClimbingTrunk(false);
        this.squirrel.getEntityData().set(FlyingSquirrelEntity.SHOULDER_PLAYER_DATA, Optional.of(EntityReference.<LivingEntity>of(player.getUUID())));
        this.squirrel.setDeltaMovement(Vec3.ZERO);
        this.squirrel.fallDistance = 0.0F;
    }

    Vec3 getShoulderRidePos(Player player) {
        float headYaw = player.getYHeadRot();
        Vec3 horizontalForward = Vec3.directionFromRotation(0.0F, headYaw).normalize();
        Vec3 headForward = Vec3.directionFromRotation(player.getXRot(), headYaw).normalize();
        Vec3 shoulderSide = new Vec3(-horizontalForward.z, 0.0D, horizontalForward.x).normalize();
        Vec3 headUp = shoulderSide.cross(headForward).normalize();
        Vec3 headBase = player.position().add(0.0D, player.getEyeHeight(), 0.0D);

        return headBase
                .add(shoulderSide.scale(SHOULDER_X_OFFSET))
                .add(headForward.scale(SHOULDER_FORWARD_OFFSET))
                .add(headUp.scale(SHOULDER_HEAD_Y_OFFSET));
    }

    private Vec3 getShoulderClimbMidpoint(Player player) {
        float headYaw = player.getYHeadRot();
        Vec3 forward = Vec3.directionFromRotation(0.0F, headYaw).normalize();
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x).normalize();
        Vec3 front = forward.scale(0.08D);
        Vec3 lateral = side.scale(SHOULDER_X_OFFSET);
        return player.position()
                .add(front)
                .add(lateral)
                .add(0.0D, player.getBbHeight() * 0.32D, 0.0D);
    }
}
