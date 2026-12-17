package com.craisinlord.antarchy.content.entity.king;

import java.util.ArrayDeque;
import java.util.Deque;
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
    private static final int KEPT = 100;
    private static final int PACE = 5;
    private static final int HABIT = 40;
    private static final int CAMP = 60;
    private static final int HUG = 80;
    private static final int AIR = 60;
    private static final double DRIFT = 0.1D;
    private static final double STILL = 1.0D;
    private static final double FAR = 24.0D;
    private static final double CLOSE = 10.0D;
    private static final int DODGES = 3;
    private static final double GRAVITY = 0.08D;
    private static final double AIR_DRAG = 0.98D;
    private static final int LONGEST_FALL = 30;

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
        Vec3 boss = this.fight.boss().position();
        for (Player player : players) {
            this.trails.computeIfAbsent(player.getUUID(), id -> new Trail()).add(player.position(), boss, player.onGround());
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
        Vec3 now = trail.at(0).position();
        Vec3 before = trail.at(PACE).position();
        return new Vec3((now.x - before.x) / PACE, 0.0D, (now.z - before.z) / PACE);
    }

    Vec3 lead(LivingEntity entity, double ticks, double most) {
        Vec3 ahead = this.pace(entity).scale(ticks);
        if (ahead.length() > most) {
            ahead = ahead.normalize().scale(most);
        }
        return entity.position().add(ahead);
    }

    boolean backpedalling(LivingEntity entity) {
        return this.radial(entity) > DRIFT;
    }

    int strafing(LivingEntity entity) {
        Trail trail = this.trail(entity);
        if (trail == null || trail.size() <= HABIT) {
            return 0;
        }
        int sign = 0;
        for (int i = 0; i < HABIT; i += 10) {
            Sample now = trail.at(i);
            Sample before = trail.at(i + 10);
            Vec3 out = KingFight.flat(now.boss(), now.position());
            Vec3 side = new Vec3(-out.z, 0.0D, out.x);
            double across = now.position().subtract(before.position()).dot(side) / 10.0D;
            int step = across > DRIFT ? 1 : across < -DRIFT ? -1 : 0;
            if (step == 0 || sign != 0 && step != sign) {
                return 0;
            }
            sign = step;
        }
        return sign;
    }

    boolean camping(LivingEntity entity) {
        Trail trail = this.trail(entity);
        if (trail == null || trail.size() <= CAMP) {
            return false;
        }
        boolean far = true;
        double moved = 0.0D;
        for (int i = 0; i < CAMP; i++) {
            Sample sample = trail.at(i);
            moved += sample.position().subtract(trail.at(i + 1).position()).horizontalDistance();
            far &= sample.position().subtract(sample.boss()).horizontalDistance() > FAR;
        }
        return far || moved < STILL;
    }

    boolean hugging(LivingEntity entity) {
        Trail trail = this.trail(entity);
        if (trail == null || trail.size() <= HUG) {
            return false;
        }
        for (int i = 0; i < HUG; i++) {
            Sample sample = trail.at(i);
            if (sample.position().subtract(sample.boss()).horizontalDistance() > CLOSE) {
                return false;
            }
        }
        return true;
    }

    boolean jumping(LivingEntity entity) {
        Trail trail = this.trail(entity);
        if (trail == null || trail.size() <= AIR) {
            return false;
        }
        int up = 0;
        for (int i = 0; i < AIR; i++) {
            if (!trail.at(i).grounded()) {
                up++;
            }
        }
        return up * 2 > AIR;
    }

    Vec3 landing(LivingEntity entity) {
        Trail trail = this.trail(entity);
        if (entity.onGround() || trail == null || trail.size() < 3) {
            return entity.position();
        }
        Vec3 now = trail.at(0).position();
        Vec3 last = trail.at(1).position();
        double x = now.x;
        double y = now.y;
        double z = now.z;
        double vx = now.x - last.x;
        double vy = now.y - last.y;
        double vz = now.z - last.z;
        double floor = this.fight.ground(now).y;
        for (int i = 0; i < LONGEST_FALL && y > floor; i++) {
            vy = (vy - GRAVITY) * AIR_DRAG;
            x += vx;
            y += vy;
            z += vz;
        }
        return new Vec3(x, Math.max(floor, y), z);
    }

    void dodged(LivingEntity entity, Vec3 from, Vec3 at) {
        Trail trail = this.trail(entity);
        if (trail == null) {
            return;
        }
        Vec3 way = KingFight.flat(from, at);
        Vec3 side = new Vec3(-way.z, 0.0D, way.x);
        double across = entity.position().subtract(at).dot(side);
        if (Math.abs(across) < 0.5D) {
            return;
        }
        trail.dodges.addFirst(across > 0.0D ? 1 : -1);
        while (trail.dodges.size() > DODGES) {
            trail.dodges.removeLast();
        }
    }

    int favourite(LivingEntity entity) {
        Trail trail = this.trail(entity);
        if (trail == null || trail.dodges.size() < DODGES) {
            return 0;
        }
        int first = trail.dodges.getFirst();
        for (int side : trail.dodges) {
            if (side != first) {
                return 0;
            }
        }
        return first;
    }

    private double radial(LivingEntity entity) {
        Trail trail = this.trail(entity);
        if (trail == null || trail.size() <= HABIT) {
            return 0.0D;
        }
        double slowest = Double.MAX_VALUE;
        for (int i = 0; i < HABIT; i += 10) {
            Sample now = trail.at(i);
            Sample before = trail.at(i + 10);
            double out = now.position().subtract(now.boss()).horizontalDistance() - before.position().subtract(before.boss()).horizontalDistance();
            slowest = Math.min(slowest, out / 10.0D);
        }
        return slowest;
    }

    private record Sample(Vec3 position, Vec3 boss, boolean grounded) {
    }

    private static final class Trail {
        private final Sample[] samples = new Sample[KEPT + 1];
        private final Deque<Integer> dodges = new ArrayDeque<>();
        private int count;

        void add(Vec3 position, Vec3 boss, boolean grounded) {
            this.samples[this.count % this.samples.length] = new Sample(position, boss, grounded);
            this.count++;
        }

        int size() {
            return Math.min(this.count, this.samples.length);
        }

        Sample at(int ago) {
            return this.samples[Math.floorMod(this.count - 1 - Math.min(ago, this.size() - 1), this.samples.length)];
        }
    }
}
