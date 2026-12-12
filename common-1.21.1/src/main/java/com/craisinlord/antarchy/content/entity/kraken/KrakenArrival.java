package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import net.minecraft.world.phys.Vec3;

final class KrakenArrival extends KrakenAttack {
    private static final double SETTLE = 2.0D;
    private static final double ROAR = 0.3D;

    KrakenArrival(KrakenFight fight) {
        super(fight);
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.ROAR;
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    protected void script() {
        Vec3 from = this.boss.base();
        KrakenSite site = this.fight.site();
        double y = this.fight.aloft() ? site.skyFeet() : site.seaFeet(from.x, from.z);
        this.boss.followPath(this.pathNow().to(this.ticksBetween(0.0D, SETTLE), new Vec3(from.x, y, from.z), MotionPath.Ease.SMOOTH).build());
        this.track(this.fight.target());
        this.at(ROAR, () -> {
            this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 5.0F, 0.9F);
            this.boss.shake(0.8F, 30);
        });
    }
}
