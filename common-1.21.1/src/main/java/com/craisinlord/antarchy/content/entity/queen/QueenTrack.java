package com.craisinlord.antarchy.content.entity.queen;

import org.jetbrains.annotations.Nullable;

public enum QueenTrack {
    BODY("body", null),
    RIGHT("head_right", QueenHead.RIGHT),
    LEFT("head_left", QueenHead.LEFT),
    CENTER("head_center", QueenHead.CENTER);

    public static final QueenTrack[] ALL = values();

    private final String controller;
    @Nullable
    private final QueenHead head;

    QueenTrack(String controller, @Nullable QueenHead head) {
        this.controller = controller;
        this.head = head;
    }

    public static QueenTrack of(QueenHead head) {
        return switch (head) {
            case RIGHT -> RIGHT;
            case LEFT -> LEFT;
            case CENTER -> CENTER;
        };
    }

    public String controller() {
        return this.controller;
    }

    @Nullable
    public QueenHead head() {
        return this.head;
    }
}
