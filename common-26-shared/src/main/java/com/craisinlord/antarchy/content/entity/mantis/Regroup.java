package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.boss.DryLanding;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Regroup extends AlphaAttack {
    private static final double ROOM = 2.5D;
    private static final int HEADROOM = 12;
    private static final double SPEED = 0.8D;
    private static final int SHORTEST_FLIGHT = 26;
    private static final int LONGEST_FLIGHT = 70;
    private static final int STEP = 2;
    private static final int LIFT_OFF = 9;
    private static final int HOVER_FROM = 22;
    private static final int SETTLE = 16;
    private static final float TURN = 14.0F;

    Regroup(AlphaFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            return false;
        }
        DryLanding.Arc found = DryLanding.route(this.boss, foe.position(), ROOM, HEADROOM);
        if (found == null && this.boss.isInWater()) {
            found = DryLanding.route(this.boss, this.boss.position(), ROOM, HEADROOM);
        }
        if (found == null) {
            return false;
        }
        DryLanding.Arc arc = found;
        int flight = Math.clamp(Mth.ceil(arc.length() / SPEED), SHORTEST_FLIGHT, LONGEST_FLIGHT);
        int land = LIFT_OFF + flight;
        this.act(0, MantisAction.TAKE_OFF);
        this.at(0, () -> this.fight.glide(MotionPath.from(this.fight.now(), arc.from()).to(LIFT_OFF, arc.from(), MotionPath.Ease.LINEAR).build()));
        this.each(0, land, tick -> this.fight.faceFoe(TURN));
        this.at(LIFT_OFF, () -> {
            this.fight.effects().dust(arc.from(), 2.2D);
            this.boss.sound(MantisSounds.WING_BURST.get(), 2.5F, 1.0F);
            MotionPath.Builder path = MotionPath.from(this.fight.now(), arc.from());
            for (int tick = STEP; tick < flight; tick += STEP) {
                path.to(tick, arc.at(eased((double) tick / flight)), MotionPath.Ease.LINEAR);
            }
            this.fight.glide(path.to(flight, arc.to(), MotionPath.Ease.LINEAR).build());
        });
        this.act(HOVER_FROM, MantisAction.HOVER);
        this.act(land - Landing.TOUCH_LEAD, MantisAction.TOUCH_DOWN);
        this.at(land, () -> {
            this.boss.stay();
            Vec3 ground = arc.to();
            this.fight.lookAgain();
            this.fight.effects().dust(ground, 1.6D);
            this.boss.sound(MantisSounds.STAMP.get(), 1.8F, 0.95F);
        });
        this.endAt(land + SETTLE);
        return true;
    }

    private static double eased(double part) {
        return part * part * (3.0D - 2.0D * part);
    }
}
