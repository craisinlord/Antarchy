package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.Set;
import net.minecraft.sounds.SoundEvents;

final class KnockedFlat extends QueenAttack {
    private static final double DOWN = 5.0D;

    KnockedFlat(QueenFight fight) {
        super(fight, fight.target());
    }

    @Override
    Set<QueenTrack> tracks() {
        return tracks(QueenTrack.ALL);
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
    protected double pace() {
        return 1.0D;
    }

    @Override
    protected void script() {
        this.boss.stopPath();
        this.play(QueenTrack.BODY, QueenMove.FALL, 0.0D);
        this.boss.open(QueenOpening.BODY, this.tick(DOWN));
        this.at(QueenMove.FALL.length() * 0.8D, () -> {
            this.fight.effects().crash(this.boss.position(), 10.0D);
            this.fight.effects().shake(1.0F, 16);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), this.boss.position(), 3.0F, 0.5F);
        });
        this.at(DOWN, () -> {
            this.play(QueenTrack.BODY, QueenMove.ROAR, DOWN);
            this.sound(AntarchySoundEvents.QUEEN_ROAR.get(), this.boss.position(), 4.0F, 0.8F);
        });
        this.until(DOWN + QueenMove.ROAR.length());
    }

    @Override
    protected void stop() {
        this.boss.endMove(QueenTrack.BODY);
        this.boss.open(QueenOpening.NONE, 0L);
    }
}
