package com.craisinlord.antarchy.content.entity.queen;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum QueenMove {
    NONE(null, 0.0D, false),
    BITE("bite", 1.0D, false),
    SHOOT("shoot", 1.25D, false),
    ROAR("minion_spawn", 2.9167D, false),
    GUST("wing_gust", 1.9D, false),
    STOMP("stomp", 1.25D, false),
    FALL("death", 1.25D, true),
    DEFEAT("death", 1.25D, true),
    TEAR_BITE("tear_bite", 1.45D, false),
    PORTAL("portal_fire", 2.4D, false),
    SHELL_BLOW("shell_blow", 2.0D, false),
    WRING("wring", 2.4D, false),
    TIME_STOP("time_stop", 1.6D, true),
    FLINCH("flinch", 0.9D, false),
    PLUNGE("plunge", 2.1D, false),
    PINNED("plunge", 60.0D, true),
    LAND("land", 1.1D, false),
    PEEK("peek", 60.0D, true),
    PEEK_FIRE("peek_fire", 2.6D, false),
    PEEK_DOWN("peek_down", 1.0D, false),
    STREAM("stream", 2.5D, false),
    DRAG("drag", 60.0D, true);

    public static final double PEEK_UP = 1.1D;
    public static final double PEEK_SHOT = 1.2D;
    public static final double STREAM_SHOT = 0.62D;
    public static final double DRAG_LOW = 1.0D;
    public static final double SNAP = 0.625D;
    public static final double WHIP = 0.62D;
    public static final double SLAM = 0.29D;
    public static final double TEAR_SNAP = 0.9D;
    public static final double TEAR_RAKE = 0.32D;
    public static final double PORTAL_SHOT = 1.25D;
    public static final double BLOW = 1.3D;
    public static final double WRING_FIRE = 1.4D;
    public static final double HALT = 0.8D;
    public static final double PLUNGE_BITE = 0.95D;
    public static final double PORTAL_CUT = 0.25D;
    private static final double PINNED_AT = 1.12D;
    private static final double PEEK_LOOP = 2.0D;
    private static final double DRAGGED_AT = 1.3D;
    private static final double STRAIN = 0.07D;

    private static final QueenMove[] VALUES = values();
    public static final int COUNT = VALUES.length;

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
        if (this.ordinal() >= TEAR_BITE.ordinal() && head != null) {
            return this.clip + head.biteClip().substring("bite".length());
        }
        return this.clip;
    }

    public double clipTime(double time) {
        if (this == PEEK && time > PEEK_UP) {
            return PEEK_UP + (time - PEEK_UP) % PEEK_LOOP;
        }
        if (this == DRAG && time > DRAGGED_AT) {
            return DRAGGED_AT + STRAIN * Math.sin((time - DRAGGED_AT) * 9.0D);
        }
        return this == PINNED ? PINNED_AT + STRAIN * Math.sin(time * 9.0D) : time;
    }

    public double length() {
        return this.length;
    }

    public boolean peeks() {
        return this == PEEK || this == PEEK_FIRE || this == PEEK_DOWN;
    }

    public boolean aims() {
        return this == STREAM || this == DRAG;
    }

    public boolean playing(double time) {
        return this != NONE && time >= 0.0D && (this.rests || time < this.length);
    }
}
