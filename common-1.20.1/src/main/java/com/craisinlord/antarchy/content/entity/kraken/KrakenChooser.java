package com.craisinlord.antarchy.content.entity.kraken;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

final class KrakenChooser {
    static final double FAR_DISTANCE = 25.0D;
    static final int FAR_TICKS = 60;
    private static final int REST_TICKS = 16;
    private static final int REST_SPREAD = 12;
    private static final int[] SEA_LIGHTNING = {200, 240};
    private static final int[] SKY_LIGHTNING = {120, 160};
    private static final int[] LONE_SQUID = {180, 280};
    private static final int FIRST_LIGHTNING_TICKS = 100;

    private final KrakenFight fight;
    private final Map<UUID, Integer> far = new HashMap<>();
    private final Map<Move, Long> ready = new EnumMap<>(Move.class);
    @Nullable
    private Move last;
    private long restUntil;
    private long lightningAt;
    private long squidAt;
    @Nullable
    private UUID struckLast;
    private boolean leapt;

    KrakenChooser(KrakenFight fight) {
        this.fight = fight;
    }

    void stageChanged() {
        this.ready.clear();
        this.last = null;
        long now = this.fight.now();
        this.lightningAt = now + FIRST_LIGHTNING_TICKS;
        this.squidAt = now + LONE_SQUID[0];
        this.restUntil = now + REST_TICKS * 2L;
    }

    void rest() {
        this.restUntil = this.fight.now() + this.fight.boss().scaledCooldown(REST_TICKS + this.fight.random().nextInt(REST_SPREAD));
    }

    void sideDone() {
        long now = this.fight.now();
        int[] gap = this.fight.aloft() ? SKY_LIGHTNING : SEA_LIGHTNING;
        this.lightningAt = Math.max(this.lightningAt, now + this.fight.boss().scaledCooldown(gap[0] / 3));
    }

    void watch() {
        List<Player> players = this.fight.players();
        for (Player player : players) {
            if (KrakenFight.flat(player.position().subtract(this.fight.boss().base())).length() > FAR_DISTANCE) {
                this.far.merge(player.getUUID(), 1, Integer::sum);
            } else {
                this.far.remove(player.getUUID());
            }
        }
        this.far.keySet().removeIf(id -> players.stream().noneMatch(player -> player.getUUID().equals(id)));
    }

    @Nullable
    private Player farAway() {
        Player longest = null;
        int most = FAR_TICKS - 1;
        for (Player player : this.fight.players()) {
            int ticks = this.far.getOrDefault(player.getUUID(), 0);
            if (ticks > most && this.fight.steering(player)) {
                most = ticks;
                longest = player;
            }
        }
        return longest;
    }

    @Nullable
    KrakenAttack next() {
        long now = this.fight.now();
        if (now < this.restUntil) {
            return null;
        }
        LivingEntity target = this.fight.steeringTarget();
        if (target == null) {
            return null;
        }
        Player away = this.farAway();
        List<Choice> choices = new ArrayList<>();
        if (away != null) {
            this.far.remove(away.getUUID());
            if (!this.fight.aloft()) {
                this.offer(choices, Move.BELOW, 4.0D, away);
            }
            this.offer(choices, Move.BOMB, 3.0D, away);
            this.offer(choices, Move.SQUIDS, 3.0D, away);
            KrakenAttack answer = this.draw(choices);
            if (answer != null) {
                return answer;
            }
        }
        boolean aloft = this.fight.aloft();
        this.offer(choices, Move.LASH, 5.0D, target);
        this.offer(choices, Move.SKIP, 2.5D, target);
        this.offer(choices, Move.SQUIDS, 2.0D, target);
        Player furthest = this.fight.furthest();
        this.offer(choices, Move.BOMB, 2.0D, furthest != null ? furthest : target);
        if (aloft) {
            this.offer(choices, Move.DIVE, 3.0D, target);
        } else {
            this.offer(choices, Move.BELOW, 2.5D, target);
            this.offer(choices, Move.DIVE, 1.5D, target);
        }
        return this.draw(choices);
    }

