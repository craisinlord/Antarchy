package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A quick horn slam at whoever stands next to the beetle between attacks. */
final class HornJab extends HerculesAttack {
    static final double REACH = 7.5D;
    private static final double RADIUS = 2.4D;
    private static final int STRIKE = 12;
    private static final int END = 20;

    private final LivingEntity target;

    HornJab(HerculesFight fight, LivingEntity target) {
        super(fight);
        this.target = target;
    }

    @Override
    boolean prepare() {
        Vec3 from = this.fight.spot();
        Vec3 at = this.target.position();
        if (HerculesFight.flatDistance(from, at) > REACH) {
            return false;
        }
        double angle = HerculesFight.angleTo(from, at);
        Vec3 landing = HerculesFight.off(from, angle, Math.min(HerculesFight.HORN_DOWN, HerculesFight.flatDistance(from, at)), 0.0D);
        Vec3 spot = this.fight.floor().onGround(landing.x, landing.z);
        this.act(0, HerculesAction.SLAM, SlamAttack.LEAD - STRIKE);
        this.at(0, () -> {
            this.fight.face(angle, 24.0F);
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_ATTACK.get(), 1.4F, 1.1F);
            this.fight.unmarked(spot, RADIUS, this.time(0), this.time(STRIKE), this.fight.slamDamage() * 0.8F, 1.1D,
                    () -> SlamAttack.land(this.fight, spot, null));
        });
        this.endAt(END);
        return true;
    }
}
