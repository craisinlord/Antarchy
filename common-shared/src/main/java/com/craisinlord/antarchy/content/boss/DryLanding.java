package com.craisinlord.antarchy.content.boss;

import com.craisinlord.anthology.boss.ground.GroundSurface;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class DryLanding {
    private static final int REACH = 20;
    private static final int SPACING = 2;
    private static final double CLOSEST = 5.0D;
    private static final double LEVEL_STEP = 1.1D;
    private static final int RIM_SAMPLES = 8;
    private static final int MOST_ROUTES = 12;
    private static final double TRIED_APART = 4.0D;
    private static final double[] LIFTS = {5.0D, 9.0D, 14.0D, 20.0D};
    private static final double SAMPLE_LENGTH = 0.75D;
    private static final double SIDE_SLACK = 0.25D;
    private static final double FOOT_SLACK = 0.6D;
    private static final List<int[]> OFFSETS = offsets();

    private DryLanding() {
    }

    private static List<int[]> offsets() {
        List<int[]> found = new ArrayList<>();
        for (int dx = -REACH; dx <= REACH; dx += SPACING) {
            for (int dz = -REACH; dz <= REACH; dz += SPACING) {
                double distance = Math.hypot(dx, dz);
                if (distance >= CLOSEST && distance <= REACH) {
                    found.add(new int[] {dx, dz});
                }
            }
        }
        found.sort(Comparator.comparingInt(offset -> offset[0] * offset[0] + offset[1] * offset[1]));
        return List.copyOf(found);
    }

    @Nullable
    public static Vec3 spot(Level level, Vec3 wanted, double radius, int height) {
        return search(level, wanted, radius, height, spot -> true);
    }

    @Nullable
    public static Arc route(Entity body, Vec3 wanted, double radius, int height) {
        Arc[] found = new Arc[1];
        List<Vec3> tried = new ArrayList<>();
        search(body.level(), wanted, radius, height, spot -> {
            if (tried.size() >= MOST_ROUTES) {
                return true;
            }
            for (Vec3 before : tried) {
                if (before.distanceToSqr(spot) < TRIED_APART * TRIED_APART) {
                    return false;
                }
            }
            tried.add(spot);
            found[0] = over(body, spot);
            return found[0] != null;
        });
        return found[0];
    }

    @Nullable
    private static Vec3 search(Level level, Vec3 wanted, double radius, int height, Predicate<Vec3> accepted) {
        for (int[] offset : OFFSETS) {
            double x = Mth.floor(wanted.x) + offset[0] + 0.5D;
            double z = Mth.floor(wanted.z) + offset[1] + 0.5D;
            double ground = footing(level, x, z, wanted.y, height);
            if (Double.isNaN(ground) || !roomy(level, x, z, ground, radius, height)) {
                continue;
            }
            Vec3 spot = new Vec3(x, ground, z);
            if (accepted.test(spot)) {
                return spot;
            }
        }
        return null;
    }

    private static boolean roomy(Level level, double x, double z, double ground, double radius, int height) {
        for (int i = 0; i < RIM_SAMPLES; i++) {
            double angle = i * Math.PI * 2.0D / RIM_SAMPLES;
            double rim = footing(level, x + Math.sin(angle) * radius, z + Math.cos(angle) * radius, ground, height);
            if (Double.isNaN(rim) || Math.abs(rim - ground) > LEVEL_STEP) {
                return false;
            }
        }
        return true;
    }

    private static double footing(Level level, double x, double z, double reference, int height) {
        double ground = GroundSurface.height(level, Mth.floor(x), Mth.floor(z), reference);
        if (Double.isNaN(ground)) {
            return Double.NaN;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int feet = Mth.ceil(ground - 0.01D);
        for (int rise = 0; rise < height; rise++) {
            pos.set(Mth.floor(x), feet + rise, Mth.floor(z));
            if (!level.getFluidState(pos).isEmpty() || !GroundSurface.shape(level, pos).isEmpty()) {
                return Double.NaN;
            }
        }
        return ground;
    }

    @Nullable
    private static Arc over(Entity body, Vec3 to) {
        Vec3 from = body.position();
        double top = Math.max(from.y, to.y);
        for (double lift : LIFTS) {
            Arc arc = new Arc(from, new Vec3(from.x, top + lift, from.z), new Vec3(to.x, top + lift, to.z), to);
            if (arc.clear(body)) {
                return arc;
            }
        }
        return null;
    }

    public record Arc(Vec3 from, Vec3 above, Vec3 beyond, Vec3 to) {
        public Vec3 at(double part) {
            double left = 1.0D - part;
            return this.from.scale(left * left * left)
                    .add(this.above.scale(3.0D * left * left * part))
                    .add(this.beyond.scale(3.0D * left * part * part))
                    .add(this.to.scale(part * part * part));
        }

        public double length() {
            return this.from.distanceTo(this.to) + (this.above.y - this.from.y + this.beyond.y - this.to.y) * 0.6D;
        }

        private boolean clear(Entity body) {
            AABB box = body.getBoundingBox();
            AABB core = new AABB(box.minX + SIDE_SLACK, box.minY + FOOT_SLACK, box.minZ + SIDE_SLACK,
                    box.maxX - SIDE_SLACK, box.maxY - 0.1D, box.maxZ - SIDE_SLACK);
            int samples = Mth.ceil(this.length() / SAMPLE_LENGTH);
            for (int i = 1; i <= samples; i++) {
                if (body.level().getBlockCollisions(body, core.move(this.at((double) i / samples).subtract(body.position()))).iterator().hasNext()) {
                    return false;
                }
            }
            return true;
        }
    }
}
