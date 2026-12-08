package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.item.EyeOfTheStormItem;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.EyeOfStormPrimaryPayload;
import net.minecraft.client.Minecraft;

public final class EyeOfStormClientHandler {
    private static boolean lastAttackDown;

    private EyeOfStormClientHandler() {
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || ClientScreens.current(mc) != null || !AntarchySettings.eyeOfTheStormEnabled()) {
            lastAttackDown = false;
            return;
        }

        if (!(mc.player.getMainHandItem().getItem() instanceof EyeOfTheStormItem)) {
            lastAttackDown = false;
            return;
        }

        boolean attackDown = mc.options.keyAttack.isDown();
        if (attackDown && !lastAttackDown) {
            AntarchyNetwork.sendToServer(new EyeOfStormPrimaryPayload());
        }
        lastAttackDown = attackDown;
    }
}
