package com.craisinlord.antarchy.content.entity.kraken;

import net.minecraft.util.Mth;

public enum KrakenVolley {
    ARMS("artillery_a", 0, 1),
    TENTACLES("artillery_b", 2, 3);

    private static final int[] LIMBS = {0, 1, 6, 5};
    static final double CLIP_SPEED = 1.25D;
    static final double SECONDS = 3.0D / CLIP_SPEED;
    static final double FIRE = 1.8D / CLIP_SPEED;
    private static final double GLOW_FROM = 0.1D;
    private static final double FADE_IN = 0.3D;
    private static final double FADE_OUT = 0.35D;

    final String clip;
    final int firstLimb;
    final int secondLimb;

    KrakenVolley(String clip, int firstLimb, int secondLimb) {
        this.clip = clip;
        this.firstLimb = firstLimb;
        this.secondLimb = secondLimb;
    }

    static int firstPart(int limb) {
        return KrakenMultipartLayout.firstPart(LIMBS[limb]);
    }

    static int limbParts(int limb) {
        return KrakenMultipartLayout.limbParts(LIMBS[limb]);
    }

    static double share(double time) {
        double f = Mth.clamp(Math.min(time / FADE_IN, (SECONDS - time) / FADE_OUT), 0.0D, 1.0D);
        return f * f * (3.0D - 2.0D * f);
    }

    static boolean glows(double time) {
        return time >= GLOW_FROM && time < FIRE;
    }

    public boolean owns(String bone) {
        return switch (this) {
            case ARMS -> (bone.startsWith("l_") || bone.startsWith("r_")) && !bone.contains("tentacule") && !bone.endsWith("_eye");
            case TENTACLES -> bone.startsWith("l_tentacule") || bone.startsWith("r_back_tentacule");
        };
    }
}
