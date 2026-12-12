package com.craisinlord.antarchy.content.boss.ground;

import java.util.List;

public final class EscapePlanner {
    private static final int REACTION_TICKS = 11;
    private static final int STEP_TICKS = 2;
    private static final double CELL = 0.5D;
    private static final int HALF = 32;
    private static final int SIZE = HALF * 2 + 1;
    private static final double SHELL_WINDOW = 3.9D;

    private EscapePlanner() {
    }

    public static boolean staysFair(FightFloor floor, List<GroundMark> before, List<GroundMark> after, double x, double z, long now) {
        return staysFair(floor, before, after, x, z, now, REACTION_TICKS);
    }

    public static boolean staysFair(FightFloor floor, List<GroundMark> before, List<GroundMark> after, double x, double z, long now, int reaction) {
        return !floor.open(x, z) || canEscape(floor, after, x, z, now, reaction) || !canEscape(floor, before, x, z, now, reaction);
    }

    public static boolean canEscape(FightFloor floor, List<GroundMark> marks, double x, double z, long now) {
        return canEscape(floor, marks, x, z, now, REACTION_TICKS);
    }

    public static boolean canEscape(FightFloor floor, List<GroundMark> marks, double x, double z, long now, int reaction) {
        long end = now;
        for (GroundMark mark : marks) {
            if (counts(mark)) {
                end = Math.max(end, mark.strike() + mark.hold());
            }
        }
        for (long time = now; time <= now + reaction; time++) {
            if (hot(marks, x, z, time, 0)) {
                return false;
            }
        }
        boolean[] reachable = new boolean[SIZE * SIZE];
        reachable[HALF * SIZE + HALF] = true;
        int step = 0;
        for (long time = now + reaction + STEP_TICKS; time <= end + STEP_TICKS; time += STEP_TICKS) {
            boolean diagonal = step % 5 == 1 || step % 5 == 3;
            boolean[] next = new boolean[SIZE * SIZE];
            boolean any = false;
            for (int i = 1; i < SIZE - 1; i++) {
                for (int j = 1; j < SIZE - 1; j++) {
                    if (!touches(reachable, i, j, diagonal)) {
                        continue;
                    }
                    double px = x + (i - HALF) * CELL;
                    double pz = z + (j - HALF) * CELL;
                    if (floor.open(px, pz) && !hot(marks, px, pz, time, STEP_TICKS)) {
                        next[i * SIZE + j] = true;
                        any = true;
                    }
                }
            }
            if (!any) {
                return false;
            }
            reachable = next;
            step++;
        }
        return true;
    }

    private static boolean touches(boolean[] cells, int i, int j, boolean diagonal) {
        int at = i * SIZE + j;
        if (cells[at] || cells[at - 1] || cells[at + 1] || cells[at - SIZE] || cells[at + SIZE]) {
            return true;
        }
        return diagonal && (cells[at - SIZE - 1] || cells[at - SIZE + 1] || cells[at + SIZE - 1] || cells[at + SIZE + 1]);
    }

    private static boolean counts(GroundMark mark) {
        return mark.dangerous() && mark.shape() != GroundMark.Shape.RING;
    }

    private static boolean hot(List<GroundMark> marks, double x, double z, long time, int span) {
        for (GroundMark mark : marks) {
            if (!counts(mark) || time < mark.strike() || time - span > mark.strike() + mark.hold()) {
                continue;
            }
            if (mark.containsAt(x, z, GroundMark.PLAYER_PADDING, time)
                    && (mark.speed() <= 0.0F || mark.shape() == GroundMark.Shape.WEDGE || mark.sweeps(x, z, 0.0D, SHELL_WINDOW + mark.speed() * span * 0.5D, time))) {
                return true;
            }
        }
        return false;
    }
}
