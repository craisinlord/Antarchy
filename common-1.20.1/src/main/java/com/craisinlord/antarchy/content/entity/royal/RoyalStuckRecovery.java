package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class RoyalStuckRecovery {
    private static final int STUCK_SAMPLE_TICKS = 40;
    private static final double STUCK_MIN_PROGRESS_SQR = 1.0D;
    private static final double STUCK_MIN_WANTED_DISTANCE_SQR = 36.0D;
    private static final int STUCK_TAKEOFF_STRIKES = 2;
    private static final int STUCK_TELEPORT_STRIKES = 4;
    private static final int STUCK_TELEPORT_COOLDOWN_TICKS = 600;
    private static final int STUCK_TELEPORT_ATTEMPTS = 16;
    private static final int REPRISAL_RECENT_HIT_TICKS = 200;
    private static final int REPRISAL_PRESSURE_TICKS = 60;
    private static final int REPRISAL_TELEGRAPH_TICKS = 40;
    private static final int REPRISAL_COOLDOWN_TICKS = 300;
    private static final int REPRISAL_RETRY_TICKS = 40;
    private final RoyalBossEntity boss;
    private int royalTeleportCooldownTicks;
    private int royalReprisalPressureTicks;
    private int royalReprisalTelegraphTicks;

    RoyalStuckRecovery(RoyalBossEntity boss) {
        this.boss = boss;
    }

    void tickRoyalDistantReprisal(LivingEntity target) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        boolean distantAttacker = target instanceof Player
                && this.boss.retaliationHitWasDistant
                && target.distanceToSqr(this.boss) > RoyalBossEntity.REPRISAL_TRIGGER_DISTANCE * RoyalBossEntity.REPRISAL_TRIGGER_DISTANCE
                && this.boss.ticksSinceRetaliationHit(target) <= REPRISAL_RECENT_HIT_TICKS;
        if (this.royalReprisalTelegraphTicks <= 0) {
            this.royalReprisalPressureTicks = distantAttacker ? this.royalReprisalPressureTicks + 1 : 0;
            if (this.royalReprisalPressureTicks >= REPRISAL_PRESSURE_TICKS
                    && this.royalTeleportCooldownTicks <= 0
                    && this.boss.canRoyalReprisalTeleport(target)) {
                this.royalReprisalPressureTicks = 0;
                this.royalReprisalTelegraphTicks = REPRISAL_TELEGRAPH_TICKS;
                level.playSound(null, target.getX(), target.getY(), target.getZ(),
                        this.boss.royalBeamStartSound(), SoundSource.HOSTILE, 2.0F, 0.6F);
                level.playSound(null, this.boss.getX(), this.boss.getY(), this.boss.getZ(),
                        this.boss.royalBeamStartSound(), SoundSource.HOSTILE, 3.0F, 0.6F);
            }
            return;
        }
        if (this.royalReprisalTelegraphTicks % 4 == 0) {
            double radius = 2.0D + this.royalReprisalTelegraphTicks * 0.1D;
            double angle = this.royalReprisalTelegraphTicks * 0.8D;
            level.sendParticles(this.boss.royalParticle(ParticleTypes.REVERSE_PORTAL),
                    target.getX() + Math.cos(angle) * radius, target.getY() + 1.0D, target.getZ() + Math.sin(angle) * radius,
                    12, 0.2D, 0.8D, 0.2D, 0.02D);
            level.sendParticles(this.boss.royalParticle(ParticleTypes.REVERSE_PORTAL),
                    target.getX() - Math.cos(angle) * radius, target.getY() + 1.0D, target.getZ() - Math.sin(angle) * radius,
                    12, 0.2D, 0.8D, 0.2D, 0.02D);
            this.sendRoyalRelocationBurst(level);
        }
        if (--this.royalReprisalTelegraphTicks > 0) {
            return;
        }
        if (!distantAttacker) {
            return;
        }
        if (this.boss.isFiringRoyalBeam() || !this.boss.canRoyalReprisalTeleport(target)) {
            this.royalTeleportCooldownTicks = Math.max(this.royalTeleportCooldownTicks, REPRISAL_RETRY_TICKS);
            return;
        }
        if (this.tryRoyalRecoveryTeleport(target)) {
            this.boss.onRoyalReprisalTeleport();
            this.royalTeleportCooldownTicks = REPRISAL_COOLDOWN_TICKS;
        } else {
            this.royalTeleportCooldownTicks = Math.max(this.royalTeleportCooldownTicks, REPRISAL_RETRY_TICKS);
        }
    }

    void tickRoyalStuckRecovery(LivingEntity target) {
        if (this.royalTeleportCooldownTicks > 0) {
            this.royalTeleportCooldownTicks--;
        }
        MoveControl control = this.boss.getMoveControl();
        boolean requested = (long) this.boss.tickCount - (long) this.boss.royalLastMoveRequestTick <= 2L
                && this.boss.distanceToSqr(control.getWantedX(), control.getWantedY(), control.getWantedZ())
                > STUCK_MIN_WANTED_DISTANCE_SQR;
        if (!requested) {
            this.boss.royalStuckSamplePosition = null;
            this.boss.royalStuckSampleTicks = 0;
            this.boss.royalStuckStrikes = 0;
            return;
        }
        if (this.boss.royalStuckSamplePosition == null) {
            this.boss.royalStuckSamplePosition = this.boss.position();
            this.boss.royalStuckSampleTicks = 0;
            return;
        }
        if (++this.boss.royalStuckSampleTicks < STUCK_SAMPLE_TICKS) {
            return;
        }
        boolean progressed = this.boss.position().distanceToSqr(this.boss.royalStuckSamplePosition) >= STUCK_MIN_PROGRESS_SQR;
        this.boss.royalStuckSamplePosition = this.boss.position();
        this.boss.royalStuckSampleTicks = 0;
        if (progressed) {
            this.boss.royalStuckStrikes = 0;
            return;
        }
        this.boss.royalStuckStrikes++;
        this.onRoyalMovementObstructed(target);
    }

    private void onRoyalMovementObstructed(LivingEntity target) {
        if (!this.boss.isGlimmerEcho() && this.boss.level() instanceof ServerLevel serverLevel) {
            this.clearRoyalPathTowardWanted(serverLevel);
        }
        if (this.boss.royalStuckStrikes >= STUCK_TAKEOFF_STRIKES) {
            this.boss.onRoyalStuck(target);
            if (this.boss.isFlyingBoss()) {
                this.boss.addGravityAwareImpulse(this.boss, GravityRotationUtil.vecPlayerToWorld(
                        0.0D, 0.6D, 0.0D, GravityApi.getGravityDirection(this.boss)));
                this.boss.hasImpulse = true;
            }
        }
        if (this.boss.royalStuckStrikes >= STUCK_TELEPORT_STRIKES && this.royalTeleportCooldownTicks <= 0
                && this.tryRoyalRecoveryTeleport(target)) {
            this.boss.royalStuckStrikes = 0;
            this.boss.royalStuckSamplePosition = null;
            this.royalTeleportCooldownTicks = STUCK_TELEPORT_COOLDOWN_TICKS;
        }
    }

    private void clearRoyalPathTowardWanted(ServerLevel level) {
        MoveControl control = this.boss.getMoveControl();
        Vec3 toWanted = new Vec3(control.getWantedX() - this.boss.getX(), control.getWantedY() - this.boss.getY(),
                control.getWantedZ() - this.boss.getZ());
        Vec3 horizontal = toWanted.multiply(1.0D, 0.0D, 1.0D);
        Vec3 direction;
        if (horizontal.lengthSqr() > 1.0E-4D) {
            direction = horizontal.normalize();
        } else {
            double yaw = this.boss.yBodyRot * Mth.DEG_TO_RAD;
            direction = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        }
        Vec3 side = new Vec3(-direction.z, 0.0D, direction.x);
        var gravity = GravityApi.getGravityDirection(this.boss);
        double reach = this.boss.getBbWidth() * 0.5D + 1.0D;
        double[] heights = {1.5D, this.boss.getBbHeight() * 0.4D, this.boss.getBbHeight() * 0.75D};
        double[] laterals = {-this.boss.getBbWidth() * 0.3D, 0.0D, this.boss.getBbWidth() * 0.3D};
        for (double height : heights) {
            for (double lateral : laterals) {
                Vec3 center = this.boss.position().add(direction.scale(reach)).add(side.scale(lateral))
                        .add(GravityRotationUtil.vecPlayerToWorld(0.0D, height, 0.0D, gravity));
                RoyalBlockDestruction.destroySphere(level, this.boss, center, RoyalBossEntity.OBSTRUCTION_CLEAR_RADIUS,
                        RoyalBossEntity.OBSTRUCTION_CLEAR_MAX_BLOCKS, RoyalBossEntity.OBSTRUCTION_CLEAR_MAX_RESISTANCE, RoyalBossEntity.OBSTRUCTION_CLEAR_DROP_CHANCE);
            }
        }
        if (toWanted.y > 3.0D) {
            RoyalBlockDestruction.destroySphere(level, this.boss,
                    this.boss.position().add(GravityRotationUtil.vecPlayerToWorld(0.0D, this.boss.getBbHeight() + 1.0D, 0.0D, gravity)),
                    RoyalBossEntity.OBSTRUCTION_CLEAR_RADIUS, RoyalBossEntity.OBSTRUCTION_CLEAR_MAX_BLOCKS, RoyalBossEntity.OBSTRUCTION_CLEAR_MAX_RESISTANCE,
                    RoyalBossEntity.OBSTRUCTION_CLEAR_DROP_CHANCE);
        }
    }

    private boolean tryRoyalRecoveryTeleport(LivingEntity target) {
        if (!(this.boss.level() instanceof ServerLevel level) || !this.boss.allowsRoyalTeleport()) {
            return false;
        }
        boolean inverted = GravityApi.isGravityInverted(this.boss);
        for (int attempt = 0; attempt < STUCK_TELEPORT_ATTEMPTS; attempt++) {
            double angle = this.boss.getRandom().nextDouble() * Mth.TWO_PI;
            double radius = 22.0D + this.boss.getRandom().nextDouble() * 14.0D;
            double x = target.getX() + Math.cos(angle) * radius;
            double z = target.getZ() + Math.sin(angle) * radius;
            if (!this.boss.isRoyalTeleportDestinationValid(x, z)) {
                continue;
            }
            double y = inverted
                    ? target.getY() + target.getBbHeight() - this.boss.getBbHeight()
                    : this.boss.groundYBelow(x, z, target.getY() + 1.0D)
                    + (this.boss.isRoyalFlying() ? RoyalBossEntity.FLYING_PREFERRED_HOVER : 0.1D);
            AABB box = this.boss.getBoundingBox().move(x - this.boss.getX(), y - this.boss.getY(), z - this.boss.getZ());
            if (!this.boss.royalBoxClear(box) || level.containsAnyLiquid(box)) {
                continue;
            }
            this.sendRoyalRelocationBurst(level);
            this.boss.getNavigation().stop();
            this.boss.teleportTo(x, y, z);
            this.boss.setDeltaMovement(Vec3.ZERO);
            this.sendRoyalRelocationBurst(level);
            level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 3.0F, 0.55F);
            return true;
        }
        return false;
    }

    private void sendRoyalRelocationBurst(ServerLevel level) {
        level.sendParticles(this.boss.royalParticle(ParticleTypes.REVERSE_PORTAL),
                this.boss.getX(), this.boss.getY() + this.boss.getBbHeight() * 0.5D, this.boss.getZ(),
                80, this.boss.getBbWidth() * 0.3D, this.boss.getBbHeight() * 0.3D, this.boss.getBbWidth() * 0.3D, 0.2D);
    }
}
