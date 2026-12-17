package com.craisinlord.antarchy.content.entity.king;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum KingMove {
    NONE(null, 0.0D, Ends.OVER),
    BITE_FIRE("snap_l", 1.25D, Ends.OVER, KingHead.FIRE),
    BITE_CROWN("snap_c", 1.25D, Ends.OVER, KingHead.CROWN),
    BITE_ICE("snap_r", 1.25D, Ends.OVER, KingHead.ICE),
    SHOOT_FIRE("spit_l", 1.25D, Ends.OVER, KingHead.FIRE),
    SHOOT_CROWN("spit_c", 1.25D, Ends.OVER, KingHead.CROWN),
    SHOOT_ICE("spit_r", 1.25D, Ends.OVER, KingHead.ICE),
    FLINCH_FIRE("flinch_l", 0.6D, Ends.OVER, KingHead.FIRE),
    FLINCH_CROWN("flinch_c", 0.6D, Ends.OVER, KingHead.CROWN),
    FLINCH_ICE("flinch_r", 0.6D, Ends.OVER, KingHead.ICE),
    GUST("wing_gust", 2.75D, Ends.OVER),
    FLY("fly", 2.0D, Ends.LOOPS),
    WALK("walk", 2.0D, Ends.LOOPS),
    SWOOP("swoop", 1.2D, Ends.LOOPS),
    CONDUCT("conduct", 2.4D, Ends.LOOPS),
    MARCH_RIGHT("march_r", 2.7D, Ends.OVER),
    MARCH_LEFT("march_l", 2.7D, Ends.OVER),
    GATE("gate", 4.75D, Ends.OVER),
    CROSS("cross", 2.95D, Ends.OVER),
    SWEEP_RIGHT("sweep_r", 2.55D, Ends.STAYS),
    SWEEP_LEFT("sweep_l", 2.55D, Ends.STAYS),
    ICE_WALL("ice_wall", 1.7D, Ends.OVER),
    FIRE_WALL("fire_wall", 2.45D, Ends.OVER),
    STORM_THROW("storm_throw", 1.4D, Ends.OVER),
    REAR_SLAM("rear_slam", 2.1D, Ends.OVER),
    TAKEOFF("takeoff", 0.9D, Ends.STAYS),
    HANG("hang", 1.1D, Ends.STAYS),
    DIVE("dive", 0.4D, Ends.STAYS),
    LAND("land", 1.3D, Ends.OVER),
    ALIGHT("alight", 0.9D, Ends.OVER),
    STAMP_RIGHT("stamp_r", 1.15D, Ends.OVER),
    STAMP_LEFT("stamp_l", 1.15D, Ends.OVER),
    SPEAK("speak_law", 2.0D, Ends.OVER),
    KNEEL("kneel", 3.2D, Ends.HELD),
    DRAGGED("dragged", 3.2D, Ends.HELD),
    STUCK_FIRE("stuck_l", 3.2D, Ends.HELD),
    STUCK_CROWN("stuck_c", 3.2D, Ends.HELD),
    STUCK_ICE("stuck_r", 3.2D, Ends.HELD),
    CUT_RIGHT("cut_r", 2.1D, Ends.OVER),
    CUT_LEFT("cut_l", 2.1D, Ends.OVER),
    ENRAGE("enrage", 2.4D, Ends.OVER),
    DEFEAT("death", 1.25D, Ends.STAYS);

    public static final double WHIP = 0.62D;
    public static final double SNAP = 0.625D;
    private static final double HELD_FROM = 0.8D;
    private static final KingMove[] VALUES = values();
    public static final int COUNT = VALUES.length;

    @Nullable
    private final String clip;
    private final double length;
    private final Ends ends;
    @Nullable
    private final KingHead only;

    private enum Ends {
        /** Plays once. */
        OVER,
        /** Stops on its last frame. */
        STAYS,
        LOOPS,
        /** Goes into a pose, then keeps moving in it. */
        HELD
    }

    KingMove(@Nullable String clip, double length, Ends ends) {
        this(clip, length, ends, null);
    }

    KingMove(@Nullable String clip, double length, Ends ends, @Nullable KingHead only) {
        this.clip = clip;
        this.length = length;
        this.ends = ends;
        this.only = only;
    }

    public static KingMove byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public static KingMove bite(KingHead head) {
        return pick(head, BITE_FIRE, BITE_CROWN, BITE_ICE);
    }

    public static KingMove shoot(KingHead head) {
        return pick(head, SHOOT_FIRE, SHOOT_CROWN, SHOOT_ICE);
    }

    public static KingMove flinch(KingHead head) {
        return pick(head, FLINCH_FIRE, FLINCH_CROWN, FLINCH_ICE);
    }

    public static KingMove stuck(KingHead head) {
        return pick(head, STUCK_FIRE, STUCK_CROWN, STUCK_ICE);
    }

    private static KingMove pick(KingHead head, KingMove fire, KingMove crown, KingMove ice) {
        return switch (head) {
            case FIRE -> fire;
            case CROWN -> crown;
            case ICE -> ice;
        };
    }

    @Nullable
    public String clip() {
        return this.clip;
    }

    /** Whether this move decides where the head looks. The other heads keep watching you while one of them shoots or bites. */
    public boolean drives(KingHead head) {
        return this != NONE && !this.isStance() && (this.only == null || this.only == head);
    }

    /** Whether it puts him on the floor. */
    public boolean floors() {
        return switch (this) {
            case KNEEL, DRAGGED, STUCK_FIRE, STUCK_CROWN, STUCK_ICE, DEFEAT -> true;
            default -> false;
        };
    }

    public double length() {
        return this.length;
    }

    /** Walking and flying are how he stands, so everything else plays on top of them. */
    public boolean isStance() {
        return this == FLY || this == WALK;
    }

    public boolean playing(double time) {
        return this != NONE && time >= 0.0D && (this.ends != Ends.OVER || time < this.length);
    }

    public double frame(double time) {
        return switch (this.ends) {
            case OVER, STAYS -> Mth.clamp(time, 0.0D, this.length);
            case LOOPS -> Mth.positiveModulo(time, this.length);
            case HELD -> time < this.length ? Math.max(0.0D, time) : HELD_FROM + (time - HELD_FROM) % (this.length - HELD_FROM);
        };
    }
}
