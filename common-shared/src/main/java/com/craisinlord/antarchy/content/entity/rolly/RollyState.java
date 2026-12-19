package com.craisinlord.antarchy.content.entity.rolly;

public enum RollyState {
    WALKING(0),
    CURLING(15),
    BALL(0),
    WINDING(0),
    SETTLING(10),
    UNCURLING(9);

    private static final RollyState[] ALL = values();

    private final int ticks;

    RollyState(int ticks) {
        this.ticks = ticks;
    }

    public static RollyState of(int id) {
        return id >= 0 && id < ALL.length ? ALL[id] : WALKING;
    }

    public int ticks() {
        return this.ticks;
    }

    public boolean isBall() {
        return this == BALL || this == WINDING || this == SETTLING;
    }
}
