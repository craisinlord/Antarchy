package com.craisinlord.antarchy.content.entity.basilisk;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class BasiliskStare {
    public static final int LENGTH = 48;
    public static final int LAND = 32;
    public static final int HOLD = 6;
    public static final double HALF_ANGLE = Math.toRadians(7.0D);
    public static final double BASE = 1.0D;
    public static final double EYES_AHEAD = 1.2D;

    private BasiliskStare() {
    }

    public static Vec3 forward(float yawDegrees) {
        float yaw = yawDegrees * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
    }

    public static Vec3 apex(Vec3 position, float yawDegrees) {
        return position.add(forward(yawDegrees).scale(EYES_AHEAD));
    }

    public static double halfWidth(double along) {
        return BASE + Math.max(0.0D, along) * Math.tan(HALF_ANGLE);
    }

    public static boolean inside(Vec3 apex, float yawDegrees, double range, Vec3 point, double padding) {
        Vec3 forward = forward(yawDegrees);
        double dx = point.x - apex.x;
        double dz = point.z - apex.z;
        double along = dx * forward.x + dz * forward.z;
        double across = Math.abs(dx * forward.z - dz * forward.x);
        return along > -0.5D && along < range && across < halfWidth(along) + padding;
    }
}
