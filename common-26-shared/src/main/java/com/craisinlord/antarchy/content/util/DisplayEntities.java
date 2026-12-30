package com.craisinlord.antarchy.content.util;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class DisplayEntities {
    private static final AtomicInteger NEXT_ID = new AtomicInteger(Integer.MAX_VALUE);

    private DisplayEntities() {
    }

    @Nullable
    public static <T extends Entity> T withId(@Nullable T entity) {
        if (entity != null) {
            entity.setId(NEXT_ID.getAndDecrement());
        }
        return entity;
    }
}
