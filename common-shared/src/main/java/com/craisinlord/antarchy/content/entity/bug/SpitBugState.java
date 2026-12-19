package com.craisinlord.antarchy.content.entity.bug;

public enum SpitBugState {
    NONE("idle", true),
    SPIT("spit", false),
    SKID("skid", true),
    SLIDE("skid", true),
    DUCK("duck", false),
    RECOIL("idle", true),
    GULP("gulp", false),
    SPEW("spew", false),
    DAZED("dazed", true);

    private static final SpitBugState[] ALL = values();

    private final String clip;
    private final boolean loops;

    SpitBugState(String clip, boolean loops) {
        this.clip = clip;
        this.loops = loops;
    }

    public static SpitBugState byId(int id) {
        return id >= 0 && id < ALL.length ? ALL[id] : NONE;
    }

    public String clip() {
        return this.clip;
    }

    public boolean loops() {
        return this.loops;
    }
}
