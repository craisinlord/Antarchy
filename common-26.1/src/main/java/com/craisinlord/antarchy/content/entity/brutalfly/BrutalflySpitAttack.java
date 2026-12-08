package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

final class BrutalflySpitAttack {
    private static final int SPIT_WINDUP_TICKS = 16;
    private final BrutalflyEntity brutalfly;

    BrutalflySpitAttack(BrutalflyEntity brutalfly) {
        this.brutalfly = brutalfly;
    }

    boolean canStartSpit(LivingEntity target) {
        if (this.brutalfly.spitCooldown > 0 || this.brutalfly.noSightTicks > 0) {
            return false;
        }
        double distanceSqr = this.brutalfly.distanceToSqr(target);
        if (distanceSqr < 16.0D || distanceSqr > 400.0D || !this.brutalfly.hasLineOfSight(target)) {
            return false;
        }
        BlockPos muzzle = BlockPos.containing(this.getSpitOrigin());
        return this.brutalfly.level().hasChunkAt(muzzle) && this.brutalfly.level().getBlockState(muzzle).getCollisionShape(this.brutalfly.level(), muzzle).isEmpty();
    }

    void startSpit() {
        this.brutalfly.setAnimationState(BrutalflyEntity.ANIM_SPIT);
        this.brutalfly.animationTicks = 20;
        this.brutalfly.spitWindupTicks = SPIT_WINDUP_TICKS;
        this.brutalfly.spitCooldown = this.brutalfly.scaledCooldown(this.brutalfly.getFightPhase().nextSpitCooldown(this.brutalfly.getRandom()));
        this.brutalfly.gameEvent(GameEvent.PROJECTILE_SHOOT);
    }

    void fireCurrentSpitPattern() {
        if (!(this.brutalfly.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        LivingEntity target = this.brutalfly.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        Vec3 origin = this.getSpitOrigin();
        this.brutalfly.playSound(AntarchySoundEvents.BRUTALFLY_SPIT.get(), 1.0F, 0.9F + this.brutalfly.getRandom().nextFloat() * 0.2F);
        switch (this.brutalfly.getFightPhase()) {
            case PHASE_THREE -> {
                if (this.brutalfly.isGlimmerEcho()) {
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.POISON, -21.0F);
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.STICKY, -7.0F);
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.STICKY, 7.0F);
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.POISON, 21.0F);
                } else {
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.POISON, -14.0F);
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.STICKY, 0.0F);
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.POISON, 14.0F);
                }
            }
            case PHASE_TWO -> {
                if (this.brutalfly.isGlimmerEcho()) {
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.POISON, -12.0F);
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.STICKY, 0.0F);
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.POISON, 12.0F);
                } else {
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.POISON, -8.0F);
                    this.launchOrb(serverLevel, origin, target, BrutalflyOrbEntity.OrbVariant.STICKY, 8.0F);
                }
            }
            default -> {
                if (this.brutalfly.isGlimmerEcho()) {
                    boolean poisonFirst = this.brutalfly.getRandom().nextBoolean();
                    this.launchOrb(serverLevel, origin, target, poisonFirst ? BrutalflyOrbEntity.OrbVariant.POISON : BrutalflyOrbEntity.OrbVariant.STICKY, -6.0F);
                    this.launchOrb(serverLevel, origin, target, poisonFirst ? BrutalflyOrbEntity.OrbVariant.STICKY : BrutalflyOrbEntity.OrbVariant.POISON, 6.0F);
                } else {
                    BrutalflyOrbEntity.OrbVariant variant = this.brutalfly.getRandom().nextBoolean()
                            ? BrutalflyOrbEntity.OrbVariant.POISON
                            : BrutalflyOrbEntity.OrbVariant.STICKY;
                    this.launchOrb(serverLevel, origin, target, variant, 0.0F);
                }
            }
        }
    }

    private void launchOrb(ServerLevel serverLevel, Vec3 origin, LivingEntity target, BrutalflyOrbEntity.OrbVariant variant, float yawOffsetDegrees) {
        BrutalflyOrbEntity orb = AntarchyObjects.BRUTALFLY_ORB.get().create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
        if (orb == null) {
            return;
        }

        orb.setOwner(this.brutalfly);
        orb.setOrbVariant(variant);
        orb.snapTo(origin.x, origin.y, origin.z, this.brutalfly.getYRot(), this.brutalfly.getXRot());

        Vec3 shot = this.createShotVector(origin, target, yawOffsetDegrees);
        orb.shoot(shot.x, shot.y, shot.z, 0.95F, 0.0F);
        GlimmerEchoes.markSummon(this.brutalfly, orb);
        serverLevel.addFreshEntity(orb);
    }

    private Vec3 createShotVector(Vec3 origin, LivingEntity target, float yawOffsetDegrees) {
        Vec3 leadTarget = target.position().add(target.getDeltaMovement().scale(6.0D));
        Vec3 direction = leadTarget.subtract(origin).normalize();
        if (yawOffsetDegrees == 0.0F) {
            return direction;
        }

        double radians = Math.toRadians(yawOffsetDegrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(
                direction.x * cos - direction.z * sin,
                direction.y,
                direction.x * sin + direction.z * cos
        ).normalize();
    }

    private Vec3 getSpitOrigin() {
        return this.brutalfly.position().add(0.0D, this.brutalfly.getBbHeight() * 0.58D, 0.0D).add(this.brutalfly.getViewVector(0.0F).scale(2.3D));
    }
}
