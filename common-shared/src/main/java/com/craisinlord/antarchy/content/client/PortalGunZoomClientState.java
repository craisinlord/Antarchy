package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.item.PortalGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

public final class PortalGunZoomClientState {
    private static final int MAX_PROGRESS = 5;
    private static int progress;
    private static boolean zooming;
    private static double sensitivityFactor = 1.0D;

    private PortalGunZoomClientState() {
    }

    public static void tick(Minecraft minecraft, boolean held, boolean togglePressed) {
        if (minecraft.player == null || minecraft.level == null) {
            zooming = false;
            progress = 0;
            sensitivityFactor = 1.0D;
            return;
        }

        ItemStack main = minecraft.player.getMainHandItem();
        ItemStack off = minecraft.player.getOffhandItem();
        boolean holdingPortalGun = held && (main.getItem() instanceof PortalGunItem || off.getItem() instanceof PortalGunItem);
        if (togglePressed && holdingPortalGun) {
            zooming = !zooming;
        }
        if (!holdingPortalGun) {
            zooming = false;
        }

        progress = Math.max(0, Math.min(MAX_PROGRESS, progress + (zooming ? 1 : -1)));
        if (progress == 0) {
            sensitivityFactor = 1.0D;
        }
    }

    public static double applyFov(double fov, float partialTick) {
        if (progress == 0 && !zooming) {
            return fov;
        }
        double tickProgress = Math.max(0.0D, Math.min(1.0D, partialTick));
        double easedProgress = progress == MAX_PROGRESS
                ? MAX_PROGRESS
                : zooming
                        ? progress - 1.0D + tickProgress
                        : progress + 1.0D - tickProgress;
        easedProgress = Math.max(0.0D, Math.min(MAX_PROGRESS, easedProgress));
        double zoomFactor = zoomFactor(easedProgress);
        sensitivityFactor = zoomFactor;
        return fov * zoomFactor;
    }

    public static double applySensitivity(double sensitivity) {
        return sensitivity * sensitivityFactor;
    }

    private static double zoomFactor(double progress) {
        double normalizedProgress = Math.max(0.0D, Math.min(1.0D, progress / MAX_PROGRESS));
        return 0.1D + 0.9D * (1.0D - Math.sin(Math.toRadians(90.0D * normalizedProgress)));
    }

    private static double zoomFactor(int progress) {
        return zoomFactor((double) progress);
    }
}
