package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KrakenGlide {
    private static final double TICKS = 10.0D;
    private static final double FARTHEST = 6.0D;

    private Vec3 gap = Vec3.ZERO;
    private Vec3 speed = Vec3.ZERO;
    private double from;

    void clear() {
        this.gap = Vec3.ZERO;
        this.speed = Vec3.ZERO;
    }

    void change(MotionPath old, @Nullable MotionPath next, double now) {
        if (next == null) {
            this.clear();
            return;
        }
        Vec3 here = this.at(old, now);
        Vec3 moving = here.subtract(this.at(old, now - 1.0D));
        Vec3 start = next.at(now);
        Vec3 off = here.subtract(start);
        Vec3 change = moving.subtract(next.at(now + 1.0D).subtract(start));
        if (off.length() > FARTHEST || change.length() > FARTHEST) {
            this.clear();
            return;
        }
        this.gap = off;
        this.speed = change;
        this.from = now;
    }

    Vec3 at(MotionPath path, double tick) {
        Vec3 on = path.at(tick);
        double f = Math.max(-1.0D / TICKS, (tick - this.from) / TICKS);
        if (f >= 1.0D || this.gap == Vec3.ZERO && this.speed == Vec3.ZERO) {
            return on;
        }
        double left = Mth.square(1.0D - f);
        return on.add(this.gap.scale((1.0D + 2.0D * f) * left)).add(this.speed.scale(f * TICKS * left));
    }
}
