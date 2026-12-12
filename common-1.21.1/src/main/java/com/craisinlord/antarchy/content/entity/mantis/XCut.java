package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class XCut extends AlphaAttack {
    static final double RANGE = 8.5D;
    private static final double ARM = 5.4D;
    private static final double HALF_WIDTH = 0.95D;
    private static final double CROSS = Math.PI / 4.0D;
    private static final double STOP_SHORT = 3.4D;
    private static final double WALK_SPEED = 3.0D;
    private static final double TELL_SPEED = 1.1D;
    private static final double TALLEST_STEP = 2.6D;
    private static final float TURN = 15.0F;
    private static final int TELL = 21;
    private static final int LONG_TELL = 28;
    private static final int CUT_LEAD = 4;
    private static final double DAMAGE = 0.75D;

    private final Kind kind;
    private final GroundMark[] aims = new GroundMark[2];
    private int cutsLeft;

    XCut(AlphaFight fight, Kind kind) {
        super(fight);
        this.kind = kind;
        this.cutsLeft = kind == Kind.DOUBLE ? 2 : 1;
    }

    @Override
    boolean prepare() {
        LivingEntity foe = this.fight.foe();
        if (foe == null || Math.abs(this.fight.rise(foe)) > TALLEST_STEP
                || AlphaFight.flatDistance(foe.position(), this.boss.position()) > RANGE) {
            return false;
        }
        this.fight.face(AlphaFight.angleTo(this.boss.position(), foe.position()), TURN);
        if (this.kind == Kind.QUICK) {
            this.act(6, MantisAction.X_RAISE);
            this.follow(2, 10, 0.0D);
        } else if (this.kind == Kind.SINGLE) {
            this.act(0, MantisAction.X_RAISE);
            this.act(12, MantisAction.X_WALK);
            this.at(6, () -> this.lock(0.0D, LONG_TELL));
        } else {
            this.act(0, MantisAction.X_RAISE);
            this.act(12, MantisAction.X_WALK);
            this.follow(6, 26, 0.0D);
        }
        return true;
    }

    private void follow(int show, int lock, double turned) {
        this.at(show, () -> {
            LivingEntity foe = this.fight.foe();
            if (foe == null) {
                this.endAt(this.tick());
                return;
            }
            for (int i = 0; i < 2; i++) {
                this.aims[i] = GroundMark.aimLane(foe.getId(), HALF_WIDTH, ARM * 2.0D, turned + (i == 0 ? CROSS : -CROSS), true,
                        this.time(show), this.time(lock));
                this.fight.draw(this.aims[i]);
            }
            this.boss.sound(AntarchySoundEvents.MANTIS_AMBIENT.get(), 0.9F, 1.5F);
        });
        this.each(show, lock, tick -> {
            this.fight.faceFoe(TURN);
            LivingEntity foe = this.fight.foe();
            if (foe != null && tick % 3 == 0) {
                this.approach(foe.position(), WALK_SPEED);
            }
        });
        this.at(lock, () -> this.lock(turned, TELL));
    }

    private void approach(Vec3 to, double speed) {
        Vec3 at = this.boss.position();
        if (AlphaFight.flatDistance(at, to) > STOP_SHORT + 0.2D) {
            this.fight.walkTo(AlphaFight.off(to, AlphaFight.angleTo(to, at), STOP_SHORT, 0.0D), speed);
        }
    }

    private void lock(double turned, int wanted) {
        this.fight.erase(this.aims[0]);
        this.fight.erase(this.aims[1]);
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            this.endAt(this.tick());
            return;
        }
        this.fight.lookAgain();
        Vec3 center = this.fight.footing(foe);
        if (this.kind != Kind.SINGLE && AlphaFight.flatDistance(center, this.boss.position()) > RANGE + 0.5D) {
            this.turnInto(new Pounce(this.fight));
            return;
        }
        double angle = AlphaFight.angleTo(this.boss.position(), center);
        int tell = this.fight.fairTell(wanted, ticks -> new GroundMark[]{
                this.lane(center, angle + turned + CROSS, ticks), this.lane(center, angle + turned - CROSS, ticks)});
        if (tell < 0) {
            this.endAt(this.tick() + 2);
            return;
        }
        AlphaStrike first = this.fight.strike(this.lane(center, angle + turned + CROSS, tell), this.fight.damage(DAMAGE), 0.5D, null);
        this.fight.strike(this.lane(center, angle + turned - CROSS, tell), this.fight.damage(DAMAGE), 0.5D, first);
        this.fight.effects().lock(center);
        this.fight.face(angle, TURN);
        int strike = this.tick() + tell;
        this.each(this.tick() + 1, strike - 3, tick -> {
            if (tick % 4 == 0) {
                this.approach(center, TELL_SPEED);
            }
        });
        this.act(strike - CUT_LEAD, turned == 0.0D ? MantisAction.X_CUT : MantisAction.X_CUT_TURNED);
        this.at(strike - 2, () -> this.fight.slide(this.fight.stepToward(this.boss.position(), angle, 0.8D), 3.0D, MotionPath.Ease.IN));
        this.at(strike, () -> this.slash(center, angle));
        this.cutsLeft--;
        if (this.cutsLeft > 0) {
            this.act(strike + 10, MantisAction.X_WALK);
            this.follow(strike + 9, strike + 19, CROSS);
        } else {
            this.endAt(strike + 14);
        }
    }

    private void slash(Vec3 center, double angle) {
        this.boss.sound(AntarchySoundEvents.MANTIS_ATTACK.get(), 1.6F, 1.0F);
        this.fight.cue(this.fight.now() + 2, () -> this.boss.sound(AntarchySoundEvents.MANTIS_ATTACK.get(), 1.4F, 1.2F));
        this.fight.effects().sweep(center, angle, 0.0D, 3);
        this.fight.shake(center, 0.2F, 6);
    }

    private GroundMark lane(Vec3 center, double angle, int tell) {
        return this.fight.laneMark(AlphaFight.off(center, angle, -ARM, 0.0D), angle, HALF_WIDTH, ARM * 2.0D, this.fight.now(), this.fight.now() + tell, 1);
    }

    enum Kind {
        DOUBLE,
        QUICK,
        SINGLE
    }
}
