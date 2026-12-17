package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;

final class WingSlices extends AlphaAttack {
    private static final int[] STARTS = {0, 30, 59};
    private static final int HIT = 24;
    private static final int AIMS = 7;
    private static final int HOLD = 2;
    private static final int REST = 18;
    private static final double RANGE = 7.0D;
    private static final double TALLEST_STEP = 4.0D;
    private static final double REACH = 6.2D;
    private static final double HALF_ANGLE = Math.toRadians(56.0D);
    private static final double TO_THE_SIDE = Math.toRadians(52.0D);
    private static final double DAMAGE = 0.8D;
    private static final float TURN = 16.0F;

    WingSlices(AlphaFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        LivingEntity foe = this.fight.foe();
        if (foe == null || AlphaFight.flatDistance(foe.position(), this.boss.position()) > RANGE
                || Math.abs(this.fight.rise(foe)) > TALLEST_STEP) {
            return false;
        }
        boolean left = Math.IEEEremainder(AlphaFight.angleTo(this.boss.position(), foe.position()) - this.fight.facing(), Math.PI * 2.0D) > 0.0D;
        for (int i = 0; i < STARTS.length; i++) {
            this.slice(STARTS[i], left == (i % 2 == 0));
        }
        this.endAt(STARTS[STARTS.length - 1] + HIT + REST);
        return true;
    }

    private void slice(int start, boolean left) {
        this.act(start, left ? MantisAction.WING_LEFT : MantisAction.WING_RIGHT);
        this.at(start + 3, () -> this.boss.sound(MantisSounds.WING_OPEN.get(), 1.6F, 1.0F));
        this.each(start, start + AIMS, tick -> this.fight.faceFoe(TURN));
        this.at(start + AIMS, () -> {
            double facing = this.fight.facing();
            this.fight.face(facing, 1.0F);
            GroundMark mark = GroundMark.wedge(this.boss.position(), REACH, HALF_ANGLE, facing + (left ? TO_THE_SIDE : -TO_THE_SIDE),
                    this.fight.now(), this.time(start + HIT), HOLD, 0.0D);
            this.fight.strike(mark, this.fight.damage(DAMAGE), 0.8D, null).unmarked().sparingColony();
        });
        this.swingSound(start + HIT, MantisSounds.WING_CUT.get(), 2.0F, 1.0F);
        this.at(start + HIT, () -> this.fight.shake(this.boss.position(), 0.15F, 5));
    }
}
