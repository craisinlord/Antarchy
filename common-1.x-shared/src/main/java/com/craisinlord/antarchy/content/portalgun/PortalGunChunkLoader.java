package com.craisinlord.antarchy.content.portalgun;

import com.craisinlord.antarchy.config.AntarchySettings;
import java.lang.ref.WeakReference;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public final class PortalGunChunkLoader {
    private static final TicketType<ChunkPos> PORTAL_TICKET = TicketType.create("antarchy_portal_gun_portal", Comparator.comparingLong(ChunkPos::toLong));
    private static final int TICKET_DISTANCE = 2;
    private static final int REFRESH_INTERVAL = 20;
    private static final Map<ResourceKey<Level>, Set<Long>> ACTIVE = new HashMap<>();
    // weak ref so we dont hang on to the old world after leaving
    private static WeakReference<MinecraftServer> activeServer = new WeakReference<>(null);

    private PortalGunChunkLoader() {
    }

    public static void tick(MinecraftServer server) {
        if (activeServer.get() != server) {
            ACTIVE.clear();
            activeServer = new WeakReference<>(server);
        }
        if (server.getTickCount() % REFRESH_INTERVAL != 0) {
            return;
        }
        Map<ResourceLocation, Set<Long>> wanted = AntarchySettings.portalGunCanPortalsChunkload()
                ? PortalGunSavedData.linkedPortalChunks(server)
                : Map.of();

        Iterator<Map.Entry<ResourceKey<Level>, Set<Long>>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<ResourceKey<Level>, Set<Long>> entry = iterator.next();
            ServerLevel level = server.getLevel(entry.getKey());
            Set<Long> keep = wanted.getOrDefault(entry.getKey().location(), Set.of());
            Iterator<Long> chunks = entry.getValue().iterator();
            while (chunks.hasNext()) {
                long chunk = chunks.next();
                if (!keep.contains(chunk)) {
                    if (level != null) {
                        ChunkPos pos = new ChunkPos(chunk);
                        level.getChunkSource().removeRegionTicket(PORTAL_TICKET, pos, TICKET_DISTANCE, pos);
                    }
                    chunks.remove();
                }
            }
            if (entry.getValue().isEmpty()) {
                iterator.remove();
            }
        }

        for (Map.Entry<ResourceLocation, Set<Long>> entry : wanted.entrySet()) {
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, entry.getKey());
            ServerLevel level = server.getLevel(key);
            if (level == null) {
                continue;
            }
            Set<Long> active = ACTIVE.computeIfAbsent(key, ignored -> new HashSet<>());
            for (long chunk : entry.getValue()) {
                if (active.add(chunk)) {
                    ChunkPos pos = new ChunkPos(chunk);
                    level.getChunkSource().addRegionTicket(PORTAL_TICKET, pos, TICKET_DISTANCE, pos);
                }
            }
        }
    }
}
