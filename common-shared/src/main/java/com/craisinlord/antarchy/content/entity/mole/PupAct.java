package com.craisinlord.antarchy.content.entity.mole;

public enum PupAct {
    NONE,
    DIG_IN,
    BURIED,
    HILL,
    NIP,
    CHURN,
    TUMBLE;

    private static final PupAct[] ALL = values();

    public static PupAct of(int id) {
        return id >= 0 && id < ALL.length ? ALL[id] : NONE;
    }

    public boolean isPinned() {
        return this == BURIED || this == HILL || this == CHURN;
    }
}
