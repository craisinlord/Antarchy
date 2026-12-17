package com.craisinlord.antarchy.content.entity.emperor;

import java.util.List;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum EmperorAction {
    NONE(0.0D, 0.0D),
    SLEEP(0.0D, 0.0D, Cut.still("wake", 0.0D)),
    WAKE(1.0D, 10.2D, Cut.play(1.0D, "wake")),
    SNAP(0.4D, 5.5D, Cut.play(0.0D, "attack.snap")),
    REPLY_SNAP(0.45D, 2.6D, Cut.play(0.0D, "attack.snap"), Cut.idle(2.3D)),
    TAIL_DUEL(0.4D, 9.5D, Cut.play(0.0D, "attack.tail_duel")),
    CLAW_CAGE(1.2D, 12.1D, Cut.play(1.0D, "attack.claw_cage")),
    SCORPION_TOSS(0.0D, 9.1D, Cut.play(0.0D, "attack.scorpion_toss"), Cut.idle(3.6D),
            Cut.play(5.5D, "attack.stab"), Cut.play(7.2D, "attack.stab"), Cut.idle(8.85D)),
    VENOM_SPIT(1.0D, 7.2D, Cut.idle(0.0D), Cut.play(1.15D, "attack.venom_spit"), Cut.idle(2.45D),
            Cut.play(3.15D, "attack.venom_spit"), Cut.idle(4.45D), Cut.play(5.15D, "attack.venom_spit"), Cut.idle(6.45D)),
    HUNT(0.3D, 9.3D, Cut.play(0.4D, "send_scorpions"), Cut.idle(2.6D),
            Cut.play(4.45D, "attack.venom_spit"), Cut.idle(5.75D), Cut.play(6.85D, "attack.venom_spit"), Cut.idle(8.15D)),
    STONE(0.0D, 0.0D, Cut.play(0.0D, "stone_call")),
    STONE_HIT(0.0D, 0.0D, Cut.play(0.0D, "stone_hit"), Cut.still("stone_call", 1.9D, 0.7D)),
    STONE_SHATTER(0.0D, 5.4D, Cut.play(0.0D, "stone_shatter")),
    STONE_BURST(0.0D, 4.3D, Cut.play(0.0D, "stone_burst")),
    COURT(0.0D, 10.0D, Cut.play(0.0D, "attack.court")),
    MOLT(0.0D, 10.4D, Cut.play(0.0D, "molt")),
    LAST_STING(0.5D, 13.5D, Cut.idle(0.0D), Cut.still("attack.chase_stab", 0.0D, 1.0D), Cut.loop(1.46D, "attack.chase_stab", 0.6D),
            Cut.play(5.6D, "attack.lunge_stuck")),
    LUNGE_MISS(0.0D, 1.1D, Cut.part(0.0D, "attack.stab", 1.1D)),
    DEFEAT(0.0D, 9.6D, Cut.play(0.0D, "defeat"));

    private static final EmperorAction[] VALUES = values();

    private final double from;
    private final double length;
    private final List<Cut> cuts;

    EmperorAction(double from, double length, Cut... cuts) {
        this.from = from;
        this.length = length;
        this.cuts = List.of(cuts);
    }

    public static EmperorAction byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public double from() {
        return this.from;
    }

    public double length() {
        return this.length;
    }

    @Nullable
    public Cut cutAt(double time) {
        Cut current = null;
        for (Cut cut : this.cuts) {
            if (current == null || time >= cut.from()) {
                current = cut;
            }
        }
        return current;
    }

    public Opening openingAt(double time) {
        return switch (this) {
            case CLAW_CAGE -> during(time, ClawCageAttack.OPENS, ClawCageAttack.CLOSES, Opening.HEAD);
            case STONE_SHATTER -> during(time, 0.3D, 4.5D, Opening.BODY);
            case LAST_STING -> during(time, LastStingAttack.OPENS, LastStingAttack.CLOSES, Opening.HEAD);
            default -> Opening.NONE;
        };
    }

    private static Opening during(double time, double from, double to, Opening opening) {
        return time >= from && time < to ? opening : Opening.NONE;
    }

    public enum Opening {
        NONE,
        HEAD,
        BODY
    }

    public record Cut(double from, @Nullable String clip, double clipFrom, double rate, double loop) {
        static Cut play(double from, String clip) {
            return new Cut(from, clip, 0.0D, 1.0D, 0.0D);
        }

        static Cut part(double from, String clip, double clipFrom) {
            return new Cut(from, clip, clipFrom, 1.0D, 0.0D);
        }

        static Cut loop(double from, String clip, double loop) {
            return new Cut(from, clip, 0.0D, 1.0D, loop);
        }

        static Cut still(String clip, double clipFrom) {
            return still(clip, clipFrom, 0.0D);
        }

        static Cut still(String clip, double clipFrom, double from) {
            return new Cut(from, clip, clipFrom, 0.0D, 0.0D);
        }

        static Cut idle(double from) {
            return new Cut(from, null, 0.0D, 0.0D, 0.0D);
        }

        public double clipTime(double time) {
            double played = Math.max(0.0D, time - this.from) * this.rate;
            return this.clipFrom + (this.loop > 0.0D ? played % this.loop : played);
        }
    }
}
