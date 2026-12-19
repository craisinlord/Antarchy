package com.craisinlord.antarchy.content.entity.jerry;

import com.craisinlord.antarchy.content.entity.JerryEntity;
import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class JerryTurns {
    private static final Map<LivingEntity, JerryTurns> TURNS = new MapMaker().weakKeys().makeMap();
    private static final int MOST_STUCK = 3;
    private static final int BETWEEN_YOUNG = 12;
    private static final int BETWEEN_ADULTS = 18;
    private static final double FASTEST_LEAD = 0.45D;
    private static final double FOLLOWS_QUICKLY = 0.35D;
    private static final double FOLLOWS_SLOWLY = 0.15D;
    private static final double QUICK_LAG = (1.0D - FOLLOWS_QUICKLY) / FOLLOWS_QUICKLY;
    private static final double SLOW_LAG = (1.0D - FOLLOWS_SLOWLY) / FOLLOWS_SLOWLY;
    private static final double SHARPEST_TURN = 0.05D;

    private final int[] stuck = {-1, -1, -1};
    private final Turn young = new Turn(BETWEEN_YOUNG);
    private final Turn adult = new Turn(BETWEEN_ADULTS);
    private Vec3 lastPosition;
    private Vec3 velocity = Vec3.ZERO;
    private Vec3 earlier = Vec3.ZERO;
    private long watchedAt = -1L;

    private JerryTurns() {
    }

    public static JerryTurns against(LivingEntity target) {
        JerryTurns turns = TURNS.computeIfAbsent(target, ignored -> new JerryTurns());
        turns.watch(target);
        return turns;
    }

    private void watch(LivingEntity target) {
        long now = target.level().getGameTime();
        if (now == this.watchedAt) {
            return;
        }
        Vec3 position = target.position();
        if (this.lastPosition != null && now - this.watchedAt == 1L) {
            Vec3 moved = position.subtract(this.lastPosition);
            if (moved.lengthSqr() < 4.0D) {
                this.velocity = this.velocity.lerp(moved, FOLLOWS_QUICKLY);
                this.earlier = this.earlier.lerp(moved, FOLLOWS_SLOWLY);
            }
        } else {
            this.velocity = Vec3.ZERO;
            this.earlier = Vec3.ZERO;
        }
        this.lastPosition = position;
        this.watchedAt = now;
    }

    public Vec3 ahead(JerryEntity jerry, LivingEntity target, double ticks) {
        Vec3 level = jerry.toLocal(this.velocity).multiply(1.0D, 0.0D, 1.0D);
        Vec3 old = jerry.toLocal(this.earlier).multiply(1.0D, 0.0D, 1.0D);
        double speed = Math.min(FASTEST_LEAD, level.length());
        if (speed < 1.0E-3D) {
            return target.position();
        }
        double turn = 0.0D;
        if (old.length() > speed * 0.5D) {
            turn = Math.atan2(old.x * level.z - old.z * level.x, old.x * level.x + old.z * level.z) / (SLOW_LAG - QUICK_LAG);
            turn = Math.max(-SHARPEST_TURN, Math.min(SHARPEST_TURN, turn));
        }
        double heading = Math.atan2(level.z, level.x) + turn * QUICK_LAG;
        double x = 0.0D;
        double z = 0.0D;
        for (double left = ticks; left > 0.0D; left--) {
            double step = speed * Math.min(1.0D, left);
            heading += turn;
            x += Math.cos(heading) * step;
            z += Math.sin(heading) * step;
        }
        return target.position().add(jerry.toWorld(new Vec3(x, 0.0D, z)));
    }

    public boolean claim(JerryEntity jerry, int ticks) {
        return (jerry.isAdultStage() ? this.adult : this.young).claim(jerry, jerry.level().getGameTime(), ticks);
    }

    public void done(JerryEntity jerry) {
        long now = jerry.level().getGameTime();
        this.young.done(jerry, now);
        this.adult.done(jerry, now);
    }

    public int freeSlot(LivingEntity host) {
        for (int i = 0; i < MOST_STUCK; i++) {
            if (!this.held(host, i)) {
                return i;
            }
        }
        return -1;
    }

    public boolean anyStuck(LivingEntity host) {
        return this.firstStuck(host) != null;
    }

    public JerryEntity firstStuck(LivingEntity host) {
        for (int i = 0; i < MOST_STUCK; i++) {
            if (this.held(host, i)) {
                return (JerryEntity) host.level().getEntity(this.stuck[i]);
            }
        }
        return null;
    }

    public void hold(int slot, JerryEntity jerry) {
        this.stuck[slot] = jerry.getId();
    }

    private boolean held(LivingEntity host, int slot) {
        return this.stuck[slot] >= 0 && host.level().getEntity(this.stuck[slot]) instanceof JerryEntity jerry && jerry.host() == host;
    }

    private static final class Turn {
        private final int between;
        private int owner = -1;
        private long until;

        private Turn(int between) {
            this.between = between;
        }

        private boolean claim(JerryEntity jerry, long now, int ticks) {
            if (now < this.until) {
                return false;
            }
            this.owner = jerry.getId();
            this.until = now + ticks + this.between;
            return true;
        }

        private void done(JerryEntity jerry, long now) {
            if (this.owner == jerry.getId()) {
                this.until = Math.min(this.until, now + this.between);
                this.owner = -1;
            }
        }
    }
}
