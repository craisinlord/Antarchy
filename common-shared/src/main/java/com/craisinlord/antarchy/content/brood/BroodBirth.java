package com.craisinlord.antarchy.content.brood;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public record BroodBirth(double age, Vec3 landing, Direction facing, int egg) {
    public static final int GROW_TICKS = 35;
    public static final int FLIGHT_TICKS = 15;
    public static final int TOTAL_TICKS = GROW_TICKS + FLIGHT_TICKS;
    public static final int MOUTH_OPENS = GROW_TICKS - 5;
    private static final double SAC_WIDTH = 0.4D;
    private static final double SAC_HEIGHT = 0.8D;
    private static final double SAC_MIDDLE = 0.7D;
    private static final double MOUTH_HEIGHT = 1.45D;
    private static final double ARC = 1.1D;
    private static final double SMALLEST = 0.25D;
    private static final double EGG_SHARE = 0.4D;
    private static final double[][] EGGS = {
            {3, 9, -8.5}, {-3, 15, -8.5}, {-8.5, 10, -2}, {8.5, 13, 2}, {-8.5, 16, 3}, {8.5, 8, -3}
    };

    public static BroodBirth of(BlockPos womb, Direction facing, BlockPos landing, long born, double now, int egg) {
        Vec3 land = new Vec3(landing.getX() - womb.getX() + 0.5D, landing.getY() - womb.getY(), landing.getZ() - womb.getZ() + 0.5D);
        return new BroodBirth(now - (born - TOTAL_TICKS), land, facing, Math.min(egg, EGGS.length));
    }

    public boolean flying() {
        return this.age >= GROW_TICKS;
    }

    public boolean fromEgg() {
        return this.egg > 0;
    }

    public boolean insideSac() {
        return !this.fromEgg() && !this.flying();
    }

    public float growth() {
        return (float) share(this.age / GROW_TICKS);
    }

    private static double share(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    private double flight() {
        return share((this.age - GROW_TICKS) / FLIGHT_TICKS);
    }

    public static double fitsSac(double width, double height) {
        return Math.min(1.0D, Math.min(SAC_WIDTH / width, SAC_HEIGHT / height));
    }

    public float scale(double width, double height) {
        double fits = fitsSac(width, height);
        if (this.insideSac()) {
            double grown = Math.sin(this.growth() * Math.PI / 2.0D);
            double beat = 1.0D + 0.05D * Math.sin(this.age * 0.7D);
            return (float) (fits * Mth.lerp(grown, SMALLEST, 1.0D) * beat);
        }
        double first = this.fromEgg() ? fits * EGG_SHARE : fits;
        double left = 1.0D - this.flight();
        return (float) Mth.lerp(1.0D - left * left, first, 1.0D);
    }

    public Vec3 feet(double width, double height) {
        if (this.insideSac()) {
            double middle = SAC_MIDDLE - height * this.scale(width, height) * 0.5D;
            double rise = share((this.age - MOUTH_OPENS) / (GROW_TICKS - MOUTH_OPENS));
            return new Vec3(0.5D, Mth.lerp(rise * rise, middle, MOUTH_HEIGHT), 0.5D);
        }
        double flight = this.flight();
        Vec3 from = this.fromEgg() ? eggAt(this.egg, this.facing) : new Vec3(0.5D, MOUTH_HEIGHT, 0.5D);
        return from.lerp(this.landing, flight).add(0.0D, ARC * 4.0D * flight * (1.0D - flight), 0.0D);
    }

    public float yaw() {
        float out = yawTo(this.landing.x - 0.5D, this.landing.z - 0.5D);
        return this.insideSac() ? out + 20.0F * Mth.sin((float) this.age * 0.45F) : out;
    }

    public Quaternionf tilt() {
        double up = this.insideSac() ? 1.0D : this.fromEgg() ? 0.0D : 1.0D - share(this.flight() * 1.6D);
        float yaw = (float) Math.toRadians(this.yaw());
        return new Quaternionf().rotateY(-yaw).rotateX((float) (-Math.PI / 2.0D * up)).rotateY(yaw);
    }

    public static float yawTo(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    public float eggSwell() {
        return this.fromEgg() && !this.flying() ? 1.0F + this.growth() * (0.35F + 0.12F * Mth.sin((float) this.age * 1.3F)) : 1.0F;
    }

    public static Vec3 mouth(BlockPos womb) {
        return new Vec3(womb.getX() + 0.5D, womb.getY() + MOUTH_HEIGHT, womb.getZ() + 0.5D);
    }

    public static Vec3 eggAt(int egg, Direction facing) {
        double[] at = EGGS[Math.max(1, Math.min(EGGS.length, egg)) - 1];
        double x = at[0] / 16.0D;
        double z = at[2] / 16.0D;
        double turned = switch (facing) {
            case EAST -> -z;
            case SOUTH -> -x;
            case WEST -> z;
            default -> x;
        };
        double deep = switch (facing) {
            case EAST -> x;
            case SOUTH -> -z;
            case WEST -> -x;
            default -> z;
        };
        return new Vec3(0.5D + turned, at[1] / 16.0D, 0.5D + deep);
    }
}
