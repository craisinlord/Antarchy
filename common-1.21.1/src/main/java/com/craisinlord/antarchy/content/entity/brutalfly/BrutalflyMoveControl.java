package com.craisinlord.antarchy.content.entity.brutalfly;

import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

final class BrutalflyMoveControl extends MoveControl {
    private final BrutalflyEntity brutalfly;

    BrutalflyMoveControl(BrutalflyEntity brutalfly) {
        super(brutalfly);
        this.brutalfly = brutalfly;
    }

    @Override
    public void tick() {
        this.brutalfly.setYya(0.0F);
        this.brutalfly.setZza(0.0F);
        if (this.brutalfly.isCocooned() || this.brutalfly.diveStage == BrutalflyEntity.DIVE_ACTIVE) {
            this.operation = Operation.WAIT;
            return;
        }

        Vec3 velocity = this.brutalfly.getDeltaMovement();
        Vec3 wanted = Vec3.ZERO;
        if (this.operation == Operation.MOVE_TO) {
            this.operation = Operation.WAIT;
            Vec3 offset = new Vec3(this.wantedX, this.wantedY, this.wantedZ).subtract(this.brutalfly.position());
            double distance = offset.length();
            if (distance > 0.1D) {
                double speed = Math.min(this.brutalfly.flight.flightTopSpeed(this.speedModifier), distance * BrutalflyEntity.FLY_ARRIVAL_RATE);
                wanted = offset.scale(speed / distance);
            }
        }

        Vec3 change = wanted.subtract(velocity);
        double changeLength = change.length();
        if (changeLength > BrutalflyEntity.FLY_ACCELERATION) {
            change = change.scale(BrutalflyEntity.FLY_ACCELERATION / changeLength);
        }
        this.brutalfly.setDeltaMovement(velocity.add(change));
    }
}
