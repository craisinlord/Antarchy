package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.HashSet;
import java.util.Set;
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
    MantisEntity source;
    @Nullable
    Reach reach;
    private final Set<UUID> struck;
    private boolean shown = true;
    private boolean sparesColony;

    AlphaStrike(GroundMark mark, float damage, double push, MantisEntity source, @Nullable AlphaStrike sharesVictims) {
        this.mark = mark;
        this.damage = damage;
        this.push = push;
        this.source = source;
        this.struck = sharesVictims == null ? new HashSet<>() : sharesVictims.struck;
    }

    AlphaStrike reaching(Reach body) {
        this.reach = body;
        return this;
    }

    AlphaStrike unmarked() {
        this.shown = false;
        return this;
    }

    AlphaStrike sparingColony() {
        this.sparesColony = true;
        return this;
    }

    boolean sparesColony() {
        return this.sparesColony;
    }

    boolean shown() {
        return this.shown;
    }

    AABB area() {
        double reach = this.mark.reach() + 1.0D;
        return new AABB(this.mark.x() - reach, this.mark.y() - REACH_DOWN, this.mark.z() - reach,
                this.mark.x() + reach, this.mark.y() + REACH_UP, this.mark.z() + reach);
    }

    boolean touches(LivingEntity victim, long now) {
        double height = victim.getY() - this.mark.y();
        if (this.struck.contains(victim.getUUID()) || height > REACH_UP || height < -REACH_DOWN) {
            return false;
        }
        double padding = victim instanceof Player ? GroundMark.PLAYER_PADDING : Math.min(1.2D, victim.getBbWidth() * 0.4D);
        return this.mark.containsAt(victim.getX(), victim.getZ(), padding, now) && (this.reach == null || this.reach.gets(victim));
    }

    void remember(LivingEntity victim) {
        this.struck.add(victim.getUUID());
    }

    interface Reach {
        boolean gets(LivingEntity victim);
    }
}
