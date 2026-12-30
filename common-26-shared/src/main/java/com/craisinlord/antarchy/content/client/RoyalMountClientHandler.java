package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.entity.royal.RoyalMountEntity;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.RoyalMountActionPayload;
import com.craisinlord.antarchy.content.network.RoyalMountVerticalPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.EntityHitResult;

public final class RoyalMountClientHandler {
    private static boolean wasAttack;
    private static boolean wasSpecial;
    private static boolean wasFlightToggle;
    private static boolean wasBeam;
    private static boolean wasSignature;
    private static boolean wasAscend;
    private static boolean wasDescend;
    private static boolean wasUse;

    private RoyalMountClientHandler() {
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || ClientScreens.current(mc) != null) {
            reset();
            wasUse = false;
            return;
        }
        if (!(player.getVehicle() instanceof RoyalMountEntity)) {
            reset();
            boolean use = mc.options.keyUse.isDown();
            if (use && !wasUse && !(mc.hitResult instanceof EntityHitResult)
                    && RoyalMountEntity.findAssistedMountTarget(player, 1.0D) != null) {
                AntarchyNetwork.sendToServer(new RoyalMountActionPayload(RoyalMountActionPayload.MOUNT));
            }
            wasUse = use;
            return;
        }
        wasUse = mc.options.keyUse.isDown();

        boolean attack = mc.options.keyAttack.isDown();
        if (attack && !wasAttack) {
            AntarchyNetwork.sendToServer(new RoyalMountActionPayload(RoyalMountActionPayload.BITE));
        }
        wasAttack = attack;

        boolean special = AntarchyClientKeys.mountSpecialDown();
        if (special && !wasSpecial) {
            AntarchyNetwork.sendToServer(new RoyalMountActionPayload(RoyalMountActionPayload.SPIT));
        }
        wasSpecial = special;

        boolean flightToggle = AntarchyClientKeys.mountFlightToggleDown();
        if (flightToggle && !wasFlightToggle) {
            AntarchyNetwork.sendToServer(new RoyalMountActionPayload(RoyalMountActionPayload.FLIGHT_TOGGLE));
        }
        wasFlightToggle = flightToggle;

        boolean beam = AntarchyClientKeys.mountBeamDown();
        if (beam && !wasBeam) {
            AntarchyNetwork.sendToServer(new RoyalMountActionPayload(RoyalMountActionPayload.BEAM));
        }
        wasBeam = beam;

        boolean signature = AntarchyClientKeys.mountSignatureDown();
        if (signature && !wasSignature) {
            AntarchyNetwork.sendToServer(new RoyalMountActionPayload(RoyalMountActionPayload.SIGNATURE));
        }
        wasSignature = signature;

        boolean ascend = mc.options.keyJump.isDown();
        boolean descend = mc.options.keyShift.isDown();
        if (ascend != wasAscend || descend != wasDescend) {
            AntarchyNetwork.sendToServer(new RoyalMountVerticalPayload(ascend, descend));
            wasAscend = ascend;
            wasDescend = descend;
        }
    }

    private static void reset() {
        if ((wasAscend || wasDescend) && Minecraft.getInstance().getConnection() != null) {
            AntarchyNetwork.sendToServer(new RoyalMountVerticalPayload(false, false));
        }
        wasAttack = false;
        wasSpecial = false;
        wasFlightToggle = false;
        wasBeam = false;
        wasSignature = false;
        wasAscend = false;
        wasDescend = false;
    }
}
