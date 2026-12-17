package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.IntConsumer;

abstract class HerculesAttack {
    protected final HerculesFight fight;
    protected final HerculesBeetleEntity boss;
    private final TreeMap<Integer, List<Runnable>> beats = new TreeMap<>();
    private long start;
    private int cursor = -1;
    private int end = Integer.MAX_VALUE;

    HerculesAttack(HerculesFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    abstract boolean prepare();

    final void begin(long now) {
        this.start = now;
    }

    final boolean advance(long now) {
        int tick = (int) (now - this.start);
        while (this.cursor < tick && this.cursor < this.end) {
            this.cursor++;
            List<Runnable> due = this.beats.remove(this.cursor);
            if (due != null) {
                due.forEach(Runnable::run);
            }
        }
        return tick >= this.end;
    }

    final long time(int tick) {
        return this.start + tick;
    }

    final void at(int tick, Runnable beat) {
        if (tick <= this.cursor) {
            beat.run();
        } else {
            this.beats.computeIfAbsent(tick, key -> new ArrayList<>()).add(beat);
        }
    }

    final void each(int from, int to, IntConsumer beat) {
        for (int tick = from; tick < to; tick++) {
            int at = tick;
            this.at(at, () -> beat.accept(at));
        }
    }

    final void endAt(int tick) {
        this.end = tick;
    }

    final void act(int tick, HerculesAction action, int strikeLead) {
        this.at(tick, () -> this.boss.startAction(action, this.time(tick - strikeLead)));
    }
}