    @Nullable
    KrakenAttack extra() {
        long now = this.fight.now();
        if (now >= this.lightningAt) {
            int[] gap = this.fight.aloft() ? SKY_LIGHTNING : SEA_LIGHTNING;
            this.lightningAt = now + this.fight.boss().scaledCooldown(gap[0] + this.fight.random().nextInt(gap[1] - gap[0] + 1));
            LivingEntity victim = this.lightningVictim();
            if (victim != null) {
                this.struckLast = victim.getUUID();
                return new LightningCall(this.fight, victim);
            }
        }
        if (this.fight.aloft() && now >= this.squidAt && !this.fight.running(SquidVolleyAttack.class)) {
            this.squidAt = now + this.fight.boss().scaledCooldown(LONE_SQUID[0] + this.fight.random().nextInt(LONE_SQUID[1] - LONE_SQUID[0] + 1));
            LivingEntity victim = this.fight.steeringTarget();
            if (victim != null) {
                return SquidVolleyAttack.lone(this.fight, victim);
            }
        }
        return null;
    }

    @Nullable
    private LivingEntity lightningVictim() {
        List<Player> players = this.fight.players();
        Player best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Player player : players) {
            if (player.isAutoSpinAttack() || !LightningCall.underSky(player)) {
                continue;
            }
            int score = (player.isFallFlying() ? 4 : 0) + (player.getUUID().equals(this.struckLast) && players.size() > 1 ? -2 : 0) + this.fight.random().nextInt(2);
            if (score > bestScore) {
                bestScore = score;
                best = player;
            }
        }
        return best;
    }

    private void offer(List<Choice> choices, Move move, double weight, @Nullable LivingEntity victim) {
        if (victim == null || move == this.last || this.fight.now() < this.ready.getOrDefault(move, 0L)) {
            return;
        }
        if (move == Move.DIVE && !this.fight.aloft() && this.leapt || move == Move.BELOW && this.fight.aloft()) {
            return;
        }
        choices.add(new Choice(move, weight, victim));
    }

    @Nullable
    private KrakenAttack draw(List<Choice> choices) {
        while (!choices.isEmpty()) {
            double total = 0.0D;
            for (Choice choice : choices) {
                total += choice.weight();
            }
            double roll = this.fight.random().nextDouble() * total;
            Choice picked = choices.get(choices.size() - 1);
            for (Choice choice : choices) {
                roll -= choice.weight();
                if (roll <= 0.0D) {
                    picked = choice;
                    break;
                }
            }
            KrakenAttack attack = this.make(picked.move(), picked.victim());
            if (attack.fits()) {
                this.leapt |= picked.move() == Move.DIVE && !this.fight.aloft();
                this.last = picked.move();
                this.ready.put(picked.move(), this.fight.now() + this.fight.boss().scaledCooldown(picked.move().restTicks));
                return attack;
            }
            choices.remove(picked);
        }
        return null;
    }

    private KrakenAttack make(Move move, LivingEntity victim) {
        return switch (move) {
            case LASH -> this.fight.aloft() && !victim.isFallFlying() ? new SwoopAttack(this.fight, victim) : new ArmLashAttack(this.fight, victim);
            case BELOW -> new FromBelowAttack(this.fight, victim);
            case SQUIDS -> new SquidVolleyAttack(this.fight, victim);
            case BOMB -> new BombThrowAttack(this.fight, victim);
            case SKIP -> new SkippingStoneAttack(this.fight, victim);
            case DIVE -> new DiveAttack(this.fight, victim);
        };
    }

    void save(CompoundTag tag) {
        tag.putInt("LastMove", this.last == null ? -1 : this.last.ordinal());
        tag.putBoolean("Leapt", this.leapt);
    }

    void load(CompoundTag tag) {
        int last = tag.contains("LastMove") ? tag.getInt("LastMove") : -1;
        this.last = last >= 0 && last < Move.values().length ? Move.values()[last] : null;
        this.leapt = tag.getBoolean("Leapt");
    }

    enum Move {
        LASH(0),
        BELOW(300),
        SQUIDS(160),
        BOMB(140),
        SKIP(100),
        DIVE(220);

        final int restTicks;

        Move(int restTicks) {
            this.restTicks = restTicks;
        }
    }

    private record Choice(Move move, double weight, LivingEntity victim) {
    }
}
