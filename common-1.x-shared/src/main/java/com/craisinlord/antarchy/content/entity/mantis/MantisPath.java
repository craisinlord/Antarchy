package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class MantisPath {
    static final double SWING_RADIUS = 7.2D;
    static final double SWING_RISE = 0.05D;
    static final double WIND_BACK = 0.75D;
    static final double WIND_TICKS = 16.0D;
    static final double WIND_MOVE_TICKS = 14.0D;
    public static final double SWING_TICKS = 25.0D;
    private static final double SWING_TURNS = 1.3D;

    @Nullable
    private final MotionPath line;
    private final boolean ground;
    private final Vec3 pivot;
    private final double firstAngle;
    private final long swing;

    private MantisPath(@Nullable MotionPath line, boolean ground, Vec3 pivot, double firstAngle, long swing) {
        this.line = line;
        this.ground = ground;
        this.pivot = pivot;
        this.firstAngle = firstAngle;
        this.swing = swing;
    }

    static MantisPath overGround(MotionPath line) {
        return new MantisPath(line, true, Vec3.ZERO, 0.0D, 0L);
    }

    static MantisPath throughAir(MotionPath line) {
        return new MantisPath(line, false, Vec3.ZERO, 0.0D, 0L);
    }

    static MantisPath around(Vec3 pivot, double firstAngle, long swing) {
        return new MantisPath(null, false, pivot, firstAngle, swing);
    }

    public boolean hugsGround() {
        return this.ground;
    }

    boolean swings() {
        return this.line == null;
    }

    double angle(double time) {
        double passed = time - this.swing;
        if (passed < 0.0D) {
            double wound = Mth.clamp((passed + WIND_TICKS) / WIND_MOVE_TICKS, 0.0D, 1.0D);
            return this.firstAngle - WIND_BACK * wound * wound * (3.0D - 2.0D * wound);
        }
        double part = Math.min(1.0D, passed / SWING_TICKS);
        return this.firstAngle - WIND_BACK + (Math.PI * 2.0D * SWING_TURNS + WIND_BACK) * (0.35D * part * part + 0.65D * part);
    }

    public Vec3 at(double time) {
        if (this.line != null) {
            return this.line.at(time);
        }
        double angle = this.angle(time);
        return this.pivot.add(Math.sin(angle) * SWING_RADIUS, SWING_RISE, Math.cos(angle) * SWING_RADIUS);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (this.line != null) {
            tag.put("Line", this.line.save());
            tag.putBoolean("Ground", this.ground);
            return tag;
        }
        tag.putDouble("X", this.pivot.x);
        tag.putDouble("Y", this.pivot.y);
        tag.putDouble("Z", this.pivot.z);
        tag.putDouble("Angle", this.firstAngle);
        tag.putLong("Swing", this.swing);
        return tag;
    }

    @Nullable
    public static MantisPath load(CompoundTag tag) {
        if (tag.contains("Line", Tag.TAG_COMPOUND)) {
            MotionPath line = MotionPath.load(tag.getCompound("Line"));
            return line == null ? null : new MantisPath(line, tag.getBoolean("Ground"), Vec3.ZERO, 0.0D, 0L);
        }
        if (!tag.contains("Swing")) {
            return null;
        }
        return around(new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z")), tag.getDouble("Angle"), tag.getLong("Swing"));
    }
}
