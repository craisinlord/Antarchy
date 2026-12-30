package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.DiamondMinecartEntity;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.DiamondMinecartInputPayload;
import net.minecraft.client.Minecraft;

public final class DiamondMinecartClientHandler {

    private DiamondMinecartClientHandler() {
    }

    private static byte lastFlags = 0;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();

        if (!AntarchySettings.diamondMinecartEnabled()) {
            return;
        }
        if (mc.player == null || mc.level == null) {
            lastFlags = 0;
            return;
        }
        if (!(mc.player.getVehicle() instanceof DiamondMinecartEntity)) {
            lastFlags = 0;
            return;
        }
        if (ClientScreens.current(mc) != null) {
            if (lastFlags != 0) {
                AntarchyNetwork.sendToServer(new DiamondMinecartInputPayload((byte) 0));
                lastFlags = 0;
            }
            return;
        }

        byte flags = 0;
        if (mc.options.keyUp.isDown())    flags |= DiamondMinecartInputPayload.FLAG_FORWARD;
        if (mc.options.keyDown.isDown())  flags |= DiamondMinecartInputPayload.FLAG_BACK;
        if (mc.options.keyLeft.isDown())  flags |= DiamondMinecartInputPayload.FLAG_LEFT;
        if (mc.options.keyRight.isDown()) flags |= DiamondMinecartInputPayload.FLAG_RIGHT;

        if (flags != lastFlags || (flags != 0 && mc.player.tickCount % 2 == 0)) {
            AntarchyNetwork.sendToServer(new DiamondMinecartInputPayload(flags));
            lastFlags = flags;
        }
    }
}
