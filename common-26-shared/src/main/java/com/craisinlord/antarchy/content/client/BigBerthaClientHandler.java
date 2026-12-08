package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.item.BigBerthaItem;
import com.craisinlord.antarchy.content.item.RoyalGuardianSwordItem;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.BigBerthaModeCyclePayload;
import com.craisinlord.antarchy.content.network.RoyalGuardianSwordModeCyclePayload;
import net.minecraft.client.Minecraft;

public final class BigBerthaClientHandler {
    private static boolean lastUseDown;

    private BigBerthaClientHandler() {
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || ClientScreens.current(mc) != null) {
            lastUseDown = false;
            return;
        }

        boolean bigBertha = mc.player.getMainHandItem().getItem() instanceof BigBerthaItem;
        boolean royalGuardianSword = mc.player.getMainHandItem().getItem() instanceof RoyalGuardianSwordItem;
        if (!bigBertha && !royalGuardianSword) {
            lastUseDown = false;
            return;
        }

        boolean useDown = mc.options.keyUse.isDown();
        if (useDown
                && !lastUseDown
                && mc.player.isShiftKeyDown()
                ) {
            if (bigBertha) AntarchyNetwork.sendToServer(new BigBerthaModeCyclePayload());
            else AntarchyNetwork.sendToServer(new RoyalGuardianSwordModeCyclePayload());
        }
        lastUseDown = useDown;
    }
}
