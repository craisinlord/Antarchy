package com.craisinlord.antarchy.content.entity.antzilla;

import net.minecraft.util.Mth;

public enum HiveMood {
    BURIED(false, false, true, 0.0F),
    PEEKING(false, true, true, 0.0F),
    DANCING(true, true, false, 1.0F),
    STAMPING(true, true, false, 1.0F),
    HUSHED(true, true, true, 1.0F),
    CHEERING(true, true, false, 1.0F),
    COWERING(true, true, false, 0.9F),
    STOPPED(true, true, true, 0.1F),
    HIDING(false, true, false, 0.3F),
    FLED(false, false, false, 1.0F),
    MOURNING(true, true, true, 0.3F);

    private static final HiveMood[] VALUES = values();

    private final boolean out;
    private final boolean eyes;
    private final boolean silent;
    private final float lamp;

    HiveMood(boolean out, boolean eyes, boolean silent, float lamp) {
        this.out = out;
        this.eyes = eyes;
        this.silent = silent;
        this.lamp = lamp;
    }

    static HiveMood byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public boolean out() {
        return this.out;
    }

    public boolean eyes() {
        return this.eyes;
    }

    public boolean silent() {
        return this.silent;
    }

    public float lamp() {
        return this.lamp;
    }
}
