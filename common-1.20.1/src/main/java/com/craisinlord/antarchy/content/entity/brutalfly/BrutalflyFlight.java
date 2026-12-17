package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.anthology.boss.MotionPath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class BrutalflyFlight {
    private static final int STEP_TICKS = 2;
    private static final int SAMPLES_PER_SPAN = 24;
    private static final double SLOWEST = 0.5D;
    private static final double STOPPING = 4.0D;
    private static final double COAST_SECONDS = 1.5D;

    private final long start;
    private final long end;
    private final List<Vec3> points;
    private final MotionPath path;

    private BrutalflyFlight(long start, long end, List<Vec3> points, Vec3 coast) {
        this.start = start;
        this.end = end;
        this.points = List.copyOf(points);
        MotionPath.Builder builder = MotionPath.from(start, points.get(0));
        long previous = 0L;
        for (int i = 1; i < points.size(); i++) {
            long since = Math.max(previous + 1L, this.tickOf(i) - start);
            builder.to(since, points.get(i), MotionPath.Ease.LINEAR);
            previous = since;
        }
        if (coast.lengthSqr() > 0.0D) {
            builder.to(previous + COAST_SECONDS * BrutalflyFight.TICKS, this.last().add(coast), MotionPath.Ease.OUT);
        }
        this.path = builder.build();
    }

    static BrutalflyFlight plan(long start, Vec3 from, Vec3 heading, List<Vec3> through, double speed, double endSpeed) {
        List<Vec3> knots = new ArrayList<>(through.size() + 1);
        knots.add(from);
        knots.addAll(through);
        if (knots.size() < 2) {
            return new BrutalflyFlight(start, start + 1L, List.of(from, from), Vec3.ZERO);
        }
        List<Vec3> curve = curve(knots, heading);
        double[] arc = new double[curve.size()];
        for (int i = 1; i < curve.size(); i++) {
            arc[i] = arc[i - 1] + curve.get(i).distanceTo(curve.get(i - 1));
        }
        double length = arc[arc.length - 1];
        double first = Math.max(SLOWEST, speed);
        double last = Math.max(SLOWEST, endSpeed);
        double seconds = 2.0D * length / (first + last);
        long ticks = Math.max(1L, Math.round(seconds * BrutalflyFight.TICKS));
        List<Vec3> points = new ArrayList<>();
        for (long tick = 0L; tick < ticks; tick += STEP_TICKS) {
            double t = seconds * tick / ticks;
            points.add(along(curve, arc, first * t + 0.5D * (last - first) / seconds * t * t));
        }
        points.add(curve.get(curve.size() - 1));
        return new BrutalflyFlight(start, start + ticks, points, coast(curve, last));
    }

    static Vec3 coast(List<Vec3> curve, double speed) {
        if (speed < STOPPING) {
            return Vec3.ZERO;
        }
        Vec3 way = curve.get(curve.size() - 1).subtract(curve.get(curve.size() - 2)).normalize();
        return new Vec3(way.x, Math.max(0.0D, way.y), way.z).scale(speed * COAST_SECONDS * 0.5D);
    }

    MotionPath path() {
        return this.path;
    }

    long end() {
        return this.end;
    }

    Vec3 last() {
        return this.points.get(points.size() - 1);
    }

    Vec3 at(long tick) {
        return this.path.at(tick);
    }

    long passing(Vec3 spot) {
        int best = 0;
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < this.points.size(); i++) {
            Vec3 point = this.points.get(i);
            double dx = point.x - spot.x;
            double dz = point.z - spot.z;
            double distance = dx * dx + dz * dz;
            if (distance < nearest) {
                nearest = distance;
                best = i;
            }
        }
        return this.tickOf(best);
    }

    private long tickOf(int index) {
        return index == this.points.size() - 1 ? this.end : Math.min(this.end, this.start + (long) index * STEP_TICKS);
    }

    private static List<Vec3> curve(List<Vec3> knots, Vec3 heading) {
        List<Vec3> dense = new ArrayList<>();
        int last = knots.size() - 1;
        for (int i = 0; i < last; i++) {
            Vec3 from = knots.get(i);
            Vec3 to = knots.get(i + 1);
            Vec3 before = i > 0 ? knots.get(i - 1) : lead(from, to, heading);
            Vec3 after = i + 2 <= last ? knots.get(i + 2) : to;
            for (int k = 0; k < SAMPLES_PER_SPAN; k++) {
                dense.add(catmullRom(before, from, to, after, k / (double) SAMPLES_PER_SPAN));
            }
        }
        dense.add(knots.get(last));
        return dense;
    }

    private static Vec3 lead(Vec3 from, Vec3 to, Vec3 heading) {
        if (heading.lengthSqr() < 1.0E-4D) {
            return from;
        }
        return to.subtract(heading.normalize().scale(2.0D * from.distanceTo(to)));
    }

    private static Vec3 catmullRom(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double u) {
        double u2 = u * u;
        double u3 = u2 * u;
        return p1.scale(2.0D)
                .add(p2.subtract(p0).scale(u))
                .add(p0.scale(2.0D).subtract(p1.scale(5.0D)).add(p2.scale(4.0D)).subtract(p3).scale(u2))
                .add(p1.scale(3.0D).subtract(p0).subtract(p2.scale(3.0D)).add(p3).scale(u3))
                .scale(0.5D);
    }

    private static Vec3 along(List<Vec3> curve, double[] arc, double distance) {
        if (distance <= 0.0D) {
            return curve.get(0);
        }
        for (int i = 1; i < arc.length; i++) {
            if (arc[i] >= distance) {
                double span = arc[i] - arc[i - 1];
                double f = span <= 0.0D ? 0.0D : (distance - arc[i - 1]) / span;
                return curve.get(i - 1).lerp(curve.get(i), f);
            }
        }
        return curve.get(curve.size() - 1);
    }
}
