package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class EmperorChooser {
    public static final double FAR_DISTANCE = 10.0D;
    public static final int FAR_TICKS = 60;
    private static final Move[] OPENERS = {Move.TAIL, Move.TOSS, Move.STONE};
    private static final int REST_TICKS = 12;
    private static final int REST_SPREAD = 8;
    private static final int FIRST_REST_TICKS = 16;
    private static final int OPENER_PATIENCE_TICKS = 100;
    private static final double SENSES = 40.0D;
    private static final int RETRY_TICKS = 10;

    private final EmperorFight fight;
    private final EmperorScorpionEntity boss;
    private final Map<UUID, Integer> far = new HashMap<>();
    private final Map<Move, Long> ready = new EnumMap<>(Move.class);
    @Nullable
    private Move last;
    private int opener;
    private int waited;
    private long restUntil;

    EmperorChooser(EmperorFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    public void reset() {
        this.far.clear();
        this.ready.clear();
        this.last = null;
        this.opener = 0;
        this.waited = 0;
        this.restUntil = 0L;
    }

    void rest() {
        int ticks = this.last == null ? FIRST_REST_TICKS : REST_TICKS + this.fight.random().nextInt(REST_SPREAD);
        this.restUntil = this.fight.now() + this.boss.restTicks(this.fight.ticks(ticks / EmperorFight.TICKS));
    }

    public void watch() {
        List<Player> players = this.fight.players();
        for (Player player : players) {
            if (player.distanceTo(this.boss) > FAR_DISTANCE) {
                this.far.merge(player.getUUID(), 1, Integer::sum);
            } else {
                this.far.remove(player.getUUID());
            }
        }
        this.far.keySet().removeIf(id -> players.stream().noneMatch(player -> player.getUUID().equals(id)));
    }

    @Nullable
    public Player farthestLongest() {
        Player longest = null;
        int most = FAR_TICKS - 1;
        for (Player player : this.fight.players()) {
            int ticks = this.far.getOrDefault(player.getUUID(), 0);
            if (ticks > most) {
                most = ticks;
                longest = player;
            }
        }
        return longest;
    }

    @Nullable
    EmperorAttack tick() {
        if (this.boss.phaseWaiting()) {
            return this.phaseOpener();
        }
        LivingEntity target = this.fight.target();
        if (target == null || this.fight.now() < this.restUntil || this.boss.isReturning()) {
            return null;
        }
        if (this.fight.upsideDown()) {
            CeilingSwipe swipe = new CeilingSwipe(this.fight);
            return swipe.fits() ? swipe : null;
        }
        this.fight.lookAgainIfStale();
        Player away = this.farthestLongest();
        EmperorAttack next = away != null ? this.answerDistance(target, away) : null;
        if (next == null) {
            next = this.pick(target);
        }
        return next;
    }

    @Nullable
    private EmperorAttack phaseOpener() {
        if (this.boss.stage() >= EmperorScorpionEntity.LAST_STAGE) {
            this.last = null;
            return new MoltAttack(this.fight);
        }
        LivingEntity target = this.fight.target();
        if (target == null) {
            return null;
        }
        this.fight.lookAgainIfStale();
        this.boss.courtSeen();
        CourtAttack court = new CourtAttack(this.fight);
        return !this.fight.upsideDown() && court.fits() ? this.take(Move.COURT, court) : null;
    }

    @Nullable
    private EmperorAttack answerDistance(LivingEntity target, Player away) {
        List<Choice> choices = new ArrayList<>();
        double distance = target.distanceTo(this.boss);
        if (away.distanceTo(this.boss) <= SENSES) {
            this.offer(choices, Move.HUNT, 4.0D, away, distance);
        }
        if (distance > FAR_DISTANCE) {
            this.offer(choices, Move.CAGE, 3.0D, away, distance);
            this.offer(choices, Move.SPIT, 2.5D, away, distance);
        }
        return this.draw(choices);
    }

    @Nullable
    private EmperorAttack pick(LivingEntity target) {
        double distance = target.distanceTo(this.boss);
        if (this.opener < OPENERS.length) {
            Move move = OPENERS[this.opener];
            if (move == Move.STONE && this.small() == 0 || this.boss.stage() >= EmperorScorpionEntity.LAST_STAGE) {
                this.opener++;
                return null;
            }
            EmperorAttack attack = distance <= move.reach ? this.make(move, null) : null;
            if (attack != null && attack.fits()) {
                this.opener++;
                this.waited = 0;
                return this.take(move, attack);
            }
            this.retryLater();
            this.waited += RETRY_TICKS;
            if (this.waited < OPENER_PATIENCE_TICKS) {
                return null;
            }
            this.waited = 0;
            this.opener++;
        }
        List<Choice> choices = new ArrayList<>();
        boolean molted = this.boss.stage() >= EmperorScorpionEntity.LAST_STAGE;
        this.offer(choices, Move.SNAP, 3.0D, null, distance);
        this.offer(choices, Move.TAIL, 2.5D, null, distance);
        this.offer(choices, Move.CAGE, molted ? 2.0D : 3.0D, null, distance);
        this.offer(choices, Move.SPIT, 1.3D, null, distance);
        if (molted) {
            this.offer(choices, Move.LAST_STING, 4.5D, null, distance);
        } else {
            this.offer(choices, Move.TOSS, 2.5D, null, distance);
            this.offer(choices, Move.STONE, 5.0D, null, distance);
            if (this.boss.stage() == 2) {
                this.offer(choices, Move.COURT, 2.5D, null, distance);
            }
        }
        return this.draw(choices);
    }

    private int small() {
        return this.fight.small().limit();
    }

    private void offer(List<Choice> choices, Move move, double weight, @Nullable LivingEntity victim, double distance) {
        if (move != this.last && distance <= move.reach && this.fight.now() >= this.ready.getOrDefault(move, 0L) && this.enough(move)) {
            choices.add(new Choice(move, weight, victim));
        }
    }

    private boolean enough(Move move) {
        return this.fight.small().available().size() >= move.helpers && (move != Move.STONE || this.small() > 0);
    }

    @Nullable
    private EmperorAttack draw(List<Choice> choices) {
        while (!choices.isEmpty()) {
            double total = 0.0D;
            for (Choice choice : choices) {
                total += choice.weight();
            }
            double roll = this.fight.random().nextDouble() * total;
            Choice picked = choices.getLast();
            for (Choice choice : choices) {
                roll -= choice.weight();
                if (roll <= 0.0D) {
                    picked = choice;
                    break;
                }
            }
            EmperorAttack attack = this.make(picked.move(), picked.victim());
            if (attack.fits()) {
                return this.take(picked.move(), attack);
            }
            choices.remove(picked);
            if (choices.isEmpty()) {
                this.retryLater();
            }
        }
        return null;
    }

    private void retryLater() {
        this.restUntil = Math.max(this.restUntil, this.fight.now() + RETRY_TICKS);
    }

    private EmperorAttack take(Move move, EmperorAttack attack) {
        this.last = move;
        int wait = move == Move.STONE ? Math.max(1, AntarchySettings.emperorScorpionHardenCooldownTicks()) : move.restTicks;
        this.ready.put(move, this.fight.now() + wait);
        return attack;
    }

    private EmperorAttack make(Move move, @Nullable LivingEntity victim) {
        return switch (move) {
            case SNAP -> new SnapAttack(this.fight);
            case TAIL -> new TailDuelAttack(this.fight);
            case CAGE -> new ClawCageAttack(this.fight);
            case TOSS -> new TossAttack(this.fight);
            case SPIT -> new SpitAttack(this.fight);
            case HUNT -> new HuntAttack(this.fight, victim != null ? victim : this.fight.target());
            case STONE -> new StoneAttack(this.fight);
            case COURT -> new CourtAttack(this.fight);
            case LAST_STING -> new LastStingAttack(this.fight);
        };
    }

    public void save(CompoundTag tag) {
        tag.putInt("Opener", this.opener);
    }

    public void load(CompoundTag tag) {
        this.opener = Mth.clamp(tag.getInt("Opener"), 0, OPENERS.length);
    }

    enum Move {
        SNAP(9.0D, 0, 0),
        TAIL(10.0D, 0, 0),
        CAGE(16.0D, 0, 240),
        TOSS(14.0D, 2, 200),
        SPIT(24.0D, 0, 120),
        HUNT(40.0D, 2, 0),
        STONE(12.0D, 0, 1200),
        COURT(16.0D, 0, 900),
        LAST_STING(14.0D, 0, 0);

        final double reach;
        final int helpers;
        final int restTicks;

        Move(double reach, int helpers, int restTicks) {
            this.reach = reach;
            this.helpers = helpers;
            this.restTicks = restTicks;
        }
    }

    private record Choice(Move move, double weight, @Nullable LivingEntity victim) {
    }
}
