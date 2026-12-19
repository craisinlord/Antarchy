package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

final class PlateFlip extends QueenHeadAttack {
    private static final double TURNS = 2.6D;
    private static final double HEAVY_TURNS = 3.9D;
    private static final double NEXT_TILE = 0.4D;
    private static final double BESIDE = QueenCageLayout.PITCH + 1.0D;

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
        double turns = TURNS;
        for (int beside : this.escapes(plates, plate)) {
            turns += NEXT_TILE;
            plates.warnTurn(beside, this.tick(plates.has(beside, QueenCagePlates.Rune.HEAVY) ? HEAVY_TURNS + NEXT_TILE : turns));
        }
        this.until(QueenMove.WRING.length());
    }

    private List<Integer> escapes(QueenCagePlates plates, int plate) {
        boolean apart = this.fight.upOf(this.target) != this.fight.up();
        int extra = apart ? this.fight.chooser().dodging() - 1 : 0;
        if (extra <= 0) {
            return List.of();
        }
        return IntStream.range(0, QueenCagePlates.COUNT)
                .filter(other -> other != plate && other != this.fight.herPlate() && plates.free(other)
                        && plates.middle(other).subtract(plates.middle(plate)).horizontalDistance() < BESIDE)
                .boxed()
                .sorted(Comparator.comparingDouble(other -> plates.middle(other).subtract(this.target.position()).horizontalDistanceSqr()))
                .limit(extra)
                .toList();
    }
}
