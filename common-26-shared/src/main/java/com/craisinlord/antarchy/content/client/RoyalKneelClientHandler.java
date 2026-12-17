package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.network.ActivateRoyalKneelPayload;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import net.minecraft.client.Minecraft;

public final class RoyalKneelClientHandler {
    private RoyalKneelClientHandler() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        while (AntarchyClientKeys.consumeRoyalKneel()) {
            AntarchyNetwork.sendToServer(new ActivateRoyalKneelPayload());
        }
    }
}
