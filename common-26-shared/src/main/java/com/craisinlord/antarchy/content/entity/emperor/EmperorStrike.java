package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.anthology.boss.ground.FightFloor;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

final class EmperorStrike {
    private static final double REACH_UP = 3.2D;
    private static final double REACH_DOWN = 3.5D;
    private static final double JUMP_CLEARANCE = 0.4D;
    private static final double TAIL_ROOT = 1.4D;
    private static final int POOL_REPEAT_TICKS = 20;

    final GroundMark mark;
    final Kind kind;
    @Nullable
    final Runnable onLand;
    private final Map<UUID, Long> struck = new HashMap<>();
    private List<? extends Entity> runners = List.of();
    private boolean landed;

    EmperorStrike(GroundMark mark, Kind kind, @Nullable Runnable onLand) {
        this.mark = mark;
        this.kind = kind;
        this.onLand = onLand;
    }

    EmperorStrike by(List<? extends Entity> runners) {
        this.runners = runners;
        return this;
    }

    boolean pool() {
        return this.kind == Kind.POOL;
    }

    GroundMark drawn() {
        GroundMark mark = this.mark;
        return mark.shape() == GroundMark.Shape.SWEEP ? mark : new GroundMark(mark.shape(), mark.x(), mark.y(), mark.z(), mark.first(), mark.second(), mark.angle(), mark.show(), mark.strike(),
                0, 0.0F, mark.follow());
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
        double reach = this.mark.reach() + 1.0D;
        return new AABB(this.mark.x() - reach, this.mark.y() - REACH_DOWN, this.mark.z() - reach,
                this.mark.x() + reach, this.mark.y() + REACH_UP, this.mark.z() + reach);
    }

    boolean touches(LivingEntity victim, FightFloor floor, long now) {
        Long last = this.struck.get(victim.getUUID());
        if (last != null && (!this.pool() || now - last < POOL_REPEAT_TICKS)) {
            return false;
        }
        double height = victim.getY() - this.mark.y();
        if (height > REACH_UP || height < -REACH_DOWN) {
            return false;
        }
        double x = victim.getX();
        double z = victim.getZ();
        if (this.mark.shape() == GroundMark.Shape.SWEEP) {
            return victim.getY() - floor.height(x, z) < JUMP_CLEARANCE && this.tailPasses(x, z, now);
        }
        if (this.pool() && victim.getY() - floor.height(x, z) > 1.0D) {
            return false;
        }
        double padding = victim instanceof Player ? GroundMark.PLAYER_PADDING : victim.getBbWidth() * 0.5D;
        return this.mark.contains(x, z, this.pool() ? 0.0D : padding)
                && (this.kind != Kind.DART || this.runnerPasses(x, z, this.mark.first() + padding));
    }

    private boolean runnerPasses(double x, double z, double reach) {
        for (Entity runner : this.runners) {
            if (!runner.isAlive()) {
                continue;
            }
            double stepX = runner.getX() - runner.xo;
            double stepZ = runner.getZ() - runner.zo;
            double length = stepX * stepX + stepZ * stepZ;
            double part = length < 1.0E-6D ? 0.0D : Math.clamp(((x - runner.xo) * stepX + (z - runner.zo) * stepZ) / length, 0.0D, 1.0D);
            double dx = x - runner.xo - stepX * part;
            double dz = z - runner.zo - stepZ * part;
            if (dx * dx + dz * dz <= reach * reach) {
                return true;
            }
        }
        return false;
    }

    private boolean tailPasses(double x, double z, long now) {
        double dx = x - this.mark.x();
        double dz = z - this.mark.z();
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < TAIL_ROOT || distance > this.mark.first() + GroundMark.PLAYER_PADDING) {
            return false;
        }
        double at = Mth.positiveModulo(Math.atan2(dx, dz) - this.mark.angle(), Math.PI * 2.0D);
        double margin = 0.3D / distance;
        return at >= this.mark.turned(now - 1L) - margin && at <= this.mark.turned(now) + margin;
    }

    void remember(LivingEntity victim, long now) {
        this.struck.put(victim.getUUID(), now);
    }

    enum Kind {
        CLAW(0.45F, 0.7D, false),
        CAGE_CLAW(0.4F, 0.0D, false),
        POUNCE(0.7F, 0.0D, false),
        STING(0.75F, 0.35D, true),
        JAB(0.4F, 0.35D, true),
        PEN_STING(0.5F, 0.0D, true),
        CHASE_STING(0.35F, 0.2D, true),
        LUNGE(1.0F, 0.6D, true),
        SWEEP(1.0F, 0.9D, false, true),
        TOSS(0.35F, 0.3D, false),
        DART(0.3F, 0.15D, true),
        SPIT(0.3F, 0.0D, true),
        POOL(0.1F, 0.0D, true),
        SHARD(0.75F, 0.6D, false, true);

        final float damage;
        final double knockback;
        final boolean venom;
        final boolean marked;

        Kind(float damage, double knockback, boolean venom) {
            this(damage, knockback, venom, false);
        }

        Kind(float damage, double knockback, boolean venom, boolean marked) {
            this.damage = damage;
            this.knockback = knockback;
            this.venom = venom;
            this.marked = marked;
        }
    }
}
