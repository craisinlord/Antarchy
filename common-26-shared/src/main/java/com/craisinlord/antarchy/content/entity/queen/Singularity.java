package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.RoyalBlackHoleEntity;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Singularity extends QueenHeadAttack {
    private static final double RELEASED = 1.0D;
    private static final double FOLLOWS = 1.0D;
    private static final double SETTLES = 2.6D;
    private static final double BURST = 8.0D;
    private static final int BURST_TICKS = 3;

    Singularity(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return RELEASED;
    }

    @Override
    double settles() {
        return SETTLES;
    }

    @Override
    boolean fits() {
        return super.fits() && !this.fight.holding();
    }

    @Override
    protected void script() {
        this.move(QueenMove.WRING, RELEASED - QueenMove.WRING_FIRE);
        for (QueenHead side : QueenHead.values()) {
            QueenTrack track = QueenTrack.of(side);
            if (side != this.head && !this.boss.broken(side) && !this.boss.move(track).playing(this.boss.moveTime(track, this.fight.now()))) {
                this.play(track, QueenMove.WRING, RELEASED - QueenMove.WRING_FIRE);
            }
        }
        this.at(RELEASED, this::cast);
        this.until(RELEASED + FOLLOWS);
    }

    private void cast() {
        Vec3 mouth = this.mouth(this.head);
        Vec3 spot = this.spot();
        QueenFight fight = this.fight;
        double side = this.up();
        this.fight.hold(RoyalBlackHoleEntity.cast(fight.level(), mouth, spot, this.boss.getUUID(), fight.cage() != null, side < 0.0D,
                () -> collapse(fight, spot, side)));
        this.sound(AntarchySoundEvents.QUEEN_BLACK_HOLE_SHOOT.get(), mouth, 4.0F, 1.0F);
    }

    private Vec3 spot() {
        Vec3 aim = this.aim();
        QueenCagePlates plates = this.fight.plates();
        int plate = plates == null ? -1 : plates.cage().plateNear(aim.x, aim.z);
        return plate >= 0 && plates.free(plate) && plate != this.fight.herPlate() ? this.ground(plates.middle(plate)) : aim;
    }

    private static void collapse(QueenFight fight, Vec3 spot, double side) {
        if (fight.cage() == null) {
            return;
        }
        long now = fight.now();
        long bursts = now + RoyalBlackHoleEntity.castCollapseTicks();
        GroundMark mark = new GroundMark(GroundMark.Shape.CIRCLE, spot.x, spot.y, spot.z, (float) BURST, 0.0F, 0.0F, now, bursts, BURST_TICKS, 0.0F, -1);
        fight.strike(new QueenStrike(mark, side, QueenHit.BURST, () -> {
            fight.effects().burst(spot, BURST);
            fight.effects().shake(0.8F, 12);
            fight.effects().sound(SoundEvents.GENERIC_EXPLODE.value(), spot, 4.0F, 0.6F);
        }).tall());
    }
}
