package com.craisinlord.antarchy.content.boss.ground;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public record GroundMark(Shape shape, double x, double y, double z, float first, float second, float angle,
                         long show, long strike, int hold, float speed, int follow) {
    public static final double PLAYER_PADDING = 0.3D;
    private static final int LINGER_TICKS = 3;
    private static final double RING_HALF_WIDTH = 0.55D;
    private static final Shape[] SHAPES = Shape.values();

    public static GroundMark circle(Vec3 center, double radius, long show, long strike) {
        return new GroundMark(Shape.CIRCLE, center.x, center.y, center.z, (float) radius, 0.0F, 0.0F, show, strike, 0, 0.0F, -1);
    }

    public static GroundMark band(Vec3 center, double inner, double outer, long show, long strike) {
        return new GroundMark(Shape.BAND, center.x, center.y, center.z, (float) inner, (float) outer, 0.0F, show, strike, 0, 0.0F, -1);
    }

    public static GroundMark lane(Vec3 from, double angle, double halfWidth, double length, long show, long strike, double speed) {
        return new GroundMark(Shape.LANE, from.x, from.y, from.z, (float) halfWidth, (float) length, (float) angle, show, strike,
                Mth.ceil(length / speed), (float) speed, -1);
    }

    public static GroundMark ring(Vec3 center, double maxRadius, long start, double speed) {
        return new GroundMark(Shape.RING, center.x, center.y, center.z, (float) maxRadius, 0.0F, 0.0F, start, start,
                Mth.ceil(maxRadius / speed), (float) speed, -1);
    }

    public static GroundMark acidRing(Vec3 center, double maxRadius, long start, double speed) {
        return new GroundMark(Shape.RING, center.x, center.y, center.z, (float) maxRadius, 1.0F, 0.0F, start, start,
                Mth.ceil(maxRadius / speed), (float) speed, -1);
    }

    public static GroundMark shadow(Vec3 from, double startRadius, double endRadius, long show, long end, int follow) {
        return new GroundMark(Shape.SHADOW, from.x, from.y, from.z, (float) startRadius, (float) endRadius, 0.0F, show, end, 0, 0.0F, follow);
    }

    public static GroundMark trap(Vec3 center, double radius, long show, long end) {
        return new GroundMark(Shape.TRAP, center.x, center.y, center.z, (float) radius, 0.0F, 0.0F, show, end, 0, 0.0F, -1);
    }

    public static GroundMark sweep(Vec3 center, double radius, double angle, long show, long strike, int turnTicks) {
        return new GroundMark(Shape.SWEEP, center.x, center.y, center.z, (float) radius, 0.0F, (float) angle, show, strike, turnTicks, 0.0F, -1);
    }

    public static GroundMark aimCircle(int follow, double radius, long show, long lock) {
        return new GroundMark(Shape.AIM_CIRCLE, 0.0D, 0.0D, 0.0D, (float) radius, 0.0F, 0.0F, show, lock, 0, 0.0F, follow);
    }

    public static GroundMark aimLane(int follow, double halfWidth, double length, double turn, boolean centered, long show, long lock) {
        return new GroundMark(Shape.AIM_LANE, 0.0D, 0.0D, 0.0D, (float) halfWidth, (float) length, (float) turn, show, lock, 0, centered ? 1.0F : 0.0F, follow);
    }

    public static GroundMark prize(int follow, double radius, long show, long end) {
        return new GroundMark(Shape.TRAP, 0.0D, 0.0D, 0.0D, (float) radius, 0.0F, 0.0F, show, end, 0, 0.0F, follow);
    }

    public static GroundMark wedge(Vec3 center, double radius, double halfAngle, double angle, long show, long strike, int hold, double spin) {
        return new GroundMark(Shape.WEDGE, center.x, center.y, center.z, (float) radius, (float) halfAngle, (float) angle, show, strike, hold, (float) spin, -1);
    }

    public GroundMark aimed(Vec3 source, Vec3 target) {
        if (this.shape != Shape.AIM_LANE) {
            return this.placed(this.shape, target, 0.0F, this.show, this.strike, 0);
        }
        double toward = Math.atan2(target.x - source.x, target.z - source.z) + this.angle;
        Vec3 direction = new Vec3(Math.sin(toward), 0.0D, Math.cos(toward));
        Vec3 from = this.speed > 0.0F ? target.subtract(direction.scale(this.second * 0.5D)) : new Vec3(source.x + direction.x, target.y, source.z + direction.z);
        return this.placed(Shape.AIM_LANE, from, (float) toward, this.show, this.strike, 0);
    }

    public GroundMark locked(long now, long strikeAt, int holdTicks) {
        Shape locked = this.shape == Shape.AIM_CIRCLE ? Shape.CIRCLE : Shape.LANE;
        return this.placed(locked, this.center(), this.angle, now, strikeAt, holdTicks);
    }

    private GroundMark placed(Shape as, Vec3 at, float turned, long from, long until, int holdTicks) {
        return new GroundMark(as, at.x, at.y, at.z, this.first, this.second, turned, from, until, holdTicks, 0.0F, -1);
    }

    public boolean follows() {
        return this.aims() || this.shape == Shape.TRAP && this.follow >= 0;
    }

    public boolean aims() {
        return this.shape == Shape.AIM_CIRCLE || this.shape == Shape.AIM_LANE;
    }

    public double angleAt(double now) {
        return this.shape == Shape.WEDGE ? this.angle + this.speed * Mth.clamp(now - this.strike, 0.0D, this.hold) : this.angle;
    }

    public Vec3 center() {
        return new Vec3(this.x, this.y, this.z);
    }

    public boolean dangerous() {
        return this.shape != Shape.SHADOW && this.shape != Shape.TRAP && this.shape != Shape.SWEEP && !this.aims();
    }

    public double reach() {
        return switch (this.shape) {
            case CIRCLE, TRAP, SWEEP, AIM_CIRCLE, WEDGE -> this.first;
            case BAND -> this.second;
            case LANE, AIM_LANE -> Math.sqrt(this.second * this.second + this.first * this.first);
            case RING -> this.first + 1.0D;
            case SHADOW -> Math.max(this.first, this.second);
        };
    }

    public double fill(double now) {
        return this.strike <= this.show ? 1.0D : Mth.clamp((now - this.show) / (this.strike - this.show), 0.0D, 1.0D);
    }

    public boolean visible(double now) {
        return now >= this.show && now <= this.strike + Math.max(this.shape == Shape.SHADOW ? 0 : LINGER_TICKS, this.hold);
    }

    public boolean expired(long now) {
        return now > this.strike + Math.max(LINGER_TICKS, this.hold);
    }

    public boolean live(long now) {
        return now >= this.strike && now <= this.strike + this.hold;
    }

    public double front(double now) {
        return Math.max(0.0D, (now - this.strike) * this.speed);
    }

    public boolean contains(double px, double pz, double padding) {
        return !this.aims() && this.covers(px, pz, padding, this.strike);
    }

    public boolean containsAt(double px, double pz, double padding, double now) {
        return !this.aims() && this.covers(px, pz, padding, now);
    }

    public boolean covers(double px, double pz, double padding, double now) {
        double dx = px - this.x;
        double dz = pz - this.z;
        return switch (this.shape) {
            case CIRCLE, AIM_CIRCLE -> dx * dx + dz * dz < Mth.square(this.first + padding);
            case BAND -> {
                double distance = Math.sqrt(dx * dx + dz * dz);
                yield distance > this.first - padding && distance < this.second + padding;
            }
            case LANE, AIM_LANE -> {
                double along = this.along(px, pz);
                double across = dx * Math.cos(this.angle) - dz * Math.sin(this.angle);
                yield Math.abs(across) < this.first + padding && along > -padding && along < this.second + padding;
            }
            case WEDGE -> {
                double turned = this.angleAt(now);
                double ahead = dx * Math.sin(turned) + dz * Math.cos(turned);
                double across = Math.abs(dx * Math.cos(turned) - dz * Math.sin(turned));
                yield dx * dx + dz * dz < Mth.square(this.first + padding)
                        && across * Math.cos(this.second) - ahead * Math.sin(this.second) < padding;
            }
            case RING, SHADOW, TRAP, SWEEP -> false;
        };
    }

    public double along(double px, double pz) {
        return (px - this.x) * Math.sin(this.angle) + (pz - this.z) * Math.cos(this.angle);
    }

    public double turned(double now) {
        double part = Mth.clamp((now - this.strike) / Math.max(1, this.hold), 0.0D, 1.0D);
        return Math.PI * 2.0D * part * part * (3.0D - 2.0D * part);
    }

    public boolean sweeps(double px, double pz, double lead, double window, long now) {
        return Math.abs(this.along(px, pz) - lead - this.front(now)) <= window;
    }

    public boolean ringTouches(double px, double pz, long now) {
        double dx = px - this.x;
        double dz = pz - this.z;
        double radius = this.front(now);
        return radius < this.first && Math.abs(Math.sqrt(dx * dx + dz * dz) - radius) < RING_HALF_WIDTH;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putByte("Shape", (byte) this.shape.ordinal());
        tag.putDouble("X", this.x);
        tag.putDouble("Y", this.y);
        tag.putDouble("Z", this.z);
        tag.putFloat("First", this.first);
        tag.putFloat("Second", this.second);
        tag.putFloat("Angle", this.angle);
        tag.putLong("Show", this.show);
        tag.putLong("Strike", this.strike);
        tag.putInt("Hold", this.hold);
        tag.putFloat("Speed", this.speed);
        tag.putInt("Follow", this.follow);
        return tag;
    }

    static GroundMark load(CompoundTag tag) {
        return new GroundMark(SHAPES[Mth.clamp(tag.getByte("Shape"), 0, SHAPES.length - 1)],
                tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"),
                tag.getFloat("First"), tag.getFloat("Second"), tag.getFloat("Angle"),
                tag.getLong("Show"), tag.getLong("Strike"), tag.getInt("Hold"), tag.getFloat("Speed"), tag.getInt("Follow"));
    }

    public enum Shape {
        CIRCLE,
        BAND,
        LANE,
        RING,
        SHADOW,
        TRAP,
        SWEEP,
        AIM_CIRCLE,
        AIM_LANE,
        WEDGE
    }
}
