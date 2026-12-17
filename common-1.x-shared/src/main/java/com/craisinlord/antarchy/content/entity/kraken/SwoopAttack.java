package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class SwoopAttack extends KrakenAttack {
    private static final double OUT = 18.0D;
    private static final double SPEED = 18.0D;
    private static final double SHORTEST = 0.8D;
    private static final double LONGEST = 2.2D;
    private static final double FURTHEST = 80.0D;

    private final LivingEntity victim;
    private final ArmLashAttack lash;
    private final Vec3 hover;

    SwoopAttack(KrakenFight fight, LivingEntity victim) {
        super(fight);
        this.victim = victim;
        this.lash = new ArmLashAttack(fight, victim);
        this.hover = this.hover();
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.NONE;
    }

    @Override
    boolean fits() {
        return KrakenArms.ready() && this.fight.canHit(this.victim) && this.boss.base().distanceTo(this.hover) <= FURTHEST;
    }

    private Vec3 hover() {
        Vec3 me = this.victim.position();
        Vec3 center = this.fight.sky().center();
        Vec3 out = KrakenFight.flat(center == null ? this.boss.base().subtract(me) : me.subtract(center));
        if (out.lengthSqr() < 1.0E-4D) {
            out = KrakenFight.flat(this.boss.base().subtract(me));
        }
        out = out.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : out.normalize();
        Vec3 spot = me.add(out.scale(OUT));
        return new Vec3(spot.x, me.y + KrakenSite.SEA_FEET, spot.z);
    }

    @Override
    protected void script() {
        Vec3 from = this.boss.base();
        double seconds = Mth.clamp(from.distanceTo(this.hover) / SPEED, SHORTEST, LONGEST);
        this.boss.followPath(this.pathNow().to(this.ticksBetween(0.0D, seconds), this.hover, MotionPath.Ease.SMOOTH).build());
        this.track(this.victim);
        this.sound(AntarchySoundEvents.KRAKEN_FLYING_LOOP.get(), 2.0F, 1.0F);
        this.at(seconds, () -> this.fight.replace(this.lash));
        this.until(seconds + 0.1D);
    }
}
