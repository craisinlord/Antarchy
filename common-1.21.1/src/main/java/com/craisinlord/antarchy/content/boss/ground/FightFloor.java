package com.craisinlord.antarchy.content.boss.ground;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.ArrayDeque;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FightFloor {
    public static final int RADIUS = 30;
    private static final int SIZE = RADIUS * 2 + 1;
    private static final int LEVEL_SAMPLE_RADIUS = 14;
    private static final double WALL_RISE = 1.0D;
    private static final double MAX_DROP = 2.5D;
    private static final double MAX_STEP = 1.1D;
    private static final double REACH_STEP = 0.25D;
    private static final double SHELL_CLEARANCE = 1.6D;
    private static final int OPEN_SKY_BLOCKS = 40;

    private final Level level;
    private final boolean upsideDown;
    private final int originX;
    private final int originZ;
    private final double base;
    private final double[] heights = new double[SIZE * SIZE];
    private final boolean[] open = new boolean[SIZE * SIZE];
    private int cells;
    private Vec3 middle;

    private FightFloor(Level level, Vec3 center, boolean upsideDown) {
        this.level = level;
        this.upsideDown = upsideDown;
        this.originX = Mth.floor(center.x) - RADIUS;
        this.originZ = Mth.floor(center.z) - RADIUS;
        Arrays.fill(this.heights, Double.NaN);
        this.base = this.readHeights(center.y);
        this.middle = center;
        this.flood(center);
    }

    public static FightFloor scan(Level level, Vec3 center) {
        return new FightFloor(level, center, false);
    }

    public static FightFloor scan(Level level, Vec3 center, boolean upsideDown) {
        return new FightFloor(level, center, upsideDown);
    }

    public boolean upsideDown() {
        return this.upsideDown;
    }

    private double readHeights(double y) {
        Int2IntOpenHashMap counts = new Int2IntOpenHashMap();
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                double height = GroundSurface.height(this.level, this.originX + i, this.originZ + j, y, this.upsideDown);
                this.heights[i * SIZE + j] = height;
                if (!Double.isNaN(height) && Math.abs(i - RADIUS) <= LEVEL_SAMPLE_RADIUS && Math.abs(j - RADIUS) <= LEVEL_SAMPLE_RADIUS) {
                    counts.addTo(Mth.floor(height + 0.01D), 1);
                }
            }
        }
        int common = Mth.floor(y + 0.01D);
        int most = 0;
        for (Int2IntOpenHashMap.Entry entry : counts.int2IntEntrySet()) {
            if (entry.getIntValue() > most) {
                most = entry.getIntValue();
                common = entry.getIntKey();
            }
        }
        return Math.abs(common - y) <= 1.5D ? common : y;
    }

    private void flood(Vec3 center) {
        int start = this.nearestWalkable(RADIUS, RADIUS);
        if (start < 0) {
            return;
        }
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(start);
        this.open[start] = true;
        double sumX = 0.0D;
        double sumZ = 0.0D;
        while (!queue.isEmpty()) {
            int cell = queue.poll();
            int i = cell / SIZE;
            int j = cell % SIZE;
            this.cells++;
            sumX += this.originX + i + 0.5D;
            sumZ += this.originZ + j + 0.5D;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                int ni = i + direction.getStepX();
                int nj = j + direction.getStepZ();
                if (ni < 0 || nj < 0 || ni >= SIZE || nj >= SIZE) {
                    continue;
                }
                int next = ni * SIZE + nj;
                if (!this.open[next] && this.walkable(ni, nj) && Math.abs(this.heights[next] - this.heights[cell]) <= MAX_STEP) {
                    this.open[next] = true;
                    queue.add(next);
                }
            }
        }
        Vec3 average = new Vec3(sumX / this.cells, center.y, sumZ / this.cells);
        Vec3 nearest = this.nearestOpen(average.x, average.z);
        this.middle = nearest == null ? center : nearest;
    }

    private int nearestWalkable(int i, int j) {
        for (int ring = 0; ring <= 3; ring++) {
            for (int di = -ring; di <= ring; di++) {
                for (int dj = -ring; dj <= ring; dj++) {
                    if (this.walkable(i + di, j + dj)) {
                        return (i + di) * SIZE + j + dj;
                    }
                }
            }
        }
        return -1;
    }

    private boolean walkable(int i, int j) {
        double height = this.heights[i * SIZE + j];
        if (Double.isNaN(height)) {
            return false;
        }
        int up = this.upsideDown ? -1 : 1;
        double rise = (height - this.base) * up;
        if (rise >= WALL_RISE || rise < -MAX_DROP) {
            return false;
        }
        BlockPos feet = BlockPos.containing(this.originX + i, height + 0.01D * up, this.originZ + j);
        return GroundSurface.shape(this.level, feet.relative(Direction.Axis.Y, up)).isEmpty() && !this.level.getFluidState(feet).is(FluidTags.LAVA);
    }

    private int cell(double x, double z) {
        int i = Mth.floor(x) - this.originX;
        int j = Mth.floor(z) - this.originZ;
        return i < 0 || j < 0 || i >= SIZE || j >= SIZE ? -1 : i * SIZE + j;
    }

    public int openCells() {
        return this.cells;
    }

    public Vec3 middle() {
        return this.middle;
    }

    public boolean open(double x, double z) {
        int cell = this.cell(x, z);
        return cell >= 0 && this.open[cell];
    }

    public void close(double x, double z) {
        int cell = this.cell(x, z);
        if (cell >= 0 && this.open[cell]) {
            this.open[cell] = false;
            this.cells--;
        }
    }

    public double height(double x, double z) {
        int cell = this.cell(x, z);
        return cell < 0 || Double.isNaN(this.heights[cell]) ? this.base : this.heights[cell];
    }

    public Vec3 onGround(double x, double z) {
        return new Vec3(x, this.height(x, z), z);
    }

    public double reach(Vec3 from, double angle, double limit) {
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double distance = 0.0D;
        while (distance < limit) {
            double ahead = distance + REACH_STEP + SHELL_CLEARANCE;
            if (!this.open(from.x + sin * ahead, from.z + cos * ahead)) {
                break;
            }
            distance += REACH_STEP;
        }
        return distance;
    }

    public boolean openSky(double x, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int up = this.upsideDown ? -1 : 1;
        int y = this.upsideDown ? Mth.floor(this.height(x, z) - 0.01D) : Mth.ceil(this.height(x, z) + 0.01D);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int rise = 1; rise <= OPEN_SKY_BLOCKS; rise++) {
                    if (!GroundSurface.shape(this.level, pos.set(Mth.floor(x) + dx, y + rise * up, Mth.floor(z) + dz)).isEmpty()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    @Nullable
    public Vec3 nearestOpen(double x, double z) {
        return this.nearest(x, z, false);
    }

    @Nullable
    public Vec3 nearestUnderSky(double x, double z) {
        return this.nearest(x, z, true);
    }

    @Nullable
    private Vec3 nearest(double x, double z, boolean sky) {
        if (this.open(x, z) && (!sky || this.openSky(x, z))) {
            return this.onGround(x, z);
        }
        Vec3 best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int cell = 0; cell < this.open.length; cell++) {
            if (!this.open[cell]) {
                continue;
            }
            double cx = this.originX + cell / SIZE + 0.5D;
            double cz = this.originZ + cell % SIZE + 0.5D;
            double distance = Mth.square(cx - x) + Mth.square(cz - z);
            if (distance < bestDistance && (!sky || this.openSky(cx, cz))) {
                bestDistance = distance;
                best = new Vec3(cx, this.heights[cell], cz);
            }
        }
        return best;
    }
}
