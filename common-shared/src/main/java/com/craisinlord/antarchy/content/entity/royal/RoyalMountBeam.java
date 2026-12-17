package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.anthology.beam.BeamSettings;
import com.craisinlord.anthology.beam.BeamTerrainMode;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class RoyalMountBeam {
    private static final int BEAM_DURATION_TICKS = 14;
    private static final int BEAM_RECOVERY_TICKS = 10;
    private final RoyalMountEntity mount;

    RoyalMountBeam(RoyalMountEntity mount) {
        this.mount = mount;
    }

    void tickBeamAction(ServerLevel level) {
        if (!this.mount.actionFired) {
            if (this.mount.actionTicks % 2 == 0) {
                Vec3 origin = this.mount.beamShootFrom();
                level.sendParticles(this.mount.beamWindupParticle(), origin.x, origin.y, origin.z, 3,
                        0.15D * this.mount.getGrowthScale(), 0.15D * this.mount.getGrowthScale(), 0.15D * this.mount.getGrowthScale(), 0.02D);
            }
            if (this.mount.actionTicks >= RoyalMountEntity.BEAM_WINDUP_TICKS) {
                this.mount.actionFired = true;
                Vec3 aim = this.currentBeamAim();
                this.mount.beamController.start(this.mount.beamShootFrom(), aim, BEAM_DURATION_TICKS);
                this.mount.getEntityData().set(RoyalMountEntity.BEAM_ACTIVE, true);
                this.mount.playSound(this.mount.shootSound(), 1.4F, 0.6F);
            }
            return;
        }
        if (this.mount.beamController.isFiring()) {
            Vec3 from = this.mount.beamShootFrom();
            LivingEntity target = this.mount.actionRidden ? null : this.mount.validActionTarget();
            Vec3 direction;
            if (this.mount.actionRidden && this.mount.getControllingPassenger() instanceof Player rider) {
                direction = this.mount.riderAimPoint(rider, this.mount.beamRange()).subtract(from);
            } else {
                direction = this.mount.getLookAngle();
            }
            this.mount.beamController.tick(from, direction, target, this.beamSettings(), BeamTerrainMode.NONE,
                    this::setBeamEndPosition, !this.mount.actionRidden);
            if (!this.mount.beamController.isFiring()) {
                this.mount.getEntityData().set(RoyalMountEntity.BEAM_ACTIVE, false);
                this.mount.getEntityData().set(RoyalMountEntity.HAS_BEAM_END, false);
            }
            return;
        }
        if (this.mount.actionTicks >= RoyalMountEntity.BEAM_WINDUP_TICKS + BEAM_DURATION_TICKS + BEAM_RECOVERY_TICKS) {
            this.mount.finishAction();
        }
    }

    private Vec3 currentBeamAim() {
        if (this.mount.actionRidden && this.mount.getControllingPassenger() instanceof Player rider) {
            return this.mount.riderAimPoint(rider, this.mount.beamRange());
        }
        LivingEntity target = this.mount.validActionTarget();
        if (target != null) {
            return target.getEyePosition();
        }
        return this.mount.actionAimPoint != null ? this.mount.actionAimPoint : this.mount.getEyePosition().add(this.mount.getLookAngle().scale(20.0D));
    }

    void stopBeam() {
        this.mount.beamController.stop();
        this.mount.getEntityData().set(RoyalMountEntity.BEAM_ACTIVE, false);
        this.mount.getEntityData().set(RoyalMountEntity.HAS_BEAM_END, false);
        this.mount.getEntityData().set(RoyalMountEntity.BEAM_HEAD, -1);
    }

    private BeamSettings beamSettings() {
        return new BeamSettings(this.mount.beamRange(), 0.08D, 4.0D, BEAM_DURATION_TICKS, 6, RoyalMountEntity.BEAM_COOLDOWN_TICKS,
                0.35F + 0.08F * this.mount.getGrowthScale(), 0.45F + 0.15F * this.mount.getGrowthScale(), this.mount.beamBaseDamage(),
                0.45F, 3, 0.0D, 0.0F, 0.0F, 0, 0.0F, 0.0F, 0.0F, false, true);
    }

    private void setBeamEndPosition(@Nullable Vec3 position) {
        this.mount.getEntityData().set(RoyalMountEntity.HAS_BEAM_END, position != null);
        if (position != null) {
            this.mount.getEntityData().set(RoyalMountEntity.BEAM_END_X, (float) position.x);
            this.mount.getEntityData().set(RoyalMountEntity.BEAM_END_Y, (float) position.y);
            this.mount.getEntityData().set(RoyalMountEntity.BEAM_END_Z, (float) position.z);
        }
    }
}
