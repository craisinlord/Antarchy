package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

final class WakeSequence extends HerculesAttack {
    private static final int BURST = 46;
    private static final int TELL = 38;
    private static final double BURST_RADIUS = 3.4D;
    private static final double SLAM_RADIUS = 2.6D;

    private final boolean buried;

    WakeSequence(HerculesFight fight, boolean buried) {
        super(fight);
        this.buried = buried;
    }

    @Override
    boolean prepare() {
        int under = this.buried ? 0 : 34;
        int burst = under + BURST;
        if (!this.buried) {
            BurrowAttack.dive(this, this.fight, 0);
        }
        this.at(under, () -> this.boss.startAction(HerculesAction.UNDER, this.time(under)));
        Vec3[] spot = new Vec3[1];
        this.at(burst - TELL, () -> {
            spot[0] = this.fight.roomySpot(this.fight.targetSpot(), 2.0D);
            this.fight.circle(spot[0], BURST_RADIUS, this.time(burst - TELL), this.time(burst), this.fight.slamDamage(), 1.2D, () -> {
                this.fight.terrain().hole(spot[0], 2.4D);
                this.fight.effects().burst(spot[0], 3.4D);
                this.fight.shake(spot[0], 1.0F, 14);
            });
            this.boss.sound(SoundEvents.WARDEN_DIG, 1.6F, 0.6F);
        });
        this.each(burst - TELL, burst - 8, tick -> {
            if (tick % 4 == 0) {
                this.fight.effects().bump(HerculesFight.off(spot[0], this.fight.random().nextDouble() * 6.28D, this.fight.random().nextDouble() * 2.6D, 0.0D));
                this.fight.shake(spot[0], 0.12F, 5);
            }
        });
        this.at(burst - 2, () -> {
            this.boss.arriveAt(spot[0], HerculesFight.angleTo(spot[0], this.fight.targetSpot()));
            this.boss.startAction(HerculesAction.ERUPT, this.time(burst - 2));
        });
        this.at(burst + 26, () -> this.fight.face(HerculesFight.angleTo(this.boss.position(), this.fight.targetSpot()), 8.0F));
        this.at(burst + 36, () -> {
            this.boss.wake();
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_CRY.get(), 3.0F, 0.6F);
            this.fight.shake(this.boss.position(), 0.35F, 22);
        });
        int strike = burst + 100;
        this.at(strike - 34, () -> {
            this.fight.lookAgain();
            this.fight.face(this.fight.facing(), 0.0F);
            Vec3 at = this.fight.ahead(HerculesFight.HORN_DOWN);
            this.fight.unmarked(at, SLAM_RADIUS, this.time(strike - 34), this.time(strike), this.fight.slamDamage(), 1.0D, () -> SlamAttack.land(this.fight, at, null));
        });
        this.act(strike - SlamAttack.LEAD, HerculesAction.SLAM, 0);
        this.at(strike + 16, () -> this.endAt(strike + 16));
        return true;
    }
}
