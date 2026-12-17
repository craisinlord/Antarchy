package com.craisinlord.antarchy.content.entity.emperor;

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
        return VALUES[Math.clamp(id, 0, VALUES.length - 1)];
    }
}
