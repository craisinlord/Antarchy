package com.craisinlord.antarchy.content.entity.toreterror;

import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class CounterShotAttack extends CannonAttack {
    private static final int FIRST_FIRE = 20;
    private static final List<Shot> SHOTS = List.of(new Shot(FIRST_FIRE, 17, SINGLE, Aim.AHEAD), new Shot(40, 16, SINGLE, Aim.BOTH));

    private final LivingEntity shooter;

    CounterShotAttack(ToreterrorFight fight, LivingEntity shooter) {
        super(fight, SHOTS);
        this.shooter = shooter;
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.COUNTER;
    }

    @Override
    boolean prepare() {
        double angle = ToreterrorFight.angleTo(this.ground(), this.shooter.position());
        return this.fight.staysFair(this.lane(angle, this.fight.now() + FIRST_FIRE));
    }

    @Override
    boolean breaksOffAt(int tick) {
        return false;
    }

    @Override
    protected LivingEntity aim() {
        return this.boss.canTargetEntity(this.shooter) ? this.shooter : super.aim();
    }

    @Override
    protected Vec3 lookSpot() {
        return this.boss.canTargetEntity(this.shooter) ? this.shooter.position() : super.lookSpot();
    }
}
