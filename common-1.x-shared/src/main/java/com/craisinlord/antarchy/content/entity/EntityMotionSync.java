package com.craisinlord.antarchy.content.entity;

import net.minecraft.world.entity.Entity;

public final class EntityMotionSync {
    private EntityMotionSync() {
    }

    public static void mark(Entity entity) {
        entity.hurtMarked = true;
    }
}
