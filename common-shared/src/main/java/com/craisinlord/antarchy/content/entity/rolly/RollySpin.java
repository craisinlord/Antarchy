package com.craisinlord.antarchy.content.entity.rolly;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class RollySpin {
    public static final String BONE = "wheel";
    static final int WIND_TICKS = 18;
    private static final double WIND_TURNS = 3.0D;
    private static final double FULL = Math.PI * 2.0D;
    private static final double RADIUS = 7.5D / 16.0D;
    private static final double FULL_HEIGHT = 0.85D;
    private static final double TELEPORT = 40.0D;
    private static final float REST_HEIGHT = -14.0F;
    private static final double[][] WOBBLE = {{0, 0}, {-1, 3}, {2, 0}, {-2, 3}, {0, 0}, {2, 3}, {-1, 0}, {0, 3}};

    private RollyState state = RollyState.WALKING;
    private int ticks;
    private double angle;
    private double angleO;
    private double wobble;
    private double wobbleO;

    static double radius(LivingEntity mob) {
        return RADIUS * mob.getBbHeight() / FULL_HEIGHT;
    }

    void tick(LivingEntity mob, RollyState now) {
        this.ticks = now == this.state ? this.ticks + 1 : 0;
        this.state = now;
        this.angleO = this.angle;
        this.wobbleO = this.wobble;
        if (!now.isBall()) {
            this.angle = 0.0D;
            this.angleO = 0.0D;
            this.wobble = 0.0D;
            this.wobbleO = 0.0D;
            return;
        }
        Vec3 moved = RollyGround.toLocal(mob, new Vec3(mob.getX() - mob.xo, mob.getY() - mob.yo, mob.getZ() - mob.zo));
        Vec3 ahead = RollyGround.facing(mob.yBodyRot);
        double speed = moved.horizontalDistance() * 20.0D;
        if (speed < TELEPORT) {
            this.angle += (moved.x * ahead.x + moved.z * ahead.z) / radius(mob);
        }
        if (now == RollyState.WINDING && this.ticks < WIND_TICKS) {
            this.angle += WIND_TURNS * FULL * (2 * this.ticks + 1) / (WIND_TICKS * WIND_TICKS);
        }
        if (now == RollyState.SETTLING) {
            this.angle += this.toUpright() / Math.max(1, RollyState.SETTLING.ticks() - 1 - this.ticks);
        }
        double wanted = mob.onGround() ? smooth(speed / 2.5D) * (1.0D - 0.85D * smooth((speed - 3.5D) / 5.0D)) : 0.0D;
        this.wobble += (wanted - this.wobble) * 0.4D;
        if (Math.abs(this.angle) > FULL * 64.0D) {
            double whole = Math.rint(this.angle / FULL) * FULL;
            this.angle -= whole;
            this.angleO -= whole;
        }
    }

    double toUpright() {
        return Math.rint(this.angle / FULL) * FULL - this.angle;
    }

    private static double smooth(double f) {
        double c = Math.max(0.0D, Math.min(1.0D, f));
        return c * c * (3.0D - 2.0D * c);
    }

    public boolean hidesShell() {
        return this.state == RollyState.WALKING;
    }

    public boolean shows() {
        return this.state.isBall();
    }

    public float turn(float partialTick) {
        return (float) -Math.IEEEremainder(Mth.lerp(partialTick, this.angleO, this.angle), FULL);
    }

    public float sway(float partialTick) {
        return this.wobble(partialTick, 0);
    }

    public float height(float partialTick) {
        return REST_HEIGHT + this.wobble(partialTick, 1);
    }

    private float wobble(float partialTick, int axis) {
        double turns = Mth.lerp(partialTick, this.angleO, this.angle) / FULL * WOBBLE.length;
        int from = (int) Math.floor(turns);
        double a = WOBBLE[Math.floorMod(from, WOBBLE.length)][axis];
        double b = WOBBLE[Math.floorMod(from + 1, WOBBLE.length)][axis];
        return (float) ((a + (b - a) * smooth(turns - from)) * Mth.lerp(partialTick, this.wobbleO, this.wobble));
    }
}
