package com.craisinlord.antarchy.content.entity.king;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum KingMove {
    NONE(null, 0.0D, false),
    BITE("bite", 1.0D, false),
    SHOOT("shoot", 1.25D, false),
    ROAR("minion_spawn", 2.9167D, false),
    GUST("wing_gust", 2.75D, false),
    STOMP("stomp", 1.25D, false),
    FLY("fly", 2.0D, false),
    WALK("walk", 2.0D, false),
    STRUCK("death", 1.25D, true),
    DEFEAT("death", 1.25D, true);

    public static final double SNAP = 0.625D;
    public static final double WHIP = 0.62D;
    public static final double GUST_DOWN = 0.96D;
    public static final double SLAM = 0.29D;

    private static final KingMove[] VALUES = values();

    @Nullable
    private final String clip;
    private final double length;
    private final boolean rests;

    KingMove(@Nullable String clip, double length, boolean rests) {
        this.clip = clip;
        this.length = length;
        this.rests = rests;
    }

    public static KingMove byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    @Nullable
    public String clip(@Nullable KingHead head) {
        if (this == BITE && head != null) {
            return head.biteClip();
        }
        if (this == SHOOT && head != null) {
            return head.shootClip();
        }
        return this.clip;
    }

    public boolean loops() {
        return this == FLY || this == WALK;
    }

    public boolean playing(double time) {
        return this != NONE && time >= 0.0D && (this.rests || this.loops() || time < this.length);
    }
}
