package com.craisinlord.antarchy.content.entity.worm;

import org.jetbrains.annotations.Nullable;

public enum WormAct {
    SURFACE(null, 0),
    BURIED(null, 0),
    GAPE("gape", 18),
    BURST("burst", 10),
    TOPPLE("topple", 21),
    RETREAT("retreat", 18),
    DIVE("dive", 18, 3),
    BREACH("breach", 29),
    CLIMB("climb_out", 22),
    SLAM("slam", 28, 3),
    POP("pop", 40),
    DUCK("dive", 15, 3),
    SINK(null, 14),
    RISE(null, 14),
    RUN(null, 0, 5);

    private static final WormAct[] ALL = values();

    @Nullable
    public final String clip;
    public final int ticks;
    public final int blend;

    WormAct(@Nullable String clip, int ticks) {
        this(clip, ticks, 0);
    }

    WormAct(@Nullable String clip, int ticks, int blend) {
        this.clip = clip;
        this.ticks = ticks;
        this.blend = blend;
    }

    public static WormAct byId(int id) {
        return id >= 0 && id < ALL.length ? ALL[id] : SURFACE;
    }

    public boolean leavesItsSpot() {
        return this == BURIED || this == BREACH || this == CLIMB || this == DIVE;
    }

    public boolean isAbove() {
        return this == SURFACE || this == RUN;
    }

    public boolean isAmbush() {
        return this == GAPE || this == BURST || this == TOPPLE || this == BREACH || this == SLAM;
    }
}
