package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

final class AlphaStrike {
    static final double REACH_UP = 3.4D;
    static final double REACH_DOWN = 3.0D;

    final GroundMark mark;
    final float damage;
    final double push;
    final double lift;
    MantisEntity source;
    @Nullable
    Reach reach;
    private final Map<UUID, Long> struck;
    private int again = Integer.MAX_VALUE;

    AlphaStrike(GroundMark mark, float damage, double push, double lift, MantisEntity source, @Nullable AlphaStrike sharesVictims) {
        this.mark = mark;
        this.damage = damage;
        this.push = push;
        this.lift = lift;
        this.source = source;
        this.struck = sharesVictims == null ? new HashMap<>() : sharesVictims.struck;
    }

    AlphaStrike reaching(Reach body) {
        this.reach = body;
        return this;
    }

    AlphaStrike repeating(int ticks) {
        this.again = ticks;
        return this;
    }

    AABB area() {
        double reach = this.mark.reach() + 1.0D;
        return new AABB(this.mark.x() - reach, this.mark.y() - REACH_DOWN, this.mark.z() - reach,
                this.mark.x() + reach, this.mark.y() + REACH_UP, this.mark.z() + reach);
    }

    boolean touches(LivingEntity victim, long now) {
        Long before = this.struck.get(victim.getUUID());
        double height = victim.getY() - this.mark.y();
        if (before != null && now - before < this.again || height > REACH_UP || height < -REACH_DOWN) {
            return false;
        }
        double padding = victim instanceof Player ? GroundMark.PLAYER_PADDING : Math.min(1.2D, victim.getBbWidth() * 0.4D);
        return this.mark.containsAt(victim.getX(), victim.getZ(), padding, now) && (this.reach == null || this.reach.gets(victim));
    }

    void remember(LivingEntity victim, long now) {
        this.struck.put(victim.getUUID(), now);
    }

    interface Reach {
        boolean gets(LivingEntity victim);
    }
}
