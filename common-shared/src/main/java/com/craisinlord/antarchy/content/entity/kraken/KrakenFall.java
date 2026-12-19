package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

class KrakenFall extends KrakenAttack {
    static final double CRY = 0.2D;
    static final double LENGTH = 6.2D;
    private static final double POOLS_BREAK = 1.6D;
    private static final double POOL_STAGGER = 0.3D;
    private static final double LET_GO = 1.8D;
    private static final double HITS_SEA = 4.2D;
    private static final double STANDS = 5.0D;
    static final double SPLASH = 4.1D;
    private static final double ABOVE_STANDING = 4.0D;
    private static final double FROM_PLAYER = 18.0D;
    private static final int DIRECTIONS = 8;
    private static final int GENTLE_FALL_TICKS = 110;

    private final Vec3 landing;

    KrakenFall(KrakenFight fight, Vec3 landing) {
        super(fight);
        this.landing = landing;
    }

    @Nullable
    static Vec3 landing(KrakenFight fight) {
        KrakenSite site = fight.site();
        if (!site.sea()) {
            return null;
        }
        Vec3 from = fight.boss().base();
        LivingEntity target = fight.target();
        Vec3 below = target == null ? from : target.position();
        Vec3 toward = KrakenFight.flat(from.subtract(below));
        toward = toward.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : toward.normalize();
        for (int i = 0; i < DIRECTIONS; i++) {
            double turn = (i + 1) / 2 * Mth.TWO_PI / DIRECTIONS * (i % 2 == 0 ? 1.0D : -1.0D);
            Vec3 spot = below.add(toward.yRot((float) turn).scale(FROM_PLAYER));
            if (site.water(spot.x, spot.z)) {
                return new Vec3(spot.x, site.seaFeet(spot.x, spot.z), spot.z);
            }
        }
        return null;
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.FALL;
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    protected void script() {
        Vec3 from = this.boss.base();
        this.track(this.fight.target());
        this.boss.followPath(this.pathNow()
                .to(this.ticksBetween(0.0D, LET_GO), from, MotionPath.Ease.LINEAR)
                .to(this.ticksBetween(0.0D, HITS_SEA), this.landing.add(0.0D, ABOVE_STANDING, 0.0D), MotionPath.Ease.IN)
                .to(this.ticksBetween(0.0D, STANDS), this.landing, MotionPath.Ease.OUT)
                .build());
        this.at(CRY, () -> {
            this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 5.0F, 0.8F);
            this.boss.shake(0.3F, 20);
        });
        this.at(POOLS_BREAK, this::breakPools);
        List<KrakenWater.Pool> pools = this.boss.water().pools();
        for (int i = 0; i < pools.size(); i++) {
            Vec3 center = pools.get(i).center;
            this.at(POOLS_BREAK + i * POOL_STAGGER, () -> {
                KrakenEffects.rain(this.fight.level(), center, KrakenSky.WIDE, 120);
                this.soundAt(center, SoundEvents.GENERIC_SPLASH, 3.0F, 0.6F);
            });
        }
        this.at(SPLASH, this::land);
    }

    private void breakPools() {
        this.fight.sky().dissolve(this.fight.now(), POOL_STAGGER * KrakenFight.TICKS);
        for (Player player : this.fight.players()) {
            if (!player.isFallFlying()) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, GENTLE_FALL_TICKS, 0, true, false, false));
            }
        }
    }

    protected void land() {
        Vec3 water = this.fight.site().onSea(this.landing);
        KrakenEffects.splash(this.fight.level(), water, 16.0D);
        KrakenEffects.bubbles(this.fight.level(), water, 6.0D, 80);
        this.soundAt(water, SoundEvents.GENERIC_SPLASH, 5.0F, 0.45F);
        this.boss.shake(1.0F, 18);
    }

    @Override
    protected void stop() {
        this.fight.sky().clear();
        if (this.boss.stage() == KrakenStage.FALLING) {
            this.fight.beginStage(KrakenStage.LAST_SEA);
        }
    }
}
