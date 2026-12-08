package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity.AttackType;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

final class EmperorScorpionCombatGoal extends Goal {
    private static final double CHASE_SPEED = 1.15D;

    private final EmperorScorpionEntity emperor;
    private int repathCooldownTicks;
    private double repathTargetX;
    private double repathTargetY;
    private double repathTargetZ;
    private int directApproachBlockedTicks;
    private boolean pathFallback;
    private boolean pathFailed;

    EmperorScorpionCombatGoal(EmperorScorpionEntity emperor) {
        this.emperor = emperor;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.emperor.getTarget();
        return target != null && target.isAlive() && !this.emperor.isActionBlocked();
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.emperor.getTarget();
        return this.emperor.isAttackLocked()
                || (target != null && target.isAlive() && !this.emperor.isActionBlocked());
    }

    @Override
    public void start() {
        this.emperor.setAggressive(true);
        this.repathCooldownTicks = 0;
        this.directApproachBlockedTicks = 0;
        this.pathFallback = false;
        this.pathFailed = false;
    }

    @Override
    public void stop() {
        this.emperor.setAggressive(false);
        this.emperor.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.emperor.isAttackLocked() || this.emperor.isActionBlocked()) {
            return;
        }

        LivingEntity target = this.emperor.getTarget();
        if (target == null) {
            return;
        }

        double distSqr = this.emperor.distanceToSqr(target);
        boolean lineOfSight = this.emperor.hasLineOfSight(target);
        boolean strikeRange = this.emperor.isWithinStrikeRange(distSqr);
        this.updateVenomPressure(target, distSqr, strikeRange);

        if (lineOfSight && this.emperor.canFireVenom(distSqr)) {
            this.emperor.haltHorizontalMovement();
            this.emperor.beginAttack(target, AttackType.VENOM);
            return;
        }

        if (strikeRange && lineOfSight) {
            this.pathFailed = false;
            this.pathFallback = false;
            this.directApproachBlockedTicks = 0;
            this.emperor.haltHorizontalMovement();
            this.emperor.faceTarget(target, EmperorScorpionEntity.MELEE_TURN_RATE);
            if (this.emperor.attackRecoveryTicks <= 0) {
                AttackType attackType = this.emperor.selectAttack(distSqr);
                if (attackType != AttackType.NONE) {
                    this.emperor.beginAttack(target, attackType);
                }
            }
            return;
        }

        if (this.pathFallback) {
            if (this.directApproachBlockedTicks > 0) {
                this.directApproachBlockedTicks--;
            }
            if (this.directApproachBlockedTicks > 0 || (lineOfSight && !this.emperor.getNavigation().isDone())) {
                this.tryRepath(target);
                return;
            }
            this.pathFallback = false;
        }

        if (distSqr <= EmperorScorpionEntity.DIRECT_APPROACH_RANGE * EmperorScorpionEntity.DIRECT_APPROACH_RANGE && lineOfSight) {
            if (this.emperor.horizontalCollision) {
                this.pathFallback = true;
                this.directApproachBlockedTicks = EmperorScorpionEntity.DIRECT_APPROACH_BLOCKED_TICKS;
                this.repathCooldownTicks = 0;
                this.tryRepath(target);
                return;
            }
            this.pathFailed = false;
            this.emperor.getNavigation().stop();
            this.approachDirectly(target);
            return;
        }

        this.tryRepath(target);
    }

    private void updateVenomPressure(LivingEntity target, double distSqr, boolean strikeRange) {
        GravityDirection direction = GravityApi.getGravityDirection(this.emperor);
        double localDeltaY = GravityRotationUtil.vecWorldToPlayer(target.position().subtract(this.emperor.position()), direction).y;
        boolean elevated = Math.abs(localDeltaY) > EmperorScorpionEntity.VENOM_ELEVATION_THRESHOLD && distSqr > EmperorScorpionEntity.CLAW_REACH * EmperorScorpionEntity.CLAW_REACH;
        boolean unreachable = !strikeRange && (elevated || this.pathFailed || this.pathFallback);
        this.emperor.venomPressureTicks = unreachable
                ? Math.min(EmperorScorpionEntity.VENOM_PRESSURE_MAX_TICKS, this.emperor.venomPressureTicks + 1)
                : Math.max(0, this.emperor.venomPressureTicks - 2);
    }

    private void approachDirectly(LivingEntity target) {
        GravityDirection direction = GravityApi.getGravityDirection(this.emperor);
        Vec3 localDelta = GravityRotationUtil.vecWorldToPlayer(target.position().subtract(this.emperor.position()), direction);
        double dx = localDelta.x;
        double dz = localDelta.z;
        if (dx * dx + dz * dz < 1.0E-4D) {
            return;
        }
        float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float currentYaw = this.emperor.getYRot();
        float newYaw = this.emperor.approachYaw(currentYaw, targetYaw, EmperorScorpionEntity.DIRECT_APPROACH_TURN_RATE);
        this.emperor.setYRot(newYaw);
        this.emperor.setYHeadRot(newYaw);
        this.emperor.yBodyRot = newYaw;
        this.emperor.yBodyRotO = newYaw;

        Vec3 currentMotion = GravityRotationUtil.vecWorldToPlayer(this.emperor.getDeltaMovement(), direction);
        float headingError = Math.abs(Mth.wrapDegrees(targetYaw - currentYaw));
        if (headingError <= EmperorScorpionEntity.DIRECT_APPROACH_ALIGN_THRESHOLD) {
            double speed = this.emperor.getAttributeValue(Attributes.MOVEMENT_SPEED) * CHASE_SPEED * EmperorScorpionEntity.DIRECT_APPROACH_SPEED_SCALE;
            Vec3 forward = Vec3.directionFromRotation(0.0F, newYaw).scale(speed);
            Vec3 worldForward = GravityRotationUtil.vecPlayerToWorld(forward.x, currentMotion.y, forward.z, direction);
            this.emperor.setDeltaMovement(worldForward);
        } else {
            this.emperor.setDeltaMovement(GravityRotationUtil.vecPlayerToWorld(0.0D, currentMotion.y, 0.0D, direction));
        }
    }

    private void tryRepath(LivingEntity target) {
        if (--this.repathCooldownTicks > 0
                && target.distanceToSqr(this.repathTargetX, this.repathTargetY, this.repathTargetZ) < 1.0D) {
            return;
        }
        this.repathTargetX = target.getX();
        this.repathTargetY = target.getY();
        this.repathTargetZ = target.getZ();
        this.repathCooldownTicks = 4 + this.emperor.getRandom().nextInt(7);
        boolean started = this.emperor.getNavigation().moveTo(target, CHASE_SPEED);
        if (!started) {
            this.repathCooldownTicks += 15;
        }
        Path path = this.emperor.getNavigation().getPath();
        this.pathFailed = !started || path == null || !path.canReach();
    }
}
