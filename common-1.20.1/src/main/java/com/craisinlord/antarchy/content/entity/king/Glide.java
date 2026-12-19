package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.anthology.boss.MotionPath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class Glide {
    private static final double SAMPLE_TICKS = 2.0D;

    private final long start;
    private final List<Vec3> points = new ArrayList<>();
    private final List<Double> ticks = new ArrayList<>();
    private final Vec3 launch;

    Glide(long start, Vec3 from, Vec3 launch) {
        this.start = start;
        this.launch = launch;
        this.points.add(from);
        this.ticks.add(0.0D);
    }

    Glide to(double tick, Vec3 point) {
        if (tick > this.ticks.get(this.ticks.size() - 1) + 0.5D) {
            this.points.add(point);
            this.ticks.add(tick);
        }
        return this;
    }

    Glide along(List<Vec3> way, double fromTick, double ticks) {
        double length = 0.0D;
        Vec3 last = this.points.get(this.points.size() - 1);
        for (Vec3 point : way) {
            length += point.distanceTo(last);
            last = point;
        }
        double gone = 0.0D;
        last = this.points.get(this.points.size() - 1);
        for (Vec3 point : way) {
            gone += point.distanceTo(last);
            last = point;
            double share = Math.min(1.0D, gone / Math.max(0.1D, length));
            this.to(fromTick + ticks * share, point);
        }
        return this;
    }

    MotionPath build() {
        int last = this.points.size() - 1;
        Vec3[] slopes = new Vec3[last + 1];
        slopes[0] = this.launch;
        for (int i = 1; i < last; i++) {
            slopes[i] = meet(this.pace(i - 1), this.pace(i));
        }
        slopes[last] = last == 0 ? Vec3.ZERO : this.pace(last - 1);
        MotionPath.Builder path = MotionPath.from(this.start, this.points.get(0));
        for (int i = 0; i < last; i++) {
            double from = this.ticks.get(i);
            double span = this.ticks.get(i + 1) - from;
            int pieces = Math.max(1, Mth.ceil(span / SAMPLE_TICKS));
            for (int piece = 1; piece <= pieces; piece++) {
                double f = (double) piece / pieces;
                double square = f * f;
                double cube = square * f;
                Vec3 at = this.points.get(i).scale(2.0D * cube - 3.0D * square + 1.0D)
                        .add(slopes[i].scale(span * (cube - 2.0D * square + f)))
                        .add(this.points.get(i + 1).scale(3.0D * square - 2.0D * cube))
                        .add(slopes[i + 1].scale(span * (cube - square)));
                path.to(from + span * f, at, MotionPath.Ease.LINEAR);
            }
        }
        return path.build();
    }

    private Vec3 pace(int leg) {
        return this.points.get(leg + 1).subtract(this.points.get(leg)).scale(1.0D / (this.ticks.get(leg + 1) - this.ticks.get(leg)));
    }

    private static Vec3 meet(Vec3 in, Vec3 out) {
        return new Vec3(meet(in.x, out.x), meet(in.y, out.y), meet(in.z, out.z));
    }

    private static double meet(double in, double out) {
        return in * out <= 0.0D ? 0.0D : 2.0D * in * out / (in + out);
    }
}
