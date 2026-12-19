package com.craisinlord.antarchy.content.entity.kraken;

import net.minecraft.util.Mth;

public enum KrakenStage {
    SUMMONING,
    SEA,
    RISING,
    SKY,
    LAST,
    DEFEATED,
    FALLING,
    LAST_SEA,
    CONDUITS;

    private static final KrakenStage[] VALUES = values();

    public static KrakenStage byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public boolean fighting() {
        return this == SEA || this == SKY || this == LAST || this == LAST_SEA;
    }

    public boolean aloft() {
        return this == SKY || this == LAST || this == CONDUITS;
    }

    public boolean protectsFalls() {
        return this != SUMMONING && this != SEA;
    }

    public boolean hidden() {
        return this == SUMMONING;
    }
}
