package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;

final class ScissorSweepAttack extends AntzillaAttack {
    private static final double INNER = 8.0D;
    private static final double OUTER = 16.0D;
    private static final double SWEEP = 1.8D;
    private static final double SWEEP_TELL = 1.4D;
    private static final double CLAMP = 3.35D;
    private static final double CLAMP_TELL = 1.55D;
    private static final double SLAM = 5.1D;
    private static final double SLAM_TELL = 1.45D;
    private static final double SLAM_HALF = 4.5D;
    private static final double SLAM_LENGTH = 18.0D;
    private static final double SWIPE_LEAD = 0.38D;
    private static final double RING_AHEAD = 14.0D;
    private static final double RING_REACH = 32.0D;
    private static final double RING_SPEED = 11.0D;

    ScissorSweepAttack(AntzillaFight fight) {
        super(fight);
    }

    @Override
    protected AntzillaAction action() {
        return AntzillaAction.SCISSORS;
    }

    @Override
    protected void script() {
        this.track();
        this.close(0.0D, 0.4D, 6.0D, 3.0D);
        this.at(SWEEP - SWEEP_TELL, this::sweep);
        this.at(SWEEP - SWIPE_LEAD, () -> this.sound(AntzillaSounds.SWIPE.get(), 3.0F, 1.0F));
        this.at(CLAMP - CLAMP_TELL, this::clamp);
        this.at(CLAMP - SWIPE_LEAD, () -> this.sound(AntzillaSounds.SWIPE.get(), 3.0F, 0.9F));
        this.at(SLAM - SLAM_TELL, this::slam);
    }

    private void sweep() {
        this.sound(AntzillaSounds.CREAK.get(), 2.5F, 1.0F);
        Vec3 center = this.ground();
        GroundMark mark = this.band(center, INNER, OUTER, SWEEP - SWEEP_TELL, SWEEP, 0.0D);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.SWEEP, () -> {
            this.boss.shake(0.25F, 6);
            for (int i = 0; i < 10; i++) {
                double angle = this.boss.facingAngle() + (i - 4.5D) * 0.35D;
                this.fight.effects().slam(this.fight.onFloor(AntzillaFight.off(center, angle, (INNER + OUTER) * 0.5D)), 1.6D);
            }
        }).unmarked());
    }

    private void clamp() {
        this.sound(AntzillaSounds.CREAK.get(), 2.5F, 0.9F);
        Vec3 center = this.ground();
        GroundMark mark = this.circle(center, INNER, CLAMP - CLAMP_TELL, CLAMP, 0.0D);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.SWEEP, () -> {
            this.boss.shake(0.3F, 6);
            for (int i = 0; i < 6; i++) {
                double angle = this.boss.facingAngle() + (i - 2.5D) * 0.5D;
                this.fight.effects().slam(this.fight.onFloor(AntzillaFight.off(center, angle, INNER * 0.6D)), 1.4D);
            }
        }).unmarked());
    }

    private void slam() {
        this.sound(AntzillaSounds.SLAM_CREAK.get(), 3.0F, 1.0F);
        Vec3 from = this.ground();
        double angle = this.aim(from);
        this.face(angle);
        GroundMark mark = this.lane(from, angle, SLAM_HALF, SLAM_LENGTH, SLAM - SLAM_TELL, SLAM, 0.0D);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.SLAM, () -> {
            this.hold();
            this.boss.shake(0.6F, 12);
            this.sound(AntzillaSounds.THUMP.get(), 3.0F, 0.85F);
            this.fight.effects().slamAlong(AntzillaFight.off(from, angle, 4.0D), angle, SLAM_LENGTH - 4.0D);
            this.fight.feeding().spend(AntzillaCharge.CLAWS);
        }).unmarked());
        if (this.fight.feeding().charged(AntzillaCharge.CLAWS)) {
            Vec3 center = this.fight.onFloor(AntzillaFight.off(from, angle, RING_AHEAD));
            this.fight.strike(new AntzillaStrike(this.ring(center, RING_REACH, SLAM, RING_SPEED), AntzillaStrike.Kind.RING, null));
        }
    }
}
