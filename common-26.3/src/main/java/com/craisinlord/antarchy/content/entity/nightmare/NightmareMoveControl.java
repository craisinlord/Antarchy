package com.craisinlord.antarchy.content.entity.nightmare;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

final class NightmareMoveControl extends MoveControl {
    private final NightmareEntity nightmare;

    NightmareMoveControl(NightmareEntity nightmare) {
        super(nightmare);
        this.nightmare = nightmare;
    }

    @Override
    public void tick() {
        if (nightmare.isNoGravity()) {
            this.tickFlight(nightmare);
        } else {
            this.tickGround(nightmare);
        }
    }

    private void tickFlight(NightmareEntity nightmare) {
        nightmare.setXxa(0.0F);
        nightmare.setYya(0.0F);
        nightmare.setZza(0.0F);
        if (this.operation != Operation.MOVE_TO) {
            return;
        }
        this.operation = Operation.WAIT;
        Vec3 toWanted = new Vec3(this.wantedX - nightmare.getX(), this.wantedY - nightmare.getY(), this.wantedZ - nightmare.getZ());
        double distance = toWanted.length();
        if (distance < 1.0E-3D || this.speedModifier <= 0.0D) {
            return;
        }
        double thrust = this.speedModifier * nightmare.getAttributeValue(Attributes.FLYING_SPEED);
        double acceleration = thrust * thrust;
        double topSpeed = acceleration / 0.09D * 1.1D;
        Vec3 desired = toWanted.scale(Math.min(topSpeed, distance * NightmareEntity.FLIGHT_ARRIVAL_SPEED_SCALE) / distance);
        Vec3 steering = desired.subtract(nightmare.getDeltaMovement());
        double maxSteering = acceleration * NightmareEntity.FLIGHT_ACCEL_SCALE;
        if (steering.lengthSqr() > maxSteering * maxSteering) {
            steering = steering.normalize().scale(maxSteering);
        }
        nightmare.setDeltaMovement(nightmare.getDeltaMovement().add(steering));
    }

    private void tickGround(NightmareEntity nightmare) {
        if (this.operation != Operation.MOVE_TO) {
            nightmare.setZza(0.0F);
            return;
        }
        this.operation = Operation.WAIT;
        Vec3 local = nightmare.localDeltaTo(new Vec3(this.wantedX, this.wantedY, this.wantedZ));
        double horizontalSqr = local.x * local.x + local.z * local.z;
        if (horizontalSqr < 0.0625D) {
            nightmare.setZza(0.0F);
            return;
        }
        float targetYaw = (float) (Mth.atan2(local.z, local.x) * (180.0D / Math.PI)) - 90.0F;
        nightmare.setYRot(this.rotlerp(nightmare.getYRot(), targetYaw, NightmareEntity.GROUND_TURN_DEGREES));
        nightmare.setSpeed((float) (this.speedModifier * nightmare.getAttributeValue(Attributes.MOVEMENT_SPEED)));
        double reach = Math.max(1.0D, nightmare.getBbWidth());
        if (nightmare.onGround() && local.y > nightmare.maxUpStep() && horizontalSqr < reach * reach) {
            nightmare.getJumpControl().jump();
        }
    }
}
