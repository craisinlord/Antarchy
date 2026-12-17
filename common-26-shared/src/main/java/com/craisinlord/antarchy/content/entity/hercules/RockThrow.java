package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class RockThrow extends HerculesAttack {
    private static final double RADIUS = 2.6D;
    private static final int[] CLIPS = {0, 52};
    private static final int GRAB = 9;
    private static final int LAUNCH = 18;
    private static final int MARK = 11;
    private static final int LAND = 43;
    private static final double ARC = 6.5D;
    private static final double BACK_UP = 4.6D;
    private static final int RUN_MARK = 105;
    private static final int RUN_STRIKE = 127;
    static final double HEADROOM = 5.0D;

    RockThrow(HerculesFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        for (int clip : CLIPS) {
            this.at(clip, () -> this.heave(clip));
        }
        this.at(83, () -> {
            this.boss.startAction(HerculesAction.STANCE, this.time(83));
            this.fight.walk(this.fight.stepToward(this.fight.facing(), -BACK_UP), this.time(84), this.time(103), MotionPath.Ease.SMOOTH);
        });
        this.at(RUN_MARK, () -> {
            this.fight.lookAgain();
            HerculesRun run = HerculesRun.plan(this.fight, this.fight.targetSpot());
            if (run == null) {
                this.endAt(RUN_MARK);
            } else {
                run.schedule(this, RUN_MARK, RUN_STRIKE, this::endAt);
            }
        });
        return true;
    }

    private void heave(int clip) {
        double angle = HerculesFight.angleTo(this.fight.spot(), this.fight.targetSpot());
        this.fight.face(angle, 20.0F);
        this.boss.startAction(HerculesAction.HEAVE, this.time(clip));
        HerculesRockEntity[] slab = new HerculesRockEntity[1];
        this.at(clip + GRAB, () -> {
            Vec3 source = this.fight.ahead(HerculesFight.DIG_AHEAD);
            BlockState[] blocks = this.fight.terrain().slice(source, angle, 4, 3);
            slab[0] = this.fight.rock(HerculesRockShape.SLAB, blocks, source.add(0.0D, -1.4D, 0.0D), angle);
            slab[0].hold(8);
            this.boss.hold(slab[0]);
            this.fight.terrain().hole(source, 1.6D);
            this.fight.effects().burst(source, 1.6D);
            this.boss.soundAt(source, BlockSounds.vanilla("block.rooted_dirt.break"), 2.4F, 0.5F);
            this.fight.shake(source, 0.4F, 7);
        });
        Vec3[] target = new Vec3[1];
        this.at(clip + MARK, () -> {
            target[0] = this.fight.targetSpot();
            this.fight.face(HerculesFight.angleTo(this.boss.position(), target[0]), 10.0F);
            this.fight.circle(target[0], RADIUS, this.time(clip + MARK), this.time(clip + LAND), this.fight.slamDamage(), 1.0D, () -> {
                slab[0].stand(target[0], HerculesFight.angleTo(this.boss.position(), target[0]));
                this.fight.effects().burst(target[0], 1.8D);
                this.fight.shake(target[0], 0.7F, 8);
                this.fight.trimOldest(HerculesRockShape.SLAB);
            });
        });
        this.at(clip + LAUNCH, () -> {
            Vec3 tip = HerculesFight.off(this.boss.position(), this.fight.facing(), 4.0D, 0.0D).add(0.0D, 5.5D, 0.0D);
            double arc = Math.max(0.5D, Math.min(ARC, this.lowestCeiling(tip, target[0]) - 5.0D));
            this.boss.hold(null);
            slab[0].turn(HerculesFight.angleTo(this.boss.position(), target[0]));
            slab[0].fly(MotionPath.from(this.time(clip + LAUNCH), tip)
                    .arc(LAND - LAUNCH, target[0].add(0.0D, 1.5D - HerculesRockEntity.SLAB_SUNK, 0.0D), MotionPath.Ease.LINEAR, arc).build(), 2.0F);
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_ATTACK.get(), 1.6F, 0.7F);
        });
    }

    private double lowestCeiling(Vec3 from, Vec3 to) {
        double lowest = 14.0D;
        for (int i = 1; i < 6; i++) {
            Vec3 at = from.lerp(to, i / 6.0D);
            lowest = Math.min(lowest, this.fight.terrain().headroom(at.x, at.z, this.fight.floor().height(at.x, at.z), 14.0D));
        }
        return lowest;
    }
}
