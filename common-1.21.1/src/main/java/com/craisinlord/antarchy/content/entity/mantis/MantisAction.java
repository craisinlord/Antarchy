package com.craisinlord.antarchy.content.entity.mantis;

import java.util.List;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum MantisAction {
    NONE(Blend.SOFT),
    STANCE(Blend.SOFT, Cut.loop(0, "alpha.stand", 84.0D)),
    DIVE(Blend.NONE, Cut.loop(0, "fly", 80.0D)),
    DIVE_LAND(Blend.QUICK, Cut.play(0, "alpha.dive_land")),
    THREAT(Blend.SOFT, Cut.play(0, "alpha.threat")),
    SCREAM(Blend.SOFT, Cut.part(0, "alpha.threat", 9.0D)),
    X_RAISE(Blend.SOFT, Cut.play(0, "attack.x_raise")),
    X_WALK(Blend.SOFT, Cut.stride(0, "attack.x_walk", 25.0D)),
    X_CUT(Blend.QUICK, Cut.play(0, "attack.x_cut")),
    X_CUT_TURNED(Blend.QUICK, Cut.play(0, "attack.x_cut_turned")),
    CROUCH(Blend.SOFT, Cut.play(0, "attack.pounce_crouch")),
    CREEP(Blend.SOFT, Cut.stride(0, "attack.creep", 25.0D)),
    POUNCE_LAND(Blend.SOFT, Cut.play(0, "attack.pounce_land")),
    SWAY(Blend.SOFT, Cut.play(0, "attack.sway")),
    LUNGE(Blend.NONE, Cut.play(0, "attack.lunge")),
    HOLD_UP(Blend.NONE, Cut.play(0, "hold_up")),
    EAT(Blend.NONE, Cut.play(0, "eat")),
    LOSE_MEAL(Blend.SOFT, Cut.play(0, "lose_meal")),
    CARRY_UP(Blend.NONE, Cut.play(0, "carry_up")),
    THROW_DOWN(Blend.NONE, Cut.play(0, "throw_down")),
    LET_GO(Blend.SOFT, Cut.play(0, "let_go")),
    TAKE_OFF(Blend.SOFT, Cut.play(0, "take_off")),
    CIRCLE(Blend.SOFT, Cut.loop(0, "fly.circle_prey", 18.0D)),
    FLYING_CUT(Blend.SOFT, Cut.play(0, "attack.flying_cut")),
    CUT_LAND(Blend.SOFT, Cut.part(0, "attack.pounce_land", 8.0D)),
    CLAW_STAB(Blend.SOFT, Cut.play(0, "attack.claw_stab")),
    BIG_SWING(Blend.SOFT, Cut.play(0, "attack.big_swing")),
    CRASH(Blend.NONE, Cut.play(0, "crash")),
    CRASHED(Blend.NONE, Cut.play(0, "crashed")),
    GET_UP(Blend.NONE, Cut.play(0, "get_up")),
    SWAT(Blend.SOFT, Cut.play(0, "attack.swat_aside")),
    GUARD(Blend.SOFT, Cut.play(0, "guard"), Cut.loop(30, "guard.turn", 40.0D)),
    GUARD_TURN(Blend.SOFT, Cut.loop(0, "guard.turn", 40.0D)),
    GUARD_CUT(Blend.QUICK, Cut.play(0, "attack.guard_cut")),
    DEFEAT(Blend.SOFT, Cut.play(0, "defeat")),
    BOW(Blend.SOFT, Cut.play(0, "bow")),
    KNOCKED(Blend.NONE, Cut.play(0, "knocked_over")),
    CAUGHT(Blend.NONE, Cut.play(0, "caught")),
    MINI_FLY(Blend.SOFT, Cut.loop(0, "fly", 80.0D)),
    MINI_SWAY(Blend.SOFT, Cut.part(0, "attack.sway", 33.0D)),
    MINI_LUNGE(Blend.NONE, Cut.play(0, "attack.lunge"));

    public static final int DEFEAT_LENGTH = 84;
    public static final int DEFEAT_THUD = 54;
    public static final int MEAL_LENGTH = 56;
    public static final int CRASH_LENGTH = 19;
    public static final int CRASHED_LENGTH = 73;
    public static final int GET_UP_LENGTH = 41;
    static final int LOOSE_FROM = 15;
    private static final MantisAction[] VALUES = values();

    private final Blend blend;
    private final List<Cut> cuts;

    MantisAction(Blend blend, Cut... cuts) {
        this.blend = blend;
        this.cuts = List.of(cuts);
    }

    public static MantisAction byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public int blendTicks() {
        return this.blend.ticks;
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
            case HOLD_UP -> tick >= 3 ? Opening.BODY : Opening.NONE;
            case EAT, LOSE_MEAL, CRASHED -> Opening.BODY;
            case CRASH -> tick >= 16 ? Opening.BODY : Opening.NONE;
            case GET_UP -> tick < 5 ? Opening.BODY : Opening.NONE;
            case BIG_SWING -> tick >= LOOSE_FROM ? Opening.CLAW : Opening.NONE;
            default -> Opening.NONE;
        };
    }

    public boolean guards() {
        return this == GUARD || this == GUARD_TURN || this == GUARD_CUT;
    }

    public boolean flies() {
        return switch (this) {
            case DIVE, TAKE_OFF, CIRCLE, FLYING_CUT, CLAW_STAB, CARRY_UP, THROW_DOWN, MINI_FLY -> true;
            default -> false;
        };
    }

    private enum Blend {
        NONE(0),
        QUICK(1),
        SOFT(4);

        private final int ticks;

        Blend(int ticks) {
            this.ticks = ticks;
        }
    }

    public enum Opening {
        NONE,
        BODY,
        CLAW
    }

    public record Cut(double from, String clip, double clipFrom, double loopLength, boolean strides) {
        static Cut play(double from, String clip) {
            return new Cut(from, clip, 0.0D, 0.0D, false);
        }

        static Cut part(double from, String clip, double clipFrom) {
            return new Cut(from, clip, clipFrom, 0.0D, false);
        }

        static Cut loop(double from, String clip, double length) {
            return new Cut(from, clip, 0.0D, length, false);
        }

        static Cut stride(double from, String clip, double length) {
            return new Cut(from, clip, 0.0D, length, true);
        }

        public double clipTick(double tick, double stridePhase) {
            double time = this.strides ? stridePhase : this.clipFrom + Math.max(0.0D, tick - this.from);
            return this.loopLength > 0.0D ? Mth.positiveModulo(time, this.loopLength) : time;
        }
    }
}
