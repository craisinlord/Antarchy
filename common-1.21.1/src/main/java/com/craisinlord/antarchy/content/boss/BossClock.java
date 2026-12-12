package com.craisinlord.antarchy.content.boss;

import net.minecraft.world.level.Level;

public final class BossClock {
    private static long clientTime;

    private BossClock() {
    }

    public static long now(Level level) {
        return level.isClientSide ? clientTime : level.getGameTime();
    }

    public static double renderTime(float partialTick) {
        return clientTime - 1L + partialTick;
    }

    public static void tickClient(Level level, boolean paused) {
        if (paused || !level.tickRateManager().runsNormally()) {
            return;
        }
        long expected = level.getGameTime() + 1L;
        clientTime++;
        if (Math.abs(clientTime - expected) > 1L) {
            clientTime = expected;
        }
    }
}
