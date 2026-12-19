package com.craisinlord.antarchy.content.entity.kraken;

import java.util.List;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum KrakenAction {
    NONE(0.0D, Glow.NONE, 0.0D, 0.0D),
    LASH_LEFT(ArmLashAttack.LENGTH, Glow.LEFT, ArmLashAttack.GLOW_FROM, ArmLashAttack.GLOW_TO,
            Cut.idle(0.0D), Cut.play(ArmLashAttack.SWING_FROM, "swing_left"), Cut.idle(ArmLashAttack.SWING_FROM + 2.0D)),
    LASH_RIGHT(ArmLashAttack.LENGTH, Glow.RIGHT, ArmLashAttack.GLOW_FROM, ArmLashAttack.GLOW_TO,
            Cut.idle(0.0D), Cut.play(ArmLashAttack.SWING_FROM, "swing_right"), Cut.idle(ArmLashAttack.SWING_FROM + 2.0D)),
    GRIP_LEFT(ArmLashAttack.GRIP_LENGTH, Glow.LEFT, ArmLashAttack.GLOW_FROM, ArmLashAttack.GRIP_LAND,
            Glow.LEFT, ArmLashAttack.GRIP_LAND, ArmLashAttack.GRIP_LET_GO,
            Cut.idle(0.0D), Cut.play(ArmLashAttack.SWING_FROM, "swing_left"), Cut.play(ArmLashAttack.GRIP_LAND, "grip_hold_left").takingOver(),
            Cut.keys("swing_left", ArmLashAttack.GRIP_LET_GO, ArmLashAttack.GRIP_LET_GO, ArmLashAttack.GRIP, ArmLashAttack.GRIP_LET_GO + ArmLashAttack.LET_GO, 2.0D).takingOver(),
            Cut.idle(ArmLashAttack.GRIP_LET_GO + ArmLashAttack.LET_GO)),
    GRIP_RIGHT(ArmLashAttack.GRIP_LENGTH, Glow.RIGHT, ArmLashAttack.GLOW_FROM, ArmLashAttack.GRIP_LAND,
            Glow.RIGHT, ArmLashAttack.GRIP_LAND, ArmLashAttack.GRIP_LET_GO,
            Cut.idle(0.0D), Cut.play(ArmLashAttack.SWING_FROM, "swing_right"), Cut.play(ArmLashAttack.GRIP_LAND, "grip_hold_right").takingOver(),
            Cut.keys("swing_right", ArmLashAttack.GRIP_LET_GO, ArmLashAttack.GRIP_LET_GO, ArmLashAttack.GRIP, ArmLashAttack.GRIP_LET_GO + ArmLashAttack.LET_GO, 2.0D).takingOver(),
            Cut.idle(ArmLashAttack.GRIP_LET_GO + ArmLashAttack.LET_GO)),
    SQUIDS(SquidVolleyAttack.LENGTH, Glow.NONE, 0.0D, 0.0D,
            Cut.idle(0.0D), Cut.play(SquidVolleyAttack.FIRST_CRY, "cry"), Cut.idle(SquidVolleyAttack.FIRST_CRY + 3.0D),
            Cut.play(SquidVolleyAttack.SECOND_CRY, "cry"), Cut.idle(SquidVolleyAttack.SECOND_CRY + 3.0D)),
    BOMB(BombThrowAttack.LENGTH, Glow.LEFT, BombThrowAttack.SCOOP, BombThrowAttack.THROW,
            Cut.play(0.0D, "grab"), Cut.idle(3.0D)),
    RECOIL(BombThrowAttack.RECOIL_LENGTH, Glow.NONE, 0.0D, 0.0D, Cut.idle(0.0D)),
    SKIP(SkippingStoneAttack.LENGTH, Glow.LEFT, SkippingStoneAttack.GLOW_FROM, SkippingStoneAttack.CATCH,
            Cut.idle(0.0D), Cut.play(SkippingStoneAttack.CLIP_FROM, "grab"), Cut.idle(SkippingStoneAttack.CLIP_FROM + 3.0D)),
    BELOW(FromBelowAttack.LENGTH, Glow.NONE, 0.0D, 0.0D, Cut.idle(0.0D)),
    DIVE(DiveAttack.LENGTH, Glow.ALL, DiveAttack.AIM, DiveAttack.STRIKE,
            Cut.keys("attack", 0.0D, DiveAttack.REAR - 0.4D, 0.0D, DiveAttack.AIM + 0.3D, 0.4D, DiveAttack.STRIKE - 0.35D, 0.5D,
                    DiveAttack.STRIKE - 0.05D, 1.04D, DiveAttack.STRIKE + 0.1D, 1.17D, DiveAttack.STRIKE + 0.7D, 1.22D, DiveAttack.STRIKE + 1.5D, 2.0D)),
    CALL(LightningCall.CRY_LENGTH, Glow.NONE, 0.0D, 0.0D, Cut.play(0.0D, "cry"), Cut.idle(3.0D)),
    ROAR(KrakenFight.ROAR_LENGTH, Glow.NONE, 0.0D, 0.0D, Cut.play(0.0D, "cry"), Cut.idle(3.0D)),
    RISE(KrakenRise.LENGTH, Glow.NONE, 0.0D, 0.0D,
            Cut.keys("attack", 0.0D, KrakenRise.CLIMB - 0.8D, 0.25D, KrakenRise.CLIMB - 0.1D, 0.4D, KrakenRise.TOP - 0.1D, 0.4D,
                    KrakenRise.TOP + 0.7D, 0.2D, KrakenRise.TOP + 1.5D, 0.0D),
            Cut.play(KrakenRise.ROAR, "cry"), Cut.idle(KrakenRise.ROAR + 3.0D)),
    FALL(KrakenFall.LENGTH, Glow.NONE, 0.0D, 0.0D, Cut.idle(0.0D), Cut.play(KrakenFall.CRY, "cry"), Cut.idle(KrakenFall.CRY + 3.0D)),
    DEFEAT(KrakenDefeat.LENGTH, Glow.NONE, 0.0D, 0.0D,
            Cut.keys("death", 0.0D, 0.4D, 0.0D, 1.2D, 0.6D, 2.0D, 1.0D, 2.6D, 1.8D, 3.2D, 2.3D, 13.0D, 3.0D));

    private static final KrakenAction[] VALUES = values();

    private final double length;
    private final Glow glow;
    private final double glowFrom;
    private final double glowTo;
    private final Glow open;
    private final double openFrom;
    private final double openTo;
    private final List<Cut> cuts;

    KrakenAction(double length, Glow glow, double glowFrom, double glowTo, Cut... cuts) {
        this(length, glow, glowFrom, glowTo, Glow.NONE, 0.0D, 0.0D, cuts);
    }

    KrakenAction(double length, Glow glow, double glowFrom, double glowTo, Glow open, double openFrom, double openTo, Cut... cuts) {
        this.length = length;
        this.glow = glow;
        this.glowFrom = glowFrom;
        this.glowTo = glowTo;
        this.open = open;
        this.openFrom = openFrom;
        this.openTo = openTo;
        this.cuts = List.of(cuts);
    }

    public static KrakenAction byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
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

    double fadeFrom(Cut cut, double fade) {
        for (int i = 0; i + 1 < this.cuts.size(); i++) {
            if (this.cuts.get(i) == cut) {
                Cut next = this.cuts.get(i + 1);
                return next.takesOver() ? next.from() : next.from() - fade;
            }
        }
        return this == DEFEAT ? Double.POSITIVE_INFINITY : this.length - fade;
    }

    public Glow glowAt(double time) {
        return time >= this.glowFrom && time < this.glowTo ? this.glow : Glow.NONE;
    }

    public Glow openAt(double time) {
        return time >= this.openFrom && time < this.openTo ? this.open : Glow.NONE;
    }

    public enum Glow {
        NONE,
        LEFT,
        RIGHT,
        ALL;

        public boolean lights(String bone) {
            if (bone.endsWith("_eye")) {
                return this != NONE;
            }
            boolean arm = (bone.startsWith("l_") || bone.startsWith("r_")) && !bone.contains("tentacule");
            return switch (this) {
                case NONE -> false;
                case LEFT -> arm && bone.startsWith("l_");
                case RIGHT -> arm && bone.startsWith("r_");
                case ALL -> arm || bone.contains("tentacule");
            };
        }
    }

    public record Cut(double from, @Nullable String clip, double[] keys, boolean takesOver) {
        static Cut play(double from, String clip) {
            return new Cut(from, clip, new double[0], false);
        }

        static Cut idle(double from) {
            return new Cut(from, null, new double[0], false);
        }

        static Cut keys(String clip, double from, double... keys) {
            return new Cut(from, clip, keys, false);
        }

        Cut takingOver() {
            return new Cut(this.from, this.clip, this.keys, true);
        }

        public double clipTime(double time) {
            int count = this.keys.length / 2;
            if (count == 0) {
                return Math.max(0.0D, time - this.from);
            }
            if (count == 1 || time <= this.keys[0]) {
                return this.keys[1];
            }
            int last = count - 1;
            if (time >= this.keys[last * 2]) {
                return this.keys[last * 2 + 1];
            }
            int i = 0;
            while (time > this.keys[(i + 1) * 2]) {
                i++;
            }
            double span = this.at(i + 1) - this.at(i);
            if (span <= 0.0D) {
                return this.value(i + 1);
            }
            double s = (time - this.at(i)) / span;
            double s2 = s * s;
            double s3 = s2 * s;
            return (2.0D * s3 - 3.0D * s2 + 1.0D) * this.value(i) + (s3 - 2.0D * s2 + s) * span * this.slope(i)
                    + (-2.0D * s3 + 3.0D * s2) * this.value(i + 1) + (s3 - s2) * span * this.slope(i + 1);
        }

        private double at(int key) {
            return this.keys[key * 2];
        }

        private double value(int key) {
            return this.keys[key * 2 + 1];
        }

        private double slope(int key) {
            if (key == 0 || key == this.keys.length / 2 - 1) {
                return 0.0D;
            }
            double before = this.at(key) - this.at(key - 1);
            double after = this.at(key + 1) - this.at(key);
            if (before <= 0.0D || after <= 0.0D) {
                return 0.0D;
            }
            double rise = (this.value(key) - this.value(key - 1)) / before;
            double fall = (this.value(key + 1) - this.value(key)) / after;
            if (rise * fall <= 0.0D) {
                return 0.0D;
            }
            double first = 2.0D * after + before;
            double second = after + 2.0D * before;
            return (first + second) / (first / rise + second / fall);
        }
    }
}
