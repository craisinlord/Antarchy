package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.network.ActivateRoyalBoundaryPayload;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import net.minecraft.client.Minecraft;

public final class RoyalBoundaryClientHandler {
    private RoyalBoundaryClientHandler() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        while (AntarchyClientKeys.consumeRoyalBoundary()) {
            AntarchyNetwork.sendToServer(new ActivateRoyalBoundaryPayload());
        }
    }
}
