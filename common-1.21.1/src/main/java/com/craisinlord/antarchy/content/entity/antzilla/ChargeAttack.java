package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;

final class ChargeAttack extends AntzillaAttack {
    private static final double WINDUP = 1.0D;
    private static final double PATTER_ENDS = 2.8D;
    private static final double HIT = 3.35D;
    private static final double RUN_ENDS = 4.7D;
    private static final double HALF = 9.0D;
    private static final double LONGEST = 46.0D;
    private static final double BEHIND = 4.0D;
    private static final double HOLD = 1.2D;
    private static final double TURN_ROUND = 6.0D;

    private final boolean lookback;
    private final double startAt;

    ChargeAttack(AntzillaFight fight, boolean lookback, double startAt) {
        super(fight);
        this.lookback = lookback;
        this.startAt = startAt;
    }

    @Override
    protected AntzillaAction action() {
        return this.lookback ? AntzillaAction.CHARGE_LOOKBACK : AntzillaAction.CHARGE;
    }

    @Override
    protected double startAt() {
        return this.startAt;
    }

    @Override
    boolean fits() {
        Vec3 here = this.ground();
        return this.fight.ground().reach(here, this.aim(here), 16.0D, this.boss.home(), this.boss.courtRadius()) >= 12.0D;
    }

    @Override
    protected void script() {
        this.track();
        for (double patter = WINDUP; patter < PATTER_ENDS; patter += 0.15D) {
            this.at(patter, () -> this.sound(AntzillaSounds.PATTER, 1.8F, 0.6F + this.fight.random().nextFloat() * 0.2F));
        }
        this.at(Math.max(WINDUP, this.startAt), this::lockLane);
        if (this.lookback) {
            this.at(4.6D, () -> this.sound(AntzillaSounds.RATTLE, 2.5F, 0.5F));
            this.at(SwatAttack.HIT - SwatAttack.TELL + 4.6D, () -> SwatAttack.swing(this, 4.6D));
        } else {
            this.at(TURN_ROUND, this::track);
        }
    }

    private void lockLane() {
        Vec3 here = this.ground();
        double angle = this.aim(here);
        this.face(angle);
        double run = this.fight.ground().reach(here, angle, LONGEST, this.boss.home(), this.boss.courtRadius());
        Vec3 start = AntzillaFight.off(here, angle, -BEHIND);
        Vec3 end = this.fight.advance(here, angle, run);
        GroundMark mark = this.lane(start, angle, HALF, run + BEHIND + 6.0D, this.time(), HIT, HOLD);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.CHARGE, () -> this.boss.shake(0.3F, 30)));
        this.at(3.0D, () -> this.glide(3.0D, RUN_ENDS, end, MotionPath.Ease.SMOOTH));
        this.at(RUN_ENDS, () -> {
            this.hold();
            this.boss.shake(0.5F, 10);
            this.fight.effects().slamAlong(AntzillaFight.off(end, angle, -6.0D), angle, 8.0D);
        });
    }
}
