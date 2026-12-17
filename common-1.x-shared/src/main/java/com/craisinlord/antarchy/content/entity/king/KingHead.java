package com.craisinlord.antarchy.content.entity.king;

import net.minecraft.util.Mth;

public enum KingHead {
    FIRE("fire_snap", "fire_spit", "L_neck2", "L_neck", -1.0D, 22.4D, 8.3D, 11.1D, 10.9D, 13.5D, 5.1D),
    CROWN("crown_bite", "crown_call", "neck3", "neck", 0.0D, 23.8D, 12.4D, 0.0D, 10.4D, 15.9D, 0.0D),
    ICE("ice_bite", "ice_raise", "R_neck2", "R_neck", 1.0D, 22.4D, 8.3D, 11.1D, 10.9D, 13.5D, 5.1D);

    private static final KingHead[] VALUES = values();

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

    KingHead(String bite, String shoot, String piece, String stump, double side,
             double mouthAhead, double mouthUp, double mouthOut, double neckAhead, double neckUp, double neckOut) {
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

    public static KingHead byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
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

    public String stumpBone() {
        return this.stump;
    }

    public double sign() {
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

    public int bit() {
        return 1 << this.ordinal();
    }
}
