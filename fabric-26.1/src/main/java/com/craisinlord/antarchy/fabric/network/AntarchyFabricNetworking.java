package com.craisinlord.antarchy.fabric.network;

import com.craisinlord.antarchy.content.item.SpringyBootsHelper;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.AntarchyPayloads;
import com.craisinlord.antarchy.content.network.BloodglassStatePayload;
import com.craisinlord.antarchy.fabric.util.SpringyBootsFabricHelper;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class AntarchyFabricNetworking {
    private AntarchyFabricNetworking() {
    }

    public static void register() {
        AntarchyNetwork.bindServer(new AntarchyNetwork.ServerBridge() {
            @Override
            public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
                ServerPlayNetworking.send(player, payload);
            }

            @Override
            public void sendToTrackingAndSelf(ServerPlayer player, CustomPacketPayload payload) {
                for (ServerPlayer tracking : PlayerLookup.tracking(player)) {
                    ServerPlayNetworking.send(tracking, payload);
                }
                ServerPlayNetworking.send(player, payload);
            }
        });
        SpringyBootsHelper.bindProtectionWriter(SpringyBootsFabricHelper::setProtectionUntil);
        for (AntarchyPayloads.Clientbound<?> entry : AntarchyPayloads.clientbound()) {
            registerClientbound(entry);
        }
        for (AntarchyPayloads.Serverbound<?> entry : AntarchyPayloads.serverbound()) {
            registerServerbound(entry);
        }
    }

    private static <T extends CustomPacketPayload> void registerClientbound(AntarchyPayloads.Clientbound<T> entry) {
        PayloadTypeRegistry.clientboundPlay().register(entry.type(), entry.codec());
    }

    private static <T extends CustomPacketPayload> void registerServerbound(AntarchyPayloads.Serverbound<T> entry) {
        PayloadTypeRegistry.serverboundPlay().register(entry.type(), entry.codec());
        ServerPlayNetworking.registerGlobalReceiver(entry.type(), (payload, context) ->
                context.server().execute(() -> entry.handler().accept(context.player(), payload)));
    }

    public static void syncBloodglass(ServerPlayer player, int shieldsActive, int shieldsMax) {
        ServerPlayNetworking.send(player, new BloodglassStatePayload(shieldsActive, shieldsMax));
    }
}
