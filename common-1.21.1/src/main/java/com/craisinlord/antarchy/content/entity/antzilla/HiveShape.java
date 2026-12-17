package com.craisinlord.antarchy.content.entity.antzilla;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

public final class HiveShape {
    public static final double FLOOR = 38.0D;
    static final double STEP = 41.0D;
    static final double SHELF = 45.0D;
    public static final double RIM = 49.5D;
    static final double WALL = 51.5D;
    static final int WALL_HEIGHT = 18;
    static final int TUNNEL = 57;
    private static final double GALLERY = 54.0D;
    static final int LONGEST_EXIT = 88;
    public static final int FULL_HEIGHT = 35;
    static final int LOWEST_HEIGHT = 24;
    public static final int SHELF_HEIGHT = 7;
    private static final int STEP_HEIGHT = 4;
    private static final int SPRING = 13;
    public static final int MOUTHS = 16;
    static final int ARCHES = 8;
    private static final double MOUTH_HALF = 2.5D;
    private static final double MOUTH_TOP_HALF = 1.5D;
    static final int MOUTH_HEIGHT = 4;
    private static final double RAMP = 36.5D;
    private static final double RAMP_RISE = 0.7D;
    private static final double RAMP_HALF = 2.5D;
    private static final double CROWN = 6.0D;
    static final int LEDGES = 4;
    private static final double LEDGE = 41.0D;
    static final double LEDGE_HALF = 4.5D;

    private HiveShape() {
    }

    public static double mouthAngle(int mouth) {
        return (mouth + 0.5D) / MOUTHS * Math.PI * 2.0D;
    }

    static boolean climbable(int mouth) {
        return mouth % 2 == 0;
    }

    static double archAngle(int arch) {
        return arch * Math.PI * 2.0D / ARCHES;
    }

    static double ledgeAngle(int ledge) {
        return ledge * Math.PI * 2.0D / LEDGES;
    }

    static double besideLedge(double x, double z) {
        return Math.min(Math.abs(x), Math.abs(z));
    }

    private static int nearestMouth(double angle) {
        return Math.floorMod(Mth.floor(angle / (Math.PI * 2.0D) * MOUTHS), MOUTHS);
    }

    private static double beside(double x, double z, double angle) {
        return x * Math.cos(angle) - z * Math.sin(angle);
    }

    public static int floor(double x, double z) {
        double r = Math.sqrt(x * x + z * z);
        if (r < RAMP) {
            return 0;
        }
        if (r >= LEDGE && besideLedge(x, z) <= LEDGE_HALF) {
            return SHELF_HEIGHT;
        }
        int shelf = r >= SHELF ? SHELF_HEIGHT : r >= STEP ? STEP_HEIGHT : r >= FLOOR ? 1 : 0;
        int mouth = nearestMouth(Math.atan2(x, z));
        if (climbable(mouth) && Math.abs(beside(x, z, mouthAngle(mouth))) <= RAMP_HALF) {
            return Math.max(shelf, Math.min(SHELF_HEIGHT, Mth.floor((r - RAMP) * RAMP_RISE) + 1));
        }
        return shelf;
    }

    static int ceiling(double r, int height) {
        return Mth.floor(SPRING + (height - SPRING) * Math.sqrt(Math.max(0.0D, 1.0D - Mth.square(r / (RIM + 1.0D)))));
    }

    static double mouthOffset(double x, double z) {
        return Math.abs(beside(x, z, mouthAngle(nearestMouth(Math.atan2(x, z)))));
    }

    static int tunnelLength(double x, double z, int[] exits) {
        int mouth = nearestMouth(Math.atan2(x, z));
        return climbable(mouth) ? exits[mouth / 2] : TUNNEL;
    }

    static boolean inTunnel(double x, double z, double r, int y, int[] exits) {
        if (r > tunnelLength(x, z, exits) || y < SHELF_HEIGHT || y >= SHELF_HEIGHT + MOUTH_HEIGHT) {
            return false;
        }
        if (inRingPassage(r)) {
            return true;
        }
        boolean narrow = r > TUNNEL || y == SHELF_HEIGHT + MOUTH_HEIGHT - 1;
        return mouthOffset(x, z) <= (narrow ? MOUTH_TOP_HALF : MOUTH_HALF);
    }

    private static boolean inRingPassage(double r) {
        return r >= GALLERY && r <= TUNNEL;
    }

    static boolean inArena(double x, double z, double r, int[] exits) {
        if (r <= TUNNEL + 1.0D) {
            return true;
        }
        return mouthOffset(x, z) <= MOUTH_HALF + 1.0D && r <= tunnelLength(x, z, exits) + 1.0D;
    }

    static boolean nearTunnel(double x, double z, double r, double up) {
        return up > SHELF_HEIGHT - 1 && up < SHELF_HEIGHT + MOUTH_HEIGHT + 1
                && (r <= TUNNEL + 1.0D || r < LONGEST_EXIT && mouthOffset(x, z) <= MOUTH_HALF + 0.5D);
    }

    static boolean onTunnelFrame(double x, double z, double r, int y) {
        double offset = mouthOffset(x, z);
        int up = y - SHELF_HEIGHT;
        if (r >= RIM + 1.0D || up < 0 || up > MOUTH_HEIGHT) {
            return false;
        }
        boolean lintel = up == MOUTH_HEIGHT;
        if (lintel) {
            return offset <= MOUTH_TOP_HALF + 0.5D;
        }
        boolean roundedCorner = up == MOUTH_HEIGHT - 1;
        return offset > (roundedCorner ? MOUTH_TOP_HALF : MOUTH_HALF) && offset <= MOUTH_HALF + 1.0D;
    }

    static List<BlockPos> arches(int height) {
        Set<BlockPos> blocks = new LinkedHashSet<>();
        for (double r = RIM - 1.0D; r >= CROWN; r -= 0.5D) {
            int top = ceiling(r, height) - 1;
            int bottom = r > RIM - 2.0D ? SHELF_HEIGHT : Math.min(top - 1, ceiling(r + 0.5D, height) - 2);
            double half = Mth.lerp(r / RIM, 0.6D, 1.3D);
            for (int arch = 0; arch < ARCHES; arch++) {
                double sin = Math.sin(archAngle(arch));
                double cos = Math.cos(archAngle(arch));
                for (double side = -half; side <= half; side += 0.5D) {
                    int x = Mth.floor(sin * r + cos * side + 0.5D);
                    int z = Mth.floor(cos * r - sin * side + 0.5D);
                    for (int y = bottom; y <= top; y++) {
                        blocks.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return new ArrayList<>(blocks);
    }
}
