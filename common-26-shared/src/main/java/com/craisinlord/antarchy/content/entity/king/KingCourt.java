package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class KingCourt {
    private static final double[] RECESS_SECONDS = {12.0D, 10.0D, 6.0D};
    private static final double MOURNING_SECONDS = 10.0D;
    private static final double STEADFAST_SECONDS = 4.0D;
    private static final float FINAL_SHARE = 0.1F;
    private static final double[] RING_RADIUS = {0.0D, 64.0D, 48.0D};
    private static final double RING_GRACE = 1.0D;
    private static final int[] RING_POSTS = {0, 24, 20};
    private static final KingDecree[][] OPENING = {
            {KingDecree.KNEEL, KingDecree.COME_NO_CLOSER, KingDecree.APPROACH},
            {KingDecree.HOLD_YOUR_GROUND, KingDecree.THE_LINE},
            {}};
    private static final KingDecree[][] POOL = {
            {KingDecree.KNEEL, KingDecree.COME_NO_CLOSER, KingDecree.APPROACH},
            KingDecree.values(),
            KingDecree.values()};
    private static final Component MOURNING = Component.translatable("entity.antarchy.king.decree.mourning");

    private final KingFight fight;
    private final Deque<KingDecree> docket = new ArrayDeque<>();
    private final Map<UUID, Long> steadfast = new HashMap<>();
    private final Set<UUID> barred = new HashSet<>();
    private final List<KingSpikeEntity> ring = new ArrayList<>();
    private Vec3 ringCenter = Vec3.ZERO;
    private double ringRadius;
    private int act;
    private long recessUntil = -1L;
    private long quietUntil;
    private boolean mourning;

    KingCourt(KingFight fight) {
        this.fight = fight;
    }

    private KingEntity boss() {
        return this.fight.boss();
    }

    void reset() {
        this.docket.clear();
        this.steadfast.clear();
        this.barred.clear();
        this.act = 0;
        this.recessUntil = -1L;
        this.quietUntil = 0L;
        this.endMourning();
    }

    void clear() {
        this.reset();
        for (KingSpikeEntity post : this.ring) {
            post.shatter();
        }
        this.ring.clear();
    }

    void open(long at) {
        if (this.recessUntil < 0L) {
            this.recessUntil = at;
        }
    }

    boolean quiet(long now) {
        if (this.mourning && now >= this.quietUntil) {
            this.endMourning();
        }
        return now < this.quietUntil;
    }

    void adjourn(long now) {
        int stage = Math.min(this.boss().stage(), RECESS_SECONDS.length);
        this.recessUntil = now + Math.round(RECESS_SECONDS[stage - 1] * KingFight.TICKS / this.fight.speed());
    }

    boolean inRecess(long now) {
        return this.recessUntil < 0L || now < this.recessUntil;
    }

    KingDecree next(long now) {
        int stage = Math.min(this.boss().stage(), POOL.length);
        if (stage != this.act) {
            this.act = stage;
            this.docket.clear();
            Collections.addAll(this.docket, OPENING[stage - 1]);
        }
        if (this.finalDecree()) {
            return KingDecree.KNEEL;
        }
        KingLaw law = this.fight.law();
        if (law.straggler(now) != null && law.fits(KingDecree.APPROACH)) {
            this.docket.remove(KingDecree.APPROACH);
            return KingDecree.APPROACH;
        }
        if (this.docket.isEmpty()) {
            this.refill(stage);
        }
        for (Iterator<KingDecree> it = this.docket.iterator(); it.hasNext(); ) {
            KingDecree decree = it.next();
            if (law.fits(decree)) {
                it.remove();
                return decree;
            }
        }
        return KingDecree.KNEEL;
    }

    private void refill(int stage) {
        List<KingDecree> bag = new ArrayList<>(List.of(POOL[stage - 1]));
        for (int i = bag.size() - 1; i > 0; i--) {
            Collections.swap(bag, i, this.fight.random().nextInt(i + 1));
        }
        this.docket.addAll(bag);
    }

    boolean finalDecree() {
        KingEntity boss = this.boss();
        return boss.stage() >= 3 && !boss.broken(KingHead.CROWN) && boss.heads().health(KingHead.CROWN) <= boss.getMaxHealth() / 3.0F * FINAL_SHARE;
    }

    static KingMove summonsFor(KingDecree decree) {
        return switch (decree) {
            case KNEEL -> KingMove.SUMMON_SIDES;
            case COME_NO_CLOSER -> KingMove.SUMMON_FIRE;
            case HOLD_YOUR_GROUND -> KingMove.SUMMON_ICE;
            case APPROACH -> KingMove.SUMMON_RISE;
            case THE_LINE -> KingMove.SUMMON_LOW;
        };
    }

    void bar(Set<UUID> breakers) {
        this.barred.clear();
        this.barred.addAll(breakers);
    }

    public boolean barred(Player player) {
        return this.barred.contains(player.getUUID());
    }

    void steadfast(Player player) {
        this.steadfast.put(player.getUUID(), this.fight.now() + Math.round(STEADFAST_SECONDS * KingFight.TICKS));
    }

    public boolean steadfast(Player player, long now) {
        Long until = this.steadfast.get(player.getUUID());
        return until != null && now < until;
    }

    void tick(long now) {
        if (this.steadfast.isEmpty()) {
            return;
        }
        this.steadfast.values().removeIf(until -> now >= until);
        if (now % 4 != 0) {
            return;
        }
        for (Player player : this.fight.players()) {
            if (this.steadfast(player, now)) {
                this.fight.effects().sparks(player.position().add(0.0D, 1.0D, 0.0D), 3, 0.4D);
            }
        }
    }

    void mourn() {
        long now = this.fight.now();
        this.quietUntil = now + Math.round(MOURNING_SECONDS * KingFight.TICKS);
        this.mourning = true;
        this.boss().heads().decree(MOURNING.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        this.adjourn(this.quietUntil);
    }

    private void endMourning() {
        if (this.mourning) {
            this.mourning = false;
            if (this.fight.law().active() == null) {
                this.boss().heads().decree(null);
            }
        }
    }

    List<Player> courtiers(List<Player> players) {
        if (this.ring.isEmpty() || this.boss().position().distanceToSqr(this.ringCenter.x, this.boss().getY(), this.ringCenter.z) > this.ringRadius * this.ringRadius) {
            return players;
        }
        List<Player> inside = new ArrayList<>();
        double reach = (this.ringRadius + RING_GRACE) * (this.ringRadius + RING_GRACE);
        for (Player player : players) {
            double dx = player.getX() - this.ringCenter.x;
            double dz = player.getZ() - this.ringCenter.z;
            if (dx * dx + dz * dz <= reach) {
                inside.add(player);
            }
        }
        return inside.isEmpty() ? players : inside;
    }

    void raiseRing(Vec3 center) {
        int stage = Math.min(this.boss().stage(), RING_POSTS.length);
        int count = RING_POSTS[stage - 1];
        for (KingSpikeEntity post : this.ring) {
            post.shatter();
        }
        this.ring.clear();
        if (count == 0) {
            return;
        }
        long now = this.fight.now();
        boolean glimmer = this.boss().isGlimmerEcho();
        double radius = RING_RADIUS[stage - 1];
        this.ringCenter = center;
        this.ringRadius = radius;
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2.0D / count;
            Vec3 spot = this.fight.ground(center.add(Math.sin(angle) * radius, 0.0D, Math.cos(angle) * radius));
            this.ring.add(KingSpikeEntity.post(this.fight.level(), spot, now + i, glimmer, this.boss()));
        }
    }
}
