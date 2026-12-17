package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.queen.QueenMove;
import com.craisinlord.antarchy.content.entity.queen.QueenTrack;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;

final class QueenBlend extends PoseBlend<QueenEntity> {
    private static final double INTO_MOVE_TICKS = 4.0D;
    private static final double RISE_TICKS = 14.0D;

    private final long[] playing = new long[QueenTrack.ALL.length];
    private boolean flying;
    private boolean striding;
    private boolean fallen;

    @Override
    protected double changed(QueenEntity queen, double now) {
        double ticks = 0.0D;
        boolean down = false;
        for (QueenTrack track : QueenTrack.ALL) {
            QueenMove move = queen.move(track);
            boolean plays = move.playing(queen.moveTime(track, now));
            long key = plays ? queen.moveStart(track) * QueenMove.COUNT + move.ordinal() : -1L;
            down |= plays && (move == QueenMove.FALL || move == QueenMove.DEFEAT);
            if (key != this.playing[track.ordinal()]) {
                this.playing[track.ordinal()] = key;
                ticks = Math.max(ticks, plays && move != QueenMove.GUST ? INTO_MOVE_TICKS : SETTLE_TICKS);
            }
        }
        if (this.flying != queen.isFlying() || this.striding != queen.isStriding()) {
            this.flying = queen.isFlying();
            this.striding = queen.isStriding();
            ticks = Math.max(ticks, SETTLE_TICKS);
        }
        if (this.fallen && !down) {
            ticks = RISE_TICKS;
        }
        this.fallen = down;
        return ticks;
    }
}
