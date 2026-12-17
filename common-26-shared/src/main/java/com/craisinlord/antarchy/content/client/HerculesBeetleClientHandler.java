package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.HerculesBeetleFlightTogglePayload;
import com.craisinlord.antarchy.content.network.HerculesBeetleJumpInputPayload;
import com.craisinlord.antarchy.content.network.HerculesBeetleMountedAttackPayload;
import com.craisinlord.antarchy.content.network.HerculesBeetleMountedChargePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class HerculesBeetleClientHandler {
    private static boolean wasPressingJump;
    private static boolean wasPressingAttack;
    private static boolean wasCharging;
    private static boolean wasPressingFlightToggle;

    private HerculesBeetleClientHandler() {
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || ClientScreens.current(mc) != null) {
            resetAll();
            return;
        }

        if (!(player.getVehicle() instanceof HerculesBeetleEntity)) {
            resetAll();
            return;
        }

        boolean pressingJump = mc.options.keyJump.isDown();
        if (pressingJump != wasPressingJump) {
            AntarchyNetwork.sendToServer(new HerculesBeetleJumpInputPayload(pressingJump));
            wasPressingJump = pressingJump;
        }

        boolean pressingAttack = mc.options.keyAttack.isDown();
        if (pressingAttack && !wasPressingAttack) {
            AntarchyNetwork.sendToServer(new HerculesBeetleMountedAttackPayload());
        }
        wasPressingAttack = pressingAttack;

        boolean charging = AntarchyClientKeys.mountSpecialDown();
        if (charging != wasCharging) {
            AntarchyNetwork.sendToServer(new HerculesBeetleMountedChargePayload(charging, false));
        }
        wasCharging = charging;

        boolean pressingFlightToggle = AntarchyClientKeys.mountFlightToggleDown();
        if (pressingFlightToggle && !wasPressingFlightToggle) {
            AntarchyNetwork.sendToServer(new HerculesBeetleFlightTogglePayload());
        }
        wasPressingFlightToggle = pressingFlightToggle;
    }

    private static void resetAll() {
        if (wasPressingJump && Minecraft.getInstance().getConnection() != null) {
            AntarchyNetwork.sendToServer(new HerculesBeetleJumpInputPayload(false));
        }
        if (wasCharging && Minecraft.getInstance().getConnection() != null) {
            AntarchyNetwork.sendToServer(new HerculesBeetleMountedChargePayload(false, true));
        }
        wasPressingJump = false;
        wasPressingAttack = false;
        wasCharging = false;
        wasPressingFlightToggle = false;
    }
}
