package com.craisinlord.antarchy.content.entity.queen;

import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

abstract class QueenHeadAttack extends QueenAttack {
    protected final QueenHead head;
    protected final QueenTrack track;

    QueenHeadAttack(QueenFight fight, @Nullable LivingEntity target, QueenHead head) {
        super(fight, target);
        this.head = head;
        this.track = QueenTrack.of(head);
    }

    @Override
    Set<QueenTrack> tracks() {
        return tracks(this.track);
    }

    @Override
    @Nullable
    QueenHead.Law law() {
        return this.head.law();
    }

    @Override
    boolean fits() {
        return super.fits() && !this.boss.broken(this.head);
    }

    @Override
    protected void stop() {
        this.boss.endMove(this.track);
    }

    protected final void bite(double from) {
        this.play(this.track, QueenMove.BITE, from);
    }

    protected final void shoot(double from) {
        this.play(this.track, QueenMove.SHOOT, from);
    }

    protected final void move(QueenMove move, double from) {
        this.play(this.track, move, from);
    }
}
