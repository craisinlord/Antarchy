package com.craisinlord.antarchy.content.worldgen.elythia;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public final class KingsTreeWatch {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("antarchy_kings_tree", Comparator.comparingLong(ChunkPos::toLong), 100);
    private static final int TICKET_CHUNKS = 5;
    private static final int CHECK_EVERY = 40;
    private static final int LOOK_AROUND_AFTER = 100;
    private static final int LOST_AFTER = 400;
    private static final double NEAR_TREE = 350.0D;
    private static final double PATROL_RING = 120.0D;
    private static final int RING_SPOTS = 8;

    private final KingsTreeSavedData saved;
    private final Map<Long, Long> lastSeen = new HashMap<>();
    private final Map<Long, Long> missingSince = new HashMap<>();
    private final Set<Long> notFound = new HashSet<>();

    KingsTreeWatch(KingsTreeSavedData saved) {
        this.saved = saved;
    }

    public static void seen(ServerLevel level, Vec3 center, Vec3 at, Vec3 bound) {
        if (!level.dimension().equals(KingsTreeGrid.ELYTHIA)) {
            return;
        }
        KingsTreeSavedData saved = KingsTreeSavedData.get(level);
        long tree = key(center);
        saved.watch().lastSeen.put(tree, level.getGameTime());
        saved.kingAt(tree, chunk(at), chunk(bound));
    }

    public static void fell(ServerLevel level, Vec3 center) {
        if (level.dimension().equals(KingsTreeGrid.ELYTHIA)) {
            KingsTreeSavedData.get(level).kingFell(key(center));
        }
    }

    void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (now % CHECK_EVERY != 0L) {
            return;
        }
        Set<Long> near = level.getDifficulty() == Difficulty.PEACEFUL ? Set.of() : this.treesNearPlayers(level);
        this.missingSince.keySet().retainAll(near);
        for (long tree : near) {
            if (now - this.lastSeen.getOrDefault(tree, Long.MIN_VALUE / 2L) <= CHECK_EVERY) {
                this.missingSince.remove(tree);
            } else {
                this.look(level, tree, now);
            }
        }
    }

    private Set<Long> treesNearPlayers(ServerLevel level) {
        Set<Long> near = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            BlockPos center = KingsTreeGrid.nearestTreeCenter(player.blockPosition());
            long tree = KingsTreeSavedData.treeKey(center.getX(), center.getZ());
            if (!player.isSpectator() && Math.hypot(player.getX() - center.getX(), player.getZ() - center.getZ()) < NEAR_TREE
                    && this.saved.mayHaveKing(tree) && !this.notFound.contains(tree)) {
                near.add(tree);
            }
        }
        return near;
    }

    private void look(ServerLevel level, long tree, long now) {
        long[] last = this.saved.kingChunks(tree);
        long missing = now - this.missingSince.computeIfAbsent(tree, ignored -> now);
        List<ChunkPos> places = new ArrayList<>();
        if (last != null) {
            for (long place : last) {
                places.add(new ChunkPos(place));
            }
        }
        boolean everywhere = last == null || missing >= LOOK_AROUND_AFTER;
        if (everywhere) {
            places.addAll(around(tree));
        }
        boolean loaded = true;
        for (ChunkPos place : places) {
            level.getChunkSource().addRegionTicket(TICKET, place, TICKET_CHUNKS, place);
            loaded &= level.areEntitiesLoaded(place.toLong());
        }
        if (!everywhere) {
            return;
        }
        if (!loaded) {
            this.missingSince.put(tree, now - LOOK_AROUND_AFTER);
            return;
        }
        if (missing < LOST_AFTER) {
            return;
        }
        this.missingSince.remove(tree);
        if (last == null) {
            this.notFound.add(tree);
        } else {
            KingsTreeGridFeature.queueLostKing(level, this.saved, tree);
        }
    }

    private static List<ChunkPos> around(long tree) {
        double x = KingsTreeSavedData.centerX(tree) + 0.5D;
        double z = KingsTreeSavedData.centerZ(tree) + 0.5D;
        List<ChunkPos> places = new ArrayList<>();
        places.add(new ChunkPos(BlockPos.containing(x, 0.0D, z)));
        for (int spot = 0; spot < RING_SPOTS; spot++) {
            double angle = spot * Mth.TWO_PI / RING_SPOTS;
            places.add(new ChunkPos(BlockPos.containing(x + Math.sin(angle) * PATROL_RING, 0.0D, z + Math.cos(angle) * PATROL_RING)));
        }
        return places;
    }

    private static long key(Vec3 center) {
        return KingsTreeSavedData.treeKey(Mth.floor(center.x), Mth.floor(center.z));
    }

    private static long chunk(Vec3 at) {
        return ChunkPos.asLong(Mth.floor(at.x) >> 4, Mth.floor(at.z) >> 4);
    }
}
