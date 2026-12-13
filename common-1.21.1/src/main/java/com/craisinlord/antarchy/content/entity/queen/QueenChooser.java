package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class QueenChooser {
    private static final double FAR_RANGE = 24.0D;
    private static final int FAR_TICKS = 60;
    private static final double FLIER_HEIGHT = 6.0D;
    private static final int FLIER_TICKS = 20;
    private static final int MOST_DANGERS = 3;
    private static final double HEAD_REST = 1.1D;
    private static final double BODY_REST = 1.6D;
    private static final double LOST_HEAD_PACE = 0.75D;
    private static final int OPENING_TICKS = 40;
    private static final int HABIT_WEIGHT = 2;
    private static final double PARTNER_DELAY = 0.6D;

    private final QueenFight fight;
    private final Map<QueenTrack, Long> ready = new EnumMap<>(QueenTrack.class);
    private final Map<QueenAttacks, Long> cooled = new EnumMap<>(QueenAttacks.class);
    private final Map<UUID, Integer> farAway = new HashMap<>();
    private final Map<UUID, Integer> aloft = new HashMap<>();
    private int openedStage = 1;
    private int frozenStage;
    private int knockedStage;
    @Nullable
    private UUID straggler;
    @Nullable
    private QueenAttacks partner;
    private long partnerFrom;
    private long partnerUntil;

    QueenChooser(QueenFight fight) {
        this.fight = fight;
    }

    void tick(long now) {
        QueenEntity boss = this.fight.boss();
        if (boss.isDeadOrDying() || !boss.engaged()) {
            return;
        }
        this.pickTarget();
        LivingEntity target = this.fight.target();
        if (target == null) {
            return;
        }
        this.watch(now);
        if (this.openedStage < boss.stage()) {
            this.open(boss.stage(), target);
            return;
        }
        int dangers = 0;
        for (QueenAttack attack : this.fight.running()) {
            if (attack.dangerous()) {
                dangers++;
            }
        }
        if (dangers >= MOST_DANGERS || this.fight.running().size() >= this.slots()) {
            return;
        }
        LivingEntity flier = this.flier();
        if (flier != null) {
            this.tryStart(QueenAttacks.GROUNDED, QueenTrack.CENTER, flier, now);
            return;
        }
        if (this.partner != null) {
            if (now > this.partnerUntil) {
                this.partner = null;
            } else if (now >= this.partnerFrom && this.startPartner(now)) {
                return;
            }
        }
        List<QueenTrack> tracks = new ArrayList<>(List.of(QueenTrack.ALL));
        Util.shuffle(tracks, this.fight.random());
        for (QueenTrack track : tracks) {
            if (this.free(track, now) && this.startOn(track, now)) {
                return;
            }
        }
    }

    private int slots() {
        int stage = this.fight.boss().stage();
        return stage <= 1 ? 2 : 4;
    }

    private boolean free(QueenTrack track, long now) {
        QueenHead head = track.head();
        if (head != null && this.fight.boss().broken(head)) {
            return false;
        }
        if (track == QueenTrack.BODY && this.fight.boss().stage() <= 1 && this.headsRunning() >= this.slots()) {
            return false;
        }
        return !this.fight.busy(track) && now >= this.ready.getOrDefault(track, 0L);
    }

    private int headsRunning() {
        int count = 0;
        for (QueenAttack attack : this.fight.running()) {
            if (attack.usesHead()) {
                count++;
            }
        }
        return count;
    }

    private boolean startPartner(long now) {
        QueenAttacks kind = this.partner;
        if (!kind.unlocked(this.fight.boss().stage()) || now < this.cooled.getOrDefault(kind, 0L) || !this.allowed(kind)) {
            return false;
        }
        for (QueenTrack track : QueenTrack.ALL) {
            if (kind.on(track, this.fight.boss()) && this.free(track, now) && this.tryStart(kind, track, this.aimFor(kind), now)) {
                return true;
            }
        }
        return false;
    }

    private boolean startOn(QueenTrack track, long now) {
        List<QueenAttacks> options = new ArrayList<>();
        Map<QueenAttacks, Integer> weights = new EnumMap<>(QueenAttacks.class);
        int total = 0;
        for (QueenAttacks kind : QueenAttacks.values()) {
            if (kind.on(track, this.fight.boss()) && kind.unlocked(this.fight.boss().stage()) && now >= this.cooled.getOrDefault(kind, 0L)
                    && this.allowed(kind)) {
                int weight = this.weigh(kind);
                options.add(kind);
                weights.put(kind, weight);
                total += weight;
            }
        }
        while (!options.isEmpty() && total > 0) {
            int roll = this.fight.random().nextInt(total);
            QueenAttacks picked = options.getLast();
            for (QueenAttacks kind : options) {
                roll -= weights.get(kind);
                if (roll < 0) {
                    picked = kind;
                    break;
                }
            }
            if (this.tryStart(picked, track, this.aimFor(picked), now)) {
                return true;
            }
            options.remove(picked);
            total -= weights.get(picked);
        }
        return false;
    }

    private int weigh(QueenAttacks kind) {
        LivingEntity target = this.fight.target();
        if (target == null || kind.weight <= 0) {
            return kind.weight;
        }
        QueenHabits habits = this.fight.habits();
        boolean answers = switch (kind) {
            case BITE, DROP -> habits.hugging(target);
            case RETURN -> habits.backing(target);
            case JAWS, FOLD -> habits.strafing(target);
            default -> false;
        };
        return answers ? kind.weight * HABIT_WEIGHT : kind.weight;
    }

    private boolean allowed(QueenAttacks kind) {
        QueenEntity boss = this.fight.boss();
        if (kind == QueenAttacks.FROZEN && boss.stage() <= 1 && this.frozenStage >= 1) {
            return false;
        }
        if (kind == QueenAttacks.VOLLEY) {
            for (QueenHead head : QueenHead.values()) {
                if (!boss.broken(head) && this.fight.busy(QueenTrack.of(head))) {
                    return false;
                }
            }
        }
        return kind != QueenAttacks.GROUNDED;
    }

    private boolean tryStart(QueenAttacks kind, QueenTrack track, @Nullable LivingEntity target, long now) {
        if (target == null) {
            return false;
        }
        QueenAttack attack = kind.make(this.fight, target, track.head());
        if (!attack.fits() || !this.fight.canWarnAt(attack.firstWarning(now))) {
            return false;
        }
        for (QueenTrack used : attack.tracks()) {
            if (this.fight.busy(used)) {
                return false;
            }
        }
        this.fight.start(attack);
        this.cooled.put(kind, now + this.ticks(kind.cooldown));
        if (kind == this.partner) {
            this.partner = null;
        } else if (kind.partner() != null) {
            this.partner = kind.partner();
            this.partnerFrom = now + this.ticks(PARTNER_DELAY);
            this.partnerUntil = now + this.ticks(kind.partnerWindow());
        }
        if (kind == QueenAttacks.FROZEN) {
            this.frozenStage = this.fight.boss().stage();
        }
        if (target.getUUID().equals(this.straggler)) {
            this.straggler = null;
        }
        return true;
    }

    @Nullable
    private LivingEntity aimFor(QueenAttacks kind) {
        if (this.straggler != null && kind.reachesFar) {
            for (LivingEntity foe : this.fight.foes()) {
                if (foe.getUUID().equals(this.straggler)) {
                    return foe;
                }
            }
            this.straggler = null;
        }
        return this.fight.target();
    }

    void finished(QueenAttack attack) {
        long now = this.fight.now();
        double rest = attack.uses(QueenTrack.BODY) ? BODY_REST : HEAD_REST;
        int lost = Integer.bitCount(this.fight.boss().brokenHeads());
        if (lost > 0) {
            rest *= LOST_HEAD_PACE;
        }
        if (this.fight.boss().isGlimmerEcho()) {
            rest *= AntarchySettings.glimmerQueenCooldownMultiplier();
        }
        long until = now + this.ticks(rest);
        for (QueenTrack track : attack.tracks()) {
            this.ready.merge(track, until, Math::max);
        }
    }

    void holdAll(int ticks) {
        long until = this.fight.now() + ticks;
        for (QueenTrack track : QueenTrack.ALL) {
            this.ready.merge(track, until, Math::max);
        }
    }

    boolean mayKnockDown() {
        return this.knockedStage < this.fight.boss().stage();
    }

    void knockDown() {
        this.knockedStage = this.fight.boss().stage();
        this.fight.cancelInterruptible();
        this.fight.start(new KnockedFlat(this.fight));
    }

    private long ticks(double seconds) {
        return Math.round(seconds * QueenFight.TICKS / this.fight.speed());
    }

    private void open(int stage, LivingEntity target) {
        this.fight.cancelInterruptible();
        for (QueenAttack attack : this.fight.running()) {
            if (!attack.interruptible()) {
                return;
            }
        }
        this.openedStage = stage;
        this.fight.start(stage == 2 ? new TornOpener(this.fight, target) : new UnboundOpener(this.fight, target));
        this.holdAll(OPENING_TICKS);
    }

    private void pickTarget() {
        QueenEntity boss = this.fight.boss();
        LivingEntity current = this.fight.target();
        LivingEntity weakest = this.fight.foes().stream()
                .filter(foe -> foe instanceof Player && boss.withinLeash(foe))
                .min(Comparator.comparingDouble(LivingEntity::getHealth))
                .orElse(null);
        if (weakest != null && (current == null || weakest.getHealth() < current.getHealth() - 0.5F)) {
            boss.setTarget(weakest);
        }
    }

    private void watch(long now) {
        QueenEntity boss = this.fight.boss();
        List<UUID> seen = new ArrayList<>();
        for (LivingEntity foe : this.fight.foes()) {
            UUID id = foe.getUUID();
            seen.add(id);
            if (foe.distanceTo(boss) > FAR_RANGE) {
                int ticks = this.farAway.merge(id, 1, Integer::sum);
                if (ticks >= FAR_TICKS && this.straggler == null) {
                    this.straggler = id;
                    this.farAway.put(id, 0);
                }
            } else {
                this.farAway.remove(id);
            }
            if (foe instanceof Player player && this.reallyFlying(player)) {
                this.aloft.merge(id, 1, Integer::sum);
            } else {
                this.aloft.remove(id);
            }
        }
        this.farAway.keySet().retainAll(seen);
        this.aloft.keySet().retainAll(seen);
    }

    private boolean reallyFlying(Player player) {
        if (!player.isFallFlying() && !player.getAbilities().flying) {
            return false;
        }
        return (player.getY() - this.fight.ground(player.position()).y) * this.fight.up() > FLIER_HEIGHT;
    }

    @Nullable
    private LivingEntity flier() {
        if (this.fight.boss().broken(QueenHead.CENTER) || this.fight.busy(QueenTrack.CENTER)) {
            return null;
        }
        for (LivingEntity foe : this.fight.foes()) {
            if (this.aloft.getOrDefault(foe.getUUID(), 0) >= FLIER_TICKS) {
                return foe;
            }
        }
        return null;
    }

    public void reset() {
        this.ready.clear();
        this.cooled.clear();
        this.farAway.clear();
        this.aloft.clear();
        this.openedStage = 1;
        this.frozenStage = 0;
        this.knockedStage = 0;
        this.straggler = null;
        this.partner = null;
        this.partnerUntil = 0L;
    }

    public void save(CompoundTag tag) {
        tag.putInt("OpenedStage", this.openedStage);
        tag.putInt("FrozenStage", this.frozenStage);
        tag.putInt("KnockedStage", this.knockedStage);
    }

    public void load(CompoundTag tag) {
        this.openedStage = Math.max(1, tag.getInt("OpenedStage"));
        this.frozenStage = tag.getInt("FrozenStage");
        this.knockedStage = tag.getInt("KnockedStage");
    }
}
