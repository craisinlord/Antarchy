package com.craisinlord.antarchy.content.entity.king;

import org.jetbrains.annotations.Nullable;

public enum KingTrack {
    BODY("body", null),
    FIRE("head_fire", KingHead.FIRE),
    CROWN("head_crown", KingHead.CROWN),
    ICE("head_ice", KingHead.ICE);

    public static final KingTrack[] ALL = values();

    private final String controller;
    @Nullable
    private final KingHead head;

    KingTrack(String controller, @Nullable KingHead head) {
        this.controller = controller;
        this.head = head;
    }

    public static KingTrack of(KingHead head) {
        return switch (head) {
            case FIRE -> FIRE;
            case CROWN -> CROWN;
            case ICE -> ICE;
        };
    }

    public String controller() {
        return this.controller;
    }

    @Nullable
    public KingHead head() {
        return this.head;
    }
}
