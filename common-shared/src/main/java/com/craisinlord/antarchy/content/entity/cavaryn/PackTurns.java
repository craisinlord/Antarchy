package com.craisinlord.antarchy.content.entity.cavaryn;

import com.google.common.collect.MapMaker;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public final class PackTurns {
    private static final Map<LivingEntity, PackTurns> PACKS = new MapMaker().weakKeys().makeMap();
    private static final int FORGET_TICKS = 40;
    private static final int BIG_PACK = 5;
    private static final int BIG_FLIGHT = 4;
    private static final int BETWEEN_ATTACKS = 8;
    private static final int BETWEEN_SNAPS = 12;
    private static final double FASTEST_LEAD = 0.45D;

    private final Map<Integer, Long> blights = new HashMap<>();
    private final Map<Integer, Long> frights = new HashMap<>();
    private final Map<Integer, Long> lunges = new HashMap<>();
    private final Map<Integer, Long> dives = new HashMap<>();
    private Vec3 lastPosition;
    private Vec3 velocity = Vec3.ZERO;
    private long watchedAt = -1L;
    private long nextAttack;
    private long nextLunge;
    private long nextDive;
    private long nextSnap;
    private long eggRunUntil;
    private int eggRunner = -1;
    private double ringStart = Double.NaN;

    private PackTurns() {
    }

    public static PackTurns against(LivingEntity target, long now) {
        PackTurns pack = PACKS.computeIfAbsent(target, ignored -> new PackTurns());
        pack.watch(target, now);
        return pack;
    }

    private void watch(LivingEntity target, long now) {
        if (now == this.watchedAt) {
            return;
        }
        Vec3 position = target.position();
        if (this.lastPosition != null && now - this.watchedAt == 1L) {
            Vec3 moved = position.subtract(this.lastPosition);
            if (moved.lengthSqr() < 4.0D) {
                this.velocity = this.velocity.lerp(moved, 0.35D);
            }
        } else {
            this.velocity = Vec3.ZERO;
        }
        this.lastPosition = position;
        this.watchedAt = now;
        this.blights.values().removeIf(seen -> now - seen > FORGET_TICKS);
        this.frights.values().removeIf(seen -> now - seen > FORGET_TICKS);
        this.lunges.values().removeIf(until -> now >= until);
        this.dives.values().removeIf(until -> now >= until);
    }

    public double targetSpeed() {
        return this.velocity.horizontalDistance();
    }

    public Vec3 ahead(LivingEntity target, double ticks) {
        double speed = this.targetSpeed();
        double share = speed > FASTEST_LEAD ? FASTEST_LEAD / speed : 1.0D;
        return target.position().add(this.velocity.x * ticks * share, 0.0D, this.velocity.z * ticks * share);
    }

    public void blightHere(Mob mob, long now) {
        this.blights.put(mob.getId(), now);
    }

    public void frightHere(Mob mob, long now) {
        this.frights.put(mob.getId(), now);
    }

    public void leave(Mob mob) {
        this.blights.remove(mob.getId());
        this.frights.remove(mob.getId());
        this.lunges.remove(mob.getId());
        this.dives.remove(mob.getId());
        if (this.eggRunner == mob.getId()) {
            this.eggRunUntil = 0L;
        }
    }

    public boolean lungeComing() {
        return !this.lunges.isEmpty();
    }

    public boolean claimLunge(Mob mob, long now, int ticks) {
        boolean big = this.blights.size() >= BIG_PACK;
        if (now < this.nextAttack || now < this.nextLunge || this.lunges.size() >= (big ? 2 : 1)) {
            return false;
        }
        this.lunges.put(mob.getId(), now + ticks);
        this.nextAttack = now + BETWEEN_ATTACKS;
        this.nextLunge = now + (big ? 22 : 32);
        return true;
    }

    public boolean claimDive(Mob mob, long now, int ticks) {
        int most = this.frights.size() >= BIG_FLIGHT ? 2 : 1;
        if (now < this.nextAttack || now < this.nextDive || this.dives.size() >= most) {
            return false;
        }
        this.dives.put(mob.getId(), now + ticks);
        this.nextAttack = now + BETWEEN_ATTACKS;
        this.nextDive = now + (this.eggRunOn(now) ? 24 : 32);
        return true;
    }

    public boolean claimSnap(long now) {
        if (now < this.nextSnap) {
            return false;
        }
        this.nextSnap = now + BETWEEN_SNAPS;
        return true;
    }

    public boolean claimEggRun(Mob mob, long now, int ticks) {
        if (this.eggRunOn(now)) {
            return false;
        }
        this.eggRunner = mob.getId();
        this.eggRunUntil = now + ticks;
        return true;
    }

    public boolean eggRunOn(long now) {
        return now < this.eggRunUntil;
    }

    public double ringAngle(Mob mob, double ownAngle, long now, double turn) {
        if (Double.isNaN(this.ringStart) || this.blights.size() <= 1) {
            this.ringStart = ownAngle - now * turn;
        }
        List<Integer> order = new ArrayList<>(this.blights.keySet());
        Collections.sort(order);
        int place = Math.max(0, order.indexOf(mob.getId()));
        return this.ringStart + now * turn + place * (Math.PI * 2.0D / Math.max(1, order.size()));
    }
}
