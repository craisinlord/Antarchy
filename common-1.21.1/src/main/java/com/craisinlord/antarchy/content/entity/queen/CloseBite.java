package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class CloseBite extends QueenHeadAttack {
    private static final double REACH = 6.5D;
    private static final double JAW_RADIUS = 2.6D;
    private static final double REAR_BACK_PACE = 0.6D;

    CloseBite(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    @Nullable
    QueenHead.Law law() {
        return null;
    }

    @Override
    protected double pace() {
        return REAR_BACK_PACE;
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean fits() {
        return super.fits() && this.ground(this.mouth(this.head)).distanceTo(this.target.position()) < REACH;
    }

    @Override
    protected void script() {
        this.bite(0.0D);
        this.at(QueenMove.SNAP, () -> {
            Vec3 jaw = this.mouth(this.head);
            this.strike(this.circle(jaw, JAW_RADIUS, QueenMove.SNAP, QueenMove.SNAP, 0.1D), QueenHit.BITE, null);
            this.sound(AntarchySoundEvents.QUEEN_BITE.get(), jaw, 3.0F, 0.9F + this.fight.random().nextFloat() * 0.2F);
        });
        this.until(QueenMove.BITE.length());
    }
}
