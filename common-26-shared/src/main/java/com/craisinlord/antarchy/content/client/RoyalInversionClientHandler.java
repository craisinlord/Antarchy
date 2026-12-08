package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.ToggleRoyalInversionPayload;
import net.minecraft.client.Minecraft;

public final class RoyalInversionClientHandler {
    private RoyalInversionClientHandler() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        while (AntarchyClientKeys.consumeRoyalInversionToggle()) {
            AntarchyNetwork.sendToServer(new ToggleRoyalInversionPayload());
        }
    }
}
