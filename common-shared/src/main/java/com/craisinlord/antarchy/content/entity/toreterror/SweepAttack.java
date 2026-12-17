package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;

final class SweepAttack extends ToreterrorAttack {
    private static final double INNER = 6.0D;
    private static final double OUTER = 13.0D;
    private static final double CLOSE_SPRAY = 9.0D;
    private static final int SPIN_SHOW = 10;
    private static final int SPIN_STRIKE = 34;
    private static final int SPRAY_SHOW = 39;
    private static final int SPRAY_RELEASE = 54;
    private static final int SPRAY_STRIKE = 61;
    private static final int SPIN_LEAD = 9;
    private static final int BOMBS = 16;
    private static final float BOMB_SCALE = 1.15F;
    private static final double BOMB_ARC = 2.6D;

    private final boolean spraysClose;

    SweepAttack(ToreterrorFight fight) {
        super(fight);
        this.spraysClose = fight.random().nextInt(5) < 2;
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.SWEEP;
    }

    @Override
    protected void step(int tick) {
        switch (tick) {
            case 0 -> this.mark();
            case 4 -> this.boss.sound(AntarchySoundEvents.TORETERROR_WINDUP.get(), 1.8F, 1.0F);
            case 30 -> this.boss.sound(AntarchySoundEvents.TORETERROR_SPIN.get(), 1.4F, 0.8F);
            case 37 -> this.boss.sound(AntarchySoundEvents.TORETERROR_LOAD.get(), 2.0F, 1.1F);
            case SPIN_STRIKE - SPIN_LEAD -> this.fight.effects().shellSpin(this.ground());
            case SPRAY_RELEASE -> this.spray();
            default -> {
            }
        }
    }

    private void mark() {
        Vec3 center = this.ground();
        double knockback = AntarchySettings.toreterrorSpinKnockback();
        this.fight.strike(new ToreterrorStrike(GroundMark.circle(center, INNER, this.at(SPIN_SHOW), this.at(SPIN_STRIKE)),
                ToreterrorStrike.Source.SHELL, ToreterrorDamage.SWEEP.amount(), knockback * 1.5D, 0.0D, () -> {
            this.fight.effects().dust(center, 3.4D);
            this.boss.sound(AntarchySoundEvents.TORETERROR_RICOCHET.get(), 1.4F, 0.7F);
            this.boss.shake(0.4F, 6);
        }));
        this.fight.strike(new ToreterrorStrike(this.sprayMark(center),
                ToreterrorStrike.Source.WATER, ToreterrorDamage.SPRAY.amount(), AntarchySettings.waterBombKnockback() * 0.7D, 0.0D, () -> {
            this.boss.sound(AntarchySoundEvents.TORETERROR_SPLASH.get(), 1.8F, 0.95F);
            this.boss.shake(0.25F, 6);
        }));
    }

    private GroundMark sprayMark(Vec3 center) {
        return this.spraysClose ? GroundMark.circle(center, CLOSE_SPRAY, this.at(SPRAY_SHOW), this.at(SPRAY_STRIKE))
                : GroundMark.band(center, INNER, OUTER, this.at(SPRAY_SHOW), this.at(SPRAY_STRIKE));
    }

    private void spray() {
        Vec3 center = this.ground();
        this.boss.sound(AntarchySoundEvents.WATER_CANNON_FIRE.get(), 1.8F, 0.8F);
        for (int i = 0; i < BOMBS; i++) {
            double angle = i * Math.PI * 2.0D / BOMBS + this.boss.getRandom().nextDouble() * 0.2D;
            double distance = (this.spraysClose ? 3.2D : 7.4D) + this.boss.getRandom().nextDouble() * 4.2D;
            Vec3 from = center.add(Math.sin(angle) * 1.9D, 1.6D, Math.cos(angle) * 1.9D);
            Vec3 spot = this.fight.floor().onGround(center.x + Math.sin(angle) * distance, center.z + Math.cos(angle) * distance);
            this.fight.bomb(MotionPath.from(this.at(SPRAY_RELEASE), from)
                    .arc(SPRAY_STRIKE - SPRAY_RELEASE, spot.add(0.0D, 0.3D, 0.0D), MotionPath.Ease.LINEAR, BOMB_ARC).build(), BOMB_SCALE);
            this.fight.cue(this.at(SPRAY_STRIKE), () -> this.fight.effects().sprayLand(spot));
        }
    }
}
