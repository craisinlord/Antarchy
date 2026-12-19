package com.craisinlord.antarchy.content.entity.kraken;

import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;

final class KrakenConduits {
    static final int COUNT = 3;

    private int[] pools = new int[0];
    private int[] hits = new int[COUNT];
    private boolean broken;

    boolean placed() {
        return this.pools.length == COUNT;
    }

    void placeAround(int pool, int pools) {
        this.pools = new int[]{pool, (pool + 1) % pools, (pool + pools - 1) % pools};
        this.hits = new int[COUNT];
        this.broken = false;
    }

    int pool(int index) {
        return this.pools[index];
    }

    int hits(int index) {
        return this.hits[index];
    }

    void hits(int index, int hits) {
        this.hits[index] = hits;
    }

    boolean standing(int index) {
        return this.hits[index] < KrakenConduit.HITS;
    }

    int standing() {
        return (int) Arrays.stream(this.hits).filter(hits -> hits < KrakenConduit.HITS).count();
    }

    boolean broken() {
        return this.broken;
    }

    void breakShield() {
        this.broken = true;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Pools", this.pools);
        tag.putIntArray("Hits", this.hits);
        tag.putBoolean("Broken", this.broken);
        return tag;
    }

    static KrakenConduits load(CompoundTag tag) {
        KrakenConduits conduits = new KrakenConduits();
        int[] pools = tag.getIntArray("Pools").orElse(new int[0]);
        int[] hits = tag.getIntArray("Hits").orElse(new int[0]);
        if (pools.length == COUNT && hits.length == COUNT) {
            conduits.pools = pools;
            conduits.hits = hits;
            conduits.broken = tag.getBooleanOr("Broken", false);
        }
        return conduits;
    }
}
