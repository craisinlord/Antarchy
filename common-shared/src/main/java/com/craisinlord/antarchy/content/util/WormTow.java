package com.craisinlord.antarchy.content.util;

import net.minecraft.world.phys.Vec3;

public final class WormTow {
    public static final double PACE = 0.45D;
    public static final double ROPE = 6.0D;
    public static final double LONGEST = 16.0D;
    public static final double SNAPS = 10.0D;
    private static final double SLACK = 1.5D;
    private static final double FASTEST = 0.9D;

    private WormTow() {
    }

    public static float clamp(float value, float low, float high) {
        return Math.max(low, Math.min(high, value));
    }

    public static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }

    public static double flat(Vec3 from, Vec3 to) {
        return Math.hypot(to.x - from.x, to.z - from.z);
    }

    public static boolean isTaut(Vec3 player, Vec3 knot, double rope) {
        return flat(player, knot) > rope - SLACK;
    }

    public static Vec3 pull(Vec3 motion, Vec3 player, Vec3 knot, double rope) {
        double far = flat(player, knot);
        if (far < 0.5D) {
            return motion;
        }
        Vec3 way = new Vec3((knot.x - player.x) / far, 0.0D, (knot.z - player.z) / far);
        Vec3 slide = new Vec3(motion.x, 0.0D, motion.z);
        double along = slide.dot(way);
        Vec3 side = slide.subtract(way.scale(along)).scale(0.92D);
        double over = far - rope;
        if (over > 0.0D) {
            along = Math.min(FASTEST, PACE + over * 0.15D);
        } else {
            along = Math.min(PACE + 0.1D, Math.max(along, PACE * Math.max(0.0D, 1.0D + over)));
        }
        Vec3 pulled = way.scale(along).add(side);
        double speed = pulled.length();
        if (speed > FASTEST) {
            pulled = pulled.scale(FASTEST / speed);
        }
        return new Vec3(pulled.x, motion.y, pulled.z);
    }
}
