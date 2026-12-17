package com.craisinlord.antarchy.content.entity.king;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Where an attack hurts. The server asks this who was hit and the client draws the same thing, so what you see is what hits you.
    Spots are measured from the middle of the attack, up is how high above the floor you are, and age is in seconds. */
public abstract sealed class KingShape {
    public static final double FOREVER = 600.0D;

    public abstract boolean touches(double x, double up, double z, double age);

    public abstract double lasts();

    protected void write(CompoundTag tag) {
    }

    public final CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Kind", this.getClass().getSimpleName());
        this.write(tag);
        return tag;
    }

    public static KingShape load(CompoundTag tag) {
        return switch (tag.getString("Kind")) {
            case "Ring" -> new Ring(KingHead.byId(tag.getInt("Head")), tag.getDouble("Wait"), tag.getDouble("Speed"), tag.getDouble("Reach"), tag.getBoolean("Law"), doubles(tag, "Gaps"));
            case "Fire" -> new Fire();
            case "Wall" -> new Wall(tag.getDouble("Angle"), doubles(tag, "Waves"), doubles(tag, "Ice"));
            case "Star" -> new Star(tag.getInt("Rounds"), tag.getDouble("Angle"), tag.getDouble("Spin"), tag.getDouble("Pace"));
            case "Wheel" -> new Wheel(tag.getDouble("Angle"), tag.getDouble("Way"));
            case "Ranks" -> new Ranks(tag.getDouble("Angle"), doubles(tag, "Gaps"));
            case "Chains" -> new Chains(tag.getDouble("Lasts"));
            case "Cage" -> new Cage();
            case "Frost" -> new Frost();
            default -> new Patch(tag.getBoolean("Ice"));
        };
    }

    private static double[] doubles(CompoundTag tag, String key) {
        long[] bits = tag.getLongArray(key);
        double[] values = new double[bits.length];
        for (int i = 0; i < bits.length; i++) {
            values[i] = Double.longBitsToDouble(bits[i]);
        }
        return values;
    }

    private static void put(CompoundTag tag, String key, double[] values) {
        long[] bits = new long[values.length];
        for (int i = 0; i < values.length; i++) {
            bits[i] = Double.doubleToLongBits(values[i]);
        }
        tag.putLongArray(key, bits);
    }

    private static double turn(double from, double to) {
        return Math.abs(Mth.positiveModulo(to - from + Math.PI, Math.PI * 2.0D) - Math.PI);
    }

    /** Rolls out along the floor. The rings of COME NO CLOSER are taller and have gaps to walk through. */
    public static final class Ring extends KingShape {
        private static final double LAW_FROM = 3.0D;
        private static final double INNERMOST = 2.5D;
        private static final double THICK = 1.0D;
        private static final double TALL = 0.8D;
        private static final double LAW_TALL = 1.5D;
        public final KingHead head;
        public final boolean law;
        public final double reach;
        private final double wait;
        private final double speed;
        private final double[] gaps;

        Ring(KingHead head, double wait, double speed, double reach, boolean law, double... gaps) {
            this.head = head;
            this.wait = wait;
            this.speed = speed;
            this.reach = reach;
            this.law = law;
            this.gaps = gaps;
        }

        private double from() {
            return this.law ? LAW_FROM : 0.0D;
        }

        public double radius(double age) {
            return this.from() + (age - this.wait) * this.speed;
        }

        public boolean gap(double angle, double radius) {
            double half = Mth.clamp(4.6D / Math.max(0.1D, radius), 0.36D, 0.9D);
            for (double gap : this.gaps) {
                if (turn(angle, gap) < half) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean touches(double x, double up, double z, double age) {
            double radius = this.radius(age);
            return radius > INNERMOST && radius < this.reach && up < (this.law ? LAW_TALL : TALL) && Math.abs(Math.hypot(x, z) - radius) < THICK
                    && !this.gap(Math.atan2(x, z), radius);
        }

        @Override
        public double lasts() {
            return this.wait + (this.reach + 3.0D - this.from()) / this.speed;
        }

        @Override
        protected void write(CompoundTag tag) {
            tag.putInt("Head", this.head.ordinal());
            tag.putDouble("Wait", this.wait);
            tag.putDouble("Speed", this.speed);
            tag.putDouble("Reach", this.reach);
            tag.putBoolean("Law", this.law);
            put(tag, "Gaps", this.gaps);
        }
    }

    /** APPROACH. Everything burns except round the banner, and that shrinks. */
    public static final class Fire extends KingShape {
        private static final double FROM = 46.0D;
        private static final double CLOSES = 4.4D;
        private static final double LEAVES = 8.0D;

        public double radius(double age) {
            return Math.max(LEAVES, FROM - CLOSES * age);
        }

        @Override
        public boolean touches(double x, double up, double z, double age) {
            return up < 1.0D && Math.hypot(x, z) > this.radius(age);
        }

        @Override
        public double lasts() {
            return FOREVER;
        }
    }

    /** Walls of fire that cross the whole court. Only his ice stops them, and each piece of ice stops one. */
    public static final class Wall extends KingShape {
        public static final double SPEED = 40.0D;
        public static final double CROSSES = 2.3D;
        private static final double STARTS = 6.0D;
        private static final double THICK = 3.0D;
        private static final double SHELTER = 8.0D;
        private static final double SHELTER_HALF = 2.9D;
        public final double angle;
        public final double[] waves;
        private final double[] ice;
        private final Vec3 way;

        Wall(double angle, double[] waves, double[] ice) {
            this.angle = angle;
            this.waves = waves;
            this.ice = ice;
            this.way = KingFight.heading(angle);
        }

        public double along(double x, double z) {
            return x * this.way.x + z * this.way.z;
        }

        private double across(double x, double z) {
            return z * this.way.x - x * this.way.z;
        }

        /** How far one wave has come, or less than nothing before it starts. */
        public double edge(int wave, double age) {
            return age < this.waves[wave] ? -1.0D : STARTS + (age - this.waves[wave]) * SPEED;
        }

        public boolean sheltered(double x, double z) {
            for (int i = 0; i + 1 < this.ice.length; i += 2) {
                double behind = this.along(x - this.ice[i], z - this.ice[i + 1]);
                if (behind > 0.5D && behind < SHELTER && Math.abs(this.across(x - this.ice[i], z - this.ice[i + 1])) < SHELTER_HALF) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean touches(double x, double up, double z, double age) {
            double along = this.along(x, z);
            for (int i = 0; i < this.waves.length; i++) {
                double edge = this.edge(i, age);
                if (edge > STARTS && Math.abs(edge - along) < THICK && !this.sheltered(x, z)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public double lasts() {
            return this.waves[this.waves.length - 1] + CROSSES;
        }

        @Override
        protected void write(CompoundTag tag) {
            tag.putDouble("Angle", this.angle);
            put(tag, "Waves", this.waves);
            put(tag, "Ice", this.ice);
        }
    }

    /** Five small crowns. Lightning draws a star between them, then closes the outside while the middle is struck. */
    public static final class Star extends KingShape {
        public static final int CROWNS = 5;
        public static final double HEART = 4.2D;
        public static final double GATHERS = 1.1D;
        static final double FIRST = 1.5D;
        private static final double WIDE = 11.0D;
        private static final double BEAT = 3.15D;
        private static final double HOP = 0.1D;
        private static final double THICK = 1.05D;
        private static final double STRIKES = 0.16D;
        public final int rounds;
        private final double angle;
        private final double spin;
        private final double pace;

        Star(int rounds, double angle, double spin, double pace) {
            this.rounds = rounds;
            this.angle = angle;
            this.spin = spin;
            this.pace = pace;
        }

        public record Link(int from, int to, double on, double off) {
        }

        private double beat() {
            return BEAT / this.pace;
        }

        public Vec3 crown(int index, double age) {
            double at = this.angle + index * Math.PI * 2.0D / CROWNS + this.spin * Math.max(0.0D, age - 1.0D);
            return new Vec3(Math.sin(at) * WIDE, 0.0D, Math.cos(at) * WIDE);
        }

        public int links() {
            return this.rounds * CROWNS * 2;
        }

        public Link link(int index) {
            int round = index / (CROWNS * 2);
            int hop = index % CROWNS;
            boolean closes = index % (CROWNS * 2) >= CROWNS;
            int step = closes ? 1 : 2;
            int from = (round + hop * step) % CROWNS;
            double starts = FIRST + round * this.beat() * 2.0D + (closes ? this.beat() : 0.0D);
            return new Link(from, (from + step) % CROWNS, starts + hop * HOP, starts + this.beat() * (closes ? 0.5D : 0.62D));
        }

        public double heart(int round) {
            return FIRST + round * this.beat() * 2.0D + this.beat();
        }

        @Override
        public boolean touches(double x, double up, double z, double age) {
            for (int i = 0; i < this.links(); i++) {
                Link link = this.link(i);
                if (age > link.on() && age < link.off() && this.off(link, x, z, age) < THICK) {
                    return true;
                }
            }
            for (int i = 0; i < this.rounds; i++) {
                if (age > this.heart(i) && age < this.heart(i) + STRIKES && Math.hypot(x, z) < HEART) {
                    return true;
                }
            }
            return false;
        }

        private double off(Link link, double x, double z, double age) {
            Vec3 from = this.crown(link.from(), age);
            Vec3 way = this.crown(link.to(), age).subtract(from);
            double share = Mth.clamp(((x - from.x) * way.x + (z - from.z) * way.z) / way.lengthSqr(), 0.0D, 1.0D);
            return Math.hypot(x - from.x - way.x * share, z - from.z - way.z * share);
        }

        @Override
        public double lasts() {
            return this.heart(this.rounds - 1) + this.beat() * 0.5D + 0.1D;
        }

        @Override
        protected void write(CompoundTag tag) {
            tag.putInt("Rounds", this.rounds);
            tag.putDouble("Angle", this.angle);
            tag.putDouble("Spin", this.spin);
            tag.putDouble("Pace", this.pace);
        }
    }

    /** Three walls of lightning that turn round the middle of the court, slow down and turn back. */
    public static final class Wheel extends KingShape {
        public static final int ARMS = 3;
        public static final double WARM = 1.5D;
        static final double TURNS = 7.5D;
        private static final double HUB = 2.6D;
        private static final double THICK = 1.05D;
        private final double angle;
        private final double way;

        Wheel(double angle, double way) {
            this.angle = angle;
            this.way = way;
        }

        public double angle(double age) {
            return this.angle + this.way * 2.0D * Math.sin(Math.max(0.0D, age - WARM) / 9.0D * Math.PI * 2.0D * 0.95D);
        }

        @Override
        public boolean touches(double x, double up, double z, double age) {
            if (age < WARM) {
                return false;
            }
            double out = Math.hypot(x, z);
            if (out < HUB) {
                return true;
            }
            for (int i = 0; i < ARMS; i++) {
                double off = turn(Math.atan2(x, z), this.angle(age) + i * Math.PI * 2.0D / ARMS);
                if (off < Math.PI * 0.5D && Math.sin(off) * out < THICK) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public double lasts() {
            return WARM + TURNS;
        }

        @Override
        protected void write(CompoundTag tag) {
            tag.putDouble("Angle", this.angle);
            tag.putDouble("Way", this.way);
        }
    }

    /** Rows of lightning that march across the court, with one gap in each. */
    public static final class Ranks extends KingShape {
        public static final double SHOWS = 0.95D;
        public static final double GAP = 4.2D;
        static final int ROWS = 9;
        private static final double FIRST_ROW = 18.0D;
        private static final double APART = 7.0D;
        private static final double STRIKES = 0.14D;
        private static final double DEEP = 2.4D;
        public final double[] gaps;
        private final double angle;
        private final Vec3 way;

        Ranks(double angle, double[] gaps) {
            this.angle = angle;
            this.gaps = gaps;
            this.way = KingFight.heading(angle);
        }

        public double falls(int row) {
            return 1.1D + row * 0.62D;
        }

        public Vec3 at(int row, double across) {
            return this.way.scale(FIRST_ROW + row * APART).add(-this.way.z * across, 0.0D, this.way.x * across);
        }

        @Override
        public boolean touches(double x, double up, double z, double age) {
            double along = x * this.way.x + z * this.way.z;
            int row = (int) Math.round((along - FIRST_ROW) / APART);
            return row >= 0 && row < this.gaps.length && age > this.falls(row) && age < this.falls(row) + STRIKES
                    && Math.abs(along - FIRST_ROW - row * APART) < DEEP && Math.abs(z * this.way.x - x * this.way.z - this.gaps[row]) > GAP;
        }

        @Override
        public double lasts() {
            return this.falls(this.gaps.length) + 0.2D;
        }

        @Override
        protected void write(CompoundTag tag) {
            tag.putDouble("Angle", this.angle);
            put(tag, "Gaps", this.gaps);
        }
    }

    /** What a fireball or an ice ball leaves where it lands. */
    public static final class Patch extends KingShape {
        public static final double WIDE = 2.5D;
        private static final double LASTS = 2.6D;
        private static final double TAKES = 0.25D;
        public final boolean ice;

        Patch(boolean ice) {
            this.ice = ice;
        }

        @Override
        public boolean touches(double x, double up, double z, double age) {
            return up < 1.0D && age > TAKES && age < LASTS && Math.hypot(x, z) < WIDE;
        }

        @Override
        public double lasts() {
            return LASTS;
        }

        @Override
        protected void write(CompoundTag tag) {
            tag.putBoolean("Ice", this.ice);
        }
    }

    /** Lightning from a planted banner to the heads it drags down. It hurts nobody. */
    public static final class Chains extends Harmless {
        private final double lasts;

        Chains(double lasts) {
            this.lasts = lasts;
        }

        @Override
        public double lasts() {
            return this.lasts;
        }

        @Override
        protected void write(CompoundTag tag) {
            tag.putDouble("Lasts", this.lasts);
        }
    }

    /** HOLD YOUR GROUND on him: he can't leave. */
    public static final class Cage extends Harmless {
    }

    /** COME NO CLOSER on him: the line he breaks. */
    public static final class Frost extends Harmless {
        public static final double WIDE = 8.0D;
    }

    private abstract static sealed class Harmless extends KingShape {
        @Override
        public boolean touches(double x, double up, double z, double age) {
            return false;
        }

        @Override
        public double lasts() {
            return FOREVER;
        }
    }
}
