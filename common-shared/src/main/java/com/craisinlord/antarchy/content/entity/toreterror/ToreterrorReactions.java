package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public final class ToreterrorReactions {
    private static final double CLOSE_RANGE = 5.5D;
    private static final double CLOSE_HEIGHT = 3.2D;
    private static final int CLOSE_TICKS = 12;
    private static final int PIVOT_PAUSE_TICKS = 110;
    private static final double SHOT_RANGE = 10.0D;
    private static final double LONGEST_SHOT = 34.0D;
    private static final int SHOT_MEMORY_TICKS = 40;
    private static final int COUNTER_PAUSE_TICKS = 150;

    private final ToreterrorFight fight;
    private final ToreterrorEntity boss;
    private int closeTicks;
    private long pivotReady;
    private long counterReady;
    private long shotAt;
    @Nullable
    private LivingEntity shooter;

    ToreterrorReactions(ToreterrorFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    public void noteHit(LivingEntity attacker) {
        if (this.boss.canTargetEntity(attacker) && this.distanceTo(attacker) > SHOT_RANGE) {
            this.shooter = attacker;
            this.shotAt = this.fight.now();
        }
    }

    @Nullable
    ToreterrorAttack tick(@Nullable ToreterrorAttack running) {
        LivingEntity intruder = this.intruder();
        this.closeTicks = intruder != null ? this.closeTicks + 1 : 0;
        long now = this.fight.now();
        boolean pivots = running != null && running.breaksOffAt(running.tickAt(now));
        boolean counters = running != null ? running.countersAt(running.tickAt(now)) : this.boss.onGround();
        if (pivots && intruder != null && this.closeTicks >= CLOSE_TICKS && now >= this.pivotReady) {
            PivotSpinAttack pivot = new PivotSpinAttack(this.fight, intruder);
            if (pivot.prepare()) {
                this.pivotReady = now + PIVOT_PAUSE_TICKS;
                return pivot;
            }
        }
        if (counters && intruder == null && this.shooterInRange(now) && now >= this.counterReady) {
            CounterShotAttack counter = new CounterShotAttack(this.fight, this.shooter);
            if (counter.prepare()) {
                this.counterReady = now + COUNTER_PAUSE_TICKS;
                this.shooter = null;
                return counter;
            }
        }
        return null;
    }

    public void reset() {
        this.closeTicks = 0;
        this.pivotReady = 0L;
        this.counterReady = 0L;
        this.shooter = null;
    }

    private boolean shooterInRange(long now) {
        if (this.shooter == null || now - this.shotAt > SHOT_MEMORY_TICKS || !this.boss.canTargetEntity(this.shooter)) {
            this.shooter = null;
            return false;
        }
        double distance = this.distanceTo(this.shooter);
        return distance > SHOT_RANGE && distance < LONGEST_SHOT;
    }

    @Nullable
    private LivingEntity intruder() {
        LivingEntity nearest = null;
        for (LivingEntity foe : this.fight.foes()) {
            if (this.distanceTo(foe) < CLOSE_RANGE && Math.abs(foe.getY() - this.boss.getY()) < CLOSE_HEIGHT
                    && (nearest == null || this.distanceTo(foe) < this.distanceTo(nearest))) {
                nearest = foe;
            }
        }
        return nearest;
    }

    private double distanceTo(LivingEntity entity) {
        return entity.position().subtract(this.boss.position()).horizontalDistance();
    }
}
