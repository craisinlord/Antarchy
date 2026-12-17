package com.craisinlord.antarchy.content.entity.queen;

import net.minecraft.util.Mth;

public enum QueenHead {
    RIGHT(Law.TIME, "bite_2", "shoot_2", "R_neck2", "R_neck", 1.0D, 22.4D, 8.3D, 11.1D, 10.9D, 13.5D, 5.1D),
    LEFT(Law.SPACE, "bite_3", "shoot_3", "L_neck2", "L_neck", -1.0D, 22.4D, 8.3D, 11.1D, 10.9D, 13.5D, 5.1D),
    CENTER(Law.GRAVITY, "bite_1", "shoot_1", "neck3", "neck", 0.0D, 23.8D, 12.4D, 0.0D, 10.4D, 15.9D, 0.0D);

    public static final double PEEK_HOLE = 10.0D;

    private static final QueenHead[] VALUES = values();

    private final Law law;
    private final String bite;
    private final String shoot;
    private final String piece;
    private final String stump;
    private final double side;
    private final double mouthAhead;
    private final double mouthUp;
    private final double mouthOut;
    private final double neckAhead;
    private final double neckUp;
    private final double neckOut;

    QueenHead(Law law, String bite, String shoot, String piece, String stump, double side,
              double mouthAhead, double mouthUp, double mouthOut, double neckAhead, double neckUp, double neckOut) {
        this.law = law;
        this.bite = bite;
        this.shoot = shoot;
        this.piece = piece;
        this.stump = stump;
        this.side = side;
        this.mouthAhead = mouthAhead;
        this.mouthUp = mouthUp;
        this.mouthOut = mouthOut;
        this.neckAhead = neckAhead;
        this.neckUp = neckUp;
        this.neckOut = neckOut;
    }

    public static QueenHead byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    public static QueenHead of(Law law) {
        return switch (law) {
            case TIME -> RIGHT;
            case SPACE -> LEFT;
            case GRAVITY -> CENTER;
        };
    }

    public Law law() {
        return this.law;
    }

    public String biteClip() {
        return this.bite;
    }

    public String shootClip() {
        return this.shoot;
    }

    public String pieceBone() {
        return this.piece;
    }

    public String headBone() {
        return switch (this) {
            case CENTER -> "head";
            case RIGHT -> "R_head";
            case LEFT -> "L_head";
        };
    }

    public String stumpBone() {
        return this.stump;
    }

    public double side() {
        return this.side;
    }

    public double mouthAhead() {
        return this.mouthAhead;
    }

    public double mouthUp() {
        return this.mouthUp;
    }

    public double mouthOut() {
        return this.mouthOut * this.side;
    }

    public double neckAhead() {
        return this.neckAhead;
    }

    public double neckUp() {
        return this.neckUp;
    }

    public double neckOut() {
        return this.neckOut * this.side;
    }

    public double plungeAhead() {
        return this == CENTER ? 10.2D : 7.9D;
    }

    public double plungeUp() {
        return this == CENTER ? -3.7D : -5.4D;
    }

    public double plungeOut() {
        return 4.5D * this.side;
    }

    public double peekAhead() {
        return this == CENTER ? 9.55D : 8.19D;
    }

    public double peekUp() {
        return this == CENTER ? -5.45D : -6.84D;
    }

    public double peekOut() {
        return 5.34D * this.side;
    }

    public int bit() {
        return 1 << this.ordinal();
    }

    public enum Law {
        TIME,
        SPACE,
        GRAVITY
    }
}
