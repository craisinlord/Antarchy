package com.craisinlord.antarchy.content.client.vfx;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class AntzillaStrokes {
    private static final double BOLT_JUMPS = 7.0D;
    private static final double ARC_SECONDS = 0.58D;

    private AntzillaStrokes() {
    }

    static double rnd(double seed) {
        double s = Math.sin(seed * 127.1D + 311.7D) * 43758.5453D;
        return s - Math.floor(s);
    }

    static double clamp(double value) {
        return Math.clamp(value, 0.0D, 1.0D);
    }

    static double wrap(double value) {
        return value - Math.floor(value);
    }

    static Vec3 unit(double seed) {
        double z = rnd(seed) * 2.0D - 1.0D;
        double turn = rnd(seed + 41.0D) * Mth.TWO_PI;
        double ring = Math.sqrt(1.0D - z * z);
        return new Vec3(ring * Math.cos(turn), z, ring * Math.sin(turn));
    }

    static String bolt(int which) {
        return switch (Math.floorMod(which, 3)) {
            case 0 -> "bolt_1";
            case 1 -> "bolt_2";
            default -> "bolt_3";
        };
    }

    static String rock(int which) {
        return switch (Math.floorMod(which, 3)) {
            case 0 -> "rock_1";
            case 1 -> "rock_2";
            default -> "rock_3";
        };
    }

    static void bolts(VfxPen pen, Vec3 at, double radius, double size, int count, double time, double seed, boolean upward, double alpha) {
        for (int i = 0; i < count; i++) {
            double step = time * BOLT_JUMPS + i * 0.37D;
            double jump = Math.floor(step);
            double h = seed + i * 7.7D + jump * 3.1D;
            if (rnd(h) < 0.25D) {
                continue;
            }
            Vec3 d = unit(h + 2.0D);
            if (upward) {
                d = new Vec3(d.x, Math.abs(d.y), d.z);
            }
            pen.at(bolt((int) (rnd(h + 5.0D) * 3.0D)), at.add(d.scale(radius + size))).size(size * 0.5D, size).upright(d)
                    .alpha(0.95D * (1.0D - (step - jump) * 0.6D) * alpha).draw();
        }
    }

    static void arcs(VfxPen pen, Vec3 at, double size, double time, double seed) {
        double k = Math.floor(time / ARC_SECONDS);
        pen.at("arc", at).size(size).frame(time / ARC_SECONDS - k).turn(rnd(seed + k) * 360.0D).alpha(0.92D).draw();
    }

    static void star(VfxPen pen, Vec3 at, double size, double s, double length) {
        if (s >= 0.0D && s < length) {
            pen.at("burst", at).size(size).frame(s / length).draw();
        }
    }

    static void floorWave(VfxPen pen, String texture, Vec3 at, double size, double s, double length, double alpha) {
        if (s >= 0.0D && s < length) {
            pen.at(texture, at).size(spread(size, s / length)).flat().alpha(alpha * (1.0D - s / length)).draw();
        }
    }

    static void airWave(VfxPen pen, String texture, Vec3 at, Vec3 direction, double size, double s, double length, double alpha) {
        if (s >= 0.0D && s < length) {
            pen.at(texture, at).size(spread(size, s / length)).facing(direction).alpha(alpha * (1.0D - s / length)).draw();
        }
    }

    private static double spread(double size, double share) {
        return size * (1.0D - Math.pow(1.0D - share, 2.2D));
    }

    static void embers(VfxPen pen, Vec3 at, double floor, int count, double speed, double s, double length, double seed, double size) {
        if (s < 0.0D || s > length) {
            return;
        }
        int n = pen.count(count);
        double flown = (1.0D - Math.exp(-1.5D * s)) / 1.5D;
        for (int i = 0; i < n; i++) {
            Vec3 d = unit(seed + i * 3.3D);
            double v = speed * (0.5D + rnd(seed + i) * 0.9D) * flown;
            double y = at.y + Math.abs(d.y) * 1.2D * v - 4.5D * s * s;
            if (y >= floor) {
                pen.at("ember", at.x + d.x * v, y, at.z + d.z * v).size(size * 0.6D, size * 1.2D).turn(rnd(seed + i * 2.0D) * 360.0D + s * 90.0D)
                        .alpha(1.0D - s / length).draw();
            }
        }
    }

    static void chunks(VfxPen pen, Vec3 at, double floor, int count, double speed, double s, double length, double seed, double size) {
        if (s < 0.0D || s > length) {
            return;
        }
        int n = pen.count(count);
        for (int i = 0; i < n; i++) {
            double a = rnd(seed + i * 5.1D) * Mth.TWO_PI;
            double v = speed * (0.4D + rnd(seed + i * 2.0D) * 0.8D) * s;
            double y = at.y + speed * (0.6D + rnd(seed + i * 3.0D) * 0.8D) * s - 11.0D * s * s;
            if (y > floor - 0.2D) {
                pen.at(rock(i), at.x + Math.cos(a) * v, y, at.z + Math.sin(a) * v).size(size * (0.6D + rnd(seed + i * 7.0D) * 0.8D))
                        .turn((rnd(seed + i) - 0.5D) * 700.0D * s).alpha(clamp((length - s) * 4.0D)).draw();
            }
        }
    }

    static void cloud(VfxPen pen, String texture, Vec3 at, int count, double size, double s, double length, double seed) {
        if (s < 0.0D || s > length) {
            return;
        }
        int n = pen.count(count);
        double f = s / length;
        double out = 1.0D - (1.0D - f) * (1.0D - f);
        for (int i = 0; i < n; i++) {
            double a = i / (double) n * Mth.TWO_PI + seed;
            double q = size * (0.3D + out * (1.0D + rnd(seed + i) * 0.7D));
            double w = size * (0.36D + rnd(seed + i * 2.0D) * 0.22D);
            pen.at(texture, at.x + Math.cos(a) * q, at.y + w * 0.6D + size * out * rnd(seed + i * 3.0D) * 0.5D, at.z + Math.sin(a) * q)
                    .size(w).frame(f).alpha(clamp((1.0D - f) * 5.0D)).draw();
        }
    }

    static void gusts(VfxPen pen, Vec3 at, int count, double speed, double s, double length, double seed) {
        if (s < 0.0D || s > length) {
            return;
        }
        int n = pen.count(count);
        for (int i = 0; i < n; i++) {
            double a = i / (double) n * Mth.TWO_PI + rnd(seed + i);
            Vec3 d = new Vec3(Math.cos(a), 0.0D, Math.sin(a));
            double q = 2.0D + speed * (0.7D + rnd(seed + i * 3.0D) * 0.6D) * (1.0D - Math.exp(-2.0D * s)) * 0.5D;
            double w = 2.4D * (0.7D + rnd(seed + i * 5.0D) * 0.7D);
            pen.at("wind", at.x + d.x * q, at.y + 0.5D + rnd(seed + i * 4.0D) * 1.6D, at.z + d.z * q).size(w, w * 0.16D).along(d)
                    .alpha(0.7D * clamp(s * 20.0D) * clamp((length - s) / length * 1.6D)).draw();
        }
    }
}
