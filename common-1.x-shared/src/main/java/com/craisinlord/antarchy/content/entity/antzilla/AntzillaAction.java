package com.craisinlord.antarchy.content.entity.antzilla;

import java.util.List;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum AntzillaAction {
    NONE(0.0D),
    BURIED(0.0D, Cut.still("emerge", 0.0D)),
    EMERGE(10.8D, Cut.still("emerge", 0.0D), Cut.play(1.0D, "emerge"), Cut.play(8.0D, "roar")),
    SCISSORS(6.2D, Cut.play(0.0D, "attack.scissor_sweep"), Cut.fast(5.3D, "attack.scissor_sweep", 5.3D, 3.0D)),
    VOLLEY(7.0D, Cut.play(0.0D, "attack.pincer_volley"), Cut.fast(5.4D, "attack.pincer_volley", 5.4D, 2.25D)),
    CHARGE(6.2D, Cut.idle(0.0D), Cut.play(1.0D, "attack.charge_windup"), Cut.loop(3.3D, "attack.charge_run", 0.4D),
            Cut.play(4.3D, "attack.charge_skid"), Cut.fast(5.2D, "attack.charge_skid", 0.9D, 3.0D)),
    CHARGE_LOOKBACK(7.9D, Cut.idle(0.0D), Cut.play(1.0D, "attack.charge_windup"), Cut.loop(3.3D, "attack.charge_run", 0.4D),
            Cut.play(4.3D, "attack.charge_skid"), Cut.play(4.6D, "attack.abdomen_swat"), Cut.fast(7.0D, "attack.abdomen_swat", 2.4D, 1.8D)),
    GRAB(3.0D, Cut.play(0.0D, "attack.grab_miss"), Cut.fast(2.1D, "attack.grab_miss", 2.1D, 2.9D)),
    GRAB_CAUGHT(7.0D, Cut.play(0.0D, "attack.grab_catch"), Cut.loop(2.9D, "attack.grab_hold", 1.0D), Cut.play(4.9D, "attack.grab_slam_down")),
    SWAT(3.3D, Cut.play(0.0D, "attack.abdomen_swat"), Cut.fast(2.4D, "attack.abdomen_swat", 2.4D, 1.8D)),
    SCREAM(16.7D, Cut.idle(0.0D), Cut.play(0.4D, "attack.sky_scream_start"), Cut.loop(2.0D, "attack.sky_scream_loop", 1.0D),
            Cut.play(14.5D, "attack.sky_scream_end")),
    SCREAM_BREAK(3.5D, Cut.play(0.0D, "attack.sky_scream_break")),
    STOMPS(6.7D, Cut.play(0.0D, "attack.stomp_waltz"), Cut.fast(5.5D, "attack.stomp_waltz", 5.5D, 2.5D)),
    LASER(9.8D, Cut.idle(0.0D), Cut.play(0.3D, "attack.laser_charge"), Cut.loop(4.5D, "attack.laser_fire", 1.0D),
            Cut.play(8.1D, "attack.laser_cooldown")),
    LASER_SLOW(10.9D, Cut.idle(0.0D), Cut.fast(0.3D, "attack.laser_charge", 0.0D, 0.8D), Cut.loop(5.55D, "attack.laser_fire", 1.0D),
            Cut.play(9.15D, "attack.laser_cooldown")),
    MISFIRE(6.7D, Cut.play(0.0D, "stagger.misfire_collapse"), Cut.loop(1.3D, "stagger.down", 2.0D), Cut.play(5.2D, "stagger.get_up")),
    MELTDOWN(7.0D, Cut.play(0.0D, "meltdown")),
    TURN_LEFT(1.0D, Cut.play(0.0D, "turn_left")),
    TURN_RIGHT(1.0D, Cut.play(0.0D, "turn_right")),
    ROAR(2.8D, Cut.play(0.0D, "roar")),
    CRAWL(60.0D, Cut.loop(0.0D, "walk", 1.0D)),
    SIT(3.4D, Cut.fast(0.0D, "attack.stomp_waltz", 3.3D, 1.0D), Cut.fast(2.6D, "attack.stomp_waltz", 5.9D, 3.0D)),
    SWAT_LEFT(3.3D, Cut.play(0.0D, "attack.abdomen_swat_left"), Cut.fast(2.4D, "attack.abdomen_swat_left", 2.4D, 1.8D)),
    CHARGE_LOOKBACK_LEFT(7.9D, Cut.idle(0.0D), Cut.play(1.0D, "attack.charge_windup"), Cut.loop(3.3D, "attack.charge_run", 0.4D),
            Cut.play(4.3D, "attack.charge_skid"), Cut.play(4.6D, "attack.abdomen_swat_left"), Cut.fast(7.0D, "attack.abdomen_swat_left", 2.4D, 1.8D)),
    PULSE(6.6D, Cut.fast(0.0D, "roar", 0.0D, 0.4D / 2.2D), Cut.fast(2.2D, "roar", 0.4D, 1.0D),
            Cut.fast(3.0D, "roar", 2.05D, 1.875D), Cut.play(3.4D, "roar"),
            Cut.fast(4.6D, "roar", 2.05D, 1.875D), Cut.play(5.0D, "roar"),
            Cut.fast(6.2D, "roar", 2.05D, 1.875D));

    private static final AntzillaAction[] VALUES = values();

    private final double length;
    private final List<Cut> cuts;

    AntzillaAction(double length, Cut... cuts) {
        this.length = length;
        this.cuts = List.of(cuts);
    }

    public static AntzillaAction byId(int id) {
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

    public Opening openingAt(double time) {
        return switch (this) {
            case SCISSORS -> during(time, 5.2D, 6.2D, Opening.CLAWS);
            case VOLLEY -> during(time, VolleyAttack.ARMS_UP, VolleyAttack.BIG_SHOT, Opening.CHEST);
            case CHARGE -> during(time, 4.8D, 6.0D, Opening.SPIKES);
            case CHARGE_LOOKBACK, CHARGE_LOOKBACK_LEFT -> during(time, 6.7D, 7.8D, Opening.SPIKES);
            case GRAB -> during(time, 1.9D, 3.0D, Opening.RIGHT_CLAW);
            case GRAB_CAUGHT -> during(time, 2.0D, GrabAttack.SLAM, Opening.RIGHT_CLAW);
            case SWAT, SWAT_LEFT -> during(time, 2.1D, 3.2D, Opening.SPIKES);
            case SCREAM_BREAK -> during(time, 0.3D, 2.7D, Opening.HEAD);
            case STOMPS -> during(time, 5.6D, 6.7D, Opening.HEAD);
            case SIT -> during(time, 2.2D, 3.3D, Opening.HEAD);
            case LASER -> during(time, 0.6D, 4.3D, Opening.HEAD);
            case LASER_SLOW -> during(time, 0.6D, 5.35D, Opening.HEAD);
            case MISFIRE -> during(time, 0.7D, 5.3D, Opening.ALL);
            default -> Opening.NONE;
        };
    }

    private static Opening during(double time, double from, double to, Opening opening) {
        return time >= from && time < to ? opening : Opening.NONE;
    }

    public enum Opening {
        NONE,
        CLAWS,
        RIGHT_CLAW,
        CHEST,
        SPIKES,
        HEAD,
        ALL;

        public boolean exposes(String hitPart) {
            return switch (this) {
                case NONE -> false;
                case CLAWS -> hitPart.endsWith("_arm") || hitPart.endsWith("_claw");
                case RIGHT_CLAW -> hitPart.equals("right_arm") || hitPart.equals("right_claw");
                case CHEST -> hitPart.equals("chest");
                case SPIKES -> hitPart.equals("abdomen");
                case HEAD -> hitPart.equals("head");
                case ALL -> true;
            };
        }
    }

    public record Cut(double from, @Nullable String clip, double clipFrom, double rate, double loop) {
        static Cut play(double from, String clip) {
            return new Cut(from, clip, 0.0D, 1.0D, 0.0D);
        }

        static Cut fast(double from, String clip, double clipFrom, double rate) {
            return new Cut(from, clip, clipFrom, rate, 0.0D);
        }

        static Cut loop(double from, String clip, double loop) {
            return new Cut(from, clip, 0.0D, 1.0D, loop);
        }

        static Cut still(String clip, double clipFrom) {
            return new Cut(0.0D, clip, clipFrom, 0.0D, 0.0D);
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
