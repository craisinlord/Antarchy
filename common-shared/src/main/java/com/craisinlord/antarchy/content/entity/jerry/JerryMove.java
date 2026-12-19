package com.craisinlord.antarchy.content.entity.jerry;

public enum JerryMove {
    NONE(null),
    CROUCH(null),
    LEAP(null),
    TUMBLE(null),
    SWALLOW(null),
    CLAWS("claws_open"),
    DROP("claws_shut"),
    SNAP_TELL("snap_tell"),
    SNAP("snap_bite"),
    POUNCE_TELL("idle"),
    POUNCE("idle"),
    SHAKE("shake");

    private static final JerryMove[] ALL = values();

    private final String clip;

    JerryMove(String clip) {
        this.clip = clip;
    }

    public static JerryMove of(int id) {
        return id >= 0 && id < ALL.length ? ALL[id] : NONE;
    }

    public String clip() {
        return this.clip;
    }
}
