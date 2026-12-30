package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class HerculesChooser {
    private static final String KEY = "HerculesFight";
    private static final Move[] INTRO = {Move.RUN, Move.THROW, Move.SLAMS};
    private static final double ENGAGE_RANGE = 32.0D;
    private static final double SLAM_RANGE = 17.0D;
    private static final double THROW_RANGE = 28.0D;
    private static final double TALLEST_STEP = 5.0D;
    private static final int SHORTEST_REST = 6;
    private static final int REST_SPREAD = 6;
    private static final double LATE_REST = 0.6D;
    private static final int RAID_GAP = 2;
    private static final int RAID_OVERDUE = 4;
    private static final int OPENING_REST = 10;
    private static final int RETRY_TICKS = 10;
    private static final int SEASONED_ROCK_TICKS = 260;
    private static final int LIFT_PAUSE = 2;
    private static final int FRESH_TICKS = 5;
    private static final int STRANDED_TICKS = 60;
    private static final int STRANDED_RETRY = 30;
    private static final double REGROUP_RANGE = 48.0D;

    private final HerculesFight fight;
    private final HerculesBeetleEntity boss;
    private int rest = OPENING_REST;
    private int introStep;
    @Nullable
    private Move last;
    private Trick lastTrick = Trick.NONE;
    private int openedStage = 1;
    private boolean runSoon;
    private int movesSinceLift = LIFT_PAUSE;
    private int movesSinceRaid;
    private boolean jabbed;
    private int stranded;

    HerculesChooser(HerculesFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    Trick lastTrick() {
        return this.lastTrick;
    }

    void learn(Trick trick) {
        this.lastTrick = trick;
    }

    void wantRun() {
        this.runSoon = true;
    }

    void rest() {
        int ticks = SHORTEST_REST + this.fight.random().nextInt(REST_SPREAD);
        double late = this.boss.stage() >= 2 ? LATE_REST : 1.0D;
        this.rest = Math.max(3, (int) (ticks * this.boss.fightPace() * late));
    }

    @Nullable
    HerculesAttack tick() {
        HerculesAttack regroup = this.regroupIfStranded();
        if (regroup != null) {
            return regroup;
        }
        if (!this.boss.hasWoken()) {
            LivingEntity target = this.boss.getTarget();
            boolean close = target != null && this.boss.distanceToSqr(target) < ENGAGE_RANGE * ENGAGE_RANGE
                    && Math.abs(target.getY() - this.boss.getY()) < TALLEST_STEP;
            boolean fresh = this.boss.tickCount < FRESH_TICKS;
            if (!close || !fresh && !this.boss.readyToFight()) {
                return null;
            }
            WakeSequence wake = new WakeSequence(this.fight, fresh);
            this.fight.lookAgain();
            return wake.prepare() ? wake : null;
        }
        if (this.rest > 0) {
            this.rest--;
            return this.jabIfClose();
        }
        LivingEntity target = this.boss.getTarget();
        if (target == null || !this.boss.readyToFight()) {
            return null;
        }
        double distance = this.boss.distanceTo(target);
        if (distance > ENGAGE_RANGE || Math.abs(target.getY() - this.boss.getY()) > TALLEST_STEP) {
            return null;
        }
        this.fight.lookAgainIfStale();
        for (Move move : this.order(distance)) {
            HerculesAttack attack = this.make(move);
            if (attack.prepare()) {
                this.took(move);
                return attack;
            }
        }
        this.rest = RETRY_TICKS;
        return null;
    }

    @Nullable
    private HerculesAttack regroupIfStranded() {
        LivingEntity target = this.boss.getTarget();
        if (target == null || this.boss.distanceTo(target) > REGROUP_RANGE
                || this.boss.readyToFight() && Math.abs(target.getY() - this.boss.getY()) <= TALLEST_STEP) {
            this.stranded = 0;
            return null;
        }
        if (++this.stranded < STRANDED_TICKS || !this.boss.canRegroup()) {
            return null;
        }
        this.stranded = STRANDED_TICKS - STRANDED_RETRY;
        HerculesAttack regroup = new Regroup(this.fight);
        return regroup.prepare() ? regroup : null;
    }

    @Nullable
    private HerculesAttack jabIfClose() {
        LivingEntity target = this.boss.getTarget();
        if (this.jabbed || this.boss.stage() < 2 && this.rest > 2 || target == null || !this.boss.readyToFight()
                || this.boss.distanceTo(target) > HornJab.REACH || Math.abs(target.getY() - this.boss.getY()) > TALLEST_STEP) {
            return null;
        }
        HerculesAttack jab = new HornJab(this.fight, target);
        if (!jab.prepare()) {
            return null;
        }
        this.jabbed = true;
        return jab;
    }

    private HerculesAttack make(Move move) {
        return switch (move) {
            case RUN -> new WreckingRun(this.fight, this.boss.frenzied() ? 3 : 2);
            case THROW -> new RockThrow(this.fight);
            case SLAMS -> new SlamAttack(this.fight);
            case RAID -> new AirRaid(this.fight);
            case BURROW -> new BurrowAttack(this.fight);
            case LIFT -> new BigLift(this.fight);
            case SMASH -> new RockSmash(this.fight);
        };
    }

    private void took(Move move) {
        this.jabbed = false;
        this.last = move;
        this.runSoon = move == Move.BURROW || this.runSoon && (move == Move.RAID || move == Move.LIFT);
        this.movesSinceLift = move == Move.LIFT ? 0 : this.movesSinceLift + 1;
        this.movesSinceRaid = move == Move.RAID ? 0 : this.movesSinceRaid + 1;
        if (this.introStep < INTRO.length && move == INTRO[this.introStep]) {
            this.introStep++;
        }
        if (move == Move.BURROW && this.boss.stage() == 2 || move == Move.LIFT) {
            this.openedStage = Math.max(this.openedStage, this.boss.stage());
        }
    }

    private List<Move> order(double distance) {
        List<Move> order = new ArrayList<>();
        int stage = this.boss.stage();
        if (stage == 3 && this.openedStage < 3) {
            order.add(Move.LIFT);
        } else if (stage == 2 && this.openedStage < 2) {
            order.add(Move.BURROW);
        } else if (stage == 1 && this.introStep < INTRO.length) {
            order.add(INTRO[this.introStep]);
        }
        if (stage == 3 && this.movesSinceLift >= LIFT_PAUSE) {
            order.add(Move.LIFT);
        }
        if (stage >= 2 && this.last == Move.THROW) {
            order.add(Move.SMASH);
        }
        if (this.movesSinceRaid >= RAID_OVERDUE) {
            order.add(Move.RAID);
        }
        if (this.runSoon) {
            order.add(this.last == Move.RUN ? Move.SLAMS : Move.RUN);
        }
        List<Move> pool = new ArrayList<>();
        List<HerculesRockEntity> standing = this.fight.placed(HerculesRockShape.SLAB);
        boolean seasoned = !standing.isEmpty() && standing.getFirst().age() > SEASONED_ROCK_TICKS;
        this.add(pool, Move.RUN, 3);
        this.add(pool, Move.THROW, distance > SLAM_RANGE ? 5 : 3);
        this.add(pool, Move.SLAMS, distance <= SLAM_RANGE ? 4 : 0);
        this.add(pool, Move.RAID, this.movesSinceRaid < RAID_GAP ? 0 : seasoned ? 6 : 3);
        this.add(pool, Move.BURROW, stage >= 2 ? 3 : 0);
        this.add(pool, Move.SMASH, stage >= 2 && !standing.isEmpty() ? 5 : 0);
        while (!pool.isEmpty()) {
            Move pick = pool.get(this.fight.random().nextInt(pool.size()));
            order.add(pick);
            pool.removeIf(move -> move == pick);
        }
        order.removeIf(move -> move == this.last || move == Move.SLAMS && distance > SLAM_RANGE
                || move == Move.THROW && (distance > THROW_RANGE || !this.canThrow()));
        if (this.last != null && this.last != Move.LIFT && this.last != Move.BURROW && (this.last != Move.THROW || this.canThrow())) {
            order.add(this.last);
        }
        return order;
    }

    private void add(List<Move> pool, Move move, int weight) {
        for (int i = 0; i < weight; i++) {
            pool.add(move);
        }
    }

    private boolean canThrow() {
        Vec3 at = this.boss.position();
        return this.fight.terrain().headroom(at.x, at.z, at.y, 10.0D) >= RockThrow.HEADROOM + 1.0D;
    }

    public void save(ValueOutput output) {
        CompoundTag saved = new CompoundTag();
        saved.putInt("Intro", this.introStep);
        saved.putInt("Last", this.last == null ? -1 : this.last.ordinal());
        saved.putInt("Trick", this.lastTrick.ordinal());
        saved.putInt("Opened", this.openedStage);
        saved.putBoolean("RunSoon", this.runSoon);
        saved.putInt("SinceLift", this.movesSinceLift);
        saved.putInt("SinceRaid", this.movesSinceRaid);
        output.store(KEY, CompoundTag.CODEC, saved);
    }

    public void load(ValueInput input) {
        CompoundTag saved = input.read(KEY, CompoundTag.CODEC).orElseGet(CompoundTag::new);
        if (saved.isEmpty()) {
            return;
        }
        this.introStep = saved.getIntOr("Intro", 0);
        int move = saved.getIntOr("Last", 0);
        this.last = move < 0 || move >= Move.values().length ? null : Move.values()[move];
        this.lastTrick = Trick.values()[Math.clamp(saved.getIntOr("Trick", 0), 0, Trick.values().length - 1)];
        this.openedStage = Math.max(1, saved.getIntOr("Opened", 0));
        this.runSoon = saved.getBooleanOr("RunSoon", false);
        this.movesSinceLift = saved.getIntOr("SinceLift", 0);
        this.movesSinceRaid = saved.getIntOr("SinceRaid", 0);
    }

    public enum Move {
        RUN,
        THROW,
        SLAMS,
        RAID,
        BURROW,
        LIFT,
        SMASH
    }

    public enum Trick {
        NONE,
        LEDGE,
        ROCK
    }
}
