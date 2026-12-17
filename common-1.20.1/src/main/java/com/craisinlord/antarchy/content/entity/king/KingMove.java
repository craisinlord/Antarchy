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
    DEFEAT("death", 1.25D, true),
    WRITE("ice_write", 1.25D, false),
    DECREE("crown_decree", 2.0D, false),
    BREATH("fire_breath", 2.6D, false),
    FLINCH("flinch", 0.6D, false),
    COURT_BOW("court_bow", 3.6D, false),
    AUDIENCE("audience", 3.6D, false),
    SUMMON_FIRE("summon_l", 1.8D, false),
    SUMMON_ICE("summon_r", 1.8D, false),
    SUMMON_SIDES("summon_lr", 1.8D, false),
    SUMMON_RISE("summon_c", 1.8D, false),
    SUMMON_LOW("summon_down", 1.8D, false),
    HALT("halt", 3.6D, false);

    public static final double BREATH_OPENS = 0.4D;
    public static final double HALT_LENGTH = 3.6D;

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
        if (this == FLINCH || this == AUDIENCE) {
            return head == null ? null : this.clip + switch (head) {
                case FIRE -> "_l";
                case CROWN -> "_c";
                case ICE -> "_r";
            };
        }
        return this.clip;
    }

    public boolean drives(KingHead head, @Nullable KingHead own) {
        return switch (this) {
            case NONE, WALK, FLY -> false;
            case BITE, SHOOT, WRITE, BREATH, FLINCH, AUDIENCE -> head == own;
            case SUMMON_FIRE -> head == KingHead.FIRE || head == KingHead.CROWN;
            case SUMMON_ICE -> head == KingHead.ICE || head == KingHead.CROWN;
            case SUMMON_RISE, SUMMON_LOW -> head == KingHead.CROWN;
            case ROAR, GUST, STOMP, STRUCK, DEFEAT, DECREE, COURT_BOW, SUMMON_SIDES, HALT -> true;
        };
    }

    public boolean lowers(KingHead head, @Nullable KingHead own) {
        return switch (this) {
            case COURT_BOW, HALT -> true;
            case AUDIENCE -> head == own;
            case DECREE -> head != KingHead.CROWN;
            default -> false;
        };
    }

    public double length() {
        return this.length;
    }

    public boolean loops() {
        return this == FLY || this == WALK;
    }

    public boolean playing(double time) {
        return this != NONE && time >= 0.0D && (this.rests || this.loops() || time < this.length);
    }
}
