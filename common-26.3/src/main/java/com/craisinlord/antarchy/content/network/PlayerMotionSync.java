package com.craisinlord.antarchy.content.network;

import net.minecraft.server.level.ServerPlayer;

final class PlayerMotionSync {
    private PlayerMotionSync() {
    }

    static void mark(ServerPlayer player) {
        player.syncVelocity = true;
    }
}
