package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

final class KrakenDefeat extends KrakenAttack {
    static final double LENGTH = 13.0D;
    private static final double LET_GO = 1.0D;
    private static final double HITS_SEA = 2.9D;
    private static final double SETTLES = 4.2D;
    private static final double SUNK = 10.2D;
    private static final double SPLASH = 2.75D;
    private static final double POOLS_BREAK = 2.4D;
    private static final double POOL_STAGGER = 0.35D;
    private static final double RAIN_FROM = 2.7D;
    private static final double LOOT = 9.6D;
    private static final double SINK_DEPTH = -46.0D;

    private Vec3 sea = Vec3.ZERO;

    KrakenDefeat(KrakenFight fight) {
        super(fight);
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.DEFEAT;
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    protected void script() {
        KrakenSite site = this.fight.site();
        Vec3 feet = this.boss.base();
        this.sea = site.onSea(feet);
        double surface = this.sea.y;
        this.hold();
        this.boss.followPath(this.pathNow()
                .to(this.ticksBetween(0.0D, LET_GO), feet, MotionPath.Ease.LINEAR)
                .to(this.ticksBetween(0.0D, HITS_SEA), new Vec3(feet.x, Math.min(feet.y, surface - 1.0D), feet.z), MotionPath.Ease.IN)
                .to(this.ticksBetween(0.0D, SETTLES), new Vec3(feet.x, Math.min(feet.y, surface - 3.0D), feet.z), MotionPath.Ease.OUT)
                .to(this.ticksBetween(0.0D, SUNK), new Vec3(feet.x, Math.min(feet.y, site.sunk(feet.x, feet.z, SINK_DEPTH)), feet.z), MotionPath.Ease.IN)
                .build());
        this.sound(AntarchySoundEvents.KRAKEN_DEATH.get(), 5.0F, 1.0F);
        List<KrakenWater.Pool> pools = this.boss.water().pools();
        this.at(POOLS_BREAK, () -> this.fight.sky().dissolve(this.fight.now(), POOL_STAGGER * KrakenFight.TICKS));
        for (int i = 0; i < pools.size(); i++) {
            Vec3 center = pools.get(i).center;
            this.at(RAIN_FROM + i * POOL_STAGGER, () -> KrakenEffects.rain(this.fight.level(), center, KrakenSky.WIDE, 120));
        }
        this.at(SPLASH, () -> {
            KrakenEffects.splash(this.fight.level(), this.boss, this.sea, 20.0D);
            this.soundAt(this.sea, SoundEvents.GENERIC_SPLASH, 5.0F, 0.5F);
            this.boss.shake(1.0F, 16);
        });
        this.at(LOOT, () -> this.boss.dropDefeatLoot(this.sea));
    }

    @Override
    protected void stop() {
        this.boss.finishDefeat(this.sea);
    }
}
