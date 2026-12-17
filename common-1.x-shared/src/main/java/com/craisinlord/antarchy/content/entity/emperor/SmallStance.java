package com.craisinlord.antarchy.content.entity.emperor;

import net.minecraft.util.Mth;

public enum SmallStance {
    FREE,
    WAIT,
    READY,
    AIM,
    RUN,
    DAZED,
    BOW,
    SLEEP,
    TUMBLE,
    RIDE;

    private static final SmallStance[] VALUES = values();

    public static SmallStance byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }
}
