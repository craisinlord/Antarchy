package com.craisinlord.antarchy.content.entity.antzilla;

import net.minecraft.util.Mth;

public enum HiveMood {
    BURIED(false, true, 0.0F),
    PEEKING(false, true, 0.0F),
    DANCING(true, false, 1.0F),
    STAMPING(true, false, 1.0F),
    HUSHED(true, true, 1.0F),
    CHEERING(true, false, 1.0F),
    COWERING(true, false, 0.9F),
    STOPPED(true, true, 0.1F),
    HIDING(false, false, 0.3F),
    FLED(false, false, 1.0F);

    private static final HiveMood[] VALUES = values();

    private final boolean out;
    private final boolean silent;
    private final float lamp;

    HiveMood(boolean out, boolean silent, float lamp) {
        this.out = out;
        this.silent = silent;
        this.lamp = lamp;
    }

    static HiveMood byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public boolean out() {
        return this.out;
    }

    public boolean silent() {
        return this.silent;
    }

    public float lamp() {
        return this.lamp;
    }
}
