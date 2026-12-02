package com.craisinlord.antarchy.content.block.entity;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

public final class StatueBones {
    public static final int VALUE_COUNT = 9;

    private static final String LIST = "List";
    private static final String NAME = "N";
    private static final String VALUES = "V";
    private static final String HIDDEN = "H";
    private static final int MAX_BONES = 512;
    private static final int MAX_NAME_LENGTH = 96;
    private static final float MAX_ABS_VALUE = 10000.0F;

    private StatueBones() {
    }

    public record Bone(float[] values, boolean hidden) {
    }

    public static final class Builder {
        private final ListTag list = new ListTag();

        public Builder add(String name, float[] values, boolean hidden) {
            if (this.list.size() >= MAX_BONES || name == null || name.isEmpty() || name.length() > MAX_NAME_LENGTH || values.length != VALUE_COUNT) {
                return this;
            }
            int[] bits = new int[VALUE_COUNT];
            for (int i = 0; i < VALUE_COUNT; i++) {
                bits[i] = Float.floatToIntBits(values[i]);
            }
            CompoundTag bone = new CompoundTag();
            bone.putString(NAME, name);
            bone.putIntArray(VALUES, bits);
            if (hidden) {
                bone.putBoolean(HIDDEN, true);
            }
            this.list.add(bone);
            return this;
        }

        @Nullable
        public CompoundTag build() {
            if (this.list.isEmpty()) {
                return null;
            }
            CompoundTag tag = new CompoundTag();
            tag.put(LIST, this.list);
            return tag;
        }
    }

    public static Map<String, Bone> read(@Nullable CompoundTag tag) {
        Map<String, Bone> bones = new HashMap<>();
        if (tag == null) {
            return bones;
        }
        ListTag list = tag.getList(LIST, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && bones.size() < MAX_BONES; i++) {
            CompoundTag bone = list.getCompound(i);
            String name = bone.getString(NAME);
            int[] bits = bone.getIntArray(VALUES);
            if (name.isEmpty() || name.length() > MAX_NAME_LENGTH || bits.length != VALUE_COUNT) {
                continue;
            }
            float[] values = new float[VALUE_COUNT];
            boolean valid = true;
            for (int v = 0; v < VALUE_COUNT; v++) {
                float value = Float.intBitsToFloat(bits[v]);
                if (!Float.isFinite(value) || Math.abs(value) > MAX_ABS_VALUE) {
                    valid = false;
                    break;
                }
                values[v] = value;
            }
            if (valid) {
                bones.put(name, new Bone(values, bone.getBoolean(HIDDEN)));
            }
        }
        return bones;
    }

    @Nullable
    public static CompoundTag sanitize(@Nullable CompoundTag tag) {
        Builder builder = new Builder();
        read(tag).forEach((name, bone) -> builder.add(name, bone.values(), bone.hidden()));
        return builder.build();
    }
}
