package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class TearOpening extends QueenPlateAttack {
    private static final double OPENS = 1.4D;
    private static final double RECOVERY = 3.8D;
    private static final double LASTS = 12.0D;

    TearOpening(QueenFight fight, LivingEntity target) {
        super(fight, target);
    }

    @Override
    protected double pace() {
        return 1.0D;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    boolean dangerous() {
        return false;
    }

    @Override
    protected void script() {
        this.play(QueenTrack.BODY, QueenMove.ROAR, 0.0D);
        this.roar(this.boss.position(), 4.0F, 0.9F);
        this.at(OPENS, this::openTears);
        this.until(RECOVERY);
    }

    private void openTears() {
        if (this.boss.broken(QueenHead.LEFT)) {
            return;
        }
        int nearPlate = -1;
        int farPlate = -1;
        double nearDistance = Double.MAX_VALUE;
        double farDistance = Double.MAX_VALUE;
        for (int plate = 0; plate < QueenCagePlates.COUNT; plate++) {
            if (!this.plates.free(plate) || plate == this.fight.herPlate()) {
                continue;
            }
            double distance = this.plates.middle(plate).subtract(this.target.position()).horizontalDistanceSqr();
            if (distance < nearDistance) {
                farPlate = nearPlate;
                farDistance = nearDistance;
                nearPlate = plate;
                nearDistance = distance;
            } else if (distance < farDistance) {
                farPlate = plate;
                farDistance = distance;
            }
        }
        if (farPlate < 0) {
            return;
        }
        Vec3 near = this.plates.middle(nearPlate).add(0.0D, 2.8D * this.up(), 0.0D);
        Vec3 far = this.plates.middle(farPlate).add(0.0D, 2.8D * this.up(), 0.0D);
        int life = this.span(LASTS);
        QueenTearEntity entrance = QueenTearEntity.open(this.fight.level(), near, QueenFight.angleTo(near, far), QueenTearEntity.Size.NORMAL, life);
        QueenTearEntity exit = QueenTearEntity.open(this.fight.level(), far, QueenFight.angleTo(far, near), QueenTearEntity.Size.NORMAL, life);
        this.fight.openDoors(nearPlate, farPlate, entrance, exit);
        this.plates.show(nearPlate, QueenCagePlates.Rune.TEAR, this.fight.now(), this.fight.now() + life);
        this.plates.show(farPlate, QueenCagePlates.Rune.TEAR, this.fight.now(), this.fight.now() + life);
        this.sound(AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get(), near, 3.0F, 0.9F);
        this.sound(AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get(), far, 3.0F, 0.9F);
    }
}
