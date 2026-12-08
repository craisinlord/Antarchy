package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.item.GiantFryingPanItem;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.OpenGiantFryingPanPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class GiantFryingPanClientHandler {
    private static boolean wasUse;

    private GiantFryingPanClientHandler() {
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || ClientScreens.current(mc) != null) {
            wasUse = false;
            return;
        }
        boolean use = mc.options.keyUse.isDown();
        if (use && !wasUse && player.isShiftKeyDown()
                && (player.getMainHandItem().getItem() instanceof GiantFryingPanItem
                || player.getOffhandItem().getItem() instanceof GiantFryingPanItem)) {
            AntarchyNetwork.sendToServer(OpenGiantFryingPanPayload.INSTANCE);
        }
        wasUse = use;
    }
}
