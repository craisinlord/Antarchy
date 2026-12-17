package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class QueenWaves {
    public static final double SPEED = 11.0D;
    public static final double REACH = 52.0D;
    public static final double WALL = 45.0D;
    private static final double HALF_WIDTH = 0.55D;
    private static final double JUMP_CLEARANCE = 0.5D;
    private static final double BELOW = 1.0D;
    private static final double INNERMOST = 3.0D;

    private QueenWaves() {
    }

    static GroundMark out(Vec3 center, double reach, long start, double speedPerTick) {
        return GroundMark.ring(center, reach, start, speedPerTick);
    }

    static GroundMark in(Vec3 center, long start, double speedPerTick) {
        return new GroundMark(GroundMark.Shape.RING, center.x, center.y, center.z, (float) WALL, 1.0F, 0.0F, start, start,
                Mth.ceil((WALL - INNERMOST) / speedPerTick), (float) speedPerTick, -1);
    }

    public static boolean inward(GroundMark mark) {
        return mark.second() > 0.0F;
    }

    public static double radius(GroundMark mark, double now) {
        return inward(mark) ? mark.first() - mark.front(now) : mark.front(now);
    }

    public static boolean rolling(GroundMark mark, double now) {
        return now >= mark.strike() && now <= mark.strike() + mark.hold();
    }

    public static boolean touches(GroundMark mark, LivingEntity victim, double side, long now) {
        return touches(mark, victim, side, now, 0.0D);
    }

    public static boolean touches(GroundMark mark, LivingEntity victim, double side, long now, double slack) {
        if (!rolling(mark, now) || !onFloor(victim, mark.y(), side, slack)) {
            return false;
        }
        double away = Math.hypot(victim.getX() - mark.x(), victim.getZ() - mark.z());
        return Math.abs(away - radius(mark, now)) < Math.max(HALF_WIDTH, mark.speed());
    }

    static boolean onFloor(LivingEntity victim, double floor, double side) {
        return onFloor(victim, floor, side, 0.0D);
    }

    private static boolean onFloor(LivingEntity victim, double floor, double side, double slack) {
        double height = (victim.getY() - floor) * side;
        return victim.onGround() && height < JUMP_CLEARANCE + slack && height > -BELOW - slack;
    }
}
