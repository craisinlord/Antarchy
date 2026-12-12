package com.craisinlord.antarchy.content.boss;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class MotionPath {
    private static final int KEY_SIZE = 6;
    private static final MotionPath.Ease[] EASES = MotionPath.Ease.values();

    private final long start;
    private final List<Key> keys;

    private MotionPath(long start, List<Key> keys) {
        this.start = start;
        this.keys = List.copyOf(keys);
    }

    public static Builder from(long start, Vec3 position) {
        return new Builder(start).to(0.0D, position, Ease.LINEAR);
    }

    public long startTime() {
        return this.start;
    }

    public double endTime() {
        return this.start + this.keys.getLast().tick();
    }

    public Vec3 end() {
        return this.keys.getLast().position();
    }

    public Vec3 at(double time) {
        double tick = time - this.start;
        Key previous = this.keys.getFirst();
        if (tick <= previous.tick()) {
            return previous.position();
        }
        for (int i = 1; i < this.keys.size(); i++) {
            Key next = this.keys.get(i);
            if (tick <= next.tick()) {
                double span = next.tick() - previous.tick();
                double fraction = span <= 0.0D ? 1.0D : (tick - previous.tick()) / span;
                Vec3 position = previous.position().lerp(next.position(), next.ease().apply(fraction));
                return next.arc() == 0.0D ? position : position.add(0.0D, Math.sin(fraction * Math.PI) * next.arc(), 0.0D);
            }
            previous = next;
        }
        return previous.position();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Start", this.start);
        ListTag values = new ListTag();
        for (Key key : this.keys) {
            values.add(DoubleTag.valueOf(key.tick()));
            values.add(DoubleTag.valueOf(key.position().x));
            values.add(DoubleTag.valueOf(key.position().y));
            values.add(DoubleTag.valueOf(key.position().z));
            values.add(DoubleTag.valueOf(key.ease().ordinal()));
            values.add(DoubleTag.valueOf(key.arc()));
        }
        tag.put("Keys", values);
        return tag;
    }

    @Nullable
    public static MotionPath load(CompoundTag tag) {
        ListTag values = tag.getList("Keys", Tag.TAG_DOUBLE);
        if (values.size() < KEY_SIZE) {
            return null;
        }
        List<Key> keys = new ArrayList<>(values.size() / KEY_SIZE);
        for (int i = 0; i + KEY_SIZE <= values.size(); i += KEY_SIZE) {
            Vec3 position = new Vec3(values.getDouble(i + 1), values.getDouble(i + 2), values.getDouble(i + 3));
            Ease ease = EASES[Mth.clamp((int) values.getDouble(i + 4), 0, EASES.length - 1)];
            keys.add(new Key(values.getDouble(i), position, ease, values.getDouble(i + 5)));
        }
        return new MotionPath(tag.getLong("Start"), keys);
    }

    private record Key(double tick, Vec3 position, Ease ease, double arc) {
    }

    public enum Ease {
        LINEAR,
        SMOOTH,
        IN,
        OUT;

        double apply(double fraction) {
            return switch (this) {
                case LINEAR -> fraction;
                case SMOOTH -> fraction * fraction * (3.0D - 2.0D * fraction);
                case IN -> fraction * fraction;
                case OUT -> 1.0D - (1.0D - fraction) * (1.0D - fraction);
            };
        }
    }

    public static final class Builder {
        private final long start;
        private final List<Key> keys = new ArrayList<>();

        private Builder(long start) {
            this.start = start;
        }

        public Builder to(double tick, Vec3 position, Ease ease) {
            return this.arc(tick, position, ease, 0.0D);
        }

        public Builder arc(double tick, Vec3 position, Ease ease, double height) {
            this.keys.add(new Key(tick, position, ease, height));
            return this;
        }

        public MotionPath build() {
            return new MotionPath(this.start, this.keys);
        }
    }
}
