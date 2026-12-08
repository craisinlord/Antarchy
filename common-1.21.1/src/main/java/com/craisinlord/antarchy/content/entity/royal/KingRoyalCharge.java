package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.KingEntity.KingLandingStage;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackLane;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class KingRoyalCharge {
    private static final int ROYAL_CHARGE_WINDUP_TICKS = 28;
    private static final int ROYAL_CHARGE_AIM_LOCK_TICKS = 16;
    private static final double ROYAL_CHARGE_LANE_HALF_WIDTH = 8.0D;
    private static final int ROYAL_CHARGE_ACTIVE_TICKS = 18;
    private static final int ROYAL_CHARGE_RECOVERY_TICKS = 18;
    private static final double ROYAL_CHARGE_SPEED = 2.35D;
    private static final double ROYAL_CHARGE_MIN_RANGE = 10.0D;
    private static final double ROYAL_CHARGE_MAX_RANGE = 50.0D;
    private static final float ROYAL_CHARGE_DAMAGE_SCALE = 0.75F;
    private final KingEntity king;

    KingRoyalCharge(KingEntity king) {
        this.king = king;
    }

    boolean tryStartRoyalCharge(ServerLevel level, LivingEntity target) {
        double distance = this.king.distanceTo(target);
        if (this.king.royalChargeOpeningDelayTicks > 0
                || this.king.attackScheduler.laneBusy(RoyalAttackLane.BODY)
                || this.king.kingLandingStage != KingLandingStage.AERIAL
                || distance < ROYAL_CHARGE_MIN_RANGE || distance > ROYAL_CHARGE_MAX_RANGE
                || this.king.attackScheduler.laneBusy(RoyalAttackLane.LEFT_HEAD)
                || this.king.attackScheduler.laneBusy(RoyalAttackLane.CENTER_HEAD)
                || this.king.attackScheduler.laneBusy(RoyalAttackLane.RIGHT_HEAD)
                || !this.king.attackScheduler.ready("royal_charge", RoyalAttackLane.MOVEMENT)) {
            return false;
        }
        return this.king.beginRoyalAttack("royal_charge", RoyalAttackLane.MOVEMENT,
                this.royalChargeCooldownForPhase(), ROYAL_CHARGE_WINDUP_TICKS,
                ROYAL_CHARGE_ACTIVE_TICKS, ROYAL_CHARGE_RECOVERY_TICKS,
                new RoyalAttackScheduler.Action() {
                    @Override
                    public void onStart() {
                        KingRoyalCharge.this.king.royalChargeActive = true;
                        KingRoyalCharge.this.king.royalChargeHitTargets.clear();
                        KingRoyalCharge.this.lockRoyalChargeDirection(target);
                        KingRoyalCharge.this.king.getNavigation().stop();
                        KingRoyalCharge.this.king.setDeltaMovement(KingRoyalCharge.this.king.getDeltaMovement().scale(0.2D));
                        KingRoyalCharge.this.king.triggerAnim("wing_action", "wing_gust");
                        KingRoyalCharge.this.king.playRoyalSound(AntarchySoundEvents.KING_WING_FLAP.get(), 0.55F, 0.78F);
                    }

                    @Override
                    public void onWindup(int elapsedTicks, int remainingTicks) {
                        KingRoyalCharge.this.king.getNavigation().stop();
                        KingRoyalCharge.this.king.setDeltaMovement(KingRoyalCharge.this.king.getDeltaMovement().scale(0.72D));
                        if (target.isAlive() && target.level() == level && remainingTicks > ROYAL_CHARGE_AIM_LOCK_TICKS) {
                            KingRoyalCharge.this.lockRoyalChargeDirection(target);
                        }
                        KingRoyalCharge.this.sendRoyalChargeTelegraph(level, elapsedTicks);
                    }

                    @Override
                    public void onActive(int elapsedTicks) {
                        KingRoyalCharge.this.king.setRoyalFlying(true);
                        KingRoyalCharge.this.king.setDeltaMovement(KingRoyalCharge.this.king.royalChargeDirection.scale(ROYAL_CHARGE_SPEED));
                        KingRoyalCharge.this.king.hasImpulse = true;
                        KingRoyalCharge.this.applyRoyalChargeHits(level);
                        level.sendParticles(KingRoyalCharge.this.king.royalParticle(elapsedTicks % 3 == 0 ? ParticleTypes.END_ROD : KingEntity.KING_GOLD_DUST),
                                KingRoyalCharge.this.king.getX(), KingRoyalCharge.this.king.getY() + KingRoyalCharge.this.king.getBbHeight() * 0.5D,
                                KingRoyalCharge.this.king.getZ(), 6, KingRoyalCharge.this.king.getBbWidth() * 0.3D,
                                KingRoyalCharge.this.king.getBbHeight() * 0.22D, KingRoyalCharge.this.king.getBbWidth() * 0.3D, 0.03D);
                        if (elapsedTicks == ROYAL_CHARGE_ACTIVE_TICKS - 1) {
                            KingRoyalCharge.this.king.setDeltaMovement(KingRoyalCharge.this.king.getDeltaMovement().scale(0.12D));
                        }
                    }

                    @Override
                    public void onComplete() {
                        KingRoyalCharge.this.king.royalChargeActive = false;
                        KingRoyalCharge.this.king.royalChargeDirection = Vec3.ZERO;
                        KingRoyalCharge.this.king.royalChargeHitTargets.clear();
                        KingRoyalCharge.this.king.setDeltaMovement(KingRoyalCharge.this.king.getDeltaMovement().scale(0.2D));
                        KingRoyalCharge.this.king.startRoyalRecovery(16);
                    }
                });
    }

    private void lockRoyalChargeDirection(LivingEntity target) {
        Vec3 aimPoint = target.getEyePosition().add(target.getDeltaMovement().scale(4.0D));
        Vec3 direction = aimPoint.subtract(this.king.position().add(0.0D, this.king.getBbHeight() * 0.5D, 0.0D));
        if (direction.lengthSqr() > 1.0E-4D) {
            this.king.royalChargeDirection = direction.normalize();
            this.king.getLookControl().setLookAt(aimPoint.x, aimPoint.y, aimPoint.z, 30.0F, 30.0F);
        }
    }

    private void sendRoyalChargeTelegraph(ServerLevel level, int elapsedTicks) {
        if (this.king.royalChargeDirection.lengthSqr() < 1.0E-4D || elapsedTicks % 2 != 0) {
            return;
        }
        Vec3 origin = this.king.position().add(0.0D, this.king.getBbHeight() * 0.5D, 0.0D);
        double length = 12.0D + elapsedTicks * 1.25D;
        int samples = Math.max(6, (int) (length / 2.5D));
        Vec3 flatDirection = this.king.royalChargeDirection.multiply(1.0D, 0.0D, 1.0D);
        Vec3 side = flatDirection.lengthSqr() > 1.0E-4D
                ? new Vec3(-flatDirection.z, 0.0D, flatDirection.x).normalize().scale(ROYAL_CHARGE_LANE_HALF_WIDTH)
                : Vec3.ZERO;
        for (int sample = 1; sample <= samples; sample++) {
            Vec3 point = origin.add(this.king.royalChargeDirection.scale(length * sample / samples));
            level.sendParticles(this.king.royalParticle(sample % 4 == 0 ? ParticleTypes.END_ROD : KingEntity.KING_GOLD_DUST),
                    point.x, point.y, point.z, 1, 0.025D, 0.025D, 0.025D, 0.0D);
            level.sendParticles(this.king.royalParticle(KingEntity.KING_WHITE_DUST), point.x + side.x, point.y, point.z + side.z,
                    1, 0.025D, 0.025D, 0.025D, 0.0D);
            level.sendParticles(this.king.royalParticle(KingEntity.KING_WHITE_DUST), point.x - side.x, point.y, point.z - side.z,
                    1, 0.025D, 0.025D, 0.025D, 0.0D);
        }
    }

    private void applyRoyalChargeHits(ServerLevel level) {
        AABB hitBox = this.king.getBoundingBox().inflate(2.25D);
        Vec3 center = this.king.position().add(0.0D, this.king.getBbHeight() * 0.5D, 0.0D);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, hitBox,
                entity -> entity.isAlive() && entity instanceof Player && this.king.canDamageWithRoyalAttack(entity))) {
            Vec3 offset = living.position().add(0.0D, living.getBbHeight() * 0.5D, 0.0D).subtract(center);
            Vec3 lateral = offset.subtract(this.king.royalChargeDirection.scale(offset.dot(this.king.royalChargeDirection)));
            double laneReach = ROYAL_CHARGE_LANE_HALF_WIDTH + living.getBbWidth() * 0.5D;
            if (lateral.lengthSqr() > laneReach * laneReach || !this.king.royalChargeHitTargets.add(living.getUUID())) {
                continue;
            }
            living.hurt(this.king.damageSources().mobAttack(this.king), this.king.royalAttackDamage() * ROYAL_CHARGE_DAMAGE_SCALE);
            Vec3 lift = GravityRotationUtil.vecPlayerToWorld(
                    0.0D, 0.45D, 0.0D, GravityApi.getGravityDirection(living));
            this.king.addGravityAwareImpulse(living, this.king.royalChargeDirection.scale(2.1D).add(lift));
            living.hasImpulse = true;
            living.hurtMarked = true;
            this.king.royalDecrees.markDecreeDisplaced(living);
            level.sendParticles(this.king.royalParticle(ParticleTypes.END_ROD), living.getX(), living.getY() + living.getBbHeight() * 0.5D,
                    living.getZ(), 18, 0.55D, 0.7D, 0.55D, 0.08D);
        }
    }

    private int royalChargeCooldownForPhase() {
        return switch (this.king.phase()) {
            case ONE -> 300;
            case TWO -> 250;
            case THREE -> 210;
        };
    }
}
