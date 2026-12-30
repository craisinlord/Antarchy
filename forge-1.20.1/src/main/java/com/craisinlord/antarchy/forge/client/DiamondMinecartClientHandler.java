package com.craisinlord.antarchy.forge.client;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.DiamondMinecartEntity;
import com.craisinlord.antarchy.content.network.DiamondMinecartInputPayload;
import com.craisinlord.antarchy.forge.network.AntarchyForgeNetworkCore;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Antarchy.MODID, value = Dist.CLIENT)
public final class DiamondMinecartClientHandler {

    private DiamondMinecartClientHandler() {
    }

    private static byte lastFlags = 0;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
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
        if (mc.screen != null) {
            if (lastFlags != 0) {
                AntarchyForgeNetworkCore.sendToServer(new DiamondMinecartInputPayload((byte) 0));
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
            AntarchyForgeNetworkCore.sendToServer(new DiamondMinecartInputPayload(flags));
            lastFlags = flags;
        }
    }
}
