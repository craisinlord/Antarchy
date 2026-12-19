package com.craisinlord.antarchy.content.entity.kraken;

import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class KrakenWave {
    static final double SECONDS = 1.0D;
    private static final double SCALE = 0.7D;
    private static final double START = 2.0D * SCALE;
    private static final double SPEED = 13.6D / 1.3D * SCALE;
    private static final double WIDTH = 0.7D;
    private static final double ABOVE = 0.7D;
    private static final double BELOW = 1.0D;
    private static final float DAMAGE = 0.5F;
    private static final double KNOCKBACK = 0.9D;
    private static final double LIFT = 0.35D;

    private final KrakenFight fight;
    private final Vec3 center;
    private final long from;
    private final Set<UUID> struck;

    KrakenWave(KrakenFight fight, Vec3 center, Set<UUID> struck) {
        this.fight = fight;
        this.center = center;
        this.from = fight.now();
        this.struck = struck;
        KrakenEffects.wave(fight.level(), center, (float) SCALE);
    }

    boolean tick(long now) {
        double seconds = (now - this.from) / KrakenFight.TICKS;
        if (seconds > SECONDS) {
            return true;
        }
        double radius = START + SPEED * seconds;
        double reach = (radius + WIDTH + 2.0D) * 2.0D;
        AABB area = AABB.ofSize(this.center, reach, 6.0D, reach);
        for (LivingEntity entity : this.fight.level().getEntitiesOfClass(LivingEntity.class, area, this.fight::canHit)) {
            double gap = Math.hypot(entity.getX() - this.center.x, entity.getZ() - this.center.z);
            boolean reached = Math.abs(gap - radius) <= WIDTH + entity.getBbWidth() * 0.5D || now == this.from && gap < radius;
            boolean atSurface = entity.getY() < this.center.y + ABOVE && entity.getY() + entity.getBbHeight() > this.center.y - BELOW;
            if (reached && atSurface && this.struck.add(entity.getUUID())) {
                this.fight.hit(entity, DAMAGE, this.center, KNOCKBACK, LIFT);
            }
        }
        return false;
    }
}
