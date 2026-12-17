package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public final class ToreterrorChooser {
    private static final ToreterrorMove[] INTRO = {ToreterrorMove.SWEEP, ToreterrorMove.MORTAR, ToreterrorMove.SKYFALL};
    private static final double ENGAGE_RANGE = 30.0D;
    private static final double SWEEP_RANGE = 9.5D;
    private static final double CLOSE_RANGE = 7.0D;
    private static final double FAR_RANGE = 14.0D;
    private static final int STEADY_TICKS = 60;
    private static final int PATIENCE_TICKS = 100;
    private static final int[] REST_TICKS = {16, 12, 9};
    private static final int REST_SPREAD = 9;
    private static final int RETRY_TICKS = 10;
    private static final int LONGEST_RETRY_TICKS = 40;
    private static final int SKYFALL_PAUSE_TICKS = 380;

    private final ToreterrorFight fight;
    private final ToreterrorEntity boss;
    private int rest;
    private int closeTicks;
    private int farTicks;
    private int waited;
    private int retry = RETRY_TICKS;
    private int introIndex;
    private long skyfallReady;
    private int openedStage = 1;
    @Nullable
    private ToreterrorMove previous;

    ToreterrorChooser(ToreterrorFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    @Nullable
    ToreterrorAttack tick() {
        LivingEntity target = this.boss.getTarget();
        if (!this.boss.canTargetEntity(target)) {
            return null;
        }
        double distance = Math.sqrt(this.boss.distanceToSqr(target));
        this.closeTicks = distance < CLOSE_RANGE ? this.closeTicks + 1 : 0;
        this.farTicks = distance > FAR_RANGE ? this.farTicks + 1 : 0;
        if (this.rest > 0) {
            this.rest--;
            return null;
        }
        if (distance > ENGAGE_RANGE || !this.boss.onGround() && !this.boss.isInWater()) {
            return null;
        }
        this.waited++;
        ToreterrorMove opening = this.scriptedMove();
        if (opening == ToreterrorMove.SWEEP && distance > SWEEP_RANGE && this.waited < PATIENCE_TICKS) {
            return null;
        }
        this.fight.lookAgainIfStale();
        ToreterrorAttack next = this.choose(opening);
        if (next != null) {
            this.rest = RETRY_TICKS;
            this.retry = RETRY_TICKS;
            this.waited = 0;
        } else {
            this.rest = this.retry;
            this.retry = Math.min(this.retry * 2, LONGEST_RETRY_TICKS);
        }
        return next;
    }

    @Nullable
    private ToreterrorMove scriptedMove() {
        int stage = this.boss.stage();
        if (stage > this.openedStage) {
            return stage == ToreterrorEntity.LAST_STAGE ? ToreterrorMove.TRIPLE : ToreterrorMove.GEYSERS;
        }
        return this.introIndex < INTRO.length ? INTRO[this.introIndex] : null;
    }

    @Nullable
    private ToreterrorAttack choose(@Nullable ToreterrorMove opening) {
        if (opening != null) {
            if (this.boss.stage() > this.openedStage) {
                this.openedStage = this.boss.stage();
                this.introIndex = INTRO.length;
            } else {
                this.introIndex++;
            }
            ToreterrorAttack attack = this.tryMove(opening);
            if (attack != null) {
                return attack;
            }
        }
        Map<ToreterrorMove, Integer> weights = this.weights();
        while (!weights.isEmpty()) {
            ToreterrorMove move = this.draw(weights);
            weights.remove(move);
            ToreterrorAttack attack = this.tryMove(move);
            if (attack != null) {
                return attack;
            }
        }
        return null;
    }

    @Nullable
    private ToreterrorAttack tryMove(ToreterrorMove move) {
        ToreterrorAttack attack = move.create(this.fight);
        if (!attack.prepare()) {
            return null;
        }
        this.previous = move;
        if (move == ToreterrorMove.SKYFALL || move == ToreterrorMove.TRIPLE) {
            this.skyfallReady = this.fight.now() + attack.action().length() + SKYFALL_PAUSE_TICKS;
        }
        return attack;
    }

    private Map<ToreterrorMove, Integer> weights() {
        Map<ToreterrorMove, Integer> weights = new EnumMap<>(ToreterrorMove.class);
        boolean close = this.closeTicks > STEADY_TICKS;
        boolean far = this.farTicks > STEADY_TICKS;
        weights.put(ToreterrorMove.SWEEP, close ? 9 : far ? 0 : 3);
        weights.put(ToreterrorMove.CANNON, far ? 9 : 3);
        weights.put(ToreterrorMove.MORTAR, 3);
        weights.put(ToreterrorMove.RICOCHET, far ? 6 : 3);
        if (this.fight.now() >= this.skyfallReady) {
            weights.put(this.boss.stage() == ToreterrorEntity.LAST_STAGE ? ToreterrorMove.TRIPLE : ToreterrorMove.SKYFALL, far ? 8 : 4);
        }
        if (this.boss.stage() > 1) {
            weights.put(ToreterrorMove.GEYSERS, 3);
        }
        weights.put(ToreterrorMove.TOSS, 3);
        if (this.previous != null) {
            weights.remove(this.previous);
        }
        weights.values().removeIf(weight -> weight <= 0);
        return weights;
    }

    private ToreterrorMove draw(Map<ToreterrorMove, Integer> weights) {
        int total = 0;
        for (int weight : weights.values()) {
            total += weight;
        }
        int roll = this.fight.random().nextInt(total);
        List<ToreterrorMove> moves = new ArrayList<>(weights.keySet());
        for (ToreterrorMove move : moves) {
            roll -= weights.get(move);
            if (roll < 0) {
                return move;
            }
        }
        return moves.getLast();
    }

    void rest() {
        this.rest = this.boss.restTicks(REST_TICKS[Math.clamp(this.boss.stage(), 1, REST_TICKS.length) - 1] + this.fight.random().nextInt(REST_SPREAD));
        this.waited = 0;
    }

    public void reset() {
        this.rest = 0;
        this.closeTicks = 0;
        this.farTicks = 0;
        this.waited = 0;
        this.retry = RETRY_TICKS;
        this.introIndex = 0;
        this.openedStage = 1;
        this.skyfallReady = 0L;
        this.previous = null;
    }

    public void save(ValueOutput output) {
        output.putInt("IntroIndex", this.introIndex);
        output.putInt("OpenedStage", this.openedStage);
    }

    public void load(ValueInput input) {
        this.introIndex = input.getIntOr("IntroIndex", 0);
        this.openedStage = input.getIntOr("OpenedStage", 1);
    }
}
