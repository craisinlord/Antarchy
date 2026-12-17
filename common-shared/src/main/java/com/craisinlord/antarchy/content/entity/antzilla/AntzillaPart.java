package com.craisinlord.antarchy.content.entity.antzilla;

import org.jetbrains.annotations.Nullable;

public enum AntzillaPart {
    RIGHT_CLAW(0.06F, true, "bottom_pincer_right", "right_arm3"),
    LEFT_CLAW(0.06F, true, "bottom_pincer_left", "left_arm3"),
    SPIKES(0.09F, false, "spikes_front", "abdomen"),
    HEAD(0.05F, false, "jaw", "head"),
    RIGHT_LEG(0.06F, true, "right_leg2", "right_leg2"),
    LEFT_LEG(0.06F, true, "left_leg2", "left_leg2");

    public static final int BROKEN = 4;

    private final float share;
    private final boolean countsClosed;
    private final String breaksBone;
    private final String cracksBone;

    AntzillaPart(float share, boolean countsClosed, String breaksBone, String cracksBone) {
        this.share = share;
        this.countsClosed = countsClosed;
        this.breaksBone = breaksBone;
        this.cracksBone = cracksBone;
    }

    public float share() {
        return this.share;
    }

    public boolean countsClosed() {
        return this.countsClosed;
    }

    public boolean isLeg() {
        return this == RIGHT_LEG || this == LEFT_LEG;
    }

    public String breaksBone() {
        return this.breaksBone;
    }

    public String cracksBone() {
        return this.cracksBone;
    }

    @Nullable
    public static AntzillaPart hitBy(String hitPart) {
        return switch (hitPart) {
            case "right_arm", "right_claw" -> RIGHT_CLAW;
            case "left_arm", "left_claw" -> LEFT_CLAW;
            case "abdomen" -> SPIKES;
            case "head" -> HEAD;
            case "right_legs" -> RIGHT_LEG;
            case "left_legs" -> LEFT_LEG;
            default -> null;
        };
    }
}
