package com.craisinlord.antarchy.content.client.renderer;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

final class OpeningGlow {
    static final RenderType TYPE = RenderTypes.eyes(Identifier.withDefaultNamespace("textures/misc/white.png"));
    private static final double PULSE_SPEED = 0.4D;
    private static final int PULSE_STEPS = 4;
    private static final float DIMMEST = 0.16F;
    private static final float PULSE = 0.44F;
    private static final float GOLD_GREEN = 0.74F;
    private static final float GOLD_BLUE = 0.22F;

    private OpeningGlow() {
    }

    static int gold(double tick) {
        double beat = Math.floor((0.5D + 0.5D * Math.sin(tick * PULSE_SPEED)) * PULSE_STEPS) / PULSE_STEPS;
        float strength = DIMMEST + PULSE * (float) beat;
        return ARGB.color(255, channel(strength), channel(strength * GOLD_GREEN), channel(strength * GOLD_BLUE));
    }

    private static int channel(float value) {
        return Math.clamp((int) (value * 255.0F), 0, 255);
    }
}
