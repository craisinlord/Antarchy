package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class PivotSpinAttack extends ToreterrorAttack {
    private static final double RADIUS = 5.5D;
    private static final int STRIKE = 31;
    private static final int SHOW = 7;
    private static final int SPIN_LEAD = 9;
    private static final int TURN_UNTIL = 12;
    private static final int SPRAY_UNTIL = 43;
    private static final double SPRAY_STEP = 0.9D;
    private static final double SPRAY_RADIUS = 4.2D;

    private final LivingEntity intruder;

    PivotSpinAttack(ToreterrorFight fight, LivingEntity intruder) {
        super(fight);
        this.intruder = intruder;
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.PIVOT;
    }

    @Override
    boolean prepare() {
        return this.fight.staysFair(this.circle(this.fight.now()));
    }

    @Override
    protected void step(int tick) {
        if (tick == 0) {
            this.mark();
        }
        if (tick < TURN_UNTIL) {
            this.boss.turnTo(ToreterrorFight.angleTo(this.boss.position(), this.intruder.position()), 20.0F);
        }
        if (tick == 4) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_WINDUP.get(), 1.8F, 1.1F);
        }
        if (tick == STRIKE - SPIN_LEAD) {
            this.fight.effects().shellSpin(this.ground());
        }
        if (tick == STRIKE - 4) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_SPIN.get(), 1.6F, 0.9F);
        }
        if (between(tick, STRIKE, SPRAY_UNTIL)) {
            this.spray(tick - STRIKE);
        }
    }

    private GroundMark circle(long now) {
        return GroundMark.circle(this.ground(), RADIUS, now + SHOW, now + STRIKE);
    }

    private void mark() {
        Vec3 center = this.ground();
        this.boss.sound(AntarchySoundEvents.TORETERROR_HURT.get(), 2.0F, 0.6F);
        this.fight.strike(new ToreterrorStrike(this.circle(this.fight.now()), ToreterrorStrike.Source.SHELL,
                ToreterrorDamage.PIVOT.amount(), AntarchySettings.toreterrorSpinKnockback() * 1.5D, 0.0D, () -> {
            this.fight.effects().dust(center, 3.4D);
            this.boss.sound(AntarchySoundEvents.TORETERROR_RICOCHET.get(), 1.4F, 0.7F);
            this.boss.shake(0.4F, 8);
        }));
    }

    private void spray(int since) {
        double angle = -Math.toRadians(this.boss.getYRot()) + since * SPRAY_STEP;
        Vec3 spot = this.ground().add(ToreterrorFight.direction(angle).scale(SPRAY_RADIUS));
        this.fight.effects().skim(spot);
        this.fight.effects().skim(this.ground().add(ToreterrorFight.direction(angle).scale(-SPRAY_RADIUS)));
    }
}
