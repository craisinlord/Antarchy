package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class TornOpener extends QueenBodyAttack {
    private static final int TEARS = 6;
    private static final double RING = 22.0D;
    private static final double RISE = 2.0D;
    private static final double FIRST_TEAR = 0.9D;
    private static final double BETWEEN = 0.22D;
    private static final int RING_LIFE = 20 * 60 * 5;

    TornOpener(QueenFight fight, @Nullable LivingEntity target) {
        super(fight, target);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean fits() {
        return true;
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
        this.boss.stopPath();
        this.play(QueenTrack.BODY, QueenMove.ROAR, 0.0D);
        this.sound(AntarchySoundEvents.QUEEN_ROAR.get(), this.boss.position(), 5.0F, 0.8F);
        this.fight.effects().shake(0.7F, 30);
        Vec3 center = this.boss.position();
        double base = this.fight.random().nextDouble() * Math.PI * 2.0D;
        for (int i = 0; i < TEARS; i++) {
            double angle = base + Math.PI * 2.0D * i / TEARS;
            this.at(FIRST_TEAR + BETWEEN * i, () -> this.rip(center, angle));
        }
        this.until(QueenMove.ROAR.length());
    }

    private void rip(Vec3 center, double angle) {
        Vec3 spot = center.add(QueenFight.heading(angle).scale(RING));
        if (!this.fight.onFloor(spot)) {
            return;
        }
        Vec3 at = this.ground(spot).add(0.0D, RISE * this.up(), 0.0D);
        this.fight.addToRing(QueenTearEntity.open(this.fight.level(), at, angle + Math.PI, QueenTearEntity.Size.NORMAL, RING_LIFE));
    }
}
