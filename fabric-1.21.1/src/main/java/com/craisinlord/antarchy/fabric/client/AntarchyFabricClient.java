package com.craisinlord.antarchy.fabric.client;

import com.craisinlord.antarchy.content.client.TigerEyeCamouflageClientHandler;
import com.craisinlord.antarchy.fabric.compat.AlexsCavesPack;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyAnthologyHooks;
import com.craisinlord.antarchy.content.client.QueenMusicHandler;
import com.craisinlord.antarchy.content.client.game.AntarchyComputerGames;
import com.craisinlord.antarchy.content.client.vfx.VfxEmitter;
import com.craisinlord.antarchy.fabric.client.SeparateLargeItemModels;
import com.craisinlord.antarchy.fabric.network.AntarchyFabricClientNetworking;
import com.craisinlord.antarchy.fabric.registry.AntarchyFabricSounds;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

public final class AntarchyFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AlexsCavesPack.register();
        Antarchy.physicalClient = true;
        AntarchyAnthologyHooks.registerClient();
        ModelLoadingPlugin.register(plugin -> plugin.addModels(SeparateLargeItemModels.all()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> QueenMusicHandler.tick(client, AntarchyFabricSounds.QUEEN_THEME_LOOP));
        AntarchyFabricClientNetworking.register();
        AntarchyFabricClientBootstrap.register();
        AntarchyComputerGames.register();
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new IdentifiableResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return Antarchy.id("tiger_eye_camouflage_client_cache");
            }

            @Override
            public CompletableFuture<Void> reload(PreparableReloadListener.PreparationBarrier barrier, ResourceManager manager,
                                                  ProfilerFiller prepareProfiler, ProfilerFiller applyProfiler,
                                                  Executor prepareExecutor, Executor applyExecutor) {
                return barrier.wait(null).thenRunAsync(() -> {
                    TigerEyeCamouflageClientHandler.clearClientCaches();
                    VfxEmitter.clearClientCaches();
                }, applyExecutor);
            }
        });
    }
}
