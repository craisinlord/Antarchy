package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.anthology.boss.MotionPath;
import java.util.Set;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class FarDrop extends QueenPlateAttack {
    private static final double ARRIVES = 1.3D;
    private static final double SINKS = 2.1D;
    private static final double HITS = 2.4D;
    private static final double PLANTED = 2.6D;
    private static final double DEPTH = 7.0D;
    private static final double RADIUS = 6.5D;
    private static final float BUCK = 7.0F;
    private static final int BREAKING_STAGE = 3;
    private static final double SOONER = 0.07D;
    private final int plate;
    private final boolean breaks;
    private final double arrives;
    private final double sinks;
    private final double hits;

    FarDrop(QueenFight fight, LivingEntity target) {
        super(fight, target);
        this.plate = fight.plateUnder(target);
        double haste = 1.0D - SOONER * fight.chooser().dodging();
        this.arrives = ARRIVES * haste;
        this.sinks = SINKS * haste;
        this.hits = HITS * haste;
        this.breaks = this.boss.stage() >= BREAKING_STAGE && this.plates != null && this.plates.mayBreak(1) && fight.random().nextBoolean();
    }

    @Override
    Set<QueenTrack> tracks() {
        return tracks(QueenTrack.BODY);
    }

    @Override
    boolean jumps() {
        return true;
    }

    @Override
    double settles() {
        return this.hits + 2.0D;
    }

    @Override
    boolean fits() {
        return super.fits() && this.across() && this.plates.free(this.plate);
    }

    @Override
    protected void script() {
        Vec3 middle = this.plates.middle(this.plate);
        Vec3 stand = this.fight.ground(middle);
        this.boss.setFlying(true);
        this.plates.freeFeet();
        this.crown(this.plate, this.hits);
        this.shake(this.plate, this.hits);
        this.glide(0.0D, this.arrives, this.under(middle, 3.0D), MotionPath.Ease.SMOOTH);
        this.at(this.arrives, () -> this.glide(this.arrives, this.sinks, this.under(middle, DEPTH), MotionPath.Ease.SMOOTH));
        this.at(this.sinks, () -> this.glide(this.sinks, this.hits, stand, MotionPath.Ease.IN));
        this.touchDown(this.hits);
        this.strike(this.circle(middle, RADIUS, 0.0D, this.hits, 0.1D), QueenHit.RAM, () -> {
            if (this.breaks) {
                this.plates.breakPlate(this.plate);
            } else {
                this.lever(this.plate, true, BUCK, 0.1D);
            }
            this.fight.effects().crash(this.ground(middle), RADIUS);
            this.fight.wave(this.ground(middle), QueenWaves.REACH, QueenWaves.SPEED * this.speed() / QueenFight.TICKS);
            this.fight.effects().shake(1.1F, 12);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), middle, 4.0F, 0.6F);
        }).tall();
        if (!this.breaks) {
            this.at(this.hits + 0.3D, () -> this.shut(this.plate, 0.3D));
        }
        this.until(this.hits + this.real(PLANTED));
    }
}
