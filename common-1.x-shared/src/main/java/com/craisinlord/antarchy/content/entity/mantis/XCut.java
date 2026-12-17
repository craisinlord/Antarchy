package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class XCut extends AlphaAttack {
    static final double RANGE = 10.5D;
    private static final double ARM = 5.4D;
    private static final double HALF_WIDTH = 1.15D;
    private static final double CROSS = Math.PI / 4.0D;
    private static final double CROSSING = 7.0D;
    private static final double CLOSE_ENOUGH = 0.6D;
    private static final double LONGEST_STEP = 3.0D;
    private static final double WALK_SPEED = 4.2D;
    private static final double TALLEST_STEP = 2.6D;
    private static final float TURN = 15.0F;
    private static final int TELL = 21;
    private static final int LONG_TELL = 28;
    private static final int CUT_LEAD = 12;
    private static final int SECOND_ARM = 4;
    private static final double DAMAGE = 0.75D;

    private final Kind kind;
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
            this.follow(2, 10);
        } else if (this.kind == Kind.SINGLE) {
            this.rock(0, 6);
            this.follow(0, 6);
        } else {
            this.rock(0, 14);
            this.act(14, MantisAction.WALK);
            this.each(0, 14, tick -> this.fight.faceFoe(TURN));
            this.follow(14, 26);
        }
        return true;
    }

    private void follow(int from, int lock) {
        this.each(from, lock, tick -> {
            this.fight.faceFoe(TURN);
            LivingEntity foe = this.fight.foe();
            if (foe != null && this.kind == Kind.DOUBLE && tick % 3 == 0) {
                this.keepDistance(foe.position());
            }
        });
        this.at(lock, () -> this.lock(this.kind == Kind.SINGLE ? LONG_TELL : TELL));
    }

    private void keepDistance(Vec3 foe) {
        Vec3 at = this.boss.position();
        if (Math.abs(AlphaFight.flatDistance(at, foe) - CROSSING) > CLOSE_ENOUGH) {
            this.fight.walkTo(AlphaFight.off(foe, AlphaFight.angleTo(foe, at), CROSSING, 0.0D), WALK_SPEED);
        }
    }

    private void lock(int wanted) {
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            this.endAt(this.tick());
            return;
        }
        this.fight.lookAgain();
        Vec3 center = this.fight.footing(foe);
        double distance = AlphaFight.flatDistance(center, this.boss.position());
        if (this.kind == Kind.DOUBLE && distance > CROSSING + LONGEST_STEP + 1.0D) {
            this.turnInto(new Pounce(this.fight));
            return;
        }
        double angle = AlphaFight.angleTo(this.boss.position(), center);
        int tell = this.fight.fairTell(wanted, ticks -> new GroundMark[]{
                this.lane(center, angle + CROSS, ticks), this.lane(center, angle - CROSS, ticks + SECOND_ARM)});
        if (tell < 0) {
            this.endAt(this.tick() + 2);
            return;
        }
        AlphaStrike first = this.fight.strike(this.lane(center, angle + CROSS, tell), this.fight.damage(DAMAGE), 0.5D, null)
                .unmarked().sparingColony();
        this.fight.strike(this.lane(center, angle - CROSS, tell + SECOND_ARM), this.fight.damage(DAMAGE), 0.5D, first)
                .unmarked().sparingColony();
        this.boss.stay();
        this.lockedOn(MantisAction.STILL);
        this.fight.face(angle, TURN);
        int strike = this.tick() + tell;
        this.act(strike - CUT_LEAD, MantisAction.SLASH);
        double step = Mth.clamp(distance - CROSSING, -LONGEST_STEP, LONGEST_STEP);
        this.at(strike - 5, () -> this.fight.slide(this.fight.stepToward(this.boss.position(), angle, step), 5.0D, MotionPath.Ease.IN));
        this.swingSound(strike, MantisSounds.SLASH.get(), 2.0F, 1.0F);
        this.swingSound(strike + SECOND_ARM, MantisSounds.SLASH.get(), 2.0F, 0.92F);
        this.at(strike + 1, () -> this.fight.shake(center, 0.2F, 6));
        this.at(strike + SECOND_ARM + 1, () -> this.fight.shake(center, 0.25F, 6));
        this.cutsLeft--;
        if (this.cutsLeft > 0) {
            this.act(strike + 15, MantisAction.WALK);
            this.follow(strike + 14, strike + 26);
        } else {
            this.endAt(strike + 22);
        }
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
