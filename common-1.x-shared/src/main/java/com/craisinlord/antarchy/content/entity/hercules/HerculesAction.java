package com.craisinlord.antarchy.content.entity.hercules;

import java.util.List;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum HerculesAction {
    NONE(true),
    STANCE(true, Cut.loop(0, "idle", 80.0D)),
    DIVE(true, Cut.play(0, "burrow_down")),
    UNDER(false, Cut.hold(0, "burrow_down", 31.0D)),
    ERUPT(false, Cut.play(0, "erupt")),
    SLAM(true, Cut.fast(0, "attack.slam", 1.5D)),
    WINDUP(true, Cut.fast(0, "attack.charge_windup", 1.5D)),
    CHARGE(false, Cut.loop(0, "charge", 10.0D)),
    SKID(false, Cut.play(0, "attack.charge_skid")),
    HOP(false, Cut.play(0, "attack.charge_hop")),
    HEAVE(true, Cut.play(0, "attack.heave_rock")),
    STUCK(false, Cut.play(0, "horn_stuck")),
    FLIP(false, Cut.part(0, "tumble", 0.4D), Cut.play(26, "on_back"), Cut.play(98, "roll_over")),
    RISEN(false, Cut.loop(0, "idle", 80.0D)),
    TAKE_OFF(true, Cut.play(0, "take_off")),
    FLY(true, Cut.loop(0, "fly", 10.0D)),
    FLY_GRAB(false, Cut.part(0, "attack.fly_grab", 1.4D)),
    FLY_DROP(true, Cut.play(0, "attack.fly_drop")),
    FLY_LAND(false, Cut.play(0, "attack.fly_land")),
    STAB(false, Cut.part(0, "attack.burrow_stab", 0.4D)),
    BIG_ERUPT(false, Cut.part(0, "attack.burrow_erupt", 0.4D)),
    HAMMER(false, Cut.play(0, "attack.rock_hammer"), Cut.part(76, "attack.rock_hammer", 40.0D), Cut.play(112, "attack.rock_hammer_last")),
    LIFT(true, Cut.play(0, "attack.big_lift"), Cut.play(78, "hold_up")),
    THROW(false, Cut.part(0, "attack.slam", 18.0D)),
    CRUSHED(true, Cut.play(0, "crushed")),
    DEFEAT(true, Cut.play(0, "defeat")),
    JAB(true, Cut.fast(0, "attack.slam", 2.375D));

    public static final int FLIP_LENGTH = 136;
    public static final int DEFEAT_LENGTH = 124;
    private static final HerculesAction[] VALUES = values();

    private final boolean blends;
    private final List<Cut> cuts;

    HerculesAction(boolean blends, Cut... cuts) {
        this.blends = blends;
        this.cuts = List.of(cuts);
    }

    public static HerculesAction byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public boolean blends() {
        return this.blends;
    }

    @Nullable
    public Cut cutAt(double tick) {
        Cut current = null;
        for (Cut cut : this.cuts) {
            if (current == null || tick >= cut.from()) {
                current = cut;
            }
        }
        return current;
    }

    public Opening openingAt(double tick) {
        return switch (this) {
            case STUCK -> during(tick, 6, 78, Opening.HEAD);
            case FLIP -> during(tick, 22, 110, Opening.BELLY);
            case LIFT -> during(tick, 78, 178, Opening.BELLY);
            default -> Opening.NONE;
        };
    }

    public boolean walks() {
        return switch (this) {
            case NONE, STANCE, SLAM, JAB, WINDUP, HEAVE, HAMMER, LIFT, THROW, RISEN, SKID -> true;
            default -> false;
        };
    }

    public boolean appears() {
        return this == RISEN || this == ERUPT || this == STAB || this == BIG_ERUPT;
    }

    public boolean holdsFloor() {
        return this == LIFT || this == CRUSHED;
    }

    private static Opening during(double tick, int from, int to, Opening opening) {
        return tick >= from && tick < to ? opening : Opening.NONE;
    }

    public enum Opening {
        NONE,
        HEAD,
        BELLY
    }

    public record Cut(double from, String clip, double clipFrom, double rate, double loopLength) {
        static Cut play(double from, String clip) {
            return new Cut(from, clip, 0.0D, 1.0D, 0.0D);
        }

        static Cut fast(double from, String clip, double rate) {
            return new Cut(from, clip, 0.0D, rate, 0.0D);
        }

        static Cut part(double from, String clip, double clipFrom) {
            return new Cut(from, clip, clipFrom, 1.0D, 0.0D);
        }

        static Cut hold(double from, String clip, double clipFrom) {
            return new Cut(from, clip, clipFrom, 0.0D, 0.0D);
        }

        static Cut loop(double from, String clip, double length) {
            return new Cut(from, clip, 0.0D, 1.0D, length);
        }

        public double clipTick(double tick) {
            double time = this.clipFrom + Math.max(0.0D, tick - this.from) * this.rate;
            return this.loopLength > 0.0D ? time % this.loopLength : time;
        }
    }
}
