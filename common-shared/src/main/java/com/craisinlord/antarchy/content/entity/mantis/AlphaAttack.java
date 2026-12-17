package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.IntConsumer;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.Nullable;

abstract class AlphaAttack {
    private static final int ROCK_FIRST = 6;
    private static final int ROCK_TICKS = 13;
    protected final AlphaFight fight;
    protected final AlphaMantisEntity boss;
    private final TreeMap<Integer, List<Runnable>> beats = new TreeMap<>();
    private long start;
    private int cursor = -1;
    private int end = Integer.MAX_VALUE;
    @Nullable
    private AlphaAttack next;

    AlphaAttack(AlphaFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    abstract boolean prepare();

    void hurtWhile(float amount, boolean good) {
    }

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

    final int tick() {
        return this.cursor;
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

    final void act(int tick, MantisAction action) {
        this.act(tick, action, 0);
    }

    final void act(int tick, MantisAction action, int strikeLead) {
        this.at(tick, () -> this.boss.startAction(action, this.time(tick - strikeLead)));
    }

    final void rock(int from, int to) {
        this.act(from, MantisAction.ROCK);
        for (int tick = from + ROCK_FIRST; tick < to; tick += ROCK_TICKS) {
            this.at(tick, () -> this.boss.sound(MantisSounds.TAP.get(), 1.4F, 0.95F + this.fight.random().nextFloat() * 0.1F));
        }
    }

    final void stamps(int from, int... ticks) {
        for (int tick : ticks) {
            this.at(from + tick, () -> {
                this.boss.sound(MantisSounds.STAMP.get(), 1.8F, 1.0F);
                this.fight.shake(this.boss.position(), 0.3F, 5);
            });
        }
    }

    final void lockedOn(MantisAction pose) {
        this.boss.startAction(pose, this.time(this.tick()));
        this.boss.sound(MantisSounds.LOCK.get(), 1.6F, 1.0F);
        this.fight.effects().glint();
    }

    final void swingSound(int hit, SoundEvent sound, float volume, float pitch) {
        this.at(hit - MantisSounds.PEAK_TICKS, () -> this.boss.sound(sound, volume, pitch));
    }

    final void turnInto(AlphaAttack next) {
        this.beats.clear();
        this.next = next;
        this.end = this.cursor;
    }

    final void thenDo(AlphaAttack next) {
        this.next = next;
    }

    @Nullable
    final AlphaAttack next() {
        return this.next;
    }
}
