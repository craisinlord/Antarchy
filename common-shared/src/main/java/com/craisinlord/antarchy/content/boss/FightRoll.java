package com.craisinlord.antarchy.content.boss;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;

public final class FightRoll {
    private static final int OVER_TICKS = 20;

    private final Set<UUID> fighters = new HashSet<>();
    private final Set<UUID> fallen = new HashSet<>();
    private boolean lost;
    private int lostTicks;

    public void watch(LivingEntity boss, Predicate<Player> close) {
        Entity attacker = boss.getLastHurtByMob();
        if (attacker instanceof OwnableEntity pet && !(attacker instanceof Player)) {
            attacker = pet.getOwner();
        }
        if (attacker instanceof Player player && player.isAlive()) {
            this.fighters.add(player.getUUID());
        }
        boolean someone = false;
        for (Player player : boss.level().players()) {
            UUID id = player.getUUID();
            boolean near = close.test(player);
            if (!player.isAlive()) {
                if (near || this.fighters.contains(id)) {
                    this.fallen.add(id);
                }
            } else if (near && !player.isCreative() && !player.isSpectator()) {
                this.fallen.remove(id);
                someone = true;
            }
        }
        if (someone) {
            this.lost = false;
            this.lostTicks = 0;
            return;
        }
        this.lost |= !this.fallen.isEmpty() && this.fallen.containsAll(this.fighters);
        if (this.lost) {
            this.lostTicks++;
        }
    }

    public boolean over() {
        return this.lost && this.lostTicks >= OVER_TICKS;
    }

    public void clear() {
        this.fighters.clear();
        this.fallen.clear();
        this.lost = false;
        this.lostTicks = 0;
    }
}
