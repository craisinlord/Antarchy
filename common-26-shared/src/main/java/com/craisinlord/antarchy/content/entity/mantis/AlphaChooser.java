package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public final class AlphaChooser {
    private static final String KEY = "AlphaFight";
    private static final double ENGAGE_RANGE = 34.0D;
    private static final double WAKE_RANGE = 24.0D;
    private static final double FAR = 9.0D;
    private static final double TALLEST_STEP = 14.0D;
    private static final int OPENING_REST = 12;
    private static final int SHORTEST_REST = 20;
    private static final int REST_SPREAD = 14;
    private static final int FIGHTING_REST = 34;
    private static final int RETRY = 10;
    private static final int LONGEST_RETRY = 40;
    private static final double LATER_PACE = 0.8D;
    private static final int STRANDED_TICKS = 40;
    private static final int STRANDED_RETRY = 20;
    private static final double REGROUP_RANGE = 48.0D;

    private final AlphaFight fight;
    private final AlphaMantisEntity boss;
    private int rest = OPENING_REST;
    private int introStep;
    private int openedStage = 1;
    private boolean chainNext = true;
    private int retry = RETRY;
    @Nullable
    private Move last;
    private int stranded;

    AlphaChooser(AlphaFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    void rest() {
        double ticks = SHORTEST_REST + this.fight.random().nextInt(REST_SPREAD);
        if (this.fight.colony().fighting()) {
            ticks += FIGHTING_REST;
        }
        if (this.boss.stage() > 1) {
            ticks *= LATER_PACE;
        }
        if (this.boss.isGlimmerEcho()) {
            ticks *= AntarchySettings.glimmerAlphaMantisCooldownMultiplier();
        }
        this.rest = Math.max(6, (int) ticks);
    }

    public void reset() {
        this.rest = OPENING_REST;
        this.introStep = 0;
        this.openedStage = 1;
        this.chainNext = true;
        this.retry = RETRY;
        this.last = null;
    }

    @Nullable
    AlphaAttack tick() {
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            return null;
        }
        double distance = AlphaFight.flatDistance(foe.position(), this.boss.position());
        AlphaAttack regroup = this.regroupIfStranded(foe, distance);
        if (regroup != null) {
            return regroup;
        }
        if (distance > ENGAGE_RANGE || Math.abs(foe.getY() - this.boss.getY()) > TALLEST_STEP) {
            return null;
        }
        if (!this.boss.hasWoken()) {
            boolean fresh = this.boss.isFresh();
            if (!fresh && (distance > WAKE_RANGE || !this.boss.readyToFight())) {
                return null;
            }
            Arrival arrival = new Arrival(this.fight, fresh);
            this.fight.lookAgain();
            return arrival.prepare() ? arrival : null;
        }
        if (this.rest > 0) {
            this.rest--;
            return null;
        }
        if (!this.boss.readyToFight()) {
            return null;
        }
        this.fight.lookAgainIfStale();
        AlphaAttack opener = this.opener();
        if (opener != null && opener.prepare()) {
            this.retry = RETRY;
            return opener;
        }
        for (Move move : this.order(distance)) {
            AlphaAttack attack = this.make(move);
            if (attack.prepare()) {
                this.took(move);
                this.retry = RETRY;
                return attack;
            }
        }
        this.rest = this.retry;
        this.retry = Math.min(this.retry * 2, LONGEST_RETRY);
        return null;
    }

    @Nullable
    private AlphaAttack regroupIfStranded(LivingEntity foe, double distance) {
        if (this.boss.isFresh() || distance > REGROUP_RANGE
                || this.boss.readyToFight() && Math.abs(foe.getY() - this.boss.getY()) <= TALLEST_STEP) {
            this.stranded = 0;
            return null;
        }
        if (++this.stranded < STRANDED_TICKS) {
            return null;
        }
        this.stranded = STRANDED_TICKS - STRANDED_RETRY;
        AlphaAttack regroup = new Regroup(this.fight);
        if (regroup.prepare()) {
            return regroup;
        }
        if (!this.boss.hasWoken() || !this.boss.isInWater()) {
            return null;
        }
        AlphaAttack cuts = new FlyingCuts(this.fight, 3, false);
        return cuts.prepare() ? cuts : null;
    }

    @Nullable
    private AlphaAttack opener() {
        if (this.boss.stage() == 3 && !this.boss.isTorn()) {
            this.openedStage = 3;
            this.chainNext = true;
            return new Feast(this.fight);
        }
        if (this.boss.stage() == 2 && this.openedStage < 2) {
            this.openedStage = 2;
            return new ColonyCall(this.fight, this.boss.isGlimmerEcho());
        }
        return null;
    }

    private AlphaAttack make(Move move) {
        return switch (move) {
            case X_CUT -> new XCut(this.fight, this.fight.colony().fighting() ? XCut.Kind.SINGLE : XCut.Kind.DOUBLE);
            case POUNCE -> new Pounce(this.fight);
            case SNATCH -> new Snatch(this.fight, this.boss.stage() == 3);
            case FLYING_CUTS -> new FlyingCuts(this.fight, 3, false);
            case BIG_SWING -> new BigSwing(this.fight);
            case WING_SLICES -> new WingSlices(this.fight);
            case CALL -> new ColonyCall(this.fight, false);
            case SWAT -> new Swat(this.fight);
            case CHAIN -> this.chain();
            case LEFTOVERS -> new Leftovers(this.fight);
        };
    }

    private AlphaAttack chain() {
        Snatch snatch = new Snatch(this.fight, true);
        FlyingCuts cuts = new FlyingCuts(this.fight, 2, true);
        snatch.thenDo(cuts);
        cuts.thenDo(new BigSwing(this.fight));
        return snatch;
    }

    private void took(Move move) {
        this.last = move == Move.CHAIN ? Move.BIG_SWING : move;
        this.chainNext = move != Move.CHAIN;
        this.introStep++;
    }

    private List<Move> order(double distance) {
        List<Move> order = new ArrayList<>();
        int stage = this.boss.stage();
        boolean far = distance > FAR;
        if (this.boss.summonReady() && this.last != Move.CALL && this.fight.colony().wantsCall()) {
            order.add(Move.CALL);
        }
        if (this.fight.colony().fighting() && !far) {
            order.add(Move.SWAT);
            order.add(Move.X_CUT);
            return order;
        }
        if (stage == 1 && this.introStep == 0) {
            order.add(Move.X_CUT);
        } else if (stage == 1 && this.introStep == 1) {
            order.add(Move.SNATCH);
        }
        if (stage == 3 && this.chainNext) {
            order.add(Move.CHAIN);
        }
        List<Move> pool = new ArrayList<>();
        this.add(pool, Move.X_CUT, far ? 0 : 4);
        this.add(pool, Move.POUNCE, far ? 4 : 2);
        this.add(pool, Move.SNATCH, stage < 3 && this.fight.colony().members().isEmpty() ? 2 : 4);
        this.add(pool, Move.FLYING_CUTS, 3);
        this.add(pool, Move.BIG_SWING, 3);
        this.add(pool, Move.WING_SLICES, !far ? 3 : 0);
        this.add(pool, Move.LEFTOVERS, stage > 1 ? 2 : 0);
        while (!pool.isEmpty()) {
            Move pick = pool.get(this.fight.random().nextInt(pool.size()));
            order.add(pick);
            pool.removeIf(move -> move == pick);
        }
        order.removeIf(move -> move == this.last);
        return order;
    }

    private void add(List<Move> pool, Move move, int weight) {
        for (int i = 0; i < weight; i++) {
            pool.add(move);
        }
    }

    public void save(ValueOutput output) {
        CompoundTag saved = new CompoundTag();
        saved.putInt("Intro", this.introStep);
        saved.putInt("Opened", this.openedStage);
        saved.putBoolean("Chain", this.chainNext);
        saved.putInt("Last", this.last == null ? -1 : this.last.ordinal());
        output.store(KEY, CompoundTag.CODEC, saved);
    }

    public void load(ValueInput input) {
        CompoundTag saved = input.read(KEY, CompoundTag.CODEC).orElseGet(CompoundTag::new);
        if (saved.isEmpty()) {
            return;
        }
        this.introStep = saved.getIntOr("Intro", 0);
        this.openedStage = Math.max(1, saved.getIntOr("Opened", 0));
        this.chainNext = saved.getBooleanOr("Chain", false);
        int move = saved.getIntOr("Last", 0);
        this.last = move < 0 || move >= Move.values().length ? null : Move.values()[move];
    }

    public enum Move {
        X_CUT,
        POUNCE,
        SNATCH,
        FLYING_CUTS,
        BIG_SWING,
        WING_SLICES,
        CALL,
        SWAT,
        CHAIN,
        LEFTOVERS
    }
}
