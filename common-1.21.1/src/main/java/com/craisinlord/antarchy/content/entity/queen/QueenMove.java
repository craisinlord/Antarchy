package com.craisinlord.antarchy.content.entity.queen;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum QueenMove {
    NONE(null, 0.0D, false),
    BITE("bite", 1.0D, false),
    SHOOT("shoot", 1.25D, false),
    ROAR("minion_spawn", 2.9167D, false),
    GUST("wing_gust", 2.75D, false),
    STOMP("stomp", 1.25D, false),
    FALL("death", 1.25D, true),
    DEFEAT("death", 1.25D, true);

    public static final double SNAP = 0.625D;
    public static final double WHIP = 0.62D;
    public static final double SLAM = 0.29D;

    private static final QueenMove[] VALUES = values();

    @Nullable
    private final String clip;
    private final double length;
    private final boolean rests;

    QueenMove(@Nullable String clip, double length, boolean rests) {
        this.clip = clip;
        this.length = length;
        this.rests = rests;
    }

    public static QueenMove byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    @Nullable
    public String clip(@Nullable QueenHead head) {
        if (this == BITE && head != null) {
            return head.biteClip();
        }
        if (this == SHOOT && head != null) {
            return head.shootClip();
        }
        return this.clip;
    }

    public double length() {
        return this.length;
    }

    public boolean playing(double time) {
        return this != NONE && time >= 0.0D && (this.rests || time < this.length);
    }
}
