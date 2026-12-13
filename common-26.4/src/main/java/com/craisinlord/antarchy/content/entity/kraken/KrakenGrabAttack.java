package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KrakenGrabAttack {
    private static final int GRAB_LOCK_ELAPSED = 8;
    private static final int GRAB_CAPTURE_ELAPSED = 12;
    private static final int GRAB_RELEASE_ELAPSED = 43;
    private static final double GRAB_CAPTURE_RADIUS = 3.0D;
    private static final double GRAB_CAPTURE_HEIGHT = 4.0D;
    private static final double GRAB_MAX_PULL_SPEED = 1.2D;
    private static final double GRAB_CORRECTION_DISTANCE_SQR = 64.0D;
    private static final int GRAB_COOLDOWN_TICKS = 100;
    private static final Vec3 GRAB_ANCHOR_LOCAL = new Vec3(22.0D / 16.0D, 223.5D / 16.0D, -12.5D / 16.0D);
    private final KrakenEntity kraken;

    KrakenGrabAttack(KrakenEntity kraken) {
        this.kraken = kraken;
    }

    void tickGrabAttack(LivingEntity target) {
        int elapsed = KrakenEntity.GRAB_TOTAL_TICKS - this.kraken.actionTicks;
        if (elapsed == GRAB_LOCK_ELAPSED) {
            this.kraken.yawLocked = true;
        }
        if (elapsed < GRAB_CAPTURE_ELAPSED && elapsed % 3 == 0) {
            this.sendGrabTelegraph();
        }
        if (elapsed == GRAB_CAPTURE_ELAPSED) {
            this.tryCaptureGrab(target);
        }

        LivingEntity grabbedTarget = this.getGrabbedTarget();
        if (grabbedTarget != null) {
            if (!this.canHoldGrabbedTarget(grabbedTarget)) {
                this.releaseGrab(false);
            } else if (elapsed >= GRAB_RELEASE_ELAPSED) {
                this.releaseGrab(true);
            } else {
                this.holdGrabbedTarget(grabbedTarget);
                if (elapsed > GRAB_CAPTURE_ELAPSED && elapsed % 10 == 0 && this.kraken.level() instanceof ServerLevel serverLevel) {
                    grabbedTarget.hurtServer(serverLevel, AntarchyDamageSources.krakenMauling(serverLevel, this.kraken), 4.0F * this.kraken.glimmerEchoDamageMultiplier());
                }
            }
        }

        if (--this.kraken.actionTicks <= 0) {
            this.kraken.finishAttack(target);
        }
    }

    private void sendGrabTelegraph() {
        if (this.kraken.grabPoint != null && this.kraken.level() instanceof ServerLevel serverLevel) {
            this.kraken.sendRing(serverLevel, this.kraken.grabPoint, GRAB_CAPTURE_RADIUS, GlimmerEchoes.particle(this.kraken, ParticleTypes.BUBBLE_POP));
        }
    }

    private void tryCaptureGrab(LivingEntity target) {
        if (this.kraken.grabPoint == null || !this.canBeGrabbed(target) || !this.kraken.hasClearStrike(target)) {
            return;
        }
        double dx = target.getX() - this.kraken.grabPoint.x;
        double dz = target.getZ() - this.kraken.grabPoint.z;
        if (dx * dx + dz * dz > GRAB_CAPTURE_RADIUS * GRAB_CAPTURE_RADIUS || Math.abs(target.getY() - this.kraken.grabPoint.y) > GRAB_CAPTURE_HEIGHT) {
            return;
        }
        this.kraken.grabbedTargetId = target.getId();
        this.kraken.grabCaptured = true;
        this.kraken.grabBreakDamage = 0.0F;
        target.stopRiding();
    }

    boolean canBeGrabbed(LivingEntity target) {
        return target.isAlive() && target.getBbWidth() <= 2.5F && !(target instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    private boolean canHoldGrabbedTarget(LivingEntity target) {
        return target.level() == this.kraken.level() && this.canBeGrabbed(target);
    }

    void releaseGrab(boolean throwTarget) {
        LivingEntity grabbedTarget = this.getGrabbedTarget();
        if (throwTarget && grabbedTarget != null && grabbedTarget.isAlive()) {
            this.kraken.knockAway(grabbedTarget, 2.0D, 1.8D);
        }
        if (this.kraken.grabbedTargetId >= 0) {
            this.kraken.grabCooldown = this.kraken.scaledCooldown(GRAB_COOLDOWN_TICKS);
        }
        this.kraken.grabbedTargetId = -1;
    }

    void breakGrab() {
        this.releaseGrab(false);
        this.kraken.actionTicks = Math.min(this.kraken.actionTicks, 15);
        this.kraken.playSound(AntarchySoundEvents.KRAKEN_HURT.get(), 2.0F, 0.7F);
    }

    private void holdGrabbedTarget(LivingEntity target) {
        Vec3 anchor = this.getGrabAnchorWorldPos();
        Vec3 toAnchor = anchor.subtract(target.position());
        Vec3 pull = toAnchor.scale(0.35D);
        if (pull.lengthSqr() > GRAB_MAX_PULL_SPEED * GRAB_MAX_PULL_SPEED) {
            pull = pull.normalize().scale(GRAB_MAX_PULL_SPEED);
        }
        target.stopRiding();
        target.setDeltaMovement(pull);
        target.resetFallDistance();
        if (toAnchor.lengthSqr() > GRAB_CORRECTION_DISTANCE_SQR && this.kraken.actionTicks % 10 == 0) {
            if (target instanceof ServerPlayer serverPlayer) {
                serverPlayer.connection.teleport(anchor.x, anchor.y, anchor.z, target.getYRot(), target.getXRot());
            } else {
                target.snapTo(anchor.x, anchor.y, anchor.z, target.getYRot(), target.getXRot());
            }
        }
        target.syncVelocity = true;
    }

    private Vec3 getGrabAnchorWorldPos() {
        Vec3 localAnchor = this.getGrabAnchorOffset();
        Vec3 rotatedAnchor = localToWorldOffset(localAnchor);
        return this.kraken.position().add(rotatedAnchor);
    }

    private Vec3 getGrabAnchorOffset() {
        if (this.kraken.getAttackState() != KrakenEntity.ATTACK_GRAB) {
            return new Vec3(this.kraken.getBbWidth() * 0.65D, this.kraken.getBbHeight() * 0.28D, 0.0D);
        }

        double progress = Math.clamp((KrakenEntity.GRAB_TOTAL_TICKS - this.kraken.actionTicks) / (double) GRAB_RELEASE_ELAPSED, 0.0D, 1.0D);
        double forward = Mth.lerp(progress, this.kraken.getBbWidth() * 0.45D, GRAB_ANCHOR_LOCAL.z);
        double vertical = Mth.lerp(progress, this.kraken.getBbHeight() * 0.18D, GRAB_ANCHOR_LOCAL.y);
        double lateral = Mth.lerp(progress, this.kraken.getBbWidth() * 0.18D, GRAB_ANCHOR_LOCAL.x);
        return new Vec3(lateral, vertical, forward);
    }

    private Vec3 localToWorldOffset(Vec3 localOffset) {
        float bodyYawRadians = this.kraken.yBodyRot * Mth.DEG_TO_RAD;
        double cos = Math.cos(bodyYawRadians);
        double sin = Math.sin(bodyYawRadians);
        double worldX = localOffset.x * cos - localOffset.z * sin;
        double worldZ = localOffset.z * cos + localOffset.x * sin;
        return new Vec3(worldX, localOffset.y, worldZ);
    }

    @Nullable
    private LivingEntity getGrabbedTarget() {
        if (this.kraken.grabbedTargetId < 0) {
            return null;
        }

        Entity entity = this.kraken.level().getEntity(this.kraken.grabbedTargetId);
        return entity instanceof LivingEntity livingEntity ? livingEntity : null;
    }
}
