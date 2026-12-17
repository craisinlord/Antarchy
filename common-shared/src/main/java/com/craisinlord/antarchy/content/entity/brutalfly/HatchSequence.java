package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;

final class HatchSequence extends BrutalflyAttack {
    static final double BURST = 2.0D;
    static final double SHOVE = 2.4D;
    static final double OUT_AHEAD = 4.0D;
    private static final double SHOVE_RADIUS = 9.0D;
    private static final double SHOVE_HOLD = 0.3D;
    private static final double[] TEARS = {0.1D, 0.6D, 1.4D};

    HatchSequence(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.HATCH;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    protected void script() {
        this.hold();
        for (double tear : TEARS) {
            this.at(tear, () -> {
                this.sound(BrutalflySounds.TEAR, 2.5F, 0.6F + this.fight.random().nextFloat() * 0.2F);
                this.fight.effects().silk(this.boss.position().add(0.0D, 3.0D, 0.0D), 12);
            });
        }
        this.at(BURST, () -> {
            this.sound(BrutalflySounds.BURST, 3.0F, 0.6F);
            this.fight.effects().burst(this.boss.position().add(0.0D, 3.0D, 0.0D));
            this.fight.effects().shockwave(this.boss.head(), this.boss.facingAngle());
        });
        Vec3 out = this.boss.hatchSpot();
        GroundMark shove = this.circle(out, SHOVE_RADIUS, SHOVE, SHOVE, SHOVE_HOLD);
        this.fight.strike(new BrutalflyStrike(shove, BrutalflyStrike.Kind.SHOVE, () -> {
            this.sound(AntarchySoundEvents.BRUTALFLY_SCREECH.get(), 4.0F, 1.1F);
            this.sound(BrutalflySounds.WINGS, 3.0F, 0.8F);
        }));
    }

    @Override
    protected void stop() {
        this.boss.emerge();
    }
}
