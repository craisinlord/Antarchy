package com.craisinlord.antarchy.content.entity.antzilla;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;

public final class HiveSeats {
    public static final List<Seat> ALL = fill();
    public static final double CALM_MARGIN = 3.0D;
    private static final double SHY = 6.0D;

    private HiveSeats() {
    }

    private static List<Seat> fill() {
        RandomSource random = RandomSource.create(41L);
        List<Seat> seats = new ArrayList<>();
        row(seats, random, 62, 42.4D, 0, 1.0D, HiveKind.CRAWLING_BLIGHT, HiveKind.STINK_BUG, 0.55F);
        row(seats, random, 33, 43.9D, 1, 1.0D, HiveKind.SKULKING_FRIGHT, HiveKind.CRAWLING_BLIGHT, 0.7F);
        row(seats, random, 33, 46.4D, 2, 2.6D, HiveKind.SKULKING_FRIGHT, HiveKind.SPIT_BUG, 0.75F);
        for (int i = 0; i < HiveShape.ARCHES; i++) {
            double angle = (i + 0.5D) / HiveShape.ARCHES * Math.PI * 2.0D;
            seats.add(new Seat(angle, 46.8D, i % 2 == 0 ? HiveKind.MANTIS : HiveKind.SPRINGBUG, 1.0F, 3, random.nextFloat()));
        }
        for (int i = 0; i < HiveShape.LEDGES; i++) {
            seats.add(new Seat(HiveShape.ledgeAngle(i), 45.2D, HiveKind.HERCULES_BEETLE, 1.0F, i, random.nextFloat()));
        }
        return List.copyOf(seats);
    }

    private static void row(List<Seat> seats, RandomSource random, int count, double radius, int row, double group,
                            HiveKind most, HiveKind some, float share) {
        for (int i = 0; i < count; i++) {
            double angle = (double) i / count * Math.PI * 2.0D + (random.nextDouble() - 0.5D) * 2.0D / radius;
            HiveKind kind = random.nextFloat() < share ? most : some;
            double at = radius + random.nextDouble() * 0.8D;
            float size = 0.92F + random.nextFloat() * 0.16F;
            float chance = random.nextFloat();
            Seat seat = new Seat(angle, at, kind, size, row, chance);
            if (Math.sin(angle * 5.0D + group) > -0.75D && HiveShape.besideLedge(seat.x(), seat.z()) > HiveShape.LEDGE_HALF + 1.5D) {
                seats.add(seat);
            }
        }
    }

    public record Seat(double angle, double radius, HiveKind kind, float size, int row, float chance) {
        public double x() {
            return Math.sin(this.angle) * this.radius;
        }

        public double z() {
            return Math.cos(this.angle) * this.radius;
        }

        public double shy() {
            return SHY + this.kind.reach() * this.kind.scale() * 0.5D;
        }

        public int mouth() {
            return Math.floorMod((int) Math.floor(this.angle / (Math.PI * 2.0D) * HiveShape.MOUTHS), HiveShape.MOUTHS);
        }
    }
}
