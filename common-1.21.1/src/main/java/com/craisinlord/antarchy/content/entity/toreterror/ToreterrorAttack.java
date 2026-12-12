package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import net.minecraft.world.phys.Vec3;

abstract class ToreterrorAttack {
    protected final ToreterrorFight fight;
    protected final ToreterrorEntity boss;
    protected long start;
    protected int end;
    private int stepped = -1;

    ToreterrorAttack(ToreterrorFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    protected abstract ToreterrorAction action();

    protected abstract void step(int tick);

    boolean prepare() {
        return true;
    }

    boolean breaksOffAt(int tick) {
        return false;
    }

    boolean countersAt(int tick) {
        return false;
    }

    final int tickAt(long now) {
        return (int) (now - this.start);
    }

    final void begin(long now) {
        this.start = now;
        this.end = this.action().length();
        this.boss.startAction(this.action(), now);
    }

    final boolean advance(long now) {
        int tick = this.tickAt(now);
        while (this.stepped < tick && this.stepped < this.end) {
            this.step(++this.stepped);
        }
        return tick >= this.end;
    }

    protected final long at(int tick) {
        return this.start + tick;
    }

    protected final Vec3 ground() {
        return this.fight.floor().onGround(this.boss.getX(), this.boss.getZ());
    }

    protected static boolean between(int tick, int from, int to) {
        return tick >= from && tick < to;
    }
}
