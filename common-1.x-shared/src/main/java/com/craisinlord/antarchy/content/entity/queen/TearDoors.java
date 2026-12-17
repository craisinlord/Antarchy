package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class TearDoors extends QueenHeadAttack {
    private static final double OPENS = 0.6D;
    private static final double LEAPS = 2.2D;
    private static final double LASTS = 10.0D;
    private static final double BESIDE = 4.0D;
    private static final double RISE = 1.8D;
    private static final double JAWS_TELL = 1.3D;
    private static final double JAWS_RADIUS = 3.0D;

    TearDoors(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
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
        return super.fits() && plates != null && plates.free(this.fight.plateUnder(this.target));
    }

    @Override
    protected void script() {
        QueenCagePlates plates = this.fight.plates();
        int plate = this.fight.plateUnder(this.target);
        Vec3 middle = plates.middle(plate);
        Vec3 away = QueenFight.flat(this.target.position(), middle);
        Vec3 spot = middle.add(away.scale(BESIDE));
        plates.show(plate, QueenCagePlates.Rune.TEAR, this.fight.now(), this.tick(LASTS));
        this.move(QueenMove.PORTAL, OPENS - QueenMove.PORTAL_CUT);
        this.at(OPENS, () -> {
            double facing = QueenFight.angleTo(spot, middle);
            int life = this.span(LASTS - OPENS);
            QueenTearEntity near = QueenTearEntity.open(this.fight.level(), new Vec3(spot.x, (1.0D + RISE) * this.up(), spot.z), facing, QueenTearEntity.Size.NORMAL, life);
            QueenTearEntity far = QueenTearEntity.open(this.fight.level(), new Vec3(spot.x, -(1.0D + RISE) * this.up(), spot.z), facing, QueenTearEntity.Size.NORMAL, life);
            this.fight.openDoors(plate, near, far);
            this.sound(AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get(), spot, 3.0F, 0.8F);
            near.glow(this.tick(LEAPS - 1.0D), this.tick(LEAPS));
            this.at(LEAPS, () -> {
                if (near.isRemoved() || near.shutting()) {
                    return;
                }
                if (this.fight.manticoreRoom() > 0) {
                    this.fight.leap(near.center(), QueenFight.flat(spot, middle), this.target);
                } else {
                    this.snap(middle, spot);
                }
            });
        });
        this.until(LEAPS + JAWS_TELL + 0.3D);
    }

    private void snap(Vec3 middle, Vec3 spot) {
        double hits = LEAPS + JAWS_TELL;
        GroundMark mark = this.circle(middle, JAWS_RADIUS, LEAPS, hits, 0.1D);
        if (!this.fair(mark)) {
            return;
        }
        this.prop(QueenJawsEntity.snap(this.fight.level(), this.ground(middle), QueenFight.angleTo(spot, middle), this.tick(hits)));
        this.strike(mark, QueenHit.JAWS, () -> this.sound(AntarchySoundEvents.QUEEN_BITE.get(), middle, 3.0F, 0.9F));
    }
}
