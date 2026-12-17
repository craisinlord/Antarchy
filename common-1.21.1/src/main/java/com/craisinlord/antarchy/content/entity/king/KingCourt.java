package com.craisinlord.antarchy.content.entity.king;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The eight-sided floor he fights on. Away from his tree it is only a shape on the ground. */
public record KingCourt(Vec3 centre, boolean wild) {
    public static final double HALF = 38.0D;
    private static final double PERCH = 47.0D;
    private static final double CORNER = Math.sqrt(0.5D);
    private static final Vec3 TRUNK = new Vec3(-0.83D, 0.0D, -0.56D);
    private static final double TRUNK_SIDE = 0.75D;

    /** How far out a spot is, measured so that every edge of the floor is equally far. */
    public static double out(double x, double z) {
        double across = Math.abs(x);
        double along = Math.abs(z);
        return Math.max(Math.max(across, along), (across + along) * CORNER);
    }

    double out(Vec3 at) {
        return out(at.x - this.centre.x, at.z - this.centre.z);
    }

    Vec3 inside(Vec3 at, double margin) {
        double out = this.out(at);
        double most = HALF - margin;
        if (out <= most) {
            return at;
        }
        double share = most / out;
        return new Vec3(this.centre.x + (at.x - this.centre.x) * share, at.y, this.centre.z + (at.z - this.centre.z) * share);
    }

    /** Where he can stand: round the outside, but not where the trunk is. */
    List<Vec3> perches() {
        List<Vec3> perches = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double angle = Mth.TWO_PI * i / 8.0D;
            Vec3 way = new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
            if (this.wild || way.dot(TRUNK) < TRUNK_SIDE) {
                perches.add(this.centre.add(way.scale(PERCH)));
            }
        }
        return perches;
    }
}
