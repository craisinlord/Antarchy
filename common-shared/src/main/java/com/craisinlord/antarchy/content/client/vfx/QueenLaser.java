package com.craisinlord.antarchy.content.client.vfx;

import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.clamp;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.rnd;
import static com.craisinlord.antarchy.content.client.vfx.AntzillaStrokes.unit;

import com.craisinlord.antarchy.content.entity.queen.QueenBeamEntity;
import com.craisinlord.anthology.boss.BossClock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class QueenLaser {
    static final String FOLDER = "queen_laser/";
    private static final double BEAM_SCALE = 4.6D;
    private static final double ENDS_SCALE = 3.0D;
    private static final double TILE_LONG = 5.2D;
    private static final double TILE_HALF = 0.65D;
    private static final double IMPACT_BACK = 0.4D;
    private static final double SHORTEST = 0.05D;
    private static final double FRAMES_PER_TICK = 0.8D;
    private static final double LOOP = 8.0D;
    private static final double FADE_TICKS = 3.0D;
    private static final double AFTER_TICKS = 9.0D;
    private static final double EXPLODES_TICKS = 9.0D;
    private static final double BURST_TICKS = 15.0D;
    private static final double SPARKS_EVERY = 14.6D;
    private static final double LATEST_START = 3.0D;
    private static final double SPARK_DRAG = 3.5D;
    private static final int SPARKS = 20;

    private record Burst(Vec3 at, double time, boolean explodes, int seed) {
    }

    private final QueenBeamEntity beam;
    private final List<Burst> bursts = new ArrayList<>();
    private Vec3 start;
    private Vec3 end;
    private double closes = Double.MAX_VALUE;
    private double nextSparks;
    private boolean lit;

    QueenLaser(QueenBeamEntity beam) {
        this.beam = beam;
        this.follow();
    }

    private String folder() {
        return FOLDER + (this.beam.isGlimmerEcho() ? "glimmer" : switch (this.beam.head()) {
            case RIGHT -> "time";
            case LEFT -> "space";
            case CENTER -> "gravity";
        }) + "/";
    }

    private void follow() {
        this.start = this.beam.position().add(this.beam.start(1.0F));
        this.end = this.beam.position().add(this.beam.end(1.0F));
    }

    private boolean shoots() {
        return this.beam.until() > this.beam.fires();
    }

    Vec3 center() {
        return this.start.add(this.end).scale(0.5D);
    }

    boolean over() {
        return this.beam.isRemoved() && (!this.lit || BossClock.renderTime(1.0F) > this.closes + BURST_TICKS);
    }

    void tick() {
        double now = BossClock.renderTime(1.0F);
        if (!this.beam.isRemoved()) {
            this.follow();
        }
        if (!this.shoots() || now < this.beam.fires()) {
            return;
        }
        if (!this.lit) {
            this.lit = true;
            this.nextSparks = now + SPARKS_EVERY;
            if (now - this.beam.fires() < LATEST_START) {
                this.burst(now, true);
            }
        }
        if (this.closes == Double.MAX_VALUE) {
            if (now >= this.beam.until()) {
                this.closes = this.beam.until();
                this.burst(now, true);
            } else if (this.beam.isRemoved()) {
                this.closes = now;
            } else if (now >= this.nextSparks) {
                this.nextSparks = now + SPARKS_EVERY;
                this.burst(now, false);
            }
        }
        this.bursts.removeIf(burst -> now - burst.time() > BURST_TICKS);
    }

    private void burst(double now, boolean explodes) {
        this.bursts.add(new Burst(this.end, now, explodes, (int) (now % 1000.0D) * SPARKS));
    }

    void paint(VfxPen pen, Vec3 mouth, Vec3 tip, double now) {
        if (!this.shoots()) {
            return;
        }
        boolean gone = this.beam.isRemoved();
        Vec3 from = gone ? this.start : mouth;
        Vec3 to = gone ? this.end : tip;
        Vec3 axis = to.subtract(from);
        double length = axis.length();
        if (length < SHORTEST) {
            return;
        }
        Vec3 way = axis.scale(1.0D / length);
        double ends = ENDS_SCALE * this.beam.radius();
        double age = now - this.beam.fires();
        double closed = now - this.closes;
        double open = clamp(age) * clamp(1.0D - closed / FADE_TICKS);
        pen.from(this.folder());
        if (open > 0.0D) {
            double frame = (Math.floor(age * FRAMES_PER_TICK) % LOOP + 0.5D) / LOOP;
            this.tiles(pen, "stream", from, way, length - IMPACT_BACK * ends, open, frame, 1.0D);
            pen.at("origin", from.add(way.scale(0.5D * ends))).along(way).size(0.85D * ends, 0.85D * ends * open).frame(frame).draw();
            pen.at("blast", to.subtract(way.scale(IMPACT_BACK * ends))).along(way).size(ends * open, 1.35D * ends * open).frame(frame).draw();
        }
        if (closed >= 0.0D && closed < AFTER_TICKS) {
            double part = closed / AFTER_TICKS;
            this.tiles(pen, "after", from, way, length, 1.0D, part, clamp((1.0D - part) / 0.35D));
        }
        for (Burst burst : this.bursts) {
            this.drawBurst(pen, burst, way, ends, now - burst.time());
        }
    }

    private void tiles(VfxPen pen, String name, Vec3 from, Vec3 way, double length, double open, double frame, double alpha) {
        double scale = BEAM_SCALE * this.beam.radius();
        double step = TILE_LONG * scale;
        for (double along = 0.0D; along < length; along += step) {
            double share = Math.min(1.0D, (length - along) / step);
            pen.at(name, from.add(way.scale(along + step * share * 0.5D))).along(way).size(step * share * 0.5D, TILE_HALF * scale * open)
                    .crop(share).frame(frame).alpha(alpha).draw();
        }
    }

    private void drawBurst(VfxPen pen, Burst burst, Vec3 way, double scale, double age) {
        if (age < 0.0D) {
            return;
        }
        Vec3 at = burst.at().subtract(way.scale(IMPACT_BACK * scale));
        if (burst.explodes() && age < EXPLODES_TICKS) {
            double part = age / EXPLODES_TICKS;
            pen.at("explosion", at).size((1.2D + 0.7D * (1.0D - (1.0D - part) * (1.0D - part))) * scale).frame(part).draw();
        }
        double seconds = age / 20.0D;
        int sparks = pen.count(SPARKS);
        for (int i = 0; i < sparks; i++) {
            int seed = burst.seed() + i;
            double part = seconds / (0.35D + 0.4D * rnd(seed + 0.3D));
            if (part >= 1.0D) {
                continue;
            }
            double speed = 4.0D + 7.0D * rnd(seed + 0.6D);
            double flown = 0.4D + speed * (1.0D - Math.exp(-SPARK_DRAG * seconds)) / SPARK_DRAG;
            pen.at("spark", at.add(unit(seed * 3.7D).scale(flown * scale))).size(0.2D * (1.0D - part) * scale)
                    .alpha(clamp((1.0D - part) / 0.4D)).draw();
        }
    }
}
