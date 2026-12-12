package com.craisinlord.antarchy.content.entity.king;

import java.util.Locale;
import net.minecraft.network.chat.Component;

public enum KingDecree {
    KNEEL(4.18D),
    COME_NO_CLOSER(5.0D),
    APPROACH(4.95D),
    HOLD_YOUR_GROUND(0.6D),
    THE_LINE(0.6D);

    public static final double LENGTH = 11.0D;
    public static final double NO_CLOSER_RADIUS = 18.0D;
    public static final double APPROACH_RADIUS = 16.0D;
    public static final double APPROACH_REACH = 32.0D;
    public static final double HOLD_HALF = 2.5D;
    public static final double LINE_BACK = 3.0D;
    public static final double LINE_HALF_LENGTH = 22.0D;

    private final double obey;

    KingDecree(double obey) {
        this.obey = obey;
    }

    double obey() {
        return this.obey;
    }

    String key() {
        return "entity.antarchy.king.decree." + this.name().toLowerCase(Locale.ROOT);
    }

    Component title() {
        return Component.translatable(this.key());
    }

    Component rule() {
        return Component.translatable(this.key() + ".rule");
    }
}
