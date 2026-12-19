package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class HeadRest {
    private static final double INSET = 5.0D;
    private static final double REACH = 3.0D;
    private static final double LOWEST = 2.0D;
    private static final int[][] AROUND = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private HeadRest() {
    }

    static Vec3 near(ServerLevel level, Vec3 want, boolean under) {
        QueenCageLayout cage = cage(level, want, under);
        return cage == null ? onTerrain(level, want, under) : onPlate(QueenCagePlates.of(level, cage), want, under);
    }

    static boolean lost(ServerLevel level, Vec3 rest, boolean under) {
        QueenCageLayout cage = cage(level, rest, under);
        if (cage == null) {
            return false;
        }
        int plate = cage.plateIndex(Mth.floor(rest.x), Mth.floor(rest.z));
        QueenCagePlates plates = QueenCagePlates.of(level, cage);
        return plate >= 0 && (plates.broken(plate) || plates.moving(plate));
    }

    @Nullable
    private static QueenCageLayout cage(ServerLevel level, Vec3 at, boolean under) {
        return Math.abs(at.y) > QueenCageLayout.PLATE ? null : QueenCageLayout.containing(level, at.x, under ? -1.0D : 1.0D, at.z);
    }

    private static Vec3 onPlate(QueenCagePlates plates, Vec3 want, boolean under) {
        double side = under ? -1.0D : 1.0D;
        double room = QueenCageLayout.PLATE * 0.5D - INSET;
        Vec3 best = new Vec3(want.x, side, want.z);
        double closest = Double.MAX_VALUE;
        for (int plate = 0; plate < QueenCagePlates.COUNT; plate++) {
            if (plates.broken(plate) || plates.moving(plate)) {
                continue;
            }
            Vec3 middle = plates.middle(plate);
            Vec3 spot = new Vec3(Math.max(middle.x - room, Math.min(middle.x + room, want.x)), side, Math.max(middle.z - room, Math.min(middle.z + room, want.z)));
            double distance = spot.subtract(want).horizontalDistanceSqr();
            if (distance < closest) {
                closest = distance;
                best = spot;
            }
        }
        return best;
    }

    private static Vec3 onTerrain(ServerLevel level, Vec3 want, boolean under) {
        double up = under ? -1.0D : 1.0D;
        double floor = GroundSurface.height(level, Mth.floor(want.x), Mth.floor(want.z), want.y, under);
        if (Double.isNaN(floor)) {
            return want;
        }
        double lowest = floor;
        for (int[] way : AROUND) {
            double beside = GroundSurface.height(level, Mth.floor(want.x + way[0] * REACH), Mth.floor(want.z + way[1] * REACH), floor, under);
            double drop = (floor - beside) * up;
            if (!Double.isNaN(beside) && drop <= LOWEST && (lowest - beside) * up > 0.0D) {
                lowest = beside;
            }
        }
        return new Vec3(want.x, lowest, want.z);
    }
}
