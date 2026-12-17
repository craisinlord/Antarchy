package com.craisinlord.antarchy.content.enchantment;

import net.minecraft.world.entity.Mob;
import virtuoel.pehkui.api.ScaleTypes;

final class HatchlingGrowth {
    private static final float NEWBORN = 0.35F;
    private static final int GROW_TICKS = 20;

    private HatchlingGrowth() {
    }

    static void begin(Mob hatchling) {
        ScaleTypes.BASE.getScaleData(hatchling).setScale(NEWBORN);
    }

    static void tick(Mob hatchling, int age) {
        if (age == 1) {
            var scale = ScaleTypes.BASE.getScaleData(hatchling);
            scale.setScaleTickDelay(GROW_TICKS);
            scale.setTargetScale(1.0F);
        }
    }
}
