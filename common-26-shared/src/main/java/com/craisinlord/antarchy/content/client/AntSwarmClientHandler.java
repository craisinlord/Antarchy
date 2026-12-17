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
        boolean command = false;
        while (AntarchyClientKeys.consumeAntCommand()) {
            command = true;
        }
        boolean wave = false;
        while (AntarchyClientKeys.consumeAntWave()) {
            wave = true;
        }
        if (AntSwarms.piecesWorn(minecraft.player) <= 0) {
            return;
        }
        if (command) {
            AntarchyNetwork.sendToServer(new CommandAntSwarmPayload(false));
        }
        if (wave) {
            AntarchyNetwork.sendToServer(new CommandAntSwarmPayload(true));
        }
    }
}
