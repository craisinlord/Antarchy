package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class HerculesStrike {
    private static final double REACH_UP = 3.4D;
    private static final double REACH_DOWN = 3.5D;
    private static final double BODY_BEHIND = 3.0D;
    private static final double BODY_AHEAD = 7.6D;

    final GroundMark mark;
    final float damage;
    final double push;
    final double lift;
    final boolean marked;
    @Nullable
    private final Supplier<Vec3> body;
    private final Set<UUID> struck = new HashSet<>();

    HerculesStrike(GroundMark mark, float damage, double push, double lift, boolean marked, @Nullable Supplier<Vec3> body) {
        this.mark = mark;
        this.damage = damage;
        this.push = push;
        this.lift = lift;
        this.marked = marked;
        this.body = body;
    }

    AABB area() {
        double reach = this.mark.reach() + 1.0D;
        return new AABB(this.mark.x() - reach, this.mark.y() - REACH_DOWN, this.mark.z() - reach,
                this.mark.x() + reach, this.mark.y() + REACH_UP, this.mark.z() + reach);
    }

    boolean touches(LivingEntity victim) {
        double height = victim.getY() - this.mark.y();
        if (this.struck.contains(victim.getUUID()) || height > REACH_UP || height < -REACH_DOWN) {
            return false;
        }
        double padding = victim instanceof Player ? GroundMark.PLAYER_PADDING : victim.getBbWidth() * 0.5D;
        if (!this.mark.contains(victim.getX(), victim.getZ(), padding)) {
            return false;
        }
        if (this.body == null) {
            return true;
        }
        Vec3 at = this.body.get();
        double ahead = this.mark.along(victim.getX(), victim.getZ()) - this.mark.along(at.x, at.z);
        return ahead > -BODY_BEHIND && ahead < BODY_AHEAD;
    }

    void remember(LivingEntity victim) {
        this.struck.add(victim.getUUID());
    }
}
