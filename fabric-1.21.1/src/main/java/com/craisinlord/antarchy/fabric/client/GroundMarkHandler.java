package com.craisinlord.antarchy.fabric.client;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.client.ground.GroundMarkRenderer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public final class GroundMarkHandler {
    private GroundMarkHandler() {
    }

    public static void register() {
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (client.level != null) {
                BossClock.tickClient(client.level, client.isPaused());
            }
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> GroundMarkRenderer.render(context.camera(),
                context.matrixStack().last().pose(), context.tickCounter().getGameTimeDeltaPartialTick(false)));
    }
}
