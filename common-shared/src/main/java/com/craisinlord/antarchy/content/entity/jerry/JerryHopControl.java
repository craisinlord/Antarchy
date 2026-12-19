package com.craisinlord.antarchy.content.entity.jerry;

import com.craisinlord.antarchy.content.entity.JerryEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class JerryHopControl extends MoveControl {
    private static final int HOP_TICKS = 8;
    private static final int REST_TICKS = 5;
    private static final int HURRIED_REST_TICKS = 2;
    private static final int LOOKS_AHEAD = 4;
    private static final double HIGHEST = 1.15D;
    private static final double SWIMS = 0.03D;

    private final JerryEntity jerry;
    private int rest;

    public JerryHopControl(JerryEntity jerry) {
        super(jerry);
        this.jerry = jerry;
    }

    @Override
    public void tick() {
        if (this.jerry.getStage() == JerryEntity.Stage.GAMMA) {
            super.tick();
            return;
        }
        this.jerry.setZza(0.0F);
        boolean asked = this.operation == Operation.MOVE_TO;
        this.operation = Operation.WAIT;
        if (this.jerry.isAdultStage()) {
            return;
        }
        if (this.jerry.onGround() && this.rest > 0) {
            this.rest--;
        }
        if (!asked || this.jerry.move() != JerryMove.NONE || this.jerry.isPassenger() || this.jerry.host() != null) {
            return;
        }
        Vec3 to = this.furthestClear(new Vec3(this.wantedX, this.wantedY, this.wantedZ));
        Vec3 way = this.jerry.toLocal(to.subtract(this.jerry.position()));
        double distance = way.horizontalDistance();
        if (distance < 0.1D) {
            return;
        }
        if (this.jerry.isInWater()) {
            this.jerry.setDeltaMovement(this.jerry.getDeltaMovement().add(way.x / distance * SWIMS, 0.0D, way.z / distance * SWIMS));
            return;
        }
        this.jerry.face(to);
        if (!this.jerry.onGround() || this.rest > 0) {
            return;
        }
        double step = (this.jerry.getStage() == JerryEntity.Stage.INFANT ? 1.9D : 2.3D) * this.speedModifier;
        double share = Math.min(1.0D, step / distance);
        double climb = Math.max(-2.0D, Math.min(HIGHEST, way.y > 0.1D ? way.y + 0.1D : way.y * share));
        JerryThrow.go(this.jerry, this.jerry.position().add(this.jerry.toWorld(new Vec3(way.x * share, climb, way.z * share))), HOP_TICKS);
        this.jerry.playSound(SoundEvents.SLIME_JUMP_SMALL, 0.35F, 1.0F + this.jerry.getRandom().nextFloat() * 0.2F);
        this.rest = this.speedModifier > 1.1D ? HURRIED_REST_TICKS : REST_TICKS;
    }

    private Vec3 furthestClear(Vec3 next) {
        Path path = this.jerry.getNavigation().getPath();
        if (path == null || path.isDone()) {
            return next;
        }
        Vec3 best = next;
        int last = Math.min(path.getNodeCount() - 1, path.getNextNodeIndex() + LOOKS_AHEAD);
        for (int i = path.getNextNodeIndex() + 1; i <= last; i++) {
            Vec3 spot = path.getEntityPosAtNode(this.jerry, i);
            if (Math.abs(this.jerry.toLocal(spot.subtract(this.jerry.position())).y) > 0.6D || !this.clear(spot)) {
                break;
            }
            best = spot;
            path.setNextNodeIndex(i);
        }
        return best;
    }

    private boolean clear(Vec3 spot) {
        Vec3 up = this.jerry.toWorld(new Vec3(0.0D, 0.35D, 0.0D));
        return this.jerry.level().clip(new ClipContext(this.jerry.position().add(up), spot.add(up), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this.jerry)).getType() == HitResult.Type.MISS;
    }
}
