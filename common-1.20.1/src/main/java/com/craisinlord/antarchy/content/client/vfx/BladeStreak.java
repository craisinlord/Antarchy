package com.craisinlord.antarchy.content.client.vfx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3d;

final class BladeStreak {
    private static final double TICKS = 20.0D;
    private static final double TAPER = 0.7D;
    private static final double LONGEST_GAP = 3.0D;
    private static final double FASTEST_RUN = 6.0D;
    private static final double RUN_SLACK = 0.5D;
    private static final double STEP = 0.08D;
    private static final int MOST_STEPS = 56;
    private static final float EDGE_U = 0.02F;
    private static final float EDGE_V = 0.01F;

    private final BladeStreakLayer.Blade<?> blade;
    private final ResourceLocation texture;
    private final double life;
    private final List<Sample> samples = new ArrayList<>();
    private boolean closed;

    BladeStreak(BladeStreakLayer.Blade<?> blade, ResourceLocation texture, double seconds) {
        this.blade = blade;
        this.texture = texture;
        this.life = seconds * TICKS;
    }

    ResourceLocation texture() {
        return this.texture;
    }

    boolean follows(BladeStreakLayer.Blade<?> other) {
        return !this.closed && this.blade == other;
    }

    void close() {
        this.closed = true;
    }

    boolean lostTrack(double now, Vector3d stands) {
        Sample last = this.samples.get(this.samples.size() - 1);
        double gap = now - last.time;
        return gap < -1.0D || gap > LONGEST_GAP || last.stands.distance(stands) > RUN_SLACK + FASTEST_RUN * Math.max(0.0D, gap);
    }

    void add(double now, Vector3d stands, Vector3d outer, Vector3d inner) {
        if (!this.samples.isEmpty() && now <= this.samples.get(this.samples.size() - 1).time) {
            return;
        }
        while (this.samples.size() > 2 && this.samples.get(1).time < now - this.life) {
            this.samples.remove(0);
        }
        this.samples.add(new Sample(now, stands, outer, inner));
    }

    boolean isGone(double now) {
        double age = now - this.samples.get(this.samples.size() - 1).time;
        return age >= this.life || age < -1.0D;
    }

    void draw(double now, Vector3d shift, Pen pen) {
        if (this.samples.size() < 2) {
            return;
        }
        double from = Math.max(this.samples.get(0).time, now - this.life);
        double to = this.samples.get(this.samples.size() - 1).time;
        if (to <= from) {
            return;
        }
        int steps = Mth.clamp(Mth.ceil((to - from) / STEP), 1, MOST_STEPS);
        int at = 0;
        Vector3d lastOuter = new Vector3d();
        Vector3d lastInner = new Vector3d();
        float lastU = 0.0F;
        for (int i = 0; i <= steps; i++) {
            double time = Mth.lerp((double) i / steps, from, to);
            while (at < this.samples.size() - 2 && time > this.samples.get(at + 1).time) {
                at++;
            }
            double left = Mth.clamp(1.0D - (now - time) / this.life, 0.0D, 1.0D);
            Vector3d outer = this.between(at, time, false);
            Vector3d inner = outer.lerp(this.between(at, time, true), Math.pow(left, TAPER), new Vector3d()).add(shift);
            outer.add(shift);
            float u = Mth.clamp((float) left, EDGE_U, 1.0F - EDGE_U);
            if (i > 0) {
                pen.vertex(lastOuter, lastU, EDGE_V);
                pen.vertex(lastInner, lastU, 1.0F - EDGE_V);
                pen.vertex(inner, u, 1.0F - EDGE_V);
                pen.vertex(outer, u, EDGE_V);
            }
            lastOuter = outer;
            lastInner = inner;
            lastU = u;
        }
    }

    private Vector3d between(int at, double time, boolean inner) {
        Sample a = this.samples.get(at);
        Sample b = this.samples.get(at + 1);
        double span = b.time - a.time;
        double f = Mth.clamp((time - a.time) / span, 0.0D, 1.0D);
        double f2 = f * f;
        double f3 = f2 * f;
        return new Vector3d(a.point(inner)).mul(2.0D * f3 - 3.0D * f2 + 1.0D)
                .fma((f3 - 2.0D * f2 + f) * span, this.velocity(at, inner))
                .fma(3.0D * f2 - 2.0D * f3, b.point(inner))
                .fma((f3 - f2) * span, this.velocity(at + 1, inner));
    }

    private Vector3d velocity(int at, boolean inner) {
        Vector3d before = at > 0 ? this.slope(at - 1, inner) : null;
        Vector3d after = at < this.samples.size() - 1 ? this.slope(at, inner) : null;
        if (before == null || after == null) {
            return before == null ? after : before;
        }
        double spanBefore = this.samples.get(at).time - this.samples.get(at - 1).time;
        double spanAfter = this.samples.get(at + 1).time - this.samples.get(at).time;
        return before.lerp(after, spanBefore / (spanBefore + spanAfter));
    }

    private Vector3d slope(int at, boolean inner) {
        Sample a = this.samples.get(at);
        Sample b = this.samples.get(at + 1);
        return new Vector3d(b.point(inner)).sub(a.point(inner)).div(b.time - a.time);
    }

    @FunctionalInterface
    interface Pen {
        void vertex(Vector3d at, float u, float v);
    }

    private record Sample(double time, Vector3d stands, Vector3d outer, Vector3d inner) {
        private Vector3d point(boolean inner) {
            return inner ? this.inner : this.outer;
        }
    }
}
