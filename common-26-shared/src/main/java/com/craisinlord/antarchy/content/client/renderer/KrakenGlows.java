package com.craisinlord.antarchy.content.client.renderer;

import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

final class KrakenGlows {
    static final Identifier PLAIN = Identifier.withDefaultNamespace("textures/block/lightning_rod_on.png");
    private static final double PULSE_SPEED = 0.4D;
    private static final double DANGER_SPEED = 0.7D;
    private static final int PULSE_STEPS = 4;
    private static final float DIMMEST = 0.16F;
    private static final float PULSE = 0.44F;
    private static final float GOLD_GREEN = 0.74F;
    private static final float GOLD_BLUE = 0.22F;
    private static final float PINK_GREEN = 0.32F;
    private static final float PINK_BLUE = 0.62F;

    private KrakenGlows() {
    }

    static int gold(double tick) {
        float strength = strength(tick, PULSE_SPEED);
        return ARGB.color(255, channel(strength), channel(strength * GOLD_GREEN), channel(strength * GOLD_BLUE));
    }

    static int pink(double tick) {
        float strength = strength(tick, DANGER_SPEED);
        return ARGB.color(255, channel(strength), channel(strength * PINK_GREEN), channel(strength * PINK_BLUE));
    }

    private static float strength(double tick, double speed) {
        double beat = Math.floor((0.5D + 0.5D * Math.sin(tick * speed)) * PULSE_STEPS) / PULSE_STEPS;
        return DIMMEST + PULSE * (float) beat;
    }

    private static int channel(float value) {
        return Math.clamp((int) (value * 255.0F), 0, 255);
    }
}
