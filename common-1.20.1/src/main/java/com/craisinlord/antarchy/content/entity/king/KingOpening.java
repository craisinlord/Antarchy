package com.craisinlord.antarchy.content.entity.king;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum KingOpening {
    NONE(null),
    CHEST(null),
    FIRE(KingHead.FIRE),
    CROWN(KingHead.CROWN),
    ICE(KingHead.ICE),
    ALL(null);

    private static final KingOpening[] VALUES = values();

    @Nullable
    private final KingHead head;

    KingOpening(@Nullable KingHead head) {
        this.head = head;
    }

    public static KingOpening byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public static KingOpening of(KingHead head) {
        return switch (head) {
            case FIRE -> FIRE;
            case CROWN -> CROWN;
            case ICE -> ICE;
        };
    }

    @Nullable
    public KingHead head() {
        return this.head;
    }
}
