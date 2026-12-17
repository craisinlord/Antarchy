package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class QueenStrike {
    private static final double REACH_UP = 3.4D;
    private static final double REACH_DOWN = 2.5D;
    private static final double BODY_REACH_UP = 6.0D;
    private static final double SHAPED_REACH = 96.0D;

    final GroundMark mark;
    @Nullable
    final QueenHit hit;
    @Nullable
    private final Runnable onLand;
    private final Set<UUID> struck = new HashSet<>();
    @Nullable
    private Supplier<Vec3> ball;
    private double ballRadius;
    @Nullable
    private Beam beam;
    @Nullable
    private Predicate<LivingEntity> shape;
    private boolean wave;
    private double slack;
    private boolean shown;
    private boolean landed;
    private boolean tall;
    private final double side;

    QueenStrike(GroundMark mark, double side, @Nullable QueenHit hit, @Nullable Runnable onLand) {
        this.mark = mark;
        this.side = side;
        this.hit = hit;
        this.onLand = onLand;
    }

    double side() {
        return this.side;
    }

    QueenStrike shown() {
        this.shown = true;
        return this;
    }

    QueenStrike tall() {
        this.tall = true;
        return this;
    }

    QueenStrike shaped(Predicate<LivingEntity> shape) {
        this.shape = shape;
        return this;
    }

    QueenStrike wave(double slack) {
        this.slack = slack;
        this.wave = true;
        return this;
    }

    boolean isWave() {
        return this.wave;
    }

    QueenStrike rolling(Supplier<Vec3> center, double radius) {
        this.ball = center;
        this.ballRadius = radius;
        return this;
    }

    QueenStrike beam(Vec3 from, Vec3 to) {
        this.beam = new Beam(from, to, this.mark.first());
        return this;
    }

    boolean struck(UUID id) {
        return this.struck.contains(id);
    }

    boolean isShown() {
        return this.shown;
    }

    GroundMark drawn() {
        return this.mark;
    }

    void land(long now) {
        if (!this.landed && now >= this.mark.strike()) {
            this.landed = true;
            if (this.onLand != null) {
                this.onLand.run();
            }
        }
    }

    AABB area() {
        double up = this.side;
        double reach = this.mark.reach() + 1.0D;
        double above = this.tall ? BODY_REACH_UP : REACH_UP;
        double low = up > 0.0D ? this.mark.y() - REACH_DOWN : this.mark.y() - above;
        double high = up > 0.0D ? this.mark.y() + above : this.mark.y() + REACH_DOWN;
        if (this.wave) {
            low -= this.slack;
            high += this.slack;
        }
        if (this.ball != null) {
            Vec3 center = this.ball.get();
            return new AABB(center, center).inflate(this.ballRadius + 1.0D);
        }
        if (this.shape != null) {
            return new AABB(this.mark.center(), this.mark.center()).inflate(SHAPED_REACH, BODY_REACH_UP, SHAPED_REACH);
        }
        if (this.beam != null) {
            low = Math.min(low, Math.min(this.beam.from().y, this.beam.to().y) - this.beam.radius());
            high = Math.max(high, Math.max(this.beam.from().y, this.beam.to().y) + this.beam.radius());
        }
        return new AABB(this.mark.x() - reach, low, this.mark.z() - reach, this.mark.x() + reach, high, this.mark.z() + reach);
    }

    boolean touches(LivingEntity victim, long now) {
        if (this.struck.contains(victim.getUUID())) {
            return false;
        }
        if (this.wave) {
            return QueenWaves.touches(this.mark, victim, this.side, now, this.slack);
        }
        if (this.shape != null) {
            return this.shape.test(victim);
        }
        double padding = victim instanceof Player ? GroundMark.PLAYER_PADDING : victim.getBbWidth() * 0.5D;
        return this.contains(victim.getBoundingBox(), victim.getY(), padding, now);
    }

    static boolean onMarkedPlane(GroundMark mark, int floorY, boolean underside) {
        return floorY != Integer.MIN_VALUE && floorY == Mth.floor(mark.y() + (underside ? 1.0E-5D : -1.0E-5D));
    }

    boolean contains(AABB bounds, double feetY, double padding, long now) {
        Vec3 center = bounds.getCenter();
        if (!this.mark.containsAt(center.x, center.z, padding, now)) {
            return false;
        }
        if (this.ball != null) {
            return center.distanceTo(this.ball.get()) < this.ballRadius + padding + bounds.getYsize() * 0.35D;
        }
        if (this.beam != null) {
            return this.beam.touches(bounds);
        }
        double height = (feetY - this.mark.y()) * this.side;
        if (height > (this.tall ? BODY_REACH_UP : REACH_UP) || height < -REACH_DOWN) {
            return false;
        }
        return this.mark.speed() <= 0.0F || this.mark.sweeps(center.x, center.z, 0.0D, this.mark.speed() * 2.0D + padding, now);
    }

    private record Beam(Vec3 from, Vec3 to, double radius) {
        boolean touches(AABB bounds) {
            Vec3 at = bounds.getCenter();
            double dx = this.to.x - this.from.x;
            double dz = this.to.z - this.from.z;
            double lengthSquared = dx * dx + dz * dz;
            double along = lengthSquared < 1.0E-6D ? 0.0D
                    : Math.clamp(((at.x - this.from.x) * dx + (at.z - this.from.z) * dz) / lengthSquared, 0.0D, 1.0D);
            double height = Mth.lerp(along, this.from.y, this.to.y);
            return bounds.minY < height + this.radius && bounds.maxY > height - this.radius;
        }
    }

    void remember(LivingEntity victim) {
        this.struck.add(victim.getUUID());
    }
}
