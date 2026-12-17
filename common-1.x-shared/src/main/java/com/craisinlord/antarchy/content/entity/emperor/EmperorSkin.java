package com.craisinlord.antarchy.content.entity.emperor;

import net.minecraft.util.Mth;

public enum EmperorSkin {
    NORMAL,
    STONE,
    CRACKED_1,
    CRACKED_2,
    CRACKED_3,
    MOLTED;

    private static final EmperorSkin[] VALUES = values();

    public static EmperorSkin byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public boolean stone() {
        return this != NORMAL && this != MOLTED;
    }

    public EmperorSkin cracked() {
        return switch (this) {
            case CRACKED_1 -> CRACKED_2;
            case CRACKED_2, CRACKED_3 -> CRACKED_3;
            default -> CRACKED_1;
        };
    }
}
