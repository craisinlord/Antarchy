package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.anthology.boss.MotionPath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class HerculesPath {
    private static final int KNOT_SIZE = 4;

    @Nullable
    private final MotionPath ground;
    private final long start;
    private final List<Knot> knots;
    private final List<Vec3> slopes;

    private HerculesPath(@Nullable MotionPath ground, long start, List<Knot> knots, Vec3 firstSlope) {
        this.ground = ground;
        this.start = start;
        this.knots = List.copyOf(knots);
        this.slopes = slopes(this.knots, firstSlope);
    }

    static HerculesPath overGround(MotionPath path) {
        return new HerculesPath(path, 0L, List.of(), Vec3.ZERO);
    }

    static HerculesPath flight(long start, Vec3 firstSlope, List<Knot> knots) {
        return new HerculesPath(null, start, knots, firstSlope);
    }

    public boolean hugsGround() {
        return this.ground != null;
    }

    public Vec3 end() {
        return this.ground != null ? this.ground.end() : this.knots.get(this.knots.size() - 1).at();
    }

    public Vec3 at(double time) {
        if (this.ground != null) {
            return this.ground.at(time);
        }
        double tick = time - this.start;
        if (tick <= this.knots.get(0).tick()) {
            return this.knots.get(0).at();
        }
        for (int i = 1; i < this.knots.size(); i++) {
            Knot next = this.knots.get(i);
            if (tick <= next.tick()) {
                Knot previous = this.knots.get(i - 1);
                double span = next.tick() - previous.tick();
                double f = (tick - previous.tick()) / span;
                double f2 = f * f;
                double f3 = f2 * f;
                return previous.at().scale(2.0D * f3 - 3.0D * f2 + 1.0D)
                        .add(this.slopes.get(i - 1).scale((f3 - 2.0D * f2 + f) * span))
                        .add(next.at().scale(3.0D * f2 - 2.0D * f3))
                        .add(this.slopes.get(i).scale((f3 - f2) * span));
            }
        }
        return this.knots.get(this.knots.size() - 1).at();
    }

    public Vec3 velocity(double time) {
        return this.at(time + 0.5D).subtract(this.at(time - 0.5D));
    }

    private static List<Vec3> slopes(List<Knot> knots, Vec3 firstSlope) {
        List<Vec3> slopes = new ArrayList<>(knots.size());
        for (int i = 0; i < knots.size(); i++) {
            if (i == 0) {
                slopes.add(firstSlope);
            } else if (i == knots.size() - 1) {
                slopes.add(Vec3.ZERO);
            } else {
                double before = knots.get(i).tick() - knots.get(i - 1).tick();
                double after = knots.get(i + 1).tick() - knots.get(i).tick();
                Vec3 fromBefore = knots.get(i).at().subtract(knots.get(i - 1).at()).scale(1.0D / before);
                Vec3 toAfter = knots.get(i + 1).at().subtract(knots.get(i).at()).scale(1.0D / after);
                slopes.add(fromBefore.scale(after).add(toAfter.scale(before)).scale(1.0D / (before + after)));
            }
        }
        return List.copyOf(slopes);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (this.ground != null) {
            tag.put("Ground", this.ground.save());
            return tag;
        }
        tag.putLong("Start", this.start);
        ListTag values = new ListTag();
        Vec3 slope = this.slopes.get(0);
        values.add(DoubleTag.valueOf(slope.x));
        values.add(DoubleTag.valueOf(slope.y));
        values.add(DoubleTag.valueOf(slope.z));
        for (Knot knot : this.knots) {
            values.add(DoubleTag.valueOf(knot.tick()));
            values.add(DoubleTag.valueOf(knot.at().x));
            values.add(DoubleTag.valueOf(knot.at().y));
            values.add(DoubleTag.valueOf(knot.at().z));
        }
        tag.put("Knots", values);
        return tag;
    }

    @Nullable
    public static HerculesPath load(CompoundTag tag) {
        if (tag.contains("Ground", Tag.TAG_COMPOUND)) {
            MotionPath path = MotionPath.load(tag.getCompound("Ground"));
            return path == null ? null : overGround(path);
        }
        ListTag values = tag.getList("Knots", Tag.TAG_DOUBLE);
        if (values.size() < 3 + KNOT_SIZE) {
            return null;
        }
        List<Knot> knots = new ArrayList<>();
        for (int i = 3; i + KNOT_SIZE <= values.size(); i += KNOT_SIZE) {
            knots.add(new Knot(values.getDouble(i), new Vec3(values.getDouble(i + 1), values.getDouble(i + 2), values.getDouble(i + 3))));
        }
        return flight(tag.getLong("Start"), new Vec3(values.getDouble(0), values.getDouble(1), values.getDouble(2)), knots);
    }

    record Knot(double tick, Vec3 at) {
    }
}
