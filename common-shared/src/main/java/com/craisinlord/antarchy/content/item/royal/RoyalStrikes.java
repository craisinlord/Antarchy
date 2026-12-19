package com.craisinlord.antarchy.content.item.royal;

import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.RoyalStrikePayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class RoyalStrikes {
    private static final double SEEN_FROM = 96.0D;
    private static final Map<ServerLevel, List<Task>> TASKS = new WeakHashMap<>();

    public enum Kind {
        CHAIN,
        FIRE,
        FROST,
        RIFT,
        ECHO;

        private static final Kind[] VALUES = values();

        public static Kind byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }
    }

    private record Task(long at, Runnable run) {
    }

    private RoyalStrikes() {
    }

    public static void later(ServerLevel level, int ticks, Runnable run) {
        TASKS.computeIfAbsent(level, key -> new ArrayList<>()).add(new Task(level.getGameTime() + Math.max(1, ticks), run));
    }

    public static void tick(ServerLevel level) {
        if (TASKS.isEmpty()) {
            return;
        }
        TASKS.keySet().removeIf(other -> other.getServer() != level.getServer());
        List<Task> tasks = TASKS.get(level);
        if (tasks == null) {
            return;
        }
        long now = level.getGameTime();
        List<Task> due = tasks.stream().filter(task -> task.at() <= now).toList();
        tasks.removeAll(due);
        due.forEach(task -> task.run().run());
        if (tasks.isEmpty()) {
            TASKS.remove(level);
        }
    }

    public static void show(ServerLevel level, Kind kind, Vec3... points) {
        show(level, kind, List.of(points));
    }

    public static void show(ServerLevel level, Kind kind, List<Vec3> points) {
        List<Vec3> sent = points.subList(0, Math.min(points.size(), RoyalStrikePayload.MOST_POINTS));
        RoyalStrikePayload payload = new RoyalStrikePayload(kind.ordinal(), sent);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(points.get(0)) < SEEN_FROM * SEEN_FROM) {
                AntarchyNetwork.sendToPlayer(player, payload);
            }
        }
    }
}
