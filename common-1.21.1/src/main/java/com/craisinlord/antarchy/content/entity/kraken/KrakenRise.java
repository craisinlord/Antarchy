package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class KrakenRise extends KrakenAttack {
    static final double CLIMB = 6.45D;
    static final double TOP = 13.0D;
    static final double ROAR = 11.6D;
    static final double LENGTH = ROAR + 3.0D;
    private static final double SINK_FROM = 0.4D;
    private static final double HALF_SUNK = 2.4D;
    private static final double SUNK = 3.2D;
    private static final double HIGHEST = 8.6D;
    private static final double SETTLING = 10.5D;
    private static final double WHIRL_FROM = 2.4D;
    private static final double SUMMON_SOUND = 4.0D;
    private static final double SWELL = 4.6D;
    private static final double BURST = 6.55D;
    private static final double MOUND = 5.0D;
    private static final double MOUND_PEAK = 6.4D;
    private static final double MOUND_GONE = 6.75D;
    private static final double MOUND_RADIUS = 15.0D;
    private static final double MOUND_HEIGHT = 9.0D;
    private static final double SPOUTS = 6.8D;
    private static final double POOLS = 8.2D;
    private static final double CARRY_FROM = 7.0D;
    private static final double CALM = 9.0D;
    private static final double WHIRL_GONE = 10.0D;
    private static final double POOL_STAGGER = 0.35D;
    private static final double SPOUT_STAGGER = 0.5D;
    private static final double WALL = 24.0D;
    private static final float SPIN = 0.42F;
    private static final float PULL = 0.4F;
    private static final double CARRY = 0.12D;
    private static final double[][] BOLTS = {{6.7D, 30.0D, 20.0D}, {12.2D, -34.0D, 12.0D}, {12.5D, 20.0D, 36.0D}, {13.1D, 36.0D, -16.0D}, {13.9D, -22.0D, 34.0D}};

    private Vec3 middle = Vec3.ZERO;

    KrakenRise(KrakenFight fight) {
        super(fight);
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.RISE;
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    protected void script() {
        KrakenSite site = this.fight.site();
        Vec3 feet = this.boss.base();
        this.middle = new Vec3(feet.x, site.seaY(), feet.z);
        this.hold();
        this.boss.followPath(this.pathNow()
                .to(this.ticksBetween(0.0D, SINK_FROM), feet, MotionPath.Ease.LINEAR)
                .to(this.ticksBetween(0.0D, HALF_SUNK), new Vec3(feet.x, site.sunk(feet.x, feet.z, -42.0D), feet.z), MotionPath.Ease.IN)
                .to(this.ticksBetween(0.0D, SUNK), new Vec3(feet.x, site.sunk(feet.x, feet.z, -62.0D), feet.z), MotionPath.Ease.OUT)
                .to(this.ticksBetween(0.0D, CLIMB), new Vec3(feet.x, site.sunk(feet.x, feet.z, -62.0D), feet.z), MotionPath.Ease.LINEAR)
                .to(this.ticksBetween(0.0D, HIGHEST), new Vec3(feet.x, site.seaY() + 16.0D, feet.z), MotionPath.Ease.OUT)
                .to(this.ticksBetween(0.0D, SETTLING), new Vec3(feet.x, site.seaY() + 9.0D, feet.z), MotionPath.Ease.SMOOTH)
                .to(this.ticksBetween(0.0D, TOP), new Vec3(feet.x, site.skyFeet(), feet.z), MotionPath.Ease.SMOOTH)
                .build());
        this.fight.sky().clear();
        this.at(WHIRL_FROM, this::whirl);
        this.at(SUMMON_SOUND, () -> this.soundAt(this.middle, AntarchySoundEvents.KRAKEN_SUMMON.get(), 4.0F, 1.0F));
        this.at(SWELL, () -> this.boss.shake(0.25F, 30));
        this.at(MOUND, () -> {
            // the sea heaves up over it before it breaks out
            long now = this.fight.now();
            this.boss.water().setSwell(new KrakenWater.Swell(this.middle, MOUND_RADIUS, MOUND_HEIGHT, now,
                    now + Math.round((MOUND_PEAK - MOUND) * KrakenFight.TICKS), now + Math.round((MOUND_GONE - MOUND) * KrakenFight.TICKS)));
            this.boss.waterChanged();
        });
        this.at(MOUND_GONE + 0.1D, () -> {
            this.boss.water().setSwell(null);
            this.boss.waterChanged();
        });
        this.at(BURST, this::burst);
        this.at(SPOUTS - 1.5D, this::formRing);
        this.at(CALM, () -> {
            KrakenWater.Whirl whirl = this.boss.water().whirl();
            if (whirl != null) {
                whirl.calmFrom(this.fight.now());
                this.boss.waterChanged();
            }
        });
        this.at(WHIRL_GONE, () -> {
            this.boss.water().setWhirl(null);
            this.boss.waterChanged();
        });
        this.at(ROAR, () -> {
            this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 5.0F, 0.9F);
            this.boss.shake(0.3F, 28);
        });
        for (double[] bolt : BOLTS) {
            this.at(bolt[0], () -> this.bolt(bolt[1], bolt[2]));
        }
    }

    private void whirl() {
        KrakenWater.Whirl whirl = new KrakenWater.Whirl(this.middle, WALL, this.fight.now());
        whirl.drive(SPIN, PULL);
        this.boss.water().setWhirl(whirl);
        this.boss.waterChanged();
        this.soundAt(this.middle, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 3.0F, 0.6F);
    }

    private void formRing() {
        long now = this.fight.now();
        long poolsBorn = now + Math.round((POOLS - SPOUTS + 1.5D) * KrakenFight.TICKS);
        KrakenWater.Whirl whirl = this.boss.water().whirl();
        KrakenWater.Swell swell = this.boss.water().swell();
        this.fight.sky().form(this.middle, poolsBorn, POOL_STAGGER * KrakenFight.TICKS, SPOUT_STAGGER * KrakenFight.TICKS);
        this.boss.water().setWhirl(whirl);
        this.boss.water().setSwell(swell);
        this.boss.waterChanged();
    }

    private void burst() {
        KrakenEffects.splash(this.fight.level(), this.boss, this.middle, 14.0D);
        KrakenEffects.bubbles(this.fight.level(), this.middle, 6.0D, 80);
        this.soundAt(this.middle, SoundEvents.GENERIC_SPLASH, 5.0F, 0.4F);
        this.boss.shake(0.9F, 18);
    }

    @Override
    protected void everyTick(long now) {
        double time = this.time();
        if (time < CARRY_FROM || time > WHIRL_GONE) {
            return;
        }
        for (Player player : this.fight.players()) {
            Vec3 at = player.position();
            if (!player.isInWater() || KrakenFight.flat(at.subtract(this.middle)).length() > WALL || Math.abs(at.y - this.middle.y) > 6.0D) {
                continue;
            }
            Vec3 spout = this.nearestSpout(at);
            if (spout == null) {
                continue;
            }
            Vec3 toward = KrakenFight.flat(spout.subtract(at));
            if (toward.lengthSqr() > 1.0D) {
                player.setDeltaMovement(player.getDeltaMovement().add(toward.normalize().scale(CARRY)));
                player.hurtMarked = true;
            }
        }
    }

    private Vec3 nearestSpout(Vec3 at) {
        Vec3 best = null;
        for (KrakenWater.Spout spout : this.boss.water().spouts()) {
            Vec3 bottom = new Vec3(spout.x, at.y, spout.z);
            if (best == null || bottom.distanceToSqr(at) < best.distanceToSqr(at)) {
                best = bottom;
            }
        }
        return best;
    }

    private void bolt(double x, double z) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(this.fight.level());
        if (bolt == null) {
            return;
        }
        Vec3 at = this.fight.site().onSea(this.middle.add(x, 0.0D, z));
        bolt.moveTo(at.x, at.y, at.z);
        bolt.setVisualOnly(true);
        this.fight.level().addFreshEntity(bolt);
    }

    @Override
    protected void stop() {
        this.boss.water().setWhirl(null);
        this.boss.water().setSwell(null);
        this.boss.waterChanged();
        if (this.boss.stage() == KrakenStage.RISING) {
            this.fight.beginStage(KrakenStage.SKY);
        }
    }
}
