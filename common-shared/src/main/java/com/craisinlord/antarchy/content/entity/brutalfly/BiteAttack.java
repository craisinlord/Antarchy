package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;

final class BiteAttack extends BrutalflyAttack {
    static final double LENGTH = 1.6D;
    static final double SNAP = 0.95D;
    private static final double CLICK = 0.4D;
    private static final double AIMED = 0.7D;
    private static final double LUNGE_FROM = 0.85D;
    private static final double LUNGE = 1.5D;
    private static final double PULL_BACK = 1.25D;
    private static final double BEHIND_HEAD = 0.6D;
    private static final double REACH = 3.4D;
    private static final double HALF = 1.8D;
    private static final double HOLD = 0.2D;
    private static final double OPENING = 0.9D;
    private static final double MOST_CLIMB = 1.5D;

    BiteAttack(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.BITE;
    }

    @Override
    boolean fits() {
        return ScreechAttack.someoneInFace(this.fight);
    }

    @Override
    protected void script() {
        this.track();
        Vec3 home = this.boss.position();
        this.at(CLICK, () -> this.sound(BrutalflySounds.CLICK, 3.0F, 0.6F));
        this.at(AIMED, () -> {
            this.hold();
            double angle = this.boss.facingAngle();
            Vec3 lunge = this.fight.inCourt(this.fight.onFloor(BossGeometry.off(this.boss.position(), angle, LUNGE)));
            if (Math.abs(lunge.y - this.boss.getY()) < MOST_CLIMB) {
                this.glide(LUNGE_FROM, SNAP, lunge, MotionPath.Ease.IN);
                this.at(PULL_BACK, () -> this.glide(PULL_BACK, LENGTH, home, MotionPath.Ease.SMOOTH));
            }
            Vec3 head = this.fight.onFloor(this.boss.head());
            Vec3 from = BossGeometry.off(head, angle, -BEHIND_HEAD);
            GroundMark lane = this.lane(from, angle, HALF, BEHIND_HEAD + LUNGE + REACH, AIMED, SNAP, HOLD);
            this.fight.strike(new BrutalflyStrike(lane, BrutalflyStrike.Kind.BITE,
                    () -> this.sound(BrutalflySounds.CLICK, 4.0F, 1.4F)));
        });
        this.showAt(LENGTH, BrutalflyAction.REST);
        this.until(LENGTH + OPENING);
    }
}
