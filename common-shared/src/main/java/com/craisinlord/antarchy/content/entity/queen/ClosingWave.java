package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class ClosingWave extends QueenBodyAttack {
    private static final double ROARS = 0.6D;
    private static final double STARTS = 1.5D;
    private static final double ENDS = 2.6D;
    private static final double CROSSES = 3.8D;

    ClosingWave(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean jumps() {
        return true;
    }

    @Override
    double settles() {
        return STARTS + CROSSES;
    }

    @Override
    boolean fits() {
        return super.fits() && this.fight.cage() != null;
    }

    @Override
    protected void script() {
        QueenCageLayout cage = this.fight.cage();
        Vec3 middle = new Vec3(cage.centerX() + 0.5D, this.fight.up(), cage.centerZ() + 0.5D);
        this.fight.plates().freeFeet();
        this.play(QueenTrack.BODY, QueenMove.ROAR, 0.0D);
        this.at(ROARS, () -> {
            this.roar(this.boss.position(), 4.0F, 0.7F);
            this.fight.effects().shake(1.0F, 20);
        });
        this.at(STARTS, () -> {
            this.fight.closingWave(middle, QueenWaves.SPEED * this.speed() / QueenFight.TICKS);
            for (int i = 0; i < QueenCageLayout.SIDES; i++) {
                double angle = Math.PI * 2.0D * (i + 0.5D) / QueenCageLayout.SIDES;
                this.fight.effects().dust(middle.add(QueenFight.heading(angle).scale(QueenWaves.WALL - 5.0D)), 1.0F);
            }
        });
        this.until(ENDS);
    }
}
