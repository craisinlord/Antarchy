package com.craisinlord.antarchy.neoforge.registry;

import com.craisinlord.antarchy.content.item.SpringyBootsHelper;
import com.craisinlord.antarchy.content.network.AntarchyClientPayloads;
import com.craisinlord.antarchy.content.network.AntarchyPayloads;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class AntarchyNeoforgePayloadHandlers {
    private AntarchyNeoforgePayloadHandlers() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(AntarchyNeoforgePayloadHandlers::registerPayloadHandlers);
        SpringyBootsHelper.bindProtectionWriter((player, gameTime) ->
                player.getPersistentData().putLong(SpringyBootsHelper.FALL_PROTECTION_NBT_KEY, gameTime));
    }

    static void registerPayloadHandlers(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        for (AntarchyPayloads.Clientbound<?> entry : AntarchyPayloads.clientbound()) {
            registerClientbound(registrar, entry);
        }
        for (AntarchyPayloads.Serverbound<?> entry : AntarchyPayloads.serverbound()) {
            registerServerbound(registrar, entry);
        }
    }

    private static <T extends CustomPacketPayload> void registerClientbound(PayloadRegistrar registrar, AntarchyPayloads.Clientbound<T> entry) {
        registrar.playToClient(entry.type(), entry.codec(), (payload, ctx) -> ctx.enqueueWork(() ->
                AntarchyClientPayloads.handle(ctx.player(), payload)));
    }

    private static <T extends CustomPacketPayload> void registerServerbound(PayloadRegistrar registrar, AntarchyPayloads.Serverbound<T> entry) {
        registrar.playToServer(entry.type(), entry.codec(), (payload, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                entry.handler().accept(player, payload);
            }
        }));
    }
}
