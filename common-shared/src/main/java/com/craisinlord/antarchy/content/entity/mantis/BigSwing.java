package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class BigSwing extends AlphaAttack {
    static final double ROOM = 12.1D;
    static final double HEADROOM = 19.0D;
    private static final double FARTHEST = 30.0D;
    private static final double TALLEST_STEP = 3.0D;
    private static final double STAB_RADIUS = 1.9D;
    private static final double SAFE_RADIUS = 3.5D;
    private static final double HOVER_HEIGHT = 5.6D;
    private static final double GLOW_RADIUS = 1.1D;
    private static final double SLIDE = 7.0D;
    private static final double ARM_BEHIND = 0.45D;
    private static final double ARM_AHEAD = 0.3D;
    private static final double DAMAGE = 1.1D;
    private static final int PIVOT_DIRT_EVERY = 3;
    private static final int LIFT_OFF = 9;
    private static final int LOCK = 28;
    private static final int STAB_TELL = 24;
    private static final int STAB_LEAD = 16;
    private static final int PLUNGE_TICKS = 6;
    private static final int RING_TELL = 35;
    private static final int SWING_LEAD = 17;
    private static final int SWING_TICKS = (int) MantisPath.SWING_TICKS;
    private static final float TURN = 14.0F;

    private Vec3 pivot = Vec3.ZERO;
    private double firstAngle;
    private MantisPath round;
    private AlphaStrike ring;
    private GroundMark glow;
    private int swing = Integer.MAX_VALUE;
    private boolean loose;

    BigSwing(AlphaFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        LivingEntity foe = this.fight.foe();
        if (foe == null || AlphaFight.flatDistance(foe.position(), this.boss.position()) > FARTHEST
                || Math.abs(this.fight.rise(foe)) > TALLEST_STEP && !this.boss.motion().aloft()
                || this.fight.headroom(this.boss.position(), HEADROOM) < HEADROOM
                || !this.fight.roomy(foe.getX(), foe.getZ(), ROOM, HEADROOM)) {
            return false;
        }
        boolean airborne = this.boss.motion().aloft();
        this.act(0, airborne ? MantisAction.HOVER : MantisAction.TAKE_OFF);
        if (!airborne) {
            this.act(22, MantisAction.HOVER);
        }
        this.each(0, LOCK, tick -> this.fight.faceFoe(TURN));
        this.at(airborne ? 1 : LIFT_OFF, () -> {
            if (!airborne) {
                this.fight.effects().dust(this.boss.position(), 2.2D);
                this.boss.sound(MantisSounds.WING_BURST.get(), 2.5F, 1.0F);
            }
            this.hoverNear(LOCK - this.tick());
        });
        this.at(LOCK, this::lock);
        return true;
    }

    private void hoverNear(int ticks) {
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            return;
        }
        Vec3 from = this.boss.position();
        Vec3 there = AlphaFight.off(foe.position(), AlphaFight.angleTo(foe.position(), from), MantisPath.SWING_RADIUS + 1.5D, 0.0D);
        double y = this.fight.floor().height(there.x, there.z) + HOVER_HEIGHT;
        this.fight.glide(MotionPath.from(this.fight.now(), from).to(Math.max(6, ticks), new Vec3(there.x, y, there.z), MotionPath.Ease.SMOOTH).build());
    }

    private void lock() {
        LivingEntity foe = this.fight.foe();
        this.fight.lookAgain();
        if (foe == null || !this.fight.roomy(foe.getX(), foe.getZ(), ROOM, HEADROOM)) {
            this.endAt(this.tick());
            return;
        }
        this.pivot = this.fight.footing(foe);
        GroundMark stab = GroundMark.circle(this.pivot, STAB_RADIUS, this.fight.now(), this.fight.now() + STAB_TELL);
        if (!this.fight.staysFair(stab)) {
            this.endAt(this.tick());
            return;
        }
        this.firstAngle = AlphaFight.angleTo(this.pivot, this.boss.position());
        this.boss.sound(MantisSounds.LOCK.get(), 1.8F, 1.0F);
        this.fight.effects().glint();
        this.fight.strike(stab, this.fight.damage(0.75D), 0.4D, null).unmarked();
        this.fight.face(this.firstAngle + Math.PI, TURN);
        int strike = this.tick() + STAB_TELL;
        this.act(strike - STAB_LEAD, MantisAction.CLAW_STAB);
        this.at(strike - PLUNGE_TICKS, () -> this.fight.glide(MotionPath.from(this.fight.now(), this.boss.position())
                .to(PLUNGE_TICKS, this.beside(this.firstAngle), MotionPath.Ease.IN).build()));
        this.at(strike, () -> this.stuck(strike + RING_TELL));
    }

    private Vec3 beside(double angle) {
        return AlphaFight.off(this.pivot, angle, MantisPath.SWING_RADIUS, 0.0D).add(0.0D, MantisPath.SWING_RISE, 0.0D);
    }

    private void stuck(int swingAt) {
        this.fight.effects().boom(this.pivot, 1.5D, MantisSounds.STAB.get());
        this.fight.shake(this.pivot, 0.4F, 12);
        GroundMark mark = new GroundMark(GroundMark.Shape.BAND, this.pivot.x, this.pivot.y, this.pivot.z, (float) SAFE_RADIUS, (float) ROOM, 0.0F,
                this.fight.now(), this.time(swingAt), SWING_TICKS, 0.0F, -1);
        this.swing = swingAt;
        this.round = MantisPath.around(this.pivot, this.firstAngle, this.time(swingAt));
        this.boss.showClaw(this.pivot);
        this.ring = this.fight.strike(mark, this.fight.damage(DAMAGE), 1.2D, null).reaching(this::sweeps);
        this.act(swingAt - SWING_LEAD, MantisAction.BIG_SWING);
        this.at(swingAt - SWING_LEAD, () -> {
            this.boss.follow(this.round);
            this.boss.sound(MantisSounds.STRAIN.get(), 2.0F, 1.0F);
        });
        this.at(swingAt - 2, () -> {
            this.glow = GroundMark.trap(this.pivot, GLOW_RADIUS, this.fight.now(), this.time(swingAt) + SWING_TICKS);
            this.fight.draw(this.glow);
        });
        this.at(swingAt - 1, () -> {
            if (!this.loose) {
                this.boss.soundAt(this.pivot, MantisSounds.BIG_SWING.get(), 3.0F, 1.0F);
            }
        });
        this.each(swingAt, swingAt + SWING_TICKS, tick -> {
            if (!this.loose) {
                Vec3 under = AlphaFight.off(this.pivot, this.round.angle(this.time(tick)), ROOM - 1.5D, 0.0D);
                this.fight.effects().plough(this.fight.floor().onGround(under.x, under.z));
                if ((tick - swingAt) % PIVOT_DIRT_EVERY == 0) {
                    this.fight.effects().plough(this.pivot);
                }
                if (tick % 6 == 0) {
                    this.fight.shake(this.pivot, 0.45F, 7);
                }
            }
        });
        this.at(swingAt + SWING_TICKS, () -> {
            if (!this.loose) {
                this.pullOut();
            }
        });
    }

    private boolean sweeps(LivingEntity victim) {
        long now = this.fight.now();
        double from = this.round.angle(now - 1.0D) - ARM_BEHIND;
        double to = this.round.angle(now) + ARM_AHEAD;
        double at = AlphaFight.angleTo(this.pivot, victim.position());
        return Mth.positiveModulo(at - from, Math.PI * 2.0D) <= to - from;
    }

    boolean hitClaw() {
        int tick = this.tick();
        if (this.loose || tick < this.swing - 2 || tick >= this.swing + SWING_TICKS) {
            return false;
        }
        this.loose = true;
        long now = this.fight.now();
        this.fight.end(this.ring);
        this.fight.erase(this.glow);
        this.boss.hideParts();
        this.fight.effects().crit(this.pivot.add(0.0D, 1.0D, 0.0D));
        this.boss.sound(MantisSounds.CRACK.get(), 2.5F, 1.0F);
        this.boss.voice(MantisSounds.HURT_OPEN.get(), 2.5F, 14);
        this.boss.sound(MantisSounds.SKID.get(), 2.0F, 1.0F);
        double around = this.round.angle(now);
        double away = around + Math.PI / 2.0D;
        Vec3 from = this.boss.position();
        this.boss.startAction(MantisAction.CRASH, now);
        this.fight.face(around + Math.PI * 1.5D, 7.0F);
        Vec3 to = this.fight.stepToward(new Vec3(from.x, this.fight.floor().height(from.x, from.z), from.z), away, SLIDE);
        this.fight.glide(this.slideOff(from, to));
        int hit = this.tick();
        this.each(hit + 1, hit + 16, beat -> {
            if (beat % 2 == 0) {
                this.fight.effects().plough(this.boss.position());
            }
        });
        this.act(hit + MantisAction.CRASH_LENGTH, MantisAction.CRASHED);
        this.at(hit + MantisAction.CRASH_LENGTH, () -> {
            this.boss.stay();
            this.fight.face(this.fight.facing(), 1.0F);
        });
        this.at(hit + 17, () -> {
            this.fight.effects().boom(this.boss.position(), 2.0D);
            this.fight.shake(this.boss.position(), 0.5F, 16);
        });
        int up = hit + MantisAction.CRASH_LENGTH + MantisAction.CRASHED_LENGTH;
        this.act(up, MantisAction.GET_UP);
        this.endAt(up + MantisAction.GET_UP_LENGTH);
        return true;
    }

    private MotionPath slideOff(Vec3 from, Vec3 to) {
        MotionPath.Builder path = MotionPath.from(this.fight.now(), from);
        for (int tick = 3; tick <= MantisAction.CRASH_LENGTH; tick += 4) {
            double part = (double) tick / MantisAction.CRASH_LENGTH;
            Vec3 there = from.lerp(to, 1.0D - (1.0D - part) * (1.0D - part));
            path.to(tick, new Vec3(there.x, this.fight.floor().height(there.x, there.z), there.z), MotionPath.Ease.LINEAR);
        }
        return path.build();
    }

    private void pullOut() {
        this.boss.hideParts();
        this.fight.erase(this.glow);
        this.fight.face(this.fight.facing(), 6.0F);
        this.boss.startAction(MantisAction.TOUCH_DOWN, this.fight.now());
        this.fight.effects().dust(this.pivot, 1.6D);
        this.boss.sound(MantisSounds.SKID.get(), 1.8F, 1.15F);
        Vec3 at = this.boss.position();
        this.fight.glide(MotionPath.from(this.fight.now(), at).to(6.0D, this.fight.floor().onGround(at.x, at.z), MotionPath.Ease.SMOOTH).build());
        int now = this.tick();
        this.at(now + 6, this.boss::stay);
        this.endAt(now + 22);
    }
}
