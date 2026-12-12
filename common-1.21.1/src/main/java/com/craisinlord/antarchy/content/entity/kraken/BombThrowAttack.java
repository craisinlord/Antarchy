package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class BombThrowAttack extends KrakenAttack {
    static final double SCOOP = 0.3D;
    static final double THROW = 2.0D;
    static final double LENGTH = 3.0D;
    static final double RECOIL_LENGTH = 2.4D;
    private static final double AIM_BEFORE_THROW = 1.0D;
    private static final double FLIGHT = 0.75D;
    private static final double LONGEST = 48.0D;
    private static final double[][] LEAN = {{SCOOP, 0.0D, 0.0D}, {1.0D, -1.5D, 1.5D}, {1.75D, -2.5D, 2.5D}, {THROW + 0.13D, 3.0D, -1.0D}, {LENGTH, 0.0D, 0.0D}};
    private static final double[][] RECOIL_LEAN = {{0.0D, -2.3D, 2.3D}, {0.3D, -5.5D, 3.2D}, {0.75D, -4.5D, 1.2D}, {2.2D, 0.0D, 0.0D}};

    private final LivingEntity victim;
    @Nullable
    private KrakenBomb bomb;
    @Nullable
    private Vec3 target;

    BombThrowAttack(KrakenFight fight, LivingEntity victim) {
        super(fight);
        this.victim = victim;
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.BOMB;
    }

    @Override
    boolean fits() {
        return KrakenArms.ready() && KrakenFight.flat(this.victim.position().subtract(this.boss.base())).length() <= LONGEST;
    }

    @Override
    protected void script() {
        this.track(this.victim);
        Vec3 feet = this.boss.base();
        MotionPath.Builder path = this.pathNow();
        Vec3 ahead = KrakenFight.ahead(this.boss.facingYaw());
        for (double[] key : LEAN) {
            path.to(this.ticksBetween(0.0D, key[0]), feet.add(ahead.x * key[1], key[2], ahead.z * key[1]), MotionPath.Ease.SMOOTH);
        }
        this.boss.followPath(path.build());
        this.at(SCOOP, this::scoop);
        this.atTick(this.tick(THROW) - Math.round(AIM_BEFORE_THROW * KrakenFight.TICKS), this::aim);
        this.at(THROW, this::fling);
    }

    private void scoop() {
        this.bomb = KrakenBomb.scoop(this.fight);
        if (this.bomb != null) {
            KrakenEffects.splash(this.fight.level(), this.boss, this.fight.site().onSea(this.bomb.position()), 2.0D);
        }
    }

    private void aim() {
        this.hold();
        double bursts = (AIM_BEFORE_THROW + FLIGHT) * KrakenFight.TICKS + KrakenBomb.SWELL_TICKS;
        this.target = this.fight.canHit(this.victim) ? this.fight.lead(this.victim, bursts) : null;
    }

    private void fling() {
        if (this.bomb == null || this.bomb.isRemoved()) {
            return;
        }
        Vec3 to = this.target;
        if (to == null) {
            to = this.boss.base().add(KrakenFight.ahead(this.boss.facingYaw()).scale(18.0D));
            to = this.fight.site().onSea(to);
        }
        this.bomb.throwAt(to, this.fight.now(), (int) Math.round(FLIGHT * KrakenFight.TICKS));
        this.sound(AntarchySoundEvents.KRAKEN_ATTACK.get(), 2.4F, 1.05F);
        this.bomb = null;
    }

    @Override
    protected void stop() {
        if (this.bomb != null && !this.bomb.isRemoved() && this.bomb.held(this.fight.now())) {
            this.bomb.discard();
        }
    }

    static final class Recoil extends KrakenAttack {
        Recoil(KrakenFight fight) {
            super(fight);
        }

        @Override
        protected KrakenAction action() {
            return KrakenAction.RECOIL;
        }

        @Override
        protected void script() {
            Vec3 feet = this.boss.base();
            Vec3 ahead = KrakenFight.ahead(this.boss.facingYaw());
            MotionPath.Builder path = this.pathNow();
            for (double[] key : RECOIL_LEAN) {
                path.to(this.ticksBetween(0.0D, key[0]), feet.add(ahead.x * key[1], key[2], ahead.z * key[1]), MotionPath.Ease.SMOOTH);
            }
            this.boss.followPath(path.build());
            this.sound(AntarchySoundEvents.KRAKEN_HURT.get(), 3.0F, 0.7F);
            this.boss.shake(0.6F, 12);
        }
    }
}
