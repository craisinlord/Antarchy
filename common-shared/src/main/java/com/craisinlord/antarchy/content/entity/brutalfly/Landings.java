package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class Landings {
    private static final double LAND_SPEED = 12.0D;
    private static final double TOUCH_SPEED = 2.0D;
    private static final double DESCEND_LEAD = 0.9D;
    private static final double LIFT_SPEED = 4.0D;
    private static final double CLIMB_SPEED = 11.0D;
    private static final double DUST = 4.0D;

    private Landings() {
    }

    static double descend(BrutalflyAttack attack, Vec3 spot, double start) {
        double come = BossGeometry.angleTo(attack.boss.position(), spot);
        BrutalflyFlight flight = attack.fly(List.of(
                attack.air(BossGeometry.off(spot, come, -4.0D), 3.5D),
                attack.air(spot, 1.0D),
                attack.fight.onFloor(spot)), LAND_SPEED, TOUCH_SPEED);
        double touch = attack.seconds(flight.end());
        attack.show(BrutalflyAction.HOVER, start);
        attack.overlay(BrutalflyOverlay.DESCEND, Math.max(start, touch - DESCEND_LEAD));
        return touch;
    }

    static void touchDown(BrutalflyAttack attack, double touch) {
        attack.show(BrutalflyAction.REST, touch);
        attack.track();
        attack.sound(BrutalflySounds.THUMP, 3.0F, 0.6F);
        attack.fight.effects().thump(attack.ground());
    }

    static double climb(BrutalflyAttack attack, double up) {
        attack.show(BrutalflyAction.FLY, up);
        attack.overlay(BrutalflyOverlay.ASCEND, up);
        attack.sound(BrutalflySounds.WINGS, 3.0F, 0.7F);
        attack.fight.effects().wingDust(attack.ground(), DUST);
        Vec3 here = attack.boss.position();
        double angle = attack.boss.facingAngle();
        BrutalflyFlight flight = attack.fly(List.of(
                attack.air(BossGeometry.off(here, angle, -2.0D), 3.0D),
                attack.inSky(BossGeometry.off(here, angle, -6.0D, -5.0D), 7.0D),
                attack.inSky(BossGeometry.off(here, angle, -4.0D, -14.0D), 9.5D)), LIFT_SPEED, CLIMB_SPEED);
        return attack.seconds(flight.end());
    }
}
