package com.craisinlord.antarchy.content.entity.kraken;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KrakenWater {
    public static final double STREAM_RADIUS = 2.2D;
    public static final double SPOUT_RADIUS = 1.9D;
    public static final int GROW_TICKS = 32;
    public static final int BURST_TICKS = 6;
    private static final double SWIMMABLE = 0.5D;
    private static final double SPOUT_HOLD = 0.15D;
    private static final double DRIFT = 0.1D;
    private static final double SPOUT_PULL_HEIGHT = 6.0D;
    static final long NEVER = Long.MAX_VALUE;

    private final List<Pool> pools = new ArrayList<>();
    private final List<Stream> streams = new ArrayList<>();
    private final List<Spout> spouts = new ArrayList<>();
    @Nullable
    private Whirl whirl;
    @Nullable
    private Swell swell;

    public List<Pool> pools() {
        return this.pools;
    }

    public List<Stream> streams() {
        return this.streams;
    }

    public List<Spout> spouts() {
        return this.spouts;
    }

    @Nullable
    public Whirl whirl() {
        return this.whirl;
    }

    @Nullable
    public Swell swell() {
        return this.swell;
    }

    public void setSwell(@Nullable Swell swell) {
        this.swell = swell;
    }

    public boolean isEmpty() {
        return this.pools.isEmpty() && this.spouts.isEmpty() && this.whirl == null && this.swell == null;
    }

    public void clear() {
        this.pools.clear();
        this.streams.clear();
        this.spouts.clear();
        this.whirl = null;
        this.swell = null;
    }

    public Pool addPool(Vec3 center, double width, double depth, long born) {
        Pool pool = new Pool(center, width, depth, new Growth(born));
        this.pools.add(pool);
        return pool;
    }

    public void join(int from, int to) {
        this.streams.add(new Stream(from, to));
    }

    public Spout addSpout(double x, double z, double bottom, double top, long born) {
        Spout spout = new Spout(x, z, bottom, top, new Growth(born));
        this.spouts.add(spout);
        return spout;
    }

    public void setWhirl(@Nullable Whirl whirl) {
        this.whirl = whirl;
    }

    public void burstAll(long now, double spread) {
        for (int i = 0; i < this.pools.size(); i++) {
            this.pools.get(i).growth.burst(now + Math.round(i * spread), NEVER);
        }
        for (int i = 0; i < this.spouts.size(); i++) {
            this.spouts.get(i).growth.burst(now + Math.round(i * spread), NEVER);
        }
    }

    public boolean swimmable(double x, double y, double z, long now) {
        for (Pool pool : this.pools) {
            if (pool.contains(x, y, z, now)) {
                return true;
            }
        }
        for (Stream stream : this.streams) {
            if (this.streamContains(stream, x, y, z, now)) {
                return true;
            }
        }
        for (Spout spout : this.spouts) {
            if (spout.contains(x, y, z, now)) {
                return true;
            }
        }
        return false;
    }

    public double depthBelowSurface(double x, double y, double z, long now) {
        double depth = 0.0D;
        for (Pool pool : this.pools) {
            if (pool.contains(x, y, z, now)) {
                depth = Math.max(depth, pool.surfaceAbove(x, z) - y);
            }
        }
        for (Stream stream : this.streams) {
            if (this.streamContains(stream, x, y, z, now)) {
                depth = Math.max(depth, STREAM_RADIUS);
            }
        }
        for (Spout spout : this.spouts) {
            if (spout.contains(x, y, z, now)) {
                depth = Math.max(depth, spout.top - y);
            }
        }
        return depth;
    }

    public double depthInPool(double x, double y, double z, long now) {
        double depth = 0.0D;
        for (Pool pool : this.pools) {
            if (pool.contains(x, y, z, now)) {
                depth = Math.max(depth, pool.surfaceAbove(x, z) - y);
            }
        }
        return depth;
    }

    public double depthOffSpout(double x, double y, double z, long now) {
        double depth = this.depthInPool(x, y, z, now);
        for (Stream stream : this.streams) {
            if (depth < STREAM_RADIUS && this.streamContains(stream, x, y, z, now)) {
                depth = STREAM_RADIUS;
            }
        }
        return depth;
    }

    public boolean overSpout(double x, double z, long now) {
        for (Spout spout : this.spouts) {
            if (spout.growth.fill(now) > SWIMMABLE && Math.hypot(x - spout.x, z - spout.z) < SPOUT_RADIUS) {
                return true;
            }
        }
        return false;
    }

    public Vec3 flow(Vec3 at, long now) {
        Vec3 push = Vec3.ZERO;
        for (Stream stream : this.streams) {
            if (this.streamContains(stream, at.x, at.y, at.z, now) && this.depthInPool(at.x, at.y, at.z, now) <= 0.0D) {
                Vec3 from = this.pools.get(stream.from).center;
                Vec3 along = this.pools.get(stream.to).center.subtract(from).normalize();
                Vec3 off = KrakenFight.flat(at.subtract(from));
                push = push.add(along.scale(off.dot(along)).subtract(off).scale(SPOUT_HOLD));
            }
        }
        for (Spout spout : this.spouts) {
            if (spout.contains(at.x, at.y, at.z, now)) {
                push = push.add((spout.x - at.x) * SPOUT_HOLD, 1.0D, (spout.z - at.z) * SPOUT_HOLD);
            }
        }
        return push;
    }

    Vec3 towardSpout(Vec3 at, long now) {
        if (this.whirl == null || Math.abs(at.y - this.whirl.center.y) > SPOUT_PULL_HEIGHT
                || KrakenFight.flat(at.subtract(this.whirl.center)).length() > this.whirl.wall) {
            return Vec3.ZERO;
        }
        Vec3 best = Vec3.ZERO;
        double nearest = Double.MAX_VALUE;
        for (Spout spout : this.spouts) {
            Vec3 toward = new Vec3(spout.x - at.x, 0.0D, spout.z - at.z);
            if (now >= spout.growth.born && toward.lengthSqr() < nearest) {
                nearest = toward.lengthSqr();
                best = toward;
            }
        }
        return best.lengthSqr() > 1.0D ? best.normalize() : Vec3.ZERO;
    }

    public boolean streamContains(Stream stream, double x, double y, double z, long now) {
        if (stream.from >= this.pools.size() || stream.to >= this.pools.size()) {
            return false;
        }
        Pool a = this.pools.get(stream.from);
        Pool b = this.pools.get(stream.to);
        double fill = Math.min(a.fill(now), b.fill(now));
        return fill > SWIMMABLE && distanceToSegment(cell(x), cell(y), cell(z), a.center, b.center) < STREAM_RADIUS * fill;
    }

    public static double cell(double at) {
        return Math.floor(at) + 0.5D;
    }

    public AABB bounds() {
        AABB box = null;
        for (Pool pool : this.pools) {
            box = merge(box, new AABB(pool.center, pool.center).inflate(pool.width, pool.depth, pool.width));
        }
        for (Spout spout : this.spouts) {
            box = merge(box, new AABB(spout.x - SPOUT_RADIUS, spout.bottom, spout.z - SPOUT_RADIUS, spout.x + SPOUT_RADIUS, spout.top, spout.z + SPOUT_RADIUS));
        }
        if (this.whirl != null) {
            double reach = this.whirl.wall * (1.0D + Whirl.FLARE) + 1.0D;
            box = merge(box, new AABB(this.whirl.center, this.whirl.center).inflate(reach, Whirl.WALL_HEIGHT, reach));
        }
        if (this.swell != null) {
            box = merge(box, new AABB(this.swell.center, this.swell.center).inflate(this.swell.radius, this.swell.height, this.swell.radius));
        }
        return box == null ? new AABB(0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D) : box;
    }

    private static AABB merge(@Nullable AABB box, AABB more) {
        return box == null ? more : box.minmax(more);
    }

    static double distanceToSegment(double x, double y, double z, Vec3 a, Vec3 b) {
        double dx = b.x - a.x;
        double dy = b.y - a.y;
        double dz = b.z - a.z;
        double length = dx * dx + dy * dy + dz * dz;
        double along = length < 1.0E-9D ? 0.0D : Math.clamp(((x - a.x) * dx + (y - a.y) * dy + (z - a.z) * dz) / length, 0.0D, 1.0D);
        double px = a.x + dx * along - x;
        double py = a.y + dy * along - y;
        double pz = a.z + dz * along - z;
        return Math.sqrt(px * px + py * py + pz * pz);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag pools = new ListTag();
        for (Pool pool : this.pools) {
            CompoundTag entry = pool.growth.save();
            entry.putDouble("X", pool.center.x);
            entry.putDouble("Y", pool.center.y);
            entry.putDouble("Z", pool.center.z);
            entry.putDouble("Width", pool.width);
            entry.putDouble("Depth", pool.depth);
            pools.add(entry);
        }
        tag.put("Pools", pools);
        int[] joins = new int[this.streams.size() * 2];
        for (int i = 0; i < this.streams.size(); i++) {
            joins[i * 2] = this.streams.get(i).from;
            joins[i * 2 + 1] = this.streams.get(i).to;
        }
        tag.putIntArray("Streams", joins);
        ListTag spouts = new ListTag();
        for (Spout spout : this.spouts) {
            CompoundTag entry = spout.growth.save();
            entry.putDouble("X", spout.x);
            entry.putDouble("Z", spout.z);
            entry.putDouble("Bottom", spout.bottom);
            entry.putDouble("Top", spout.top);
            spouts.add(entry);
        }
        tag.put("Spouts", spouts);
        if (this.whirl != null) {
            tag.put("Whirl", this.whirl.save());
        }
        if (this.swell != null) {
            tag.put("Swell", this.swell.save());
        }
        return tag;
    }

    public static KrakenWater load(CompoundTag tag) {
        KrakenWater water = new KrakenWater();
        for (Tag raw : tag.getListOrEmpty("Pools")) {
            CompoundTag entry = (CompoundTag) raw;
            water.pools.add(new Pool(new Vec3(entry.getDoubleOr("X", 0.0D), entry.getDoubleOr("Y", 0.0D), entry.getDoubleOr("Z", 0.0D)), entry.getDoubleOr("Width", 0.0D), entry.getDoubleOr("Depth", 0.0D), Growth.load(entry)));
        }
        int[] joins = tag.getIntArray("Streams").orElseGet(() -> new int[0]);
        for (int i = 0; i + 1 < joins.length; i += 2) {
            if (joins[i] >= 0 && joins[i + 1] >= 0 && joins[i] < water.pools.size() && joins[i + 1] < water.pools.size()) {
                water.streams.add(new Stream(joins[i], joins[i + 1]));
            }
        }
        for (Tag raw : tag.getListOrEmpty("Spouts")) {
            CompoundTag entry = (CompoundTag) raw;
            water.spouts.add(new Spout(entry.getDoubleOr("X", 0.0D), entry.getDoubleOr("Z", 0.0D), entry.getDoubleOr("Bottom", 0.0D), entry.getDoubleOr("Top", 0.0D), Growth.load(entry)));
        }
        if (tag.contains("Whirl")) {
            water.whirl = Whirl.load(tag.getCompoundOrEmpty("Whirl"));
        }
        if (tag.contains("Swell")) {
            water.swell = Swell.load(tag.getCompoundOrEmpty("Swell"));
        }
        return water;
    }

    public static final class Growth {
        private long born;
        private long burst = NEVER;
        private long back = NEVER;

        Growth(long born) {
            this.born = born;
        }

        public double fill(long now) {
            if (now < this.burst) {
                return ramp(now - this.born, GROW_TICKS);
            }
            if (now < this.back) {
                return 1.0D - ramp(now - this.burst, BURST_TICKS);
            }
            return ramp(now - this.back, GROW_TICKS);
        }

        public void burst(long at, long returns) {
            this.burst = at;
            this.back = returns;
        }

        public long born() {
            return this.born;
        }

        public long burstAt() {
            return this.burst;
        }

        public boolean bursting(long now) {
            return now >= this.burst && now < this.back;
        }

        public boolean settle(long now) {
            if (this.back != NEVER && now >= this.back + GROW_TICKS) {
                this.born = this.back;
                this.burst = NEVER;
                this.back = NEVER;
                return true;
            }
            return false;
        }

        private static double ramp(long ticks, int length) {
            double f = Math.clamp(ticks / (double) length, 0.0D, 1.0D);
            return f * f * (3.0D - 2.0D * f);
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putLong("Born", this.born);
            tag.putLong("Burst", this.burst);
            tag.putLong("Back", this.back);
            return tag;
        }

        static Growth load(CompoundTag tag) {
            Growth growth = new Growth(tag.getLongOr("Born", 0L));
            growth.burst = tag.contains("Burst") ? tag.getLongOr("Burst", 0L) : NEVER;
            growth.back = tag.contains("Back") ? tag.getLongOr("Back", 0L) : NEVER;
            return growth;
        }
    }

    public static final class Pool {
        public final Vec3 center;
        public final double width;
        public final double depth;
        public final Growth growth;

        Pool(Vec3 center, double width, double depth, Growth growth) {
            this.center = center;
            this.width = width;
            this.depth = depth;
            this.growth = growth;
        }

        public double fill(long now) {
            return this.growth.fill(now);
        }

        public boolean contains(double x, double y, double z, long now) {
            double fill = this.fill(now);
            if (fill <= SWIMMABLE) {
                return false;
            }
            double dx = (cell(x) - this.center.x) / (this.width * fill);
            double dy = (cell(y) - this.center.y) / (this.depth * fill);
            double dz = (cell(z) - this.center.z) / (this.width * fill);
            return dx * dx + dy * dy + dz * dz < 1.0D;
        }

        public double surfaceAbove(double x, double z) {
            double half = this.halfHeight(x, z);
            if (Double.isNaN(half)) {
                return Double.NaN;
            }
            double top = Math.ceil(this.center.y + half - 0.5D);
            return top > Math.floor(this.center.y - half - 0.5D) + 1.0D ? top : Double.NaN;
        }

        public double surfaceBelow(double x, double z) {
            double half = this.halfHeight(x, z);
            if (Double.isNaN(half)) {
                return Double.NaN;
            }
            double bottom = Math.floor(this.center.y - half - 0.5D) + 1.0D;
            return bottom < Math.ceil(this.center.y + half - 0.5D) ? bottom : Double.NaN;
        }

        private double halfHeight(double x, double z) {
            double dx = (cell(x) - this.center.x) / this.width;
            double dz = (cell(z) - this.center.z) / this.width;
            double inside = 1.0D - dx * dx - dz * dz;
            return inside > 0.0D ? this.depth * Math.sqrt(inside) : Double.NaN;
        }
    }

    public record Stream(int from, int to) {
    }

    public static final class Spout {
        public final double x;
        public final double z;
        public final double bottom;
        public final double top;
        public final Growth growth;

        Spout(double x, double z, double bottom, double top, Growth growth) {
            this.x = x;
            this.z = z;
            this.bottom = bottom;
            this.top = top;
            this.growth = growth;
        }

        public boolean contains(double x, double y, double z, long now) {
            double cy = cell(y);
            double fill = this.growth.fill(now);
            if (fill <= SWIMMABLE || cy < this.bottom || cy > this.bottom + (this.top - this.bottom) * fill) {
                return false;
            }
            double dx = cell(x) - this.x;
            double dz = cell(z) - this.z;
            return dx * dx + dz * dz < SPOUT_RADIUS * SPOUT_RADIUS;
        }
    }

    public static final class Whirl {
        public static final double WALL_HEIGHT = 13.0D;
        public static final double FLARE = 0.25D;

        public final Vec3 center;
        public final double wall;
        private long start;
        private long calm;
        private float spin;
        private float pull;

        public Whirl(Vec3 center, double wall, long start) {
            this.center = center;
            this.wall = wall;
            this.start = start;
            this.calm = NEVER;
        }

        public void drive(float spin, float pull) {
            this.spin = spin;
            this.pull = pull;
        }

        public void calmFrom(long tick) {
            this.calm = tick;
        }

        public double strength(long now) {
            double up = Math.clamp((now - this.start) / 60.0D, 0.0D, 1.0D);
            double down = now < this.calm ? 1.0D : Math.clamp(1.0D - (now - this.calm) / 20.0D, 0.0D, 1.0D);
            return up * down;
        }

        public double turned(long from, long to) {
            double angle = 0.0D;
            for (long tick = from; tick < to; tick++) {
                angle += this.spin * this.strength(tick) / 20.0D;
            }
            return angle;
        }

        public Vec3 carry(Vec3 at, long from, long to) {
            double angle = this.turned(from, to) * DRIFT;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double dx = at.x - this.center.x;
            double dz = at.z - this.center.z;
            return new Vec3(this.center.x + dx * cos + dz * sin, at.y, this.center.z + dz * cos - dx * sin);
        }

        public Vec3 current(double x, double z, long now) {
            double dx = x - this.center.x;
            double dz = z - this.center.z;
            double radius = Math.sqrt(dx * dx + dz * dz);
            if (radius < 1.0E-3D || radius > this.wall + 6.0D) {
                return Vec3.ZERO;
            }
            double strength = this.strength(now);
            double around = this.spin * radius * strength;
            double inward = (radius < this.wall - 2.0D ? this.pull : this.pull * 1.7D) * strength;
            return new Vec3((dz / radius) * around - (dx / radius) * inward, 0.0D, -(dx / radius) * around - (dz / radius) * inward);
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("X", this.center.x);
            tag.putDouble("Y", this.center.y);
            tag.putDouble("Z", this.center.z);
            tag.putDouble("Wall", this.wall);
            tag.putLong("Start", this.start);
            tag.putLong("Calm", this.calm);
            tag.putFloat("Spin", this.spin);
            tag.putFloat("Pull", this.pull);
            return tag;
        }

        static Whirl load(CompoundTag tag) {
            Whirl whirl = new Whirl(new Vec3(tag.getDoubleOr("X", 0.0D), tag.getDoubleOr("Y", 0.0D), tag.getDoubleOr("Z", 0.0D)), tag.getDoubleOr("Wall", 0.0D), tag.getLongOr("Start", 0L));
            whirl.calm = tag.contains("Calm") ? tag.getLongOr("Calm", 0L) : NEVER;
            whirl.spin = tag.getFloatOr("Spin", 0.0F);
            whirl.pull = tag.getFloatOr("Pull", 0.0F);
            return whirl;
        }
    }

    public static final class Swell {
        public final Vec3 center;
        public final double radius;
        public final double height;
        private final long start;
        private final long peak;
        private final long end;

        public Swell(Vec3 center, double radius, double height, long start, long peak, long end) {
            this.center = center;
            this.radius = radius;
            this.height = height;
            this.start = start;
            this.peak = peak;
            this.end = end;
        }

        public double heightAt(long now) {
            if (now <= this.start || now >= this.end) {
                return 0.0D;
            }
            if (now < this.peak) {
                double f = (now - this.start) / (double) Math.max(1L, this.peak - this.start);
                return this.height * f * f * (3.0D - 2.0D * f);
            }
            double f = (now - this.peak) / (double) Math.max(1L, this.end - this.peak);
            return this.height * (1.0D - f * f);
        }

        public boolean over(long now) {
            return now >= this.end;
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("X", this.center.x);
            tag.putDouble("Y", this.center.y);
            tag.putDouble("Z", this.center.z);
            tag.putDouble("Radius", this.radius);
            tag.putDouble("Height", this.height);
            tag.putLong("Start", this.start);
            tag.putLong("Peak", this.peak);
            tag.putLong("End", this.end);
            return tag;
        }

        static Swell load(CompoundTag tag) {
            return new Swell(new Vec3(tag.getDoubleOr("X", 0.0D), tag.getDoubleOr("Y", 0.0D), tag.getDoubleOr("Z", 0.0D)), tag.getDoubleOr("Radius", 0.0D), tag.getDoubleOr("Height", 0.0D),
                    tag.getLongOr("Start", 0L), tag.getLongOr("Peak", 0L), tag.getLongOr("End", 0L));
        }
    }
}
