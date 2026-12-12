package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

final class KingStrike {
    private static final double REACH_UP = 3.4D;
    private static final double REACH_DOWN = 2.5D;
    private static final double BODY_REACH_UP = 6.0D;

    final GroundMark mark;
    @Nullable
    final KingHit hit;
    @Nullable
    private final Runnable onLand;
    private final Set<UUID> struck = new HashSet<>();
    private boolean shown;
    private boolean landed;
    private boolean tall;
    @Nullable
    KingAttack owner;

    KingStrike(GroundMark mark, @Nullable KingHit hit, @Nullable Runnable onLand) {
        this.mark = mark;
        this.hit = hit;
        this.onLand = onLand;
    }

    KingStrike shown() {
        this.shown = true;
        return this;
    }

    KingStrike tall() {
        this.tall = true;
        return this;
    }

    boolean isShown() {
        return this.shown;
    }

    GroundMark drawn() {
        GroundMark mark = this.mark;
        return new GroundMark(mark.shape(), mark.x(), mark.y(), mark.z(), mark.first(), mark.second(), mark.angle(), mark.show(), mark.strike(),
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

    AABB area(double up) {
        double reach = this.mark.reach() + 1.0D;
        double above = this.tall ? BODY_REACH_UP : REACH_UP;
        double low = up > 0.0D ? this.mark.y() - REACH_DOWN : this.mark.y() - above;
        double high = up > 0.0D ? this.mark.y() + above : this.mark.y() + REACH_DOWN;
        return new AABB(this.mark.x() - reach, low, this.mark.z() - reach, this.mark.x() + reach, high, this.mark.z() + reach);
    }

    boolean touches(LivingEntity victim, long now, double up) {
        if (this.struck.contains(victim.getUUID())) {
            return false;
        }
        double padding = victim instanceof Player ? GroundMark.PLAYER_PADDING : victim.getBbWidth() * 0.5D;
        double height = (victim.getY() - this.mark.y()) * up;
        if (height > (this.tall ? BODY_REACH_UP : REACH_UP) || height < -REACH_DOWN) {
            return false;
        }
        double x = victim.getX();
        double z = victim.getZ();
        if (!this.mark.containsAt(x, z, padding, now)) {
            return false;
        }
        return this.mark.speed() <= 0.0F || this.mark.sweeps(x, z, 0.0D, this.mark.speed() * 2.0D + padding, now);
    }

    void remember(LivingEntity victim) {
        this.struck.add(victim.getUUID());
    }
}
