package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.boss.ground.FightFloor;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

final class ToreterrorStrike {
    private static final double REACH_UP = 3.2D;
    private static final double REACH_DOWN = 3.5D;
    private static final double JUMP_CLEARANCE = 0.4D;

    final GroundMark mark;
    final Source source;
    final float damage;
    final double knockback;
    final double window;
    @Nullable
    final Runnable onLand;
    private final Set<UUID> struck = new HashSet<>();
    private boolean landed;

    ToreterrorStrike(GroundMark mark, Source source, float damage, double knockback, double window, @Nullable Runnable onLand) {
        this.mark = mark;
        this.source = source;
        this.damage = damage;
        this.knockback = knockback;
        this.window = window;
        this.onLand = onLand;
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
        if (this.struck.contains(victim.getUUID())) {
            return false;
        }
        double x = victim.getX();
        double z = victim.getZ();
        double height = victim.getY() - this.mark.y();
        if (height > REACH_UP || height < -REACH_DOWN) {
            return false;
        }
        if (this.mark.shape() == GroundMark.Shape.RING) {
            return this.mark.ringTouches(x, z, now) && victim.getY() - floor.height(x, z) < JUMP_CLEARANCE;
        }
        double padding = victim instanceof Player ? GroundMark.PLAYER_PADDING : victim.getBbWidth() * 0.5D;
        return this.mark.contains(x, z, padding) && (this.mark.speed() <= 0.0F || this.mark.sweeps(x, z, 0.0D, this.window, now));
    }

    void remember(LivingEntity victim) {
        this.struck.add(victim.getUUID());
    }

    enum Source {
        SHELL,
        SLAM,
        WATER
    }
}
