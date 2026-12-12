package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchyObjects;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public final class VenomMarks {
    public static final int LENGTH_TICKS = 200;
    private static final int HUM_INTERVAL_TICKS = 30;

    private final EmperorFight fight;
    private final Map<UUID, Long> marked = new HashMap<>();
    private boolean changed;

    VenomMarks(EmperorFight fight) {
        this.fight = fight;
    }

    void mark(LivingEntity victim) {
        if (!victim.isAlive()) {
            return;
        }
        victim.addEffect(new MobEffectInstance(AntarchyObjects.EMPEROR_VENOM_EFFECT.get(), LENGTH_TICKS, 0, false, true, true), this.fight.boss());
        boolean fresh = this.marked.put(victim.getUUID(), this.fight.now() + LENGTH_TICKS) == null;
        if (fresh) {
            this.changed = true;
            this.fight.effects().venom(victim.position().add(0.0D, 0.8D, 0.0D), 26, 0.5D);
            this.fight.level().playSound(null, victim.blockPosition(), SoundEvents.BREWING_STAND_BREW, this.fight.boss().getSoundSource(), 1.2F, 0.6F);
        }
    }

    public boolean marked(LivingEntity victim) {
        return this.marked.containsKey(victim.getUUID());
    }

    public boolean any() {
        return !this.marked.isEmpty();
    }

    @Nullable
    LivingEntity someone() {
        LivingEntity nearest = null;
        for (LivingEntity victim : this.victims()) {
            if (this.fight.boss().canTargetEntity(victim)
                    && (nearest == null || victim.distanceToSqr(this.fight.boss()) < nearest.distanceToSqr(this.fight.boss()))) {
                nearest = victim;
            }
        }
        return nearest;
    }

    private List<LivingEntity> victims() {
        List<LivingEntity> victims = new ArrayList<>();
        for (UUID id : this.marked.keySet()) {
            if (this.fight.level().getEntity(id) instanceof LivingEntity victim && victim.isAlive()) {
                victims.add(victim);
            }
        }
        return victims;
    }

    void cure() {
        if (this.marked.isEmpty()) {
            return;
        }
        for (LivingEntity victim : this.victims()) {
            this.fight.effects().venom(victim.position().add(0.0D, 0.8D, 0.0D), 34, 0.8D);
            this.fight.effects().spark(victim.position().add(0.0D, 1.2D, 0.0D), 14, 0.8D);
            this.fight.level().playSound(null, victim.blockPosition(), SoundEvents.BREWING_STAND_BREW, this.fight.boss().getSoundSource(), 1.4F, 1.7F);
        }
        this.clear();
    }

    public void clear() {
        if (!this.marked.isEmpty()) {
            for (LivingEntity victim : this.victims()) {
                victim.removeEffect(AntarchyObjects.EMPEROR_VENOM_EFFECT.get());
            }
            this.marked.clear();
            this.changed = true;
        }
    }

    void tick() {
        long now = this.fight.now();
        if (this.marked.entrySet().removeIf(entry -> entry.getValue() <= now
                || !(this.fight.level().getEntity(entry.getKey()) instanceof LivingEntity victim) || !victim.isAlive()
                || !victim.hasEffect(AntarchyObjects.EMPEROR_VENOM_EFFECT.get()))) {
            this.changed = true;
        }
        if (this.any() && now % HUM_INTERVAL_TICKS == 0L) {
            for (LivingEntity victim : this.victims()) {
                this.fight.level().playSound(null, victim.blockPosition(), SoundEvents.BEACON_AMBIENT, this.fight.boss().getSoundSource(), 0.7F, 0.6F);
            }
        }
        if (this.changed) {
            this.changed = false;
            this.fight.boss().showVenomed(this.victims().stream().mapToInt(Entity::getId).toArray());
        }
    }
}
