package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

final class PlateFlip extends QueenHeadAttack {
    private static final double TURNS = 2.6D;
    private static final double HEAVY_TURNS = 3.9D;

    PlateFlip(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean dangerous() {
        return false;
    }

    @Override
    boolean fits() {
        QueenCagePlates plates = this.fight.plates();
        int plate = super.fits() ? this.fight.plateUnder(this.target) : -1;
        return plates != null && plates.free(plate) && plate != this.fight.herPlate();
    }

    @Override
    protected void script() {
        QueenCagePlates plates = this.fight.plates();
        int plate = this.fight.plateUnder(this.target);
        this.move(QueenMove.WRING, 0.0D);
        plates.warnTurn(plate, this.tick(plates.has(plate, QueenCagePlates.Rune.HEAVY) ? HEAVY_TURNS : TURNS));
        this.until(QueenMove.WRING.length());
    }
}
