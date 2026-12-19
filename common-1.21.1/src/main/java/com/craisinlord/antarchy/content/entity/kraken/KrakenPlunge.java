package com.craisinlord.antarchy.content.entity.kraken;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class KrakenPlunge extends KrakenFall {
    static final double RADIUS = 8.0D;
    private static final double MARK = 2.5D;
    private static final double REACH_UP = 7.0D;
    private static final double REACH_DOWN = 5.0D;
    private static final float DAMAGE = 1.0F;
    private static final double KNOCKBACK = 1.6D;
    private static final double LIFT = 0.8D;

    private final Vec3 mark;

    KrakenPlunge(KrakenFight fight, Vec3 landing) {
        super(fight, landing);
        this.mark = fight.site().onSea(landing);
    }

    @Override
    protected void script() {
        super.script();
        this.at(SPLASH - MARK, () -> this.boss.markFall(this.mark, this.fight.now(), this.tick(SPLASH)));
    }

    @Override
    protected void land() {
        super.land();
        AABB area = AABB.ofSize(this.mark, RADIUS * 2.0D + 2.0D, REACH_UP * 2.0D + 2.0D, RADIUS * 2.0D + 2.0D);
        for (LivingEntity victim : this.fight.level().getEntitiesOfClass(LivingEntity.class, area, this.fight::canHit)) {
            double up = victim.getY() - this.mark.y;
            if (KrakenFight.flat(victim.position().subtract(this.mark)).length() < RADIUS + victim.getBbWidth() * 0.5D && up < REACH_UP && up > -REACH_DOWN) {
                this.fight.hit(victim, DAMAGE, this.mark, KNOCKBACK, LIFT);
            }
        }
    }
}
