package com.craisinlord.antarchy.content.entity.mantis;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum MantisAction {
    NONE(Blend.SOFT, null),
    STANCE(Blend.SOFT, Cut.loop("idle", 40.0D)),
    ROCK(Blend.SOFT, Cut.loop("extra.rock", 40.0D)),
    WALK(Blend.SOFT, Cut.stride("walk", 40.0D)),
    STILL(Blend.SHORT, Cut.play("extra.still")),
    SLASH(Blend.SHORT, Cut.play("extra.slash")),
    WING_RIGHT(Blend.SOFT, Cut.play("extra.wing_slice_right")),
    WING_LEFT(Blend.SOFT, Cut.play("extra.wing_slice_left")),
    GRAB(Blend.SOFT, Cut.play("extra.grab")),
    MEAL(Blend.NONE, Cut.play("extra.meal")),
    FEAST(Blend.NONE, Cut.play("extra.feast")),
    SHOW_OFF(Blend.NONE, Cut.play("extra.show_off")),
    LOSE_MEAL(Blend.SHORT, Cut.play("extra.lose_meal")),
    LET_GO(Blend.SHORT, Cut.play("extra.let_go")),
    EAT(Blend.SHORT, Cut.play("eat")),
    THREAT(Blend.SHORT, Cut.play("extra.threat")),
    CALL(Blend.SHORT, Cut.play("extra.call")),
    LEAP(Blend.SHORT, Cut.play("extra.leap")),
    DIVE(Blend.NONE, Cut.loop("fly_descend", 40.0D)),
    PLUNGE(Blend.SOFT, Cut.play("extra.plunge")),
    TAKE_OFF(Blend.SHORT, Cut.play("extra.take_off")),
    CIRCLE(Blend.SOFT, Cut.loop("fly_right", 40.0D)),
    HOVER(Blend.SOFT, Cut.loop("fly", 40.0D)),
    FLYING_CUT(Blend.SOFT, Cut.play("extra.flying_cut")),
    TOUCH_DOWN(Blend.SHORT, Cut.play("extra.touch_down")),
    CLAW_STAB(Blend.SOFT, Cut.play("extra.claw_stab")),
    BIG_SWING(Blend.SHORT, Cut.play("extra.big_swing")),
    CRASH(Blend.NONE, Cut.play("extra.crash")),
    CRASHED(Blend.NONE, Cut.play("extra.crashed")),
    GET_UP(Blend.NONE, Cut.play("extra.get_up")),
    DEFEAT(Blend.SOFT, Cut.play("extra.defeat")),
    BOW(Blend.SOFT, Cut.play("extra.bow")),
    KNOCKED(Blend.SHORT, Cut.play("extra.knocked_over")),
    CAUGHT(Blend.SHORT, Cut.play("extra.caught")),
    MINI_FLY(Blend.SOFT, Cut.loop("fly", 40.0D)),
    MINI_LUNGE(Blend.SOFT, Cut.play("extra.lunge"));

    public static final int DEFEAT_LENGTH = 84;
    public static final int DEFEAT_THUD = 61;
    public static final int CRASH_LENGTH = 20;
    public static final int CRASHED_LENGTH = 79;
    public static final int GET_UP_LENGTH = 41;
    static final int LOOSE_FROM = 15;

    private static final MantisAction[] VALUES = values();

    private final Blend blend;
    @Nullable
    private final Cut cut;

    MantisAction(Blend blend, @Nullable Cut cut) {
        this.blend = blend;
        this.cut = cut;
    }

    public static MantisAction byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public int blendTicks() {
        return this.blend.ticks;
    }

    @Nullable
    public Cut cut() {
        return this.cut;
    }

    public Opening openingAt(double tick) {
        return switch (this) {
            case MEAL -> tick >= 6 && tick < 92 ? Opening.BODY : Opening.NONE;
            case FEAST -> tick >= 4 && tick < 44 ? Opening.BODY : Opening.NONE;
            case EAT -> tick >= 8 && tick < 60 ? Opening.BODY : Opening.NONE;
            case LOSE_MEAL -> tick < 40 ? Opening.BODY : Opening.NONE;
            case CRASHED -> Opening.BODY;
            case CRASH -> tick >= 16 ? Opening.BODY : Opening.NONE;
            case GET_UP -> tick < 5 ? Opening.BODY : Opening.NONE;
            case BIG_SWING -> tick >= LOOSE_FROM ? Opening.CLAW : Opening.NONE;
            default -> Opening.NONE;
        };
    }

    public boolean beatsWings(double tick) {
        return switch (this) {
            case DIVE, CIRCLE, HOVER, FLYING_CUT, CLAW_STAB, BIG_SWING, MINI_FLY -> true;
            case TAKE_OFF -> tick >= 7.0D;
            case LEAP -> tick >= 5.0D && tick < 24.0D;
            case TOUCH_DOWN -> tick < 5.0D;
            default -> false;
        };
    }

    private enum Blend {
        NONE(0),
        SHORT(2),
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

    public record Cut(String clip, double loopLength, boolean strides) {
        static Cut play(String clip) {
            return new Cut(clip, 0.0D, false);
        }

        static Cut loop(String clip, double length) {
            return new Cut(clip, length, false);
        }

        static Cut stride(String clip, double length) {
            return new Cut(clip, length, true);
        }
    }
}
