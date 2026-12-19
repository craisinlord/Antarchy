package com.craisinlord.antarchy.content.util;

import com.craisinlord.antarchy.content.entity.swarm.AntSwarms;
import com.craisinlord.antarchy.content.item.WormHookTetherManager;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerDeparture {
    private PlayerDeparture() {
    }

    public static void beforeSave(ServerPlayer player) {
        AntSwarms.disband(player);
        WormHookTetherManager.release(player);
    }
}
