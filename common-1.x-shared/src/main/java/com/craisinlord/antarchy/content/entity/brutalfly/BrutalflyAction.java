package com.craisinlord.antarchy.content.entity.brutalfly;

import java.util.List;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum BrutalflyAction {
    NONE(0.0D),
    COCOON(0.0D, Shell.SEALED, Cut.loop(0.0D, "idle", 4.0D)),
    COCOON_HIT(0.75D, Shell.SEALED, Cut.play(0.0D, "hit")),
    HATCH(3.4D, Shell.OPENING, Cut.play(0.0D, "hatch")),
    STING(StingAttack.LENGTH, Cut.fast(0.0D, "sting", 0.0D, StingAttack.RATE)),
    SCUTTLE(1.0D, Cut.run(0.0D, "walk", StingAttack.SCUTTLE_RATE, 0.5D)),
    SCREECH(ScreechAttack.LENGTH, Cut.fast(0.0D, "screech", 0.0D, ScreechAttack.RATE)),
    POLLEN(PollenAttack.LENGTH, Cut.play(0.0D, "pollen")),
    STRIDE(1.0D, Cut.run(0.0D, "walk", 1.0D, 0.5D)),
    REST(0.0D, Cut.loop(0.0D, "idle", 2.0D)),
    TAKE_OFF(TakeOff.LIFT, Cut.play(0.0D, "phase_change")),
    FLY(0.0D, Cut.loop(0.0D, "fly", 1.0D)),
    GLIDE(0.0D, Cut.loop(0.0D, "glide", 2.0D)),
    HOVER(0.0D, Cut.loop(0.0D, "fly_idle", 4.0D)),
    DASH(0.0D, Cut.loop(0.0D, "dash", 1.0D)),
    CARRY(0.0D, Cut.loop(0.0D, "fly_idle_grab", 4.0D)),
    SPIN(MoltSequence.SPIN, Shell.OPENING, Cut.fast(0.0D, "hatch", MoltSequence.SPIN, -1.0D)),
    WRAPPED(0.0D, Shell.WRAPPED, Cut.loop(0.0D, "idle", 4.0D)),
    WRAPPED_HIT(0.75D, Shell.WRAPPED, Cut.play(0.0D, "hit")),
    MOLT(MoltSequence.TEAR_OUT, Shell.OPENING, Cut.fast(0.0D, "hatch", MoltSequence.STRUGGLE, MoltSequence.TEAR_RATE)),
    DEATH(3.2D, Cut.play(0.0D, "death")),
    BITE(BiteAttack.LENGTH, Cut.play(0.0D, "bite")),
    CHARGE(0.0D, Cut.loop(0.0D, "charge", 1.0D)),
    WING_SLAM(1.8D, Cut.play(0.0D, "wing_slam"));

    private static final BrutalflyAction[] VALUES = values();

    private final double length;
    private final Shell shell;
    private final List<Cut> cuts;

    BrutalflyAction(double length, Cut... cuts) {
        this(length, Shell.NONE, cuts);
    }

    BrutalflyAction(double length, Shell shell, Cut... cuts) {
        this.length = length;
        this.shell = shell;
        this.cuts = List.of(cuts);
    }

    public static BrutalflyAction byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public double length() {
        return this.length;
    }

    public boolean inCocoon() {
        return this.shell != Shell.NONE;
    }

    public boolean sealed() {
        return this.shell == Shell.SEALED;
    }

    public boolean wrapped() {
        return this.shell == Shell.WRAPPED;
    }

    public boolean shut() {
        return this.shell == Shell.SEALED || this.shell == Shell.WRAPPED;
    }

    boolean loops() {
        return this.cuts.size() == 1 && this.cuts.get(0).loop() > 0.0D;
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

    private enum Shell {
        NONE,
        SEALED,
        WRAPPED,
        OPENING
    }

    public record Cut(double from, String clip, double clipFrom, double rate, double loop) {
        static Cut play(double from, String clip) {
            return new Cut(from, clip, 0.0D, 1.0D, 0.0D);
        }

        static Cut fast(double from, String clip, double clipFrom, double rate) {
            return new Cut(from, clip, clipFrom, rate, 0.0D);
        }

        static Cut loop(double from, String clip, double loop) {
            return new Cut(from, clip, 0.0D, 1.0D, loop);
        }

        static Cut run(double from, String clip, double rate, double loop) {
            return new Cut(from, clip, 0.0D, rate, loop);
        }

        public double clipTime(double time) {
            double played = Math.max(0.0D, time - this.from) * this.rate;
            return this.clipFrom + (this.loop > 0.0D ? played % this.loop : played);
        }
    }
}
