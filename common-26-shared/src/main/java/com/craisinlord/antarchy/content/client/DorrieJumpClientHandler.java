package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.entity.DorrieEntity;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.DorrieChargeJumpPayload;
import com.craisinlord.antarchy.content.network.DorrieJumpInputPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class DorrieJumpClientHandler {
    private static boolean wasPressingJump = false;
    private static boolean wasPressingCharge = false;

    private DorrieJumpClientHandler() {}

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;

        if (player == null || ClientScreens.current(mc) != null) {
            resetAll();
            return;
        }

        if (!(player.getVehicle() instanceof DorrieEntity)) {
            resetAll();
            return;
        }

        boolean pressingJump = mc.options.keyJump.isDown();
        if (pressingJump != wasPressingJump) {
            AntarchyNetwork.sendToServer(new DorrieJumpInputPayload(pressingJump));
            wasPressingJump = pressingJump;
        }

        boolean pressingCharge = AntarchyClientKeys.mountSpecialDown();
        if (pressingCharge != wasPressingCharge) {
            AntarchyNetwork.sendToServer(new DorrieChargeJumpPayload(pressingCharge));
            if (!pressingCharge && player.getVehicle() instanceof DorrieEntity dorrie) {
                dorrie.applyJumpImpulseClient();
            }
            wasPressingCharge = pressingCharge;
        }
    }

    private static void resetAll() {
        if (wasPressingJump && Minecraft.getInstance().getConnection() != null) {
            AntarchyNetwork.sendToServer(new DorrieJumpInputPayload(false));
        }
        if (wasPressingCharge && Minecraft.getInstance().getConnection() != null) {
            AntarchyNetwork.sendToServer(new DorrieChargeJumpPayload(false));
        }
        wasPressingJump = false;
        wasPressingCharge = false;
    }
}
