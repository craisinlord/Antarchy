package com.craisinlord.antarchy.content.entity;

import net.minecraft.world.entity.player.Player;

public final class ReverieInversionSync {
    private ReverieInversionSync() {
    }

    public static void notifyNearby(Player player) {
        for (ReverieEntity reverie : player.level().getEntitiesOfClass(
                ReverieEntity.class,
                player.getBoundingBox().inflate(48.0D)
        )) {
            reverie.syncFocusInversionState();
        }
    }
}
