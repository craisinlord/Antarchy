package com.craisinlord.antarchy.content.entity.kraken;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KrakenSky {
    static final int POOLS = 6;
    static final double RING = 17.0D;
    static final double DEEP = 3.6D;
    static final double WIDE = 7.0D;
    static final int RETURN_TICKS = 130;
    private static final double SPOUT_OVERLAP = 0.6D;
    private static final double SPOUT_BELOW_SEA = 2.0D;
    private static final double LEFT_BEHIND = 40.0D;
    private static final int FOLLOW_AFTER_TICKS = 200;
    private static final double LEASH = 64.0D;
    private static final int REFORM_TICKS = 30;
    private static final long SHOW_WITHIN = 20L;

    private final KrakenFight fight;
    private final Map<KrakenWater.Growth, Long> shown = new IdentityHashMap<>();
    @Nullable
    private Vec3 center;
    private int behind;
    private long reformAt = Long.MAX_VALUE;
    @Nullable
    private Vec3 reformTo;

    KrakenSky(KrakenFight fight) {
        this.fight = fight;
    }

    boolean formed() {
        return this.center != null && !this.fight.boss().water().pools().isEmpty();
    }

    @Nullable
    Vec3 center() {
        return this.center;
    }

    void form(Vec3 middle, long born, double poolStagger, double spoutStagger) {
        KrakenWater water = this.fight.boss().water();
        KrakenSite site = this.fight.site();
        water.clear();
        this.shown.clear();
        this.center = new Vec3(middle.x, site.poolY(), middle.z);
        for (int i = 0; i < POOLS; i++) {
            double angle = Math.PI + i * Mth.TWO_PI / POOLS;
            Vec3 at = this.center.add(Math.sin(angle) * RING, 0.0D, Math.cos(angle) * RING);
            water.addPool(at, WIDE, DEEP, born + Math.round(i * poolStagger));
        }
        for (int i = 0; i < POOLS; i++) {
            water.join(i, (i + 1) % POOLS);
        }
        for (int i = 0; i < POOLS; i += 2) {
            Vec3 at = water.pools().get(i).center;
            double bottom = site.seaY() - SPOUT_BELOW_SEA;
            water.addSpout(at.x, at.z, bottom, site.poolY() - DEEP + SPOUT_OVERLAP, born - 30L + Math.round(i / 2 * spoutStagger));
        }
        this.fight.boss().waterChanged();
    }

    void dissolve(long now, double spread) {
        this.fight.boss().water().burstAll(now, spread);
        this.fight.boss().waterChanged();
    }

    void clear() {
        this.fight.boss().water().clear();
        this.fight.boss().waterChanged();
        this.shown.clear();
        this.center = null;
        this.reformTo = null;
        this.reformAt = Long.MAX_VALUE;
    }

    int nearestPool(Vec3 at) {
        List<KrakenWater.Pool> pools = this.fight.boss().water().pools();
        int best = -1;
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < pools.size(); i++) {
            double distance = pools.get(i).center.distanceToSqr(at);
            if (distance < nearest) {
                nearest = distance;
                best = i;
            }
        }
        return best;
    }

    @Nullable
    KrakenWater.Pool pool(int index) {
        List<KrakenWater.Pool> pools = this.fight.boss().water().pools();
        return index >= 0 && index < pools.size() ? pools.get(index) : null;
    }

    boolean canBurst(int index, long now) {
        KrakenWater.Pool pool = this.pool(index);
        if (pool == null || pool.fill(now) < 1.0D) {
            return false;
        }
        int standing = 0;
        for (KrakenWater.Pool other : this.fight.boss().water().pools()) {
            if (other != pool && other.fill(now) >= 1.0D && !other.growth.bursting(now)) {
                standing++;
            }
        }
        return standing >= 3;
    }

    void burst(int index, long at) {
        KrakenWater.Pool pool = this.pool(index);
        if (pool != null) {
            pool.growth.burst(at, at + RETURN_TICKS);
            this.fight.boss().waterChanged();
        }
    }

    void burstUnseen(int index, long at) {
        KrakenWater.Pool pool = this.pool(index);
        if (pool != null) {
            this.shown.put(pool.growth, at);
        }
        this.burst(index, at);
    }

    void tick(long now) {
        KrakenWater water = this.fight.boss().water();
        this.showWater(water, now);
        boolean changed = false;
        for (KrakenWater.Pool pool : water.pools()) {
            changed |= pool.growth.settle(now);
        }
        if (changed) {
            this.fight.boss().waterChanged();
        }
        if (now >= this.reformAt && this.reformTo != null) {
            boolean restored = this.reformAt == Long.MIN_VALUE;
            this.reformAt = Long.MAX_VALUE;
            if (restored) {
                this.form(this.reformTo, now - KrakenWater.GROW_TICKS * 2L, 0.0D, 0.0D);
            } else {
                this.form(this.reformTo, now, 4.0D, 6.0D);
            }
            this.reformTo = null;
        }
        if (this.fight.aloft() && this.center == null) {
            this.form(this.fight.boss().base(), now - KrakenWater.GROW_TICKS * 2L, 0.0D, 0.0D);
        }
        if (this.fight.aloft() && this.center != null) {
            this.follow(now);
        }
    }

    private void showWater(KrakenWater water, long now) {
        List<KrakenWater.Spout> spouts = water.spouts();
        for (int i = 0; i < spouts.size(); i++) {
            KrakenWater.Spout spout = spouts.get(i);
            long born = spout.growth.born();
            if (now >= born && now - born < SHOW_WITHIN && this.firstShow(spout.growth, born)) {
                KrakenEffects.spout(this.fight.level(), new Vec3(spout.x, this.fight.site().seaY(), spout.z), i == 0);
            }
        }
        for (KrakenWater.Pool pool : water.pools()) {
            long burst = pool.growth.burstAt();
            if (burst != KrakenWater.NEVER && now >= burst && now - burst < SHOW_WITHIN && this.firstShow(pool.growth, burst)) {
                KrakenEffects.poolBurst(this.fight.level(), pool.center, pool.width);
            }
        }
    }

    private boolean firstShow(KrakenWater.Growth growth, long when) {
        Long was = this.shown.put(growth, when);
        return was == null || was != when;
    }

    private void follow(long now) {
        List<Player> players = this.fight.players();
        if (players.isEmpty() || this.reformTo != null) {
            this.behind = 0;
            return;
        }
        Vec3 middle = Vec3.ZERO;
        boolean anyNear = false;
        for (Player player : players) {
            middle = middle.add(player.position());
            anyNear |= KrakenFight.flat(player.position().subtract(this.center)).length() < LEFT_BEHIND;
        }
        if (anyNear) {
            this.behind = 0;
            return;
        }
        if (++this.behind < FOLLOW_AFTER_TICKS) {
            return;
        }
        this.behind = 0;
        middle = middle.scale(1.0D / players.size());
        Vec3 origin = this.fight.site().origin();
        Vec3 offset = KrakenFight.flat(middle.subtract(origin));
        if (offset.length() > LEASH) {
            offset = offset.normalize().scale(LEASH);
        }
        this.dissolve(now, 3.0D);
        this.reformTo = origin.add(offset);
        this.reformAt = now + REFORM_TICKS;
    }

    void save(CompoundTag tag) {
        if (this.center != null) {
            tag.putDouble("RingX", this.center.x);
            tag.putDouble("RingZ", this.center.z);
        }
    }

    void load(CompoundTag tag) {
        if (tag.contains("RingX")) {
            this.reformTo = new Vec3(tag.getDoubleOr("RingX", 0.0D), 0.0D, tag.getDoubleOr("RingZ", 0.0D));
            this.reformAt = Long.MIN_VALUE;
        }
    }
}
