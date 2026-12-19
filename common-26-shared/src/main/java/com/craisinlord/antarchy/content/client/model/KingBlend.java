package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.king.KingMove;
import com.craisinlord.antarchy.content.entity.king.KingTrack;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;

final class KingBlend extends PoseBlend<KingEntity> {
    private static final double INTO_MOVE_TICKS = 4.0D;
    private static final double RISE_TICKS = 14.0D;

    private final long[] playing = new long[KingTrack.ALL.length];
    private boolean flying;
    private boolean striding;
    private boolean fallen;

    @Override
    protected double changed(KingEntity king, double now) {
        double ticks = 0.0D;
        boolean down = false;
        for (KingTrack track : KingTrack.ALL) {
            KingMove move = king.move(track);
            boolean plays = move.playing(king.moveTime(track, now));
            long key = plays ? king.moveStart(track) * KingMove.COUNT + move.ordinal() : -1L;
            down |= plays && move.floors();
            if (key != this.playing[track.ordinal()]) {
                this.playing[track.ordinal()] = key;
                ticks = Math.max(ticks, plays && move != KingMove.GUST ? INTO_MOVE_TICKS : SETTLE_TICKS);
            }
        }
        if (this.flying != king.isFlying() || this.striding != king.isStriding()) {
            this.flying = king.isFlying();
            this.striding = king.isStriding();
            ticks = Math.max(ticks, SETTLE_TICKS);
        }
        if (this.fallen && !down) {
            ticks = RISE_TICKS;
        }
        this.fallen = down;
        return ticks;
    }
}
