package com.craisinlord.antarchy.content.entity.toreterror;

import java.util.List;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum ToreterrorAction {
    NONE(0),
    SLEEP(0, Cut.still("wake")),
    WAKE(160, Cut.play(0, "wake"), Cut.idle(116)),
    SWEEP(90, Cut.part(0, "attack.shell_sweep", 0.0D, 1.25D)),
    CANNON(122, Cut.part(0, "attack.cannon", 0.0D, 1.3D)),
    MORTAR(137, Cut.part(0, "attack.mortar", 0.0D, 1.2D)),
    RICOCHET(0, Cut.part(0, "attack.ricochet_windup", 0.0D, 52.0D / 42.0D)),
    RICOCHET_STOP(30, Cut.play(0, "attack.ricochet_stop")),
    SKYFALL(149, Cut.part(0, "attack.skyfall_windup", 0.0D, 42.0D / 34.0D), Cut.loop(34, "attack.skyfall_air", 4.0D), Cut.play(113, "attack.skyfall_rise")),
    TRIPLE(355, Cut.part(0, "attack.skyfall_windup", 0.0D, 42.0D / 32.0D), Cut.loop(32, "attack.skyfall_air", 4.0D),
            Cut.play(252, "attack.skyfall_stuck")),
    PUMP(129, Cut.part(0, "attack.pump", 0.0D, 1.3D)),
    TOSS(46, Cut.part(0, "attack.bomber_toss", 0.0D, 1.4D)),
    JAMMED(119, Cut.play(0, "stagger.jammed")),
    DEFEAT(90, Cut.play(0, "defeat")),
    PIVOT(60, Cut.part(0, "attack.pivot_spin", 0.0D, 36.0D / 31.0D)),
    COUNTER(55, Cut.part(0, "attack.counter_shot", 0.0D, 1.2D));

    public static final int SPIN_START = 42;
    private static final ToreterrorAction[] VALUES = values();
    public static final int BRAKE_TICKS = 14;
    private static final double SPIN_DEGREES_PER_TICK = 34.2D;

    private final int length;
    private final List<Cut> cuts;

    ToreterrorAction(int length, Cut... cuts) {
        this.length = length;
        this.cuts = List.of(cuts);
    }

    public static ToreterrorAction byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public int length() {
        return this.length;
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
            case TRIPLE -> during(tick, 264, 323);
            case JAMMED -> during(tick, 27, 95);
            default -> Opening.NONE;
        };
    }

    public boolean tuckedAt(double tick) {
        return switch (this) {
            case SLEEP, RICOCHET -> true;
            case WAKE -> tick < 24;
            case SWEEP -> tick >= 7 && tick < 75;
            case RICOCHET_STOP -> tick < BRAKE_TICKS;
            case SKYFALL -> tick >= 7 && tick < 139;
            case TRIPLE -> tick >= 8 && tick < 257;
            case PUMP -> tick >= 7 && tick < 118;
            default -> false;
        };
    }

    public double spinDegrees(double tick) {
        if (this == RICOCHET && tick > SPIN_START) {
            return (tick - SPIN_START) * SPIN_DEGREES_PER_TICK;
        }
        if (this == RICOCHET_STOP && tick < BRAKE_TICKS) {
            double left = BRAKE_TICKS - tick;
            return -SPIN_DEGREES_PER_TICK * left * left / (BRAKE_TICKS * 2.0D);
        }
        return 0.0D;
    }

    private static Opening during(double tick, int from, int to) {
        return tick >= from && tick < to ? Opening.BELLY : Opening.NONE;
    }

    public enum Opening {
        NONE,
        BELLY
    }

    public record Cut(double from, @Nullable String clip, double clipFrom, double rate, double loopLength) {
        static Cut play(double from, String clip) {
            return new Cut(from, clip, 0.0D, 1.0D, 0.0D);
        }

        static Cut part(double from, String clip, double clipFrom, double rate) {
            return new Cut(from, clip, clipFrom, rate, 0.0D);
        }

        static Cut loop(double from, String clip, double length) {
            return new Cut(from, clip, 0.0D, 1.0D, length);
        }

        static Cut still(String clip) {
            return new Cut(0.0D, clip, 0.0D, 0.0D, 0.0D);
        }

        static Cut idle(double from) {
            return new Cut(from, null, 0.0D, 1.0D, 0.0D);
        }

        public double clipTick(double tick) {
            double time = this.clipFrom + Math.max(0.0D, tick - this.from) * this.rate;
            return this.loopLength > 0.0D ? time % this.loopLength : time;
        }
    }
}
