package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SlamAttack extends HerculesAttack {
    private static final double RADIUS = 2.6D;
    private static final int[] MARKS = {0, 28};
    private static final int[] STRIKES = {20, 48};
    static final int LEAD = 19;
    private static final double LONGEST_STEP = 9.5D;
    private static final double RUN_UP = 13.6D;
    private static final int RUN_MARK = 86;
    private static final int RUN_STRIKE = 108;

    SlamAttack(HerculesFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        for (int i = 0; i < STRIKES.length; i++) {
            int mark = MARKS[i];
            int strike = STRIKES[i];
            boolean last = i == STRIKES.length - 1;
            this.at(mark, () -> this.slam(mark, strike, last));
            this.act(strike - LEAD, HerculesAction.SLAM, 0);
        }
        return true;
    }

    private void slam(int mark, int strike, boolean last) {
        Vec3 target = this.fight.targetSpot();
        Vec3 from = this.fight.spot();
        double angle = HerculesFight.flatDistance(from, target) < 1.0D ? this.fight.facing() : HerculesFight.angleTo(from, target);
        Vec3 to = this.fight.stepToward(angle, Math.clamp(HerculesFight.flatDistance(from, target) - HerculesFight.HORN_DOWN, -7.0D, LONGEST_STEP));
        Vec3 landing = HerculesFight.off(to, angle, HerculesFight.HORN_DOWN, 0.0D);
        Vec3 spot = this.fight.floor().onGround(landing.x, landing.z);
        this.fight.face(angle, 14.0F);
        this.fight.walk(to, this.time(mark + 2), this.time(strike - 11), MotionPath.Ease.SMOOTH);
        this.at(strike - 1, () -> this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_ATTACK.get(), 1.8F, 0.7F));
        this.fight.unmarked(spot, RADIUS, this.time(mark), this.time(strike), this.fight.slamDamage(), 1.0D, () -> {
            land(this.fight, spot, angle);
            if (last && this.boss.stage() >= 2 || this.boss.stage() >= 3) {
                this.fight.closingRing(this.fight.targetSpot(), this.time(strike));
            }
            if (last) {
                this.at(strike + 14, () -> this.backUp(spot, angle, strike + 14));
            }
        });
    }

    static void land(HerculesFight fight, Vec3 spot, @Nullable Double ledgeAngle) {
        if (ledgeAngle != null) {
            fight.raiseLedge(spot, ledgeAngle);
        }
        fight.terrain().shred(spot, 2.6D, 3);
        fight.effects().burst(spot, 2.6D);
        fight.boss().soundAt(spot, BlockSounds.vanilla("block.rooted_dirt.break"), 2.4F, 0.5F);
        fight.shake(spot, 0.6F, 8);
        fight.lookAgain();
    }

    private void backUp(Vec3 ledge, double angle, int tick) {
        Vec3 from = this.fight.spot();
        double near = HerculesFight.flatDistance(from, ledge);
        Vec3 to = this.fight.stepToward(angle, -Math.max(0.0D, RUN_UP - near));
        this.boss.startAction(HerculesAction.STANCE, this.time(tick));
        this.fight.walk(to, this.time(tick), this.time(tick + 22), MotionPath.Ease.SMOOTH);
        this.at(RUN_MARK, () -> {
            this.fight.lookAgain();
            HerculesRun run = HerculesRun.plan(this.fight, this.fight.targetSpot());
            if (run == null) {
                this.endAt(RUN_MARK);
            } else {
                run.schedule(this, RUN_MARK, RUN_STRIKE, this::endAt);
            }
        });
    }
}
