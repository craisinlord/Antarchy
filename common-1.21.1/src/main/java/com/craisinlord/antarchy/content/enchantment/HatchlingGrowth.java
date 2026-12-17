package com.craisinlord.antarchy.content.enchantment;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

final class HatchlingGrowth {
    private static final float NEWBORN = 0.35F;
    private static final int GROW_TICKS = 20;

    private HatchlingGrowth() {
    }

    static void begin(Mob hatchling) {
        scale(hatchling, NEWBORN);
    }

    static void tick(Mob hatchling, int age) {
        if (age <= GROW_TICKS) {
            scale(hatchling, NEWBORN + (1.0F - NEWBORN) * age / GROW_TICKS);
        }
    }

    private static void scale(Mob hatchling, float scale) {
        var attribute = hatchling.getAttribute(Attributes.SCALE);
        if (attribute != null) {
            attribute.setBaseValue(scale);
        }
    }
}
