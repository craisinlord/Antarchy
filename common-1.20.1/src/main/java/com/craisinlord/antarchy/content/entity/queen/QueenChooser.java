package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import java.util.Set;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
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
    private static final double HEAD_REST = 0.6D;
    private static final double BODY_REST = 0.8D;
    private static final double LOST_HEAD_PACE = 0.75D;
    private static final int OPENING_TICKS = 40;
    private static final int HABIT_WEIGHT = 2;
    private static final int WEIGHT_STEPS = 4;
    private static final int ANSWER_WEIGHT = 4;
    private static final int REMEMBERED = 3;
    private static final double UNDER_HER = 10.0D;
    private static final double FAR_OFF = 19.0D;
    private static final int PARTNER_PATIENCE_TICKS = 60;
    private static final double PARTNER_DELAY = 0.6D;
    private static final int READING_STAGE = 2;
    private static final int CALM_TICKS = 8;
    private static final int LESSON_GAP_TICKS = 16;
    private static final int FRESH_TICKS = 26;
    private static final int LESSON_PATIENCE_TICKS = 120;
    private static final int BIG_AFTER_TICKS = 20 * 15;
    private static final int THROW_BACK_TICKS = 500;
    private static final int COME_AFTER_TICKS = 160;
    private static final int LESSON_TRY_TICKS = 30;
    private static final int MOST_DODGING = 3;
    private static final int DODGING_TICKS = 240;
    private static final int ACROSS_COUNTS = 2;
    private static final int[] FLIP_BACK_AFTER = {Integer.MAX_VALUE, 90, 60, 35};
    private static final int[] FLIP_BACK_GAP = {0, 160, 120, 80};
    private static final int[] COME_SOONER = {0, 0, 30, 60};
    private static final int MOST_RUNE_KINDS = 2;
    private static final float HALFWAY = 0.5F;
    private static final int WAITING_TICKS = 100;
    private static final List<QueenAttacks> LESSONS = List.of(QueenAttacks.RAIN, QueenAttacks.SHELL, QueenAttacks.FOLD);
    private static final List<List<QueenAttacks>> PLATE_LESSONS = List.of(
            List.of(QueenAttacks.DROP, QueenAttacks.SINGULARITY, QueenAttacks.VOLLEY, QueenAttacks.FLIP, QueenAttacks.SWEEP),
            List.of(QueenAttacks.SLOW, QueenAttacks.DOORS, QueenAttacks.STOP),
            List.of(QueenAttacks.CLOSING));

    private final QueenFight fight;
    private final Map<QueenTrack, Long> ready = new EnumMap<>(QueenTrack.class);
    private final Map<QueenAttacks, Long> cooled = new EnumMap<>(QueenAttacks.class);
    private final Set<QueenAttacks> seen = EnumSet.noneOf(QueenAttacks.class);
    private final Deque<QueenAttacks> recent = new ArrayDeque<>();
    private final Map<UUID, Integer> farAway = new HashMap<>();
    private final Map<UUID, Integer> aloft = new HashMap<>();
    private final Map<UUID, Integer> beneath = new HashMap<>();
    private final Map<UUID, Integer> apart = new HashMap<>();
    @Nullable
    private QueenAttack firstTile;
    @Nullable
    private QueenAttacks waiting;
    private long waitingUntil;
    private int patterns;
    private int stops;
    private int openedStage = 1;
    private int frozenStage;
    private int knockedStage;
    @Nullable
    private UUID straggler;
    @Nullable
    private QueenAttacks partner;
    private long partnerFrom;
    private long partnerUntil;
    private int lesson;
    private long lessonAt;
    private int waited;
    private long calmUntil;
    private long bigFrom = -1L;
    private int dodged;
    private long flipBackAt;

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
        if (this.bigFrom < 0L) {
            this.bigFrom = now + BIG_AFTER_TICKS;
        }
        if (this.openedStage < boss.stage()) {
            this.open(boss.stage(), target);
            return;
        }
        if (this.obeying(now) || now < this.calmUntil) {
            return;
        }
        int dangers = 0;
        for (QueenAttack attack : this.fight.running()) {
            if (attack.dangerous()) {
                dangers++;
            }
        }
        if (dangers >= MOST_DANGERS || this.fight.running().size() >= this.slots() || this.calmAndFresh(now)) {
            return;
        }
        LivingEntity flier = this.flier();
        if (flier != null) {
            this.tryStart(QueenAttacks.GROUNDED, QueenTrack.CENTER, flier, now);
            return;
        }
        for (QueenAttack attack : this.fight.running()) {
            if (attack.exclusive()) {
                return;
            }
        }
        if (this.waiting != null) {
            if (!this.fight.running().isEmpty() && now < this.waitingUntil) {
                return;
            }
            QueenAttacks kind = this.waiting;
            this.waiting = null;
            if (this.fight.running().isEmpty() && this.allowed(kind) && this.startAnywhere(kind, now)) {
                return;
            }
        }
        if (this.leaping()) {
            if (this.partner != null && now >= this.partnerFrom && now <= this.partnerUntil) {
                this.startPartner(now);
            }
            return;
        }
        if (this.meetingNewTile()) {
            return;
        }
        LivingEntity hanger = this.hanger();
        if (hanger != null && this.free(QueenTrack.CENTER, now) && this.roomFor(QueenAttacks.FLIP) && this.tryStart(QueenAttacks.FLIP, QueenTrack.CENTER, hanger, now)) {
            this.beneath.put(hanger.getUUID(), 0);
            return;
        }
        if (this.hiding(target, now) && this.free(QueenTrack.CENTER, now) && this.roomFor(QueenAttacks.FLIP)
                && this.tryStart(QueenAttacks.FLIP, QueenTrack.CENTER, target, now)) {
            this.flipBackAt = now + FLIP_BACK_GAP[this.dodging()];
            this.apart.clear();
            return;
        }
        if (this.parted() && this.startAnywhere(QueenAttacks.CROSS, now)) {
            this.apart.clear();
            return;
        }
        if (this.lesson < this.lessons().size() && this.lessonReaches(target)) {
            this.teach(now);
            return;
        }
        if (this.partner != null) {
            if (now > this.partnerUntil) {
                this.partner = null;
            } else if (now >= this.partnerFrom && this.startPartner(now)) {
                return;
            }
        }
        ObjectArrayList<QueenTrack> tracks = new ObjectArrayList<>(List.of(QueenTrack.ALL));
        Util.shuffle(tracks, this.fight.random());
        for (QueenTrack track : tracks) {
            if (this.free(track, now) && this.startOn(track, now)) {
                return;
            }
        }
    }

    private int slots() {
        return this.fight.boss().stage() <= 1 ? 2 : 3;
    }

    private boolean leaping() {
        return this.fight.waving() || this.fight.running().stream().anyMatch(QueenAttack::jumps);
    }

    private boolean meetingNewTile() {
        return this.firstTile != null && this.fight.running().contains(this.firstTile);
    }

    private boolean fresh(QueenAttacks kind) {
        return this.fight.cage() != null && kind.ofPlates() && kind != QueenAttacks.CROSS && !this.seen.contains(kind);
    }

    private boolean calmAndFresh(long now) {
        if (this.fight.boss().stage() > 1) {
            return false;
        }
        for (QueenAttack attack : this.fight.running()) {
            if (attack.dangerous() && now - attack.began() < FRESH_TICKS) {
                return true;
            }
        }
        return false;
    }

    boolean reading() {
        return this.fight.boss().stage() >= READING_STAGE;
    }

    boolean taught() {
        return this.lesson >= this.lessons().size();
    }

    boolean knowsPatterns() {
        return this.patterns >= this.openedStage;
    }

    private List<QueenAttacks> lessons() {
        if (this.fight.cage() != null) {
            return PLATE_LESSONS.get(Math.min(this.openedStage, PLATE_LESSONS.size()) - 1);
        }
        return this.openedStage > 1 ? List.of() : LESSONS;
    }

    private boolean lessonReaches(LivingEntity target) {
        boolean across = this.fight.upOf(target) != this.fight.up();
        int stage = this.fight.boss().stage();
        while (!this.taught()) {
            QueenAttacks kind = this.lessons().get(this.lesson);
            if (kind == QueenAttacks.FLIP && this.seen.contains(kind)) {
                this.lesson++;
                continue;
            }
            if (kind == QueenAttacks.STOP && this.beforeHalf()) {
                return false;
            }
            if (kind == QueenAttacks.SHELL && !kind.reaches(across, stage) || kind.law != null && this.fight.boss().broken(QueenHead.of(kind.law))) {
                this.lesson++;
                continue;
            }
            if (!kind.reaches(across, stage) && this.fight.cage() != null && ++this.waited >= LESSON_PATIENCE_TICKS) {
                this.lesson++;
                this.waited = 0;
                continue;
            }
            return kind.reaches(across, stage);
        }
        return false;
    }

    private boolean beforeHalf() {
        QueenEntity boss = this.fight.boss();
        return boss.getHealth() > boss.getMaxHealth() * HALFWAY;
    }

    private boolean untaught(QueenAttacks kind) {
        if (kind == QueenAttacks.FLIP && (this.dodging() > 0 || this.seen.contains(kind))) {
            return false;
        }
        return kind.ofPlates() && this.lessons().indexOf(kind) >= this.lesson;
    }

    boolean stopsMost() {
        return this.stops++ > 0;
    }

    private boolean parted() {
        LivingEntity target = this.fight.target();
        return this.fight.cage() != null && target != null && QueenAttacks.CROSS.unlocked(this.openedStage) && !this.untaught(QueenAttacks.CROSS)
                && this.apart.getOrDefault(target.getUUID(), 0) >= COME_AFTER_TICKS - COME_SOONER[this.dodging()];
    }

    int dodging() {
        return this.fight.cage() == null ? 0 : Math.min(MOST_DODGING, this.dodged / DODGING_TICKS);
    }

    private boolean hiding(LivingEntity target, long now) {
        return this.fight.cage() != null && now >= this.flipBackAt
                && this.apart.getOrDefault(target.getUUID(), 0) >= FLIP_BACK_AFTER[this.dodging()];
    }

    @Nullable
    private LivingEntity hanger() {
        if (this.fight.cage() == null || !this.fight.boss().upsideDown() || this.untaught(QueenAttacks.FLIP)) {
            return null;
        }
        for (LivingEntity foe : this.fight.foes()) {
            if (this.beneath.getOrDefault(foe.getUUID(), 0) >= THROW_BACK_TICKS) {
                return foe;
            }
        }
        return null;
    }

    private boolean startAnywhere(QueenAttacks kind, long now) {
        for (QueenTrack track : QueenTrack.ALL) {
            if (kind.on(track, this.fight.boss()) && this.free(track, now) && this.tryStart(kind, track, this.aimFor(kind), now)) {
                return true;
            }
        }
        return false;
    }

    private boolean obeying(long now) {
        for (QueenAttack attack : this.fight.running()) {
            if (attack instanceof FrozenMoment) {
                return true;
            }
        }
        QueenOpening opening = this.fight.boss().openingAt(now);
        return opening != QueenOpening.NONE && opening != QueenOpening.BODY;
    }

    private void teach(long now) {
        if (!this.fight.running().isEmpty() || now < this.lessonAt) {
            return;
        }
        QueenAttacks kind = this.lessons().get(this.lesson);
        for (QueenTrack track : QueenTrack.ALL) {
            if (kind.on(track, this.fight.boss()) && this.free(track, now) && this.roomFor(kind) && this.tryStart(kind, track, this.fight.target(), now)) {
                this.lesson++;
                this.waited = 0;
                this.lessonAt = now + LESSON_GAP_TICKS;
                return;
            }
        }
        if (++this.waited >= LESSON_TRY_TICKS) {
            this.lesson++;
            this.waited = 0;
        }
    }

    private boolean free(QueenTrack track, long now) {
        QueenHead head = track.head();
        if (head != null && this.fight.boss().broken(head)) {
            return false;
        }
        if (track == QueenTrack.BODY && this.fight.boss().stage() <= 1 && this.headsRunning() > 0) {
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
        if (this.obeying(now) || !kind.unlocked(this.fight.boss().stage()) || now < this.cooled.getOrDefault(kind, 0L) || !this.allowed(kind)) {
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
            QueenAttacks picked = options.get(options.size() - 1);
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
        if (this.fight.cage() != null) {
            return this.weighInCage(kind, target);
        }
        if (!this.reading()) {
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

    private int weighInCage(QueenAttacks kind, LivingEntity target) {
        if (kind == this.recent.peekLast()) {
            return 0;
        }
        QueenHabits habits = this.fight.habits();
        boolean across = this.fight.upOf(target) != this.fight.up();
        if (kind == QueenAttacks.FLIP && !across && this.dodging() > 0) {
            return 1;
        }
        double away = target.position().subtract(this.fight.boss().position()).horizontalDistance();
        boolean answers = switch (kind) {
            case DROP -> across || away < UNDER_HER || habits.hugging(target);
            case BITE -> away < UNDER_HER;
            case SWEEP -> away > FAR_OFF || habits.backing(target);
            case VOLLEY -> across || habits.strafing(target);
            case RAIN -> across || this.fight.manticores() > 0;
            case FLIP -> across && this.dodging() > 0;
            default -> false;
        };
        int weight = kind.weight * WEIGHT_STEPS * (answers ? ANSWER_WEIGHT : 1);
        return Math.max(1, this.recent.contains(kind) ? weight / WEIGHT_STEPS : weight);
    }

    private boolean allowed(QueenAttacks kind) {
        QueenEntity boss = this.fight.boss();
        if (this.fight.cage() != null && kind == QueenAttacks.PACK && boss.stage() <= 1 && this.seen.contains(kind)) {
            return false;
        }
        if (kind == QueenAttacks.CROSS && this.fight.now() < this.flipBackAt) {
            return false;
        }
        if (kind.ofPlates() && (this.fight.cage() == null || this.untaught(kind))) {
            return false;
        }
        LivingEntity aimed = this.aimFor(kind);
        if (this.fight.cage() != null && aimed != null && !kind.reaches(this.fight.upOf(aimed) != this.fight.up(), boss.stage())) {
            return false;
        }
        if (this.fight.cage() != null && (!kind.inCage() || !this.roomFor(kind))) {
            return false;
        }
        if ((kind == QueenAttacks.FROZEN || kind == QueenAttacks.PACK || kind == QueenAttacks.FLIGHT || kind == QueenAttacks.SINGULARITY)
                && this.fight.now() < this.bigFrom) {
            return false;
        }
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

    private boolean roomFor(QueenAttacks kind) {
        QueenCagePlates plates = this.fight.plates();
        if (plates == null) {
            return true;
        }
        Set<QueenCagePlates.Rune> live = plates.liveRunes();
        if (kind == QueenAttacks.PATTERN) {
            return live.isEmpty() && !plates.moving();
        }
        QueenCagePlates.Rune rune = kind.rune();
        if (rune == null) {
            return true;
        }
        return live.contains(rune) || live.size() < (kind.law == QueenHead.Law.TIME ? MOST_RUNE_KINDS + 1 : MOST_RUNE_KINDS);
    }

    private boolean tryStart(QueenAttacks kind, QueenTrack track, @Nullable LivingEntity target, long now) {
        if (target == null) {
            return false;
        }
        QueenAttack attack = kind.make(this.fight, target, track.head());
        if (!attack.fits() || !this.fight.canWarnAt(attack.firstWarning(now))) {
            return false;
        }
        if ((attack.exclusive() || this.fresh(kind)) && !this.fight.running().isEmpty()) {
            this.waiting = kind;
            this.waitingUntil = now + WAITING_TICKS;
            return true;
        }
        for (QueenTrack used : attack.tracks()) {
            if (this.fight.busy(used)) {
                return false;
            }
        }
        if (this.fresh(kind)) {
            this.firstTile = attack;
        }
        this.seen.add(kind);
        this.recent.addLast(kind);
        if (this.recent.size() > REMEMBERED) {
            this.recent.removeFirst();
        }
        this.fight.start(attack);
        this.cooled.put(kind, now + this.ticks(kind.cooldown));
        if (attack instanceof ThreeHeads) {
            this.cooled.put(QueenAttacks.VOLLEY, now + this.ticks(ThreeHeads.REST_SECONDS));
            this.cooled.put(QueenAttacks.RAIN, now + this.ticks(ThreeHeads.REST_SECONDS));
        }
        if (kind == this.partner) {
            this.partner = null;
        } else if (this.fight.cage() != null) {
            this.partner = this.taught() || kind == QueenAttacks.SINGULARITY ? kind.partner(true) : null;
            this.partnerFrom = now + this.ticks(attack.settles());
            this.partnerUntil = this.partnerFrom + PARTNER_PATIENCE_TICKS;
        } else if (kind.partner(false) != null && this.reading()) {
            this.partner = kind.partner(false);
            this.partnerFrom = now + this.ticks(PARTNER_DELAY);
            this.partnerUntil = now + this.ticks(kind.partnerWindow());
        }
        if (kind == QueenAttacks.PATTERN) {
            this.patterns = this.openedStage;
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
        if (this.fight.boss().stage() <= 1 && attack.dangerous()) {
            this.calmUntil = Math.max(this.calmUntil, now + CALM_TICKS);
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
        this.lesson = 0;
        this.waited = 0;
        this.waiting = null;
        if (this.fight.cage() != null) {
            this.fight.start(stage == 2 ? new TearOpening(this.fight, target) : new CageCracks(this.fight, target));
        } else {
            this.fight.start(stage == 2 ? new TornOpener(this.fight, target) : new UnboundOpener(this.fight, target));
        }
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
        LivingEntity hunted = this.fight.target();
        if (this.fight.cage() != null && hunted instanceof Player) {
            boolean across = this.fight.upOf(hunted) != this.fight.up();
            this.dodged = Math.max(0, Math.min((MOST_DODGING + 1) * DODGING_TICKS, this.dodged + (across ? ACROSS_COUNTS : -1)));
        }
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
            if (this.fight.cage() != null) {
                count(this.beneath, id, this.fight.upOf(foe) < 0.0D);
                count(this.apart, id, this.fight.upOf(foe) != this.fight.up());
            }
            if (foe instanceof Player player && this.reallyFlying(player)) {
                this.aloft.merge(id, 1, Integer::sum);
            } else {
                this.aloft.remove(id);
            }
        }
        this.farAway.keySet().retainAll(seen);
        this.aloft.keySet().retainAll(seen);
        this.beneath.keySet().retainAll(seen);
        this.apart.keySet().retainAll(seen);
    }

    private static void count(Map<UUID, Integer> ticks, UUID id, boolean counts) {
        if (counts) {
            ticks.merge(id, 1, Integer::sum);
        } else {
            ticks.remove(id);
        }
    }

    private boolean reallyFlying(Player player) {
        if (!player.isFallFlying() && !player.getAbilities().flying) {
            return false;
        }
        double side = this.fight.upOf(player);
        return (player.getY() - this.fight.ground(player.position(), side).y) * side > FLIER_HEIGHT;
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
        this.beneath.clear();
        this.apart.clear();
        this.seen.clear();
        this.recent.clear();
        this.firstTile = null;
        this.waiting = null;
        this.patterns = 0;
        this.stops = 0;
        this.openedStage = 1;
        this.frozenStage = 0;
        this.knockedStage = 0;
        this.straggler = null;
        this.partner = null;
        this.partnerUntil = 0L;
        this.lesson = 0;
        this.lessonAt = 0L;
        this.waited = 0;
        this.calmUntil = 0L;
        this.bigFrom = -1L;
        this.dodged = 0;
        this.flipBackAt = 0L;
    }

    public void save(CompoundTag tag) {
        tag.putInt("OpenedStage", this.openedStage);
        tag.putInt("FrozenStage", this.frozenStage);
        tag.putInt("KnockedStage", this.knockedStage);
        tag.putInt("Lesson", this.lesson);
    }

    public void load(CompoundTag tag) {
        this.openedStage = Math.max(1, tag.getInt("OpenedStage"));
        this.frozenStage = tag.getInt("FrozenStage");
        this.knockedStage = tag.getInt("KnockedStage");
        this.lesson = tag.getInt("Lesson");
    }
}
