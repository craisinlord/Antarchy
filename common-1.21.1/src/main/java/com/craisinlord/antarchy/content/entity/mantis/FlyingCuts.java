package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class FlyingCuts extends AlphaAttack {
    static final double HEADROOM = 7.0D;
    private static final double FARTHEST = 34.0D;
    private static final double CIRCLE_RADIUS = 9.6D;
    private static final double CIRCLE_HEIGHT = 2.6D;
    private static final double HOVER_HEIGHT = 3.0D;
    private static final double CIRCLE_ARC = 1.95D;
    private static final double HALF_WIDTH = 1.9D;
    private static final double LANE_AHEAD = 2.0D;
    private static final double RUN = 20.0D;
    private static final double LONGEST_RUN = 30.0D;
    private static final double PAST_FOE = 8.0D;
    private static final double OVERRUN = 4.0D;
    private static final double TIGHTEST_CIRCLE = 1.5D;
    private static final double CIRCLE_STEP = 0.5D;
    private static final double DASH_HEIGHT = 0.7D;
    private static final double BODY_REACH = 4.2D;
    private static final double DAMAGE = 0.9D;
    private static final int LIFT_OFF = 9;
    private static final int CIRCLE_FROM = 22;
    private static final int CIRCLE_TICKS = 36;
    private static final int CLIP_LEAD = 14;
    private static final int DRAW_BACK = 10;
    private static final int DASH_TICKS = 8;
    private static final int[] TELLS = {26, 24, 23};
    private static final int[] GAPS = {0, 35, 34};
    private static final float TURN = 20.0F;

    private final int cuts;
    private final boolean hurried;

    FlyingCuts(AlphaFight fight, int cuts, boolean hurried) {
        super(fight);
        this.cuts = cuts;
        this.hurried = hurried;
    }

    @Override
    boolean prepare() {
        LivingEntity foe = this.fight.foe();
        if (foe == null || AlphaFight.flatDistance(foe.position(), this.boss.position()) > FARTHEST
                || this.fight.headroom(this.boss.position(), HEADROOM) < HEADROOM
                || this.fight.headroom(this.fight.footing(foe), HEADROOM - 1.5D) < HEADROOM - 1.5D) {
            return false;
        }
        int circle = this.hurried ? 22 : CIRCLE_TICKS;
        this.act(0, MantisAction.TAKE_OFF);
        this.each(0, LIFT_OFF, tick -> this.fight.faceFoe(TURN));
        this.at(LIFT_OFF, () -> {
            this.fight.effects().dust(this.boss.position(), 2.2D);
            this.fight.effects().ring(this.boss.position(), 4.0D);
            this.boss.sound(AntarchySoundEvents.MANTIS_FLY_LOOP.get(), 2.0F, 0.8F);
            this.circleRound(circle);
        });
        this.act(CIRCLE_FROM, MantisAction.CIRCLE);
        this.each(LIFT_OFF, CIRCLE_FROM + circle, tick -> {
            this.fight.faceFoe(TURN);
            if (tick % 12 == 0) {
                this.boss.sound(AntarchySoundEvents.MANTIS_FLY_LOOP.get(), 1.8F, 0.9F);
            }
        });
        int strike = CIRCLE_FROM + circle + TELLS[0] + 2;
        for (int i = 0; i < this.cuts; i++) {
            strike += GAPS[i];
            this.cut(strike, TELLS[i], i == this.cuts - 1);
        }
        return true;
    }

    private void circleRound(int ticks) {
        LivingEntity foe = this.fight.foe();
        Vec3 from = this.boss.position();
        if (foe == null) {
            return;
        }
        Vec3 center = foe.position();
        double base = this.fight.footing(foe).y;
        double first = AlphaFight.angleTo(center, from);
        double distance = AlphaFight.flatDistance(center, from);
        int total = CIRCLE_FROM - LIFT_OFF + ticks;
        MotionPath.Builder path = MotionPath.from(this.fight.now(), from);
        Vec3 at = from;
        for (int tick = 3; tick <= total; tick += 3) {
            double part = (double) tick / total;
            double smooth = part * part * (3.0D - 2.0D * part);
            double angle = first + CIRCLE_ARC * smooth;
            double radius = distance + (CIRCLE_RADIUS - distance) * Math.min(1.0D, part * 2.0D);
            double rise = tick < 8 ? 3.4D * tick / 8.0D : CIRCLE_HEIGHT;
            at = this.circling(center, angle, radius, base, rise, at);
            path.to(tick, at, MotionPath.Ease.LINEAR);
        }
        this.fight.glide(path.build());
    }

    private Vec3 circling(Vec3 center, double angle, double widest, double base, double rise, Vec3 before) {
        for (double radius = widest; radius >= TIGHTEST_CIRCLE; radius -= CIRCLE_STEP) {
            Vec3 flat = AlphaFight.off(center, angle, radius, 0.0D);
            Vec3 there = new Vec3(flat.x, Math.max(base, this.fight.floor().height(flat.x, flat.z)) + rise, flat.z);
            if (this.fight.clearAir(new Vec3(center.x, there.y, center.z), there) && this.fight.clearAir(before, there)) {
                return there;
            }
        }
        return new Vec3(before.x, Math.max(before.y, base + rise), before.z);
    }

    private void cut(int strike, int tell, boolean last) {
        this.each(strike - tell - 6, strike - tell, tick -> this.fight.faceFoe(TURN * 1.6F));
        this.at(strike - tell, () -> this.aim(strike, tell, last));
    }

    private void aim(int strike, int tell, boolean last) {
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            this.endAt(this.tick());
            return;
        }
        this.fight.lookAgain();
        Vec3 start = this.boss.position();
        Vec3 aimed = this.fight.footing(foe);
        double angle = AlphaFight.angleTo(start, aimed);
        double far = AlphaFight.flatDistance(start, aimed);
        double run = Mth.clamp(far + PAST_FOE, RUN, LONGEST_RUN);
        boolean raised = Math.abs(aimed.y - this.fight.floor().height(aimed.x, aimed.z)) > 1.5D;
        if (!raised && this.fight.floor().open(aimed.x, aimed.z)) {
            run = Math.min(run, far + this.fight.floor().reach(aimed, angle, LONGEST_RUN));
        }
        run = Math.max(far, run);
        double ground = raised ? aimed.y : this.fight.floor().height(start.x, start.z);
        Vec3 from = AlphaFight.off(new Vec3(start.x, ground, start.z), angle, LANE_AHEAD, 0.0D);
        GroundMark mark = this.fight.laneMark(from, angle, HALF_WIDTH, run + OVERRUN - LANE_AHEAD, this.fight.now(), this.time(strike), DASH_TICKS);
        if (!this.fight.staysFair(mark)) {
            if (last) {
                this.endAt(this.tick() + 1);
            }
            return;
        }
        this.fight.strike(mark, this.fight.damage(DAMAGE), 0.9D, null).reaching(victim -> {
            double ahead = mark.along(victim.getX(), victim.getZ()) - mark.along(this.boss.getX(), this.boss.getZ());
            return Math.abs(ahead) < BODY_REACH;
        });
        this.fight.effects().lock(aimed);
        this.fight.face(angle, TURN * 1.6F);
        double length = run;
        this.act(strike - CLIP_LEAD, MantisAction.FLYING_CUT);
        this.at(strike - DRAW_BACK, () -> this.fight.glide(MotionPath.from(this.fight.now(), this.boss.position())
                .to(8.0D, AlphaFight.off(start, angle, -1.2D, 0.0D), MotionPath.Ease.OUT).build()));
        this.at(strike - 1, () -> {
            this.fight.glide(this.throughLane(start, angle, length, raised ? aimed.y : Double.NaN));
            this.boss.sound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.6F, 0.7F);
            this.boss.sound(AntarchySoundEvents.MANTIS_ATTACK.get(), 1.8F, 0.8F);
        });
        this.each(strike, strike + DASH_TICKS - 1, tick -> {
            Vec3 at = this.boss.position();
            Vec3 dirt = new Vec3(at.x, at.y - DASH_HEIGHT, at.z);
            this.fight.effects().plough(dirt);
            if (tick == strike + 3) {
                this.fight.effects().sweep(dirt, angle, 0.0D, 2);
                this.fight.shake(dirt, 0.4F, 12);
            }
        });
        this.at(strike + DASH_TICKS - 1, () -> {
            Vec3 at = this.boss.position();
            Vec3 ahead = this.fight.stepToward(at, angle, 1.0D);
            double floor = this.fight.floor().height(ahead.x, ahead.z);
            this.fight.effects().dust(new Vec3(at.x, floor, at.z), 1.6D);
            if (last && !this.hurried) {
                this.fight.glide(MotionPath.from(this.fight.now(), at).to(5.0D, new Vec3(ahead.x, floor, ahead.z), MotionPath.Ease.OUT).build());
            } else {
                this.fight.glide(MotionPath.from(this.fight.now(), at)
                        .to(6.0D, new Vec3(ahead.x, floor + HOVER_HEIGHT, ahead.z), MotionPath.Ease.OUT).build());
            }
        });
        if (last && this.hurried) {
            this.endAt(strike + DASH_TICKS + 8);
        } else if (last) {
            this.act(strike + DASH_TICKS, MantisAction.CUT_LAND);
            this.at(strike + DASH_TICKS + 4, this.boss::stay);
            this.each(strike + DASH_TICKS + 2, strike + DASH_TICKS + 16, tick -> this.fight.faceFoe(12.0F));
            this.endAt(strike + DASH_TICKS + 16);
        }
    }

    private MotionPath throughLane(Vec3 start, double angle, double length, double raised) {
        MotionPath.Builder path = MotionPath.from(this.fight.now(), this.boss.position());
        Vec3 at = this.boss.position();
        for (int step = 1; step <= DASH_TICKS; step++) {
            Vec3 flat = AlphaFight.off(start, angle, length * step / DASH_TICKS, 0.0D);
            double y = Double.isNaN(raised) ? this.fight.floor().height(flat.x, flat.z) : raised;
            Vec3 there = new Vec3(flat.x, y + DASH_HEIGHT, flat.z);
            at = this.fight.clearAir(at, there) ? there : at;
            path.to(step, at, MotionPath.Ease.LINEAR);
        }
        return path.build();
    }
}
