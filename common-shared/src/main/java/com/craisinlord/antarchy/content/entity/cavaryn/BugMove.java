package com.craisinlord.antarchy.content.entity.cavaryn;

public enum BugMove {
    NONE(null, 1.0F),
    REAR("rear", 1.3F),
    LUNGE("attack", 1.0F),
    SKID("idle", 1.0F),
    SNAP("attack", 1.2F),
    STAMP("stamp", 1.0F),
    HUSH("fly", 1.0F),
    SWOOP("attackair", 1.0F),
    PULL_OUT("fly", 1.0F),
    CRASH("cower", 1.0F),
    GROUNDED(null, 1.0F),
    GROUND_BITE("attackland", 1.2F),
    TAKE_OFF("rear", 1.0F);

    private static final BugMove[] ALL = values();

    private final String clip;
    private final float speed;

    BugMove(String clip, float speed) {
        this.clip = clip;
        this.speed = speed;
    }

    public static BugMove of(int id) {
        return id >= 0 && id < ALL.length ? ALL[id] : NONE;
    }

    public String clip() {
        return this.clip;
    }

    public float speed() {
        return this.speed;
    }

    public boolean standsOnGround() {
        return switch (this) {
            case NONE, SKID, SNAP, GROUNDED, GROUND_BITE -> true;
            default -> false;
        };
    }

    public boolean silencesWings() {
        return switch (this) {
            case HUSH, SWOOP, CRASH, GROUNDED, GROUND_BITE -> true;
            default -> false;
        };
    }
}
