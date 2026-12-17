package com.craisinlord.antarchy.content.entity.queen;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum QueenOpening {
    NONE(null),
    BODY(null),
    RIGHT(QueenHead.RIGHT),
    LEFT(QueenHead.LEFT),
    CENTER(QueenHead.CENTER);

    private static final QueenOpening[] VALUES = values();

    @Nullable
    private final QueenHead head;

    QueenOpening(@Nullable QueenHead head) {
        this.head = head;
    }

    public static QueenOpening byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public static QueenOpening of(QueenHead head) {
        return switch (head) {
            case RIGHT -> RIGHT;
            case LEFT -> LEFT;
            case CENTER -> CENTER;
        };
    }

    @Nullable
    public QueenHead head() {
        return this.head;
    }
}
