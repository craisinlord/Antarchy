package com.craisinlord.antarchy.content.entity.swarm;

public enum AntSwarmState {
    FOLLOW,
    RIDE,
    MARCH,
    ATTACK,
    GATHER,
    RETURN,
    BRIDGE;

    private static final AntSwarmState[] VALUES = values();

    public boolean busy() {
        return this != FOLLOW && this != RIDE;
    }

    static AntSwarmState byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : FOLLOW;
    }
}
