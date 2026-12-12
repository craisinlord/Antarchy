package com.craisinlord.antarchy.content.entity.antzilla;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

final class AntzillaParts {
    private static final int BITS = 3;
    private static final int MASK = (1 << BITS) - 1;

    private final Map<AntzillaPart, Float> taken = new EnumMap<>(AntzillaPart.class);

    boolean hurt(AntzillaPart part, float amount, float maxHealth) {
        if (this.broken(part)) {
            return false;
        }
        float limit = part.share() * maxHealth;
        float before = this.taken.getOrDefault(part, 0.0F);
        float total = before + amount;
        this.taken.put(part, total);
        return before < limit && total >= limit;
    }

    int stage(AntzillaPart part, float maxHealth) {
        float total = this.taken.getOrDefault(part, 0.0F);
        return Mth.clamp((int) (total / (part.share() * maxHealth) * AntzillaPart.BROKEN), 0, AntzillaPart.BROKEN);
    }

    boolean broken(AntzillaPart part) {
        return this.taken.getOrDefault(part, 0.0F) == Float.MAX_VALUE;
    }

    void breakOff(AntzillaPart part) {
        this.taken.put(part, Float.MAX_VALUE);
    }

    void mend(AntzillaPart part) {
        this.taken.remove(part);
    }

    void mendAll() {
        this.taken.clear();
    }

    int pack(float maxHealth) {
        int packed = 0;
        for (AntzillaPart part : AntzillaPart.values()) {
            int stage = this.broken(part) ? AntzillaPart.BROKEN : Math.min(AntzillaPart.BROKEN - 1, this.stage(part, maxHealth));
            packed |= stage << part.ordinal() * BITS;
        }
        return packed;
    }

    static int unpack(int packed, AntzillaPart part) {
        return packed >> part.ordinal() * BITS & MASK;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        this.taken.forEach((part, total) -> tag.putFloat(part.name(), total));
        return tag;
    }

    void load(CompoundTag tag) {
        this.taken.clear();
        for (AntzillaPart part : AntzillaPart.values()) {
            if (tag.contains(part.name())) {
                this.taken.put(part, tag.getFloat(part.name()));
            }
        }
    }
}
