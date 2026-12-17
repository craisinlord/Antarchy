package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.item.BrutalflyElytraFlightHelper;
import com.craisinlord.antarchy.content.item.BrutalflyElytraItem;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.BrutalflyElytraFlapPayload;
import net.minecraft.client.Minecraft;

public final class BrutalflyElytraClientHandler {
    private static boolean flapWasDown;
    private static int chargeTicks;

    static {
        BrutalflyElytraItem.FLAP_KEY_NAME = () -> AntarchyClientKeys.brutalflyFlapName();
    }

    private BrutalflyElytraClientHandler() {
    }

    public static void tick() {
        BrutalflyElytraClientState.tick();

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || ClientScreens.current(minecraft) != null) {
            reset();
            return;
        }

        if (!BrutalflyElytraItem.isWearingBrutalflyElytra(minecraft.player) || !minecraft.player.isFallFlying()) {
            reset();
            return;
        }

        boolean flapDown = AntarchyClientKeys.brutalflyFlapDown();
        boolean released = flapWasDown && !flapDown;
        flapWasDown = flapDown;

        if (flapDown) {
            chargeTicks = Math.min(chargeTicks + 1, BrutalflyElytraFlightHelper.FLAP_CHARGE_TICKS_MAX);
            return;
        }

        if (released) {
            AntarchyNetwork.sendToServer(new BrutalflyElytraFlapPayload(chargeTicks));
        }
        chargeTicks = 0;
    }

    private static void reset() {
        flapWasDown = false;
        chargeTicks = 0;
    }

    public static int getChargeTicks() {
        return chargeTicks;
    }
}
