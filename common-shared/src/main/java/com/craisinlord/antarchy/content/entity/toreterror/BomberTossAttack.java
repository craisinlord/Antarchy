package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import net.minecraft.world.phys.Vec3;

final class BomberTossAttack extends ToreterrorAttack {
    private static final int[] THROWS = {16, 21, 27};
    private static final double SPREAD = Math.toRadians(20.0D);
    private static final double MUZZLE_FORWARD = -1.6D;
    private static final double MUZZLE_UP = 4.9D;

    BomberTossAttack(ToreterrorFight fight) {
        super(fight);
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.TOSS;
    }

    @Override
    boolean prepare() {
        return this.fight.bombers().hasRoom() && this.fight.floor().openSky(this.boss.getX(), this.boss.getZ());
    }

    @Override
    protected void step(int tick) {
        if (tick < THROWS[0]) {
            this.boss.turnTo(ToreterrorFight.angleTo(this.boss.position(), this.fight.lookSpot()), 14.0F);
        }
        for (int i = 0; i < THROWS.length; i++) {
            if (tick == THROWS[i]) {
                this.toss(i);
            }
        }
    }

    private void toss(int index) {
        Vec3 muzzle = this.boss.position().add(this.boss.facing().scale(MUZZLE_FORWARD)).add(0.0D, MUZZLE_UP, 0.0D);
        double angle = ToreterrorFight.angleTo(this.boss.position(), this.fight.lookSpot()) + (index - 1) * SPREAD;
        int count = (this.boss.stage() > 1 ? 2 : 1) + (this.boss.isGlimmerEcho() ? 1 : 0);
        for (int i = 0; i < count; i++) {
            this.fight.bombers().launch(muzzle, angle + (i - (count - 1) * 0.5D) * SPREAD * 0.5D);
        }
        this.fight.effects().puff(muzzle, 1.0D, 5);
        this.boss.sound(AntarchySoundEvents.TORETERROR_BOMBER_FIRE.get(), 1.8F, 0.9F + index * 0.07F);
    }
}
