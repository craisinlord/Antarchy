package com.craisinlord.antarchy.content.entity.bug;

public enum SpringbugState {
    GROUND("idle", true, 6.0F),
    LAND("land", false, 6.0F),
    CROUCH("crouch", false, 4.5F),
    CROUCH_QUICK("crouch_quick", false, 4.5F),
    COIL("coil", false, 4.5F),
    AIR("air", true, 4.5F),
    PERCH("hanging", true, 4.5F),
    CRAWL("walk2", true, 4.5F),
    GRAB("grab", false, 4.5F),
    HOLD("hanging", true, 4.5F),
    CARRY("carry", true, 4.5F),
    BACK("flail", true, 3.7F),
    KICK("kick", false, 3.7F),
    STUCK("strain", true, 6.0F);

    private static final SpringbugState[] ALL = values();

    private final String clip;
    private final boolean loops;
    private final float height;

    SpringbugState(String clip, boolean loops, float height) {
        this.clip = clip;
        this.loops = loops;
        this.height = height;
    }

    public static SpringbugState byId(int id) {
        return id >= 0 && id < ALL.length ? ALL[id] : GROUND;
    }

    public String clip() {
        return this.clip;
    }

    public boolean loops() {
        return this.loops;
    }

    public float height() {
        return this.height;
    }
}
