package com.craisinlord.antarchy.content.entity.king;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class KingRead {
    private static final int PACE = 5;

    private final KingFight fight;
    private final Map<UUID, Trail> trails = new HashMap<>();

    KingRead(KingFight fight) {
        this.fight = fight;
    }

    void clear() {
        this.trails.clear();
    }

    void tick(long now) {
        List<Player> players = this.fight.players();
        for (Player player : players) {
            this.trails.computeIfAbsent(player.getUUID(), id -> new Trail()).add(player.position());
        }
        if (this.trails.size() > players.size()) {
            Set<UUID> present = new HashSet<>();
            for (Player player : players) {
                present.add(player.getUUID());
            }
            this.trails.keySet().removeIf(id -> !present.contains(id));
        }
    }

    private Trail trail(LivingEntity entity) {
        return this.trails.get(entity.getUUID());
    }

    Vec3 pace(LivingEntity entity) {
        Trail trail = this.trail(entity);
        if (trail == null || trail.size() <= PACE) {
            return Vec3.ZERO;
        }
        Vec3 now = trail.at(0);
        Vec3 before = trail.at(PACE);
        return new Vec3((now.x - before.x) / PACE, 0.0D, (now.z - before.z) / PACE);
    }

    Vec3 lead(LivingEntity entity, double ticks, double most) {
        Vec3 ahead = this.pace(entity).scale(ticks);
        if (ahead.length() > most) {
            ahead = ahead.normalize().scale(most);
        }
        return entity.position().add(ahead);
    }

    private static final class Trail {
        private final Vec3[] samples = new Vec3[PACE + 1];
        private int count;

        void add(Vec3 position) {
            this.samples[this.count % this.samples.length] = position;
            this.count++;
        }

        int size() {
            return Math.min(this.count, this.samples.length);
        }

        Vec3 at(int ago) {
            return this.samples[Math.floorMod(this.count - 1 - Math.min(ago, this.size() - 1), this.samples.length)];
        }
    }
}
