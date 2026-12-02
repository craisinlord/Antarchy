package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.UltimateDungeonZonesPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public final class UltimateDungeonZones {
    public static final TagKey<Structure> DUNGEONS = TagKey.create(Registries.STRUCTURE,
            net.minecraft.resources.Identifier.fromNamespaceAndPath(Antarchy.MODID, "ultimate_dungeons"));
    private static final int SCAN_INTERVAL_TICKS = 20;

    private static final Map<ServerLevel, Set<BoundingBox>> SERVER = new WeakHashMap<>();
    private static final Map<UUID, Sent> SENT = new HashMap<>();

    private record Sent(WeakReference<ServerPlayer> player, WeakReference<ServerLevel> level, List<Integer> bounds) {
    }

    private static WeakReference<Level> clientLevel = new WeakReference<>(null);
    private static List<BoundingBox> clientBoxes = List.of();

    private UltimateDungeonZones() {
    }

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % SCAN_INTERVAL_TICKS != 0L) {
            return;
        }
        SENT.values().removeIf(sent -> {
            ServerPlayer sentTo = sent.player().get();
            return sentTo == null || sentTo.hasDisconnected();
        });
        Set<BoundingBox> known = SERVER.computeIfAbsent(level, ignored -> new LinkedHashSet<>());
        for (ServerPlayer player : level.players()) {
            int radius = level.getServer().getPlayerList().getSimulationDistance()
                    + ThoraxisUndersideManager.SIMULATION_DISTANCE_MARGIN_CHUNKS;
            List<BoundingBox> near = scan(level, player.chunkPosition(), radius);
            known.addAll(near);
            List<Integer> flat = new ArrayList<>(near.size() * 6);
            for (BoundingBox box : near) {
                flat.addAll(List.of(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()));
            }
            Sent last = SENT.get(player.getUUID());
            if (last == null || last.player().get() != player || last.level().get() != level || !last.bounds().equals(flat)) {
                SENT.put(player.getUUID(), new Sent(new WeakReference<>(player), new WeakReference<>(level), flat));
                AntarchyNetwork.sendToPlayer(player, new UltimateDungeonZonesPayload(flat));
            }
        }
        if (known.size() > 256) {
            known.clear();
        }
    }

    private static List<BoundingBox> scan(ServerLevel level, ChunkPos center, int radius) {
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        List<BoundingBox> out = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int chunkX = center.x() + dx;
                int chunkZ = center.z() + dz;
                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }
                for (StructureStart start : level.structureManager().startsForStructure(chunkX, chunkZ,
                        structure -> structures.wrapAsHolder(structure).is(DUNGEONS))) {
                    BoundingBox box = start.getBoundingBox();
                    if (!out.contains(box)) {
                        out.add(box);
                    }
                }
            }
        }
        return out;
    }

    public static void receive(Level level, List<Integer> bounds) {
        List<BoundingBox> boxes = new ArrayList<>(bounds.size() / 6);
        for (int i = 0; i + 5 < bounds.size(); i += 6) {
            boxes.add(new BoundingBox(bounds.get(i), bounds.get(i + 1), bounds.get(i + 2),
                    bounds.get(i + 3), bounds.get(i + 4), bounds.get(i + 5)));
        }
        clientLevel = new WeakReference<>(level);
        clientBoxes = List.copyOf(boxes);
    }

    public static boolean contains(Level level, double x, double y, double z) {
        Iterable<BoundingBox> boxes;
        if (level.isClientSide()) {
            if (level != clientLevel.get()) {
                return false;
            }
            boxes = clientBoxes;
        } else {
            Set<BoundingBox> known = level instanceof ServerLevel server ? SERVER.get(server) : null;
            if (known == null) {
                return false;
            }
            boxes = known;
        }
        int bx = net.minecraft.util.Mth.floor(x);
        int by = net.minecraft.util.Mth.floor(y);
        int bz = net.minecraft.util.Mth.floor(z);
        for (BoundingBox box : boxes) {
            if (box.isInside(bx, by, bz)) {
                return true;
            }
        }
        return false;
    }
}
