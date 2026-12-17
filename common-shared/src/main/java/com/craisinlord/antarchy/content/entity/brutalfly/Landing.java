package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import net.minecraft.world.phys.Vec3;

final class Landing extends BrutalflyAttack {
    static final double REACH = 48.0D;
    private static final double LAND_OUT = 9.0D;
    private static final double STAND = 0.4D;

    Landing(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.HOVER;
    }

    @Override
    protected void script() {
        Vec3 target = this.quarrySpot();
        double side = BossGeometry.angleTo(target, this.boss.position());
        Vec3 spot = this.fight.inCourt(this.fight.onFloor(BossGeometry.off(target, side, LAND_OUT)));
        double touch = Landings.descend(this, spot, 0.0D);
        this.at(touch, () -> {
            Landings.touchDown(this, touch);
            this.boss.setLanded(true);
        });
        this.until(touch + STAND);
    }
}
