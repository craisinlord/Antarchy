package com.craisinlord.antarchy.content.entity.kraken;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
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
    private static final int LONG_REST_TICKS = 36;
    private static final int REST_SPREAD = 12;
    private static final int[] SEA_LIGHTNING = {200, 240};
    private static final int[] SKY_LIGHTNING = {120, 160};
    private static final int[] LONE_SQUID = {180, 280};
    private static final int FIRST_LIGHTNING_TICKS = 100;
    private static final int LESSON_PATIENCE_TICKS = 60;
    private static final int EXTRAS_AFTER = 2;
    private static final double ARTILLERY_BEFORE_LANDING = 1.9D;
    private static final Lesson[] SEA_LESSONS = {Lesson.LASH, Lesson.GRIP, Lesson.SQUIDS, Lesson.ARTILLERY, Lesson.BOMB, Lesson.SKIP, Lesson.BELOW, Lesson.DIVE};
    private static final Lesson[] SKY_LESSONS = {Lesson.GRIP, Lesson.SQUIDS, Lesson.ARTILLERY, Lesson.BOMB, Lesson.SKIP, Lesson.DIVE};
    private static final Lesson[] LAST_SEA_LESSONS = {Lesson.LASH, Lesson.GRIP, Lesson.SQUIDS, Lesson.BOMB, Lesson.SKIP, Lesson.BELOW};
    private static final Lesson[] NO_LESSONS = {};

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
    private final List<Lesson> left = new ArrayList<>();
    private int done;
    private int waited;

    KrakenChooser(KrakenFight fight) {
        this.fight = fight;
    }

    void stageChanged() {
        this.ready.clear();
        this.last = null;
        this.leapt = false;
        this.done = 0;
        this.waited = 0;
        this.left.clear();
        long now = this.fight.now();
        this.lightningAt = now + FIRST_LIGHTNING_TICKS;
        this.squidAt = now + LONE_SQUID[0];
        this.restUntil = now + REST_TICKS * 2L;
    }

    void rest() {
        int rest = this.last == null || this.last.big ? LONG_REST_TICKS : REST_TICKS;
        this.restUntil = this.fight.now() + this.fight.boss().scaledCooldown(rest + this.fight.random().nextInt(REST_SPREAD));
    }

    void sideDone() {
        long now = this.fight.now();
        int[] gap = this.lightningGap();
        this.lightningAt = Math.max(this.lightningAt, now + this.fight.boss().scaledCooldown(gap[0] / 3));
    }

    private int[] lightningGap() {
        return this.fight.stage() == KrakenStage.SEA ? SEA_LIGHTNING : SKY_LIGHTNING;
    }

    private Lesson[] lessons() {
        return switch (this.fight.stage()) {
            case SEA -> SEA_LESSONS;
            case SKY, LAST -> SKY_LESSONS;
            case LAST_SEA -> LAST_SEA_LESSONS;
            default -> NO_LESSONS;
        };
    }

    private void refill() {
        this.left.addAll(Arrays.asList(this.lessons()));
        this.left.removeIf(lesson -> lesson == Lesson.DIVE && this.leapt && !this.fight.aloft());
        for (int i = this.left.size() - 1; i > 0; i--) {
            Collections.swap(this.left, i, this.fight.random().nextInt(i + 1));
        }
        if (this.fight.stage() == KrakenStage.LAST_SEA && this.done == 0) {
            this.left.remove(Lesson.LASH);
            this.left.addFirst(Lesson.LASH);
        } else if (this.left.size() > 1 && this.left.getFirst().move == this.last) {
            Collections.swap(this.left, 0, this.left.size() - 1);
        }
    }

    @Nullable
    private KrakenAttack fromLeft(LivingEntity target) {
        if (this.left.isEmpty()) {
            this.refill();
        }
        Player furthest = this.fight.furthest();
        List<Lesson> order = new ArrayList<>(this.left);
        order.sort(Comparator.comparing(lesson -> lesson.move == this.last));
        for (Lesson next : order) {
            if (this.blocked(next.move)) {
                continue;
            }
            KrakenAttack attack = this.make(next, next == Lesson.BOMB && furthest != null ? furthest : target);
            if (attack.fits()) {
                return this.chosen(next, attack);
            }
        }
        if (++this.waited >= LESSON_PATIENCE_TICKS) {
            this.waited = 0;
            this.left.clear();
        }
        return null;
    }

    @Nullable
    private KrakenAttack reaching(Player away) {
        List<Lesson> answers = new ArrayList<>(List.of(Lesson.BOMB, Lesson.SQUIDS, Lesson.ARTILLERY));
        if (!this.fight.aloft()) {
            answers.add(0, Lesson.BELOW);
        }
        List<Lesson> fresh = answers.stream().filter(this.left::contains).toList();
        for (Lesson answer : fresh.isEmpty() ? answers : fresh) {
            if (answer.move == this.last || this.blocked(answer.move) || this.fight.now() < this.ready.getOrDefault(answer.move, 0L)) {
                continue;
            }
            KrakenAttack attack = this.make(answer, away);
            if (attack.fits()) {
                return this.chosen(answer, attack);
            }
        }
        return null;
    }

    private boolean blocked(Move move) {
        return move == Move.DIVE && !this.fight.aloft() && this.leapt || move == Move.BELOW && this.fight.aloft()
                || (move == Move.SQUIDS || move == Move.DIVE) && this.fight.running(LightningCall.class);
    }

    private KrakenAttack lash(LivingEntity victim, ArmLashAttack lash) {
        return this.fight.aloft() && !victim.isFallFlying() ? new SwoopAttack(this.fight, victim, lash) : lash;
    }

    private KrakenAttack chosen(Lesson lesson, KrakenAttack attack) {
        Move move = lesson.move;
        this.leapt |= move == Move.DIVE && !this.fight.aloft();
        this.last = move;
        this.done++;
        this.waited = 0;
        this.left.remove(lesson);
        this.ready.put(move, this.fight.now() + this.fight.boss().scaledCooldown(move.restTicks));
        if (lesson == Lesson.GRIP && this.fight.stage() == KrakenStage.LAST_SEA && !this.fight.sideBusy()) {
            LivingEntity target = this.fight.target();
            if (target != null) {
                double lands = ArmLashAttack.GRIP_LAND / this.fight.speed();
                this.fight.startSide(ArtilleryAttack.whileGripping(this.fight, target, Math.max(0.0D, lands - ARTILLERY_BEFORE_LANDING)));
            }
        }
        return attack;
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
        if (away != null) {
            this.far.remove(away.getUUID());
            KrakenAttack answer = this.reaching(away);
            if (answer != null) {
                return answer;
            }
        }
        return this.fromLeft(target);
    }

    @Nullable
    KrakenAttack extra() {
        if (this.done < EXTRAS_AFTER) {
            return null;
        }
        long now = this.fight.now();
        if (now >= this.lightningAt && !this.fight.running(SquidVolleyAttack.class) && !this.fight.running(DiveAttack.class)) {
            int[] gap = this.lightningGap();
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

    private KrakenAttack make(Lesson lesson, LivingEntity victim) {
        return switch (lesson) {
            case LASH -> this.lash(victim, new ArmLashAttack(this.fight, victim, false));
            case GRIP -> this.lash(victim, new ArmLashAttack(this.fight, victim, true));
            case BELOW -> new FromBelowAttack(this.fight, victim);
            case SQUIDS -> this.fight.stage() == KrakenStage.SEA && !this.ready.containsKey(Move.SQUIDS)
                    ? SquidVolleyAttack.first(this.fight, victim) : new SquidVolleyAttack(this.fight, victim);
            case BOMB -> new BombThrowAttack(this.fight, victim);
            case SKIP -> new SkippingStoneAttack(this.fight, victim);
            case DIVE -> new DiveAttack(this.fight, victim);
            case ARTILLERY -> ArtilleryAttack.full(this.fight, victim);
        };
    }

    void save(CompoundTag tag) {
        tag.putInt("LastMove", this.last == null ? -1 : this.last.ordinal());
        tag.putBoolean("Leapt", this.leapt);
        tag.putInt("Done", this.done);
        tag.putIntArray("Left", this.left.stream().mapToInt(Enum::ordinal).toArray());
    }

    void load(CompoundTag tag) {
        int last = tag.contains("LastMove") ? tag.getIntOr("LastMove", 0) : -1;
        this.last = last >= 0 && last < Move.values().length ? Move.values()[last] : null;
        this.leapt = tag.getBooleanOr("Leapt", false);
        this.done = tag.getIntOr("Done", EXTRAS_AFTER);
        this.left.clear();
        for (int lesson : tag.getIntArray("Left").orElse(new int[0])) {
            if (lesson >= 0 && lesson < Lesson.values().length) {
                this.left.add(Lesson.values()[lesson]);
            }
        }
    }

    enum Move {
        LASH(0, false),
        BELOW(300, true),
        SQUIDS(160, true),
        BOMB(140, true),
        SKIP(100, false),
        DIVE(220, true),
        ARTILLERY(240, true);

        final int restTicks;
        final boolean big;

        Move(int restTicks, boolean big) {
            this.restTicks = restTicks;
            this.big = big;
        }
    }

    private enum Lesson {
        LASH(Move.LASH),
        GRIP(Move.LASH),
        SQUIDS(Move.SQUIDS),
        BOMB(Move.BOMB),
        SKIP(Move.SKIP),
        BELOW(Move.BELOW),
        DIVE(Move.DIVE),
        ARTILLERY(Move.ARTILLERY);

        final Move move;

        Lesson(Move move) {
            this.move = move;
        }
    }
}
