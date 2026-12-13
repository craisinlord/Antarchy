package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.entity.swarm.AntSwarms;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.CommandAntSwarmPayload;
import net.minecraft.client.Minecraft;

public final class AntSwarmClientHandler {
    private AntSwarmClientHandler() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        boolean pressed = false;
        while (AntarchyClientKeys.consumeAntCommand()) {
            pressed = true;
        }
        if (pressed && AntSwarms.piecesWorn(minecraft.player) > 0) {
            AntarchyNetwork.sendToServer(new CommandAntSwarmPayload());
        }
    }
}
