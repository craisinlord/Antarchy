package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class BurrowAttack extends HerculesAttack {
    static final int STAB_TELL = 15;
    private static final int[] STABS = {58, 73, 88, 103, 118, 133};
    private static final double STAB_RADIUS = 1.9D;
    private static final int BIG = 176;
    private static final int BIG_TELL = 32;
    private static final double BIG_RADIUS = 4.2D;
    private static final double LEDGE_OUT = 4.6D;
    private static final int END = 218;

    BurrowAttack(HerculesFight fight) {
        super(fight);
    }

    static void dive(HerculesAttack attack, HerculesFight fight, int tick) {
        attack.at(tick, () -> {
            fight.boss().startAction(HerculesAction.DIVE, attack.time(tick));
            fight.boss().sound(AntarchySoundEvents.HERCULES_BEETLE_CHARGE_START.get(), 1.6F, 0.6F);
        });
        attack.at(tick + 17, () -> {
            Vec3 nose = fight.ahead(4.6D);
            fight.terrain().hole(nose, 1.6D);
            fight.effects().burst(nose, 2.0D);
            fight.shake(nose, 0.4F, 10);
        });
        attack.at(tick + 22, () -> fight.terrain().hole(fight.boss().position(), 2.3D));
    }

    @Override
    boolean prepare() {
        dive(this, this.fight, 0);
        this.at(31, () -> this.boss.startAction(HerculesAction.UNDER, this.time(31)));
        for (int stab : STABS) {
            this.at(stab - STAB_TELL, () -> this.stab(stab));
        }
        this.at(BIG - BIG_TELL, this::bigOne);
        this.endAt(END);
        return true;
    }

    private void tunnel(Vec3 to, int from, int until) {
        this.boss.startAction(HerculesAction.UNDER, this.time(from));
        this.fight.walk(to, this.time(from), this.time(until), MotionPath.Ease.SMOOTH);
        this.each(from, until, tick -> {
            if (tick % 3 == 0) {
                this.fight.effects().bump(this.boss.position());
            }
        });
    }

    private void stab(int strike) {
        int mark = strike - STAB_TELL;
        Vec3 spot = this.fight.aimSpot();
        this.fight.circle(spot, STAB_RADIUS, this.time(mark), this.time(strike), this.fight.slamDamage() * 0.7F, 0.6D, () -> {
            this.fight.terrain().shred(spot, 2.0D, 3);
            this.fight.effects().burst(spot, 1.8D, BossVfx.DUST_SMALL);
            this.fight.shake(spot, 0.35F, 6);
        });
        int leave = mark + (mark > STABS[0] - STAB_TELL ? 6 : 0);
        this.at(leave, () -> this.tunnel(spot, leave, strike - 2));
        this.at(strike, () -> this.boss.startAction(HerculesAction.STAB, this.time(strike - 2)));
    }

    private void bigOne() {
        int mark = BIG - BIG_TELL;
        this.fight.lookAgain();
        Vec3 spot = this.fight.roomySpot(this.fight.aimSpot(), 2.5D);
        double out = this.awayFromFoes(spot);
        this.fight.circle(spot, BIG_RADIUS, this.time(mark), this.time(BIG), this.fight.slamDamage() * 1.2F, 1.3D, () -> {
            Vec3 rim = HerculesFight.off(spot, out, LEDGE_OUT, 0.0D);
            if (this.fight.floor().open(rim.x, rim.z)) {
                this.fight.raiseLedge(rim, out);
            }
            this.fight.terrain().shred(spot, 4.0D, 4);
            this.fight.effects().burst(spot, 4.6D);
            this.fight.lookAgain();
            this.fight.closingRing(this.fight.targetSpot(), this.time(BIG));
            this.fight.shake(spot, 1.0F, 14);
            this.boss.sound(AntarchySoundEvents.HERCULES_BEETLE_CRY.get(), 2.0F, 0.75F);
            this.fight.lookAgain();
        });
        this.at(mark + 8, () -> this.tunnel(spot, mark + 8, BIG - 4));
        this.at(BIG - 2, () -> {
            this.boss.arriveAt(spot, HerculesFight.angleTo(spot, this.fight.targetSpot()));
            this.boss.startAction(HerculesAction.BIG_ERUPT, this.time(BIG - 2));
        });
    }

    private double awayFromFoes(Vec3 spot) {
        double best = this.fight.facing() + 2.2D;
        double farthest = -1.0D;
        for (int i = 0; i < 12; i++) {
            double angle = this.fight.facing() + 2.2D + i * Math.PI / 6.0D;
            Vec3 rim = HerculesFight.off(spot, angle, LEDGE_OUT + 1.5D, 0.0D);
            if (!this.fight.floor().open(rim.x, rim.z)) {
                continue;
            }
            double nearest = 20.0D;
            for (LivingEntity foe : this.fight.foes()) {
                nearest = Math.min(nearest, HerculesFight.flatDistance(foe.position(), rim));
            }
            if (nearest > farthest) {
                farthest = nearest;
                best = angle;
            }
        }
        return best;
    }
}
