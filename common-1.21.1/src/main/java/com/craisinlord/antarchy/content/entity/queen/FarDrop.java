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
    private final int plate;
    private final boolean breaks;

    FarDrop(QueenFight fight, LivingEntity target) {
        super(fight, target);
        this.plate = fight.plateUnder(target);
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
        return HITS + 2.0D;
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
        this.crown(this.plate, HITS);
        this.shake(this.plate, HITS);
        this.glide(0.0D, ARRIVES, this.under(middle, 3.0D), MotionPath.Ease.SMOOTH);
        this.at(ARRIVES, () -> this.glide(ARRIVES, SINKS, this.under(middle, DEPTH), MotionPath.Ease.SMOOTH));
        this.at(SINKS, () -> this.glide(SINKS, HITS, stand, MotionPath.Ease.IN));
        this.touchDown(HITS);
        this.strike(this.circle(middle, RADIUS, 0.0D, HITS, 0.1D), QueenHit.RAM, () -> {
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
            this.at(HITS + 0.3D, () -> this.shut(this.plate, 0.3D));
        }
        this.until(HITS + this.real(PLANTED));
    }
}
