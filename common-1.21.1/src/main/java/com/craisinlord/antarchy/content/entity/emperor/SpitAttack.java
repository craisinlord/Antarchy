package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.boss.MotionPath;
import net.minecraft.world.phys.Vec3;

final class SpitAttack extends EmperorAttack {
    static final double POOL_RADIUS = 1.7D;
    private static final double[] LANDS = {2.6D, 4.6D, 6.6D};
    private static final double TELL = 1.5D;
    private static final double SPACING = 3.6D;
    private static final double HOLD = 4.4D;
    private static final double STEP = 1.2D;

    SpitAttack(EmperorFight fight) {
        super(fight);
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.VENOM_SPIT;
    }

    @Override
    protected void script() {
        for (int i = 0; i < LANDS.length; i++) {
            double land = LANDS[i];
            boolean across = i != 1;
            this.at(land - TELL, () -> this.volley(land, across));
            this.at(land - 0.45D, () -> {
                Vec3 from = this.ground();
                double angle = this.boss.facingAngle();
                double room = Math.max(0.0D, this.fight.spotOf(this.fight.target()).subtract(from).horizontalDistance() - 5.0D);
                this.glide(land - 0.45D, land + 0.3D, this.fight.advance(from, angle, Math.min(STEP, room)), MotionPath.Ease.SMOOTH);
            });
        }
    }

    private void volley(double land, boolean across) {
        Vec3 from = this.ground();
        Vec3 spot = this.fight.spotOf(this.fight.target());
        double angle = EmperorFight.angleTo(from, spot);
        this.face(angle);
        this.boss.creak();
        for (int i = -1; i <= 1; i++) {
            double reach = SPACING * i;
            Vec3 at = i == 0 ? spot : across ? EmperorFight.beside(spot, angle, reach) : EmperorFight.off(spot, angle, reach);
            if (this.fight.floor().open(at.x, at.z)) {
                SpitGlob.launch(this, this.fight.onFloor(at), angle, POOL_RADIUS, land, TELL, HOLD);
            }
        }
    }
}
