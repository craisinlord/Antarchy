package com.craisinlord.antarchy.content.rules;

import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import net.minecraft.world.entity.Entity;

public final class TamedBossRules {
    private TamedBossRules() {
    }

    public static boolean isPet(Entity entity) {
        return entity instanceof HerculesBeetleEntity beetle && beetle.isTame();
    }
}
