package com.craisinlord.antarchy.content.worldgen.thoraxis;

public final class QueenCageLeave {
    public static final int LEAVE_TICKS = 80;
    private static final int UNWIND = 2;
    private static final int GRACE_TICKS = 6;
    private int progress;
    private int previous;
    private int idle;

    public boolean tick(boolean pushing) {
        this.previous = this.progress;
        if (pushing) {
            this.idle = 0;
            this.progress = Math.min(LEAVE_TICKS, this.progress + 1);
        } else if (++this.idle > GRACE_TICKS) {
            this.progress = Math.max(0, this.progress - UNWIND);
        }
        return pushing && this.progress >= LEAVE_TICKS;
    }

    public void reset() {
        this.progress = 0;
        this.previous = 0;
        this.idle = 0;
    }

    public int ticks() {
        return this.progress;
    }

    public float progress(float partialTick) {
        return (this.previous + (this.progress - this.previous) * partialTick) / LEAVE_TICKS;
    }
}
