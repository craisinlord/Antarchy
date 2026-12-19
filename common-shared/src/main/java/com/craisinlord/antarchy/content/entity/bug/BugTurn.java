package com.craisinlord.antarchy.content.entity.bug;

import net.minecraft.core.Direction;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BugTurn {
    public static final float MIDDLE = 2.25F;
    private static final float RATE = (float) Math.PI / 6.0F;
    private static final float WALL_GAP = 0.75F;
    private static final float SETTLED = 0.2F;

    private final Quaternionf now = new Quaternionf();
    private final Quaternionf before = new Quaternionf();
    private final Vector3f shift = new Vector3f();
    private final Vector3f shiftBefore = new Vector3f();
    private boolean started;
    private boolean turning;

    public void tick(Direction surface, float bodyYaw) {
        this.before.set(this.now);
        this.shiftBefore.set(this.shift);
        Quaternionf wanted = new Quaternionf();
        Vector3f gap = new Vector3f();
        if (surface == Direction.UP) {
            wanted.rotationZ((float) Math.PI);
        } else if (surface != Direction.DOWN) {
            Vector3f away = new Vector3f(-surface.getStepX(), 0.0F, -surface.getStepZ());
            gap.set(away).mul(WALL_GAP);
            wanted.rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), yaw(bodyYaw).conjugate().transform(new Vector3f(away)));
        }
        float angle = 2.0F * (float) Math.acos(Math.min(1.0F, Math.abs(this.now.dot(wanted))));
        this.turning = angle > SETTLED;
        float step = this.started && angle > RATE ? RATE / angle : 1.0F;
        this.now.slerp(wanted, step);
        this.shift.lerp(gap, this.started ? 0.35F : 1.0F);
        if (!this.started) {
            this.before.set(this.now);
            this.shiftBefore.set(this.shift);
            this.started = true;
        }
    }

    public boolean turning() {
        return this.turning;
    }

    private static Quaternionf yaw(float bodyYaw) {
        return new Quaternionf().rotationY((float) Math.toRadians(180.0F - bodyYaw));
    }

    public Quaternionf at(float partialTick, float bodyYaw) {
        Quaternionf local = new Quaternionf(this.before).slerp(this.now, partialTick);
        Quaternionf yaw = yaw(bodyYaw);
        return new Quaternionf(yaw).mul(local).mul(yaw.conjugate(new Quaternionf()));
    }

    public Vector3f shift(float partialTick) {
        return new Vector3f(this.shiftBefore).lerp(this.shift, partialTick);
    }
}
