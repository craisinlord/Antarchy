package com.craisinlord.antarchy.content.entity.mole;

public final class MoleRoll {
    public static final double WIND_UP_TICKS = 15.298D;
    private static final double FIRST_TURN = 9.18D;
    private static final double TWO_TURNS = 17.338D;
    private static final double SPEED = 1.15D;
    private static final double CLIP_END = 49.9D;
    private static final double NOT_BRAKING = -1.0D;

    private double brakeStart = NOT_BRAKING;

    public static int ticksToFinishTurn(int rolledTicks) {
        return (int) Math.ceil(toTurnEnd(rolledTicks * SPEED) / SPEED);
    }

    public static int tailTicks() {
        return (int) Math.ceil((CLIP_END - WIND_UP_TICKS - TWO_TURNS) / SPEED);
    }

    private static double toTurnEnd(double rolled) {
        double phase = rolled % TWO_TURNS;
        return (phase < FIRST_TURN ? FIRST_TURN : TWO_TURNS) - phase;
    }

    public void reset() {
        this.brakeStart = NOT_BRAKING;
    }

    public double clipTick(double played, double windUp, boolean braking) {
        if (played < windUp) {
            return played * WIND_UP_TICKS / windUp;
        }
        double rolled = (played - windUp) * SPEED;
        if (!braking) {
            this.brakeStart = NOT_BRAKING;
            return WIND_UP_TICKS + rolled % TWO_TURNS;
        }
        if (this.brakeStart < 0.0D) {
            this.brakeStart = rolled;
        }
        double since = rolled - this.brakeStart;
        double left = toTurnEnd(this.brakeStart);
        if (since < left) {
            return WIND_UP_TICKS + this.brakeStart % TWO_TURNS + since;
        }
        return Math.min(CLIP_END, WIND_UP_TICKS + TWO_TURNS + since - left);
    }
}
