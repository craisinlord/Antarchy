package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;

final class WakeSequence extends ToreterrorAttack {
    private static final int STAND = 24;
    private static final int ROAR = 58;
    private static final int ROAR_END = 80;
    private static final int SHOT = 96;
    private static final int MARK = 110;
    private static final int LAND = 152;
    private static final double RADIUS = 2.6D;
    private static final float SCALE = 1.15F;
    private static final double MUZZLE_FORWARD = -1.6D;
    private static final double MUZZLE_UP = 4.9D;

    WakeSequence(ToreterrorFight fight) {
        super(fight);
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.WAKE;
    }

    @Override
    protected void step(int tick) {
        switch (tick) {
            case 1, 10 -> {
                this.boss.sound(AntarchySoundEvents.TORETERROR_SKID.get(), 1.6F, 0.6F);
                this.fight.effects().dust(this.ground(), 1.7D);
                this.boss.shake(0.12F, 12);
            }
            case STAND -> {
                this.boss.sound(AntarchySoundEvents.TORETERROR_JUMP_LAND.get(), 1.6F, 0.9F);
                this.fight.effects().burst(this.ground(), 1.8D);
                this.boss.shake(0.3F, 8);
            }
            case ROAR -> {
                this.boss.revealBossBar();
                this.boss.sound(AntarchySoundEvents.TORETERROR_HURT.get(), 3.0F, 0.5F);
                this.boss.shake(0.35F, ROAR_END - ROAR);
            }
            case SHOT -> BombDrop.fire(this.fight, this.muzzle(), SCALE);
            case MARK -> {
                Vec3 spot = this.fight.aimSpot();
                Vec3 open = this.fight.floor().nearestOpen(spot.x, spot.z);
                Vec3 target = open != null ? open : this.fight.floor().onGround(spot.x, spot.z);
                BombDrop.land(this.fight, GroundMark.circle(target, RADIUS, this.fight.now(), this.at(LAND)), SCALE);
            }
            default -> {
            }
        }
        if (between(tick, ROAR, ROAR_END)) {
            this.fight.effects().puff(this.muzzle(), 1.0D, 2);
        }
        if (tick >= STAND) {
            this.boss.turnTo(ToreterrorFight.angleTo(this.boss.position(), this.fight.lookSpot()), 6.0F);
        }
    }

    private Vec3 muzzle() {
        return this.boss.position().add(this.boss.facing().scale(MUZZLE_FORWARD)).add(0.0D, MUZZLE_UP, 0.0D);
    }
}
