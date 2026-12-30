package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.UltimateDungeonZonesPayload;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public final class UltimateDungeonZones {
    public static final TagKey<Structure> DUNGEONS = TagKey.create(Registries.STRUCTURE,
            Antarchy.id("ultimate_dungeons"));
    private static final int SCAN_INTERVAL_TICKS = 20;
    private static final int MAX_CHECKED_CHUNKS = 16384;

    private static final Map<ServerLevel, Set<BoundingBox>> SERVER = new WeakHashMap<>();
    private static final Map<ServerLevel, Set<ChunkPos>> CHECKED_CHUNKS = new WeakHashMap<>();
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
            CHECKED_CHUNKS.remove(level);
        }
    }

    private static List<BoundingBox> scan(ServerLevel level, ChunkPos center, int radius) {
        List<BoundingBox> out = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                ChunkPos chunk = new ChunkPos(center.x() + dx, center.z() + dz);
                if (level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null) {
                    continue;
                }
                for (BoundingBox box : boxesIn(level, chunk)) {
                    if (!out.contains(box)) {
                        out.add(box);
                    }
                }
            }
        }
        return out;
    }

    private static List<BoundingBox> boxesIn(ServerLevel level, ChunkPos chunk) {
        Registry<Structure> structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        List<BoundingBox> out = new ArrayList<>();
        for (StructureStart start : level.structureManager().startsForStructure(chunk,
                structure -> structures.wrapAsHolder(structure).is(DUNGEONS))) {
            out.add(start.getBoundingBox());
        }
        return out;
    }

    private static Set<BoundingBox> knownAround(ServerLevel level, int blockX, int blockZ) {
        Set<BoundingBox> known = SERVER.computeIfAbsent(level, ignored -> new LinkedHashSet<>());
        ChunkPos chunk = new ChunkPos(blockX >> 4, blockZ >> 4);
        Set<ChunkPos> checked = CHECKED_CHUNKS.computeIfAbsent(level, ignored -> new HashSet<>());
        if (!checked.contains(chunk) && level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) != null) {
            if (checked.size() >= MAX_CHECKED_CHUNKS) {
                checked.clear();
            }
            checked.add(chunk);
            known.addAll(boxesIn(level, chunk));
        }
        return known;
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
        int bx = Mth.floor(x);
        int by = Mth.floor(y);
        int bz = Mth.floor(z);
        Iterable<BoundingBox> boxes;
        if (level.isClientSide()) {
            if (level != clientLevel.get()) {
                return false;
            }
            boxes = clientBoxes;
        } else {
            if (!(level instanceof ServerLevel server)) {
                return false;
            }
            boxes = knownAround(server, bx, bz);
        }
        for (BoundingBox box : boxes) {
            if (box.isInside(bx, by, bz)) {
                return true;
            }
        }
        return false;
    }
}
