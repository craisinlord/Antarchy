package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class FoldedClaws extends AlphaAttack {
    private static final double RANGE = 9.5D;
    private static final double TALLEST_STEP = 2.4D;
    private static final double RADIUS = 7.0D;
    private static final double HALF_ANGLE = Math.toRadians(46.0D);
    private static final double SPIN = Math.toRadians(34.0D) / 20.0D;
    private static final double DAMAGE = 0.8D;
    private static final int LOCK = 4;
    private static final int TELL = 30;
    private static final int HOLD = 90;
    private static final int CUT_TICKS = 14;
    private static final int CUT_LEAD = 4;
    private static final int CUT_AGAIN = 20;
    private static final float TURN = 16.0F;

    private final double spin;
    private long cutUntil;

    FoldedClaws(AlphaFight fight) {
        super(fight);
        this.spin = fight.random().nextBoolean() ? SPIN : -SPIN;
    }

    @Override
    boolean prepare() {
        LivingEntity foe = this.fight.foe();
        if (foe == null || Math.abs(this.fight.rise(foe)) > TALLEST_STEP
                || AlphaFight.flatDistance(foe.position(), this.boss.position()) > RANGE) {
            return false;
        }
        this.act(0, MantisAction.GUARD);
        this.each(0, LOCK, tick -> this.fight.faceFoe(TURN * 2.0F));
        this.at(LOCK, () -> this.lock(foe));
        return true;
    }

    private void lock(LivingEntity foe) {
        Vec3 at = this.boss.position();
        double angle = AlphaFight.angleTo(at, foe.position());
        GroundMark mark = GroundMark.wedge(at, RADIUS, HALF_ANGLE, angle, this.fight.now(), this.fight.now() + TELL, HOLD, this.spin);
        if (!this.fight.staysFair(mark)) {
            this.endAt(this.tick() + 2);
            return;
        }
        AlphaStrike wedge = this.fight.strike(mark, this.fight.damage(DAMAGE), 1.1D, null).repeating(CUT_AGAIN);
        wedge.reaching(victim -> {
            this.cut(victim);
            return true;
        });
        this.fight.effects().lock(foe.position());
        this.fight.face(angle, TURN);
        int strike = this.tick() + TELL;
        this.each(strike, strike + HOLD, tick -> {
            this.fight.face(mark.angleAt(this.time(tick) + 1.0D), TURN);
            if (tick % 10 == 0) {
                this.boss.sound(SoundEvents.GRINDSTONE_USE, 0.7F, 0.6F);
            }
            if (this.boss.action() == MantisAction.GUARD_CUT && this.fight.now() >= this.cutUntil) {
                this.boss.startAction(MantisAction.GUARD_TURN, this.fight.now());
            }
        });
        this.endAt(strike + HOLD + 6);
    }

    private void cut(LivingEntity victim) {
        long now = this.fight.now();
        if (now < this.cutUntil) {
            return;
        }
        this.cutUntil = now + CUT_TICKS - CUT_LEAD;
        this.boss.startAction(MantisAction.GUARD_CUT, now - CUT_LEAD + 1L);
        this.boss.sound(AntarchySoundEvents.MANTIS_ATTACK.get(), 1.6F, 1.1F);
        double angle = AlphaFight.angleTo(this.boss.position(), victim.position());
        this.fight.effects().sweep(this.boss.position(), angle, 4.2D, 3);
    }
}
