package com.craisinlord.antarchy.content.item;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class GravityGunHolds {
    private static final String HELD_TAG = "antarchy.gravity_gun_held";
    private static final long LET_GO_TICKS = 5L;
    // ids can repeat across dimensions on 26.3 and up
    private static final Map<Entity, Long> HELD = new IdentityHashMap<>();

    private GravityGunHolds() {
    }

    public static void hold(Entity entity) {
        if (!entity.isNoGravity()) {
            entity.setNoGravity(true);
            entity.addTag(HELD_TAG);
        }
        HELD.put(entity, entity.level().getGameTime());
    }

    public static void release(Entity entity) {
        HELD.remove(entity);
        entity.removeTag(HELD_TAG);
        entity.setNoGravity(false);
    }

    public static void tick(ServerLevel level) {
        if (HELD.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<Entity, Long>> holds = HELD.entrySet().iterator();
        while (holds.hasNext()) {
            Map.Entry<Entity, Long> hold = holds.next();
            Entity entity = hold.getKey();
            if (entity.isRemoved() || entity.level().getServer() != level.getServer()) {
                holds.remove();
            } else if (entity.level() == level && Math.abs(level.getGameTime() - hold.getValue()) > LET_GO_TICKS) {
                holds.remove();
                restore(entity);
            }
        }
    }

    // for mobs that got saved or changed dimension while held
    public static void restore(Entity entity) {
        if (entity.removeTag(HELD_TAG)) {
            entity.setNoGravity(false);
        }
    }
}
