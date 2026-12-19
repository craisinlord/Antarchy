package com.craisinlord.antarchy.content.entity.jerry;

import com.craisinlord.antarchy.content.entity.JerryEntity;
import net.minecraft.world.phys.Vec3;

public final class JerryThrow {
    private static final double AIR_DRAG = 0.91D;
    private static final double FALL_DRAG = 0.98D;
    private static final double TERMINAL = 3.92D;
    private static final double LOWEST_START = 0.12D;
    private static final int LONGEST = 40;

    private JerryThrow() {
    }

    public static void go(JerryEntity jerry, Vec3 to, int ticks) {
        Vec3 way = jerry.toLocal(to.subtract(jerry.position()));
        int flight = ticks;
        while (flight < LONGEST && rise(way.y, flight) < LOWEST_START) {
            flight++;
        }
        double along = (1.0D - AIR_DRAG) / (1.0D - Math.pow(AIR_DRAG, flight));
        jerry.launch(new Vec3(way.x * along, rise(way.y, flight), way.z * along));
    }

    public static int fallTicks(double height) {
        int ticks = 1;
        while (ticks < LONGEST && TERMINAL * (ticks - (1.0D - Math.pow(FALL_DRAG, ticks)) / (1.0D - FALL_DRAG)) < height) {
            ticks++;
        }
        return ticks;
    }

    private static double rise(double height, int ticks) {
        return (height + TERMINAL * ticks) * (1.0D - FALL_DRAG) / (1.0D - Math.pow(FALL_DRAG, ticks)) - TERMINAL;
    }
}
