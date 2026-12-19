package com.craisinlord.antarchy.content.worldgen.thoraxis;

import java.util.List;
import java.util.ArrayList;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerSite;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record QueenCageLayout(long id, int centerX, int centerZ) {
    public static final int PLATES = 5;
    public static final int PLATE = 12;
    public static final int PITCH = PLATE + 1;
    public static final int HALF = (PLATES * PITCH + 1) / 2;
    public static final int LEDGE = 7;
    public static final int FLOOR_HALF = HALF + 21;
    public static final int CAGE_HEIGHT = 40;
    public static final int SIDES = 6;
    public static final double[][] PROFILE = {{0.0D, 45.0D}, {16.0D, 41.0D}, {30.0D, 30.0D}, {40.0D, 14.0D}};
    public static final double CAGE_HALF = PROFILE[0][1] / Math.cos(Math.PI / SIDES);
    public static final double BAND = 6.0D;
    public static final double STANDING_RADIUS = 39.0D;
    public static final double KEEP_REACH = 16.0D;
    public static final double PULL_GROUND = 0.17D;
    public static final double PULL_AIR = 0.06D;
    public static final double PULL_LIMIT = 0.3D;
    public static final int SPAWN_DEPTH = 19;
    public static final int HOME_DEPTH = 3;
    public static final int MARKER_Y = 6;
    public static final int MARKER_Z = -72;
    public static final String GLIMMER_KIND = "queen_cage";
    private static final double[] NORMAL_X = new double[SIDES];
    private static final double[] NORMAL_Z = new double[SIDES];

    static {
        for (int side = 0; side < SIDES; side++) {
            double angle = Math.PI * 2.0D * side / SIDES;
            NORMAL_X[side] = Math.cos(angle);
            NORMAL_Z[side] = Math.sin(angle);
        }
    }

    public static QueenCageLayout custom(int centerX, int centerZ) {
        return new QueenCageLayout(mix(0x2545F4914F6CDD1DL, centerX, centerZ), centerX, centerZ);
    }

    private static long mix(long seed, int x, int z) {
        long value = seed ^ (long) x * 0x9E3779B97F4A7C15L ^ (long) z * 0xC2B2AE3D27D4EB4FL;
        value ^= value >>> 30;
        value *= 0xBF58476D1CE4E5B9L;
        value ^= value >>> 27;
        value *= 0x94D049BB133111EBL;
        return value ^ value >>> 31;
    }

    @Nullable
    public static QueenCageLayout containing(Level level, double x, double y, double z) {
        if (!(level instanceof ServerLevel server) || !ThoraxisUndersideManager.isThoraxis(level)
                || Math.abs(y) > CAGE_HEIGHT + 2) {
            return null;
        }
        for (QueenCageLayout cage : QueenCages.get(server).around(x, z)) {
            if (Math.abs(x - cage.centerX()) <= CAGE_HALF && Math.abs(z - cage.centerZ()) <= CAGE_HALF
                    && cage.inCage(x, y, z)) {
                return cage;
            }
        }
        return null;
    }

    @Nullable
    public static QueenCageLayout touching(ServerLevel level, Vec3 at, double reach) {
        for (QueenCageLayout cage : QueenCages.get(level).known()) {
            if (insideShape(at.x - cage.centerX(), height(at.y), at.z - cage.centerZ(), reach)) {
                return cage;
            }
        }
        return null;
    }

    public static QueenCageLayout flownIn(Level level, double x, double y, double z) {
        return Math.abs(y) > CAGE_HEIGHT + 2 ? null : containing(level, x, Math.signum(y), z);
    }

    public boolean stillHolds(double x, double y, double z) {
        return Math.abs(y) <= CAGE_HEIGHT + KEEP_REACH && hexDistance(x - this.centerX, z - this.centerZ) <= PROFILE[0][1] + KEEP_REACH;
    }

    public static boolean isInCage(Entity entity) {
        return containing(entity.level(), entity.getX(), entity.getY(), entity.getZ()) != null;
    }

    public static GlimmerSite glimmerSite() {
        return (level, pos) -> {
            QueenCageLayout cage = containing(level, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            if (cage == null) {
                return Optional.empty();
            }
            return Optional.of(new GlimmerSite.Match(cage.bounds(), GLIMMER_KIND, cage.center(), cage.spawnPos()));
        };
    }

    public BlockPos center() {
        return new BlockPos(this.centerX, 0, this.centerZ);
    }

    public BlockPos spawnPos() {
        return new BlockPos(this.centerX, -1 - SPAWN_DEPTH, this.centerZ);
    }

    public BlockPos homePos() {
        return new BlockPos(this.centerX, -HOME_DEPTH, this.centerZ);
    }

    public BlockPos markerPos() {
        return new BlockPos(this.centerX, MARKER_Y, this.centerZ + MARKER_Z);
    }

    public int low() {
        return -HALF;
    }

    public int high() {
        return HALF - 1;
    }

    public BoundingBox bounds() {
        int reach = (int) Math.ceil(CAGE_HALF) + 1;
        return new BoundingBox(this.centerX - reach, -CAGE_HEIGHT - 2, this.centerZ - reach,
                this.centerX + reach - 1, CAGE_HEIGHT + 1, this.centerZ + reach - 1);
    }

    public boolean onGrid(int x, int z) {
        int dx = x - this.centerX;
        int dz = z - this.centerZ;
        return dx >= this.low() && dx <= this.high() && dz >= this.low() && dz <= this.high();
    }

    public boolean isCrack(int x, int z) {
        return this.onGrid(x, z) && (Math.floorMod(x - this.centerX - this.low(), PITCH) == 0
                || Math.floorMod(z - this.centerZ - this.low(), PITCH) == 0);
    }

    public int plateIndex(int x, int z) {
        if (!this.onGrid(x, z) || this.isCrack(x, z)) {
            return -1;
        }
        int i = (x - this.centerX - this.low()) / PITCH;
        int k = (z - this.centerZ - this.low()) / PITCH;
        return i + k * PLATES;
    }

    public BoundingBox plateFootprint(int index) {
        int x0 = this.centerX + this.low() + 1 + (index % PLATES) * PITCH;
        int z0 = this.centerZ + this.low() + 1 + (index / PLATES) * PITCH;
        return new BoundingBox(x0, -1, z0, x0 + PLATE - 1, 0, z0 + PLATE - 1);
    }

    public int plateNear(double x, double z) {
        int i = Mth.clamp((int) Math.floor((x - this.centerX - this.low()) / PITCH), 0, PLATES - 1);
        int k = Mth.clamp((int) Math.floor((z - this.centerZ - this.low()) / PITCH), 0, PLATES - 1);
        return i + k * PLATES;
    }

    public double crackLine(int line, boolean alongX) {
        return (alongX ? this.centerZ : this.centerX) + this.low() + line * PITCH + 0.5D;
    }

    public Vec3 crackNear(Vec3 at) {
        double x = Mth.clamp(at.x, this.crackLine(0, false), this.crackLine(PLATES, false));
        double z = Mth.clamp(at.z, this.crackLine(0, true), this.crackLine(PLATES, true));
        double acrossX = this.crackLine((int) Math.round((x - this.crackLine(0, false)) / PITCH), false);
        double acrossZ = this.crackLine((int) Math.round((z - this.crackLine(0, true)) / PITCH), true);
        return Math.abs(acrossX - x) < Math.abs(acrossZ - z) ? new Vec3(acrossX, at.y, z) : new Vec3(x, at.y, acrossZ);
    }

    public boolean onFloor(double x, double z) {
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        return this.onGrid(blockX, blockZ) || this.onLedge(blockX, blockZ);
    }

    public static List<Integer> block(int middle) {
        List<Integer> plates = new ArrayList<>(9);
        for (int k = -1; k <= 1; k++) {
            for (int i = -1; i <= 1; i++) {
                plates.add(middle + i + k * PLATES);
            }
        }
        return plates;
    }

    public static boolean holdsBlock(int middle) {
        int i = middle % PLATES;
        int k = middle / PLATES;
        return middle >= 0 && i >= 1 && i <= PLATES - 2 && k >= 1 && k <= PLATES - 2;
    }

    public static int turnedOver(int plate, int middle) {
        return plate + 2 * (middle / PLATES - plate / PLATES) * PLATES;
    }

    public BlockPos plateCenter(int index) {
        BoundingBox box = this.plateFootprint(index);
        return new BlockPos(box.minX() + PLATE / 2, 0, box.minZ() + PLATE / 2);
    }

    public boolean onLedge(int x, int z) {
        int dx = x - this.centerX;
        int dz = z - this.centerZ;
        boolean inLedge = dx >= this.low() - LEDGE && dx <= this.high() + LEDGE && dz >= this.low() - LEDGE && dz <= this.high() + LEDGE;
        return inLedge && !this.onGrid(x, z);
    }

    public static double height(double y) {
        return Math.max(1.5D, Math.abs(y));
    }

    public static double radiusAt(double h) {
        if (h <= PROFILE[0][0]) {
            return PROFILE[0][1];
        }
        for (int ring = 1; ring < PROFILE.length; ring++) {
            if (h <= PROFILE[ring][0]) {
                double t = (h - PROFILE[ring - 1][0]) / (PROFILE[ring][0] - PROFILE[ring - 1][0]);
                return PROFILE[ring - 1][1] + (PROFILE[ring][1] - PROFILE[ring - 1][1]) * t;
            }
        }
        return PROFILE[PROFILE.length - 1][1];
    }

    public static int side(double dx, double dz) {
        int best = 0;
        double reach = Double.NEGATIVE_INFINITY;
        for (int side = 0; side < SIDES; side++) {
            double along = dx * NORMAL_X[side] + dz * NORMAL_Z[side];
            if (along > reach) {
                reach = along;
                best = side;
            }
        }
        return best;
    }

    public static double hexDistance(double dx, double dz) {
        int side = side(dx, dz);
        return dx * NORMAL_X[side] + dz * NORMAL_Z[side];
    }

    public static boolean insideShape(double dx, double h, double dz) {
        return insideShape(dx, h, dz, 0.0D);
    }

    public static boolean insideShape(double dx, double h, double dz, double grow) {
        if (h > CAGE_HEIGHT + grow) {
            return false;
        }
        return hexDistance(dx, dz) <= radiusAt(Math.min(h, CAGE_HEIGHT)) + grow;
    }

    public boolean inBand(double x, double y, double z) {
        double dx = x - this.centerX;
        double dz = z - this.centerZ;
        double h = height(y);
        if (h > CAGE_HEIGHT + BAND) {
            return false;
        }
        double beyond = hexDistance(dx, dz) - radiusAt(Math.min(h, CAGE_HEIGHT));
        return beyond <= BAND && (beyond > 0.0D || h > CAGE_HEIGHT);
    }

    public Vec3 heldInside(Vec3 pos) {
        double y = Math.max(-CAGE_HEIGHT, Math.min(CAGE_HEIGHT, pos.y));
        double dx = pos.x - this.centerX;
        double dz = pos.z - this.centerZ;
        double radius = radiusAt(height(y)) - 1.0E-3D;
        for (int side = 0; side < SIDES; side++) {
            double over = dx * NORMAL_X[side] + dz * NORMAL_Z[side] - radius;
            if (over > 0.0D) {
                dx -= NORMAL_X[side] * over;
                dz -= NORMAL_Z[side] * over;
            }
        }
        return new Vec3(this.centerX + dx, y, this.centerZ + dz);
    }

    public Vec3 pushedOut(Vec3 pos, double gap) {
        double dx = pos.x - this.centerX;
        double dz = pos.z - this.centerZ;
        int side = side(dx, dz);
        double out = radiusAt(Math.min(height(pos.y), CAGE_HEIGHT)) + gap - hexDistance(dx, dz);
        return out <= 0.0D ? pos : pos.add(NORMAL_X[side] * out, 0.0D, NORMAL_Z[side] * out);
    }

    public Vec3 standingInside(Vec3 pos) {
        double dx = pos.x - this.centerX;
        double dz = pos.z - this.centerZ;
        for (int side = 0; side < SIDES; side++) {
            double over = dx * NORMAL_X[side] + dz * NORMAL_Z[side] - STANDING_RADIUS;
            if (over > 0.0D) {
                dx -= NORMAL_X[side] * over;
                dz -= NORMAL_Z[side] * over;
            }
        }
        return new Vec3(this.centerX + dx, pos.y, this.centerZ + dz);
    }

    public Vec3 inward(double x, double z) {
        int side = side(x - this.centerX, z - this.centerZ);
        return new Vec3(-NORMAL_X[side], 0.0D, -NORMAL_Z[side]);
    }

    public static Vec3 pulled(Vec3 velocity, Vec3 inward, boolean grounded) {
        double along = velocity.dot(inward);
        if (along >= PULL_LIMIT) {
            return velocity;
        }
        double push = Math.min(grounded ? PULL_GROUND : PULL_AIR, PULL_LIMIT - along);
        return velocity.add(inward.scale(push));
    }

    public boolean inCage(double x, double y, double z) {
        return insideShape(x - this.centerX, height(y), z - this.centerZ);
    }
}
