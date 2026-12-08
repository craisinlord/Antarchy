package com.craisinlord.antarchy.fabric.network;

import com.craisinlord.antarchy.content.client.MoonSkyTracker;
import com.craisinlord.antarchy.content.network.AntarchyClientPayloads;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.AntarchyPayloads;
import com.craisinlord.antarchy.content.portalgun.PortalGunMoonAimSync;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class AntarchyFabricClientNetworking {
    private AntarchyFabricClientNetworking() {
    }

    public static void register() {
        AntarchyNetwork.bindClient(ClientPlayNetworking::send);
        PortalGunMoonAimSync.setClientReporter(MoonSkyTracker::report);
        for (AntarchyPayloads.Clientbound<?> entry : AntarchyPayloads.clientbound()) {
            registerReceiver(entry);
        }
    }

    private static <T extends CustomPacketPayload> void registerReceiver(AntarchyPayloads.Clientbound<T> entry) {
        ClientPlayNetworking.registerGlobalReceiver(entry.type(), (payload, context) ->
                context.client().execute(() -> AntarchyClientPayloads.handle(context.player(), payload)));
    }
}
