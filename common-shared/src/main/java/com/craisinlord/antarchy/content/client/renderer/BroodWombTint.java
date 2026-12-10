package com.craisinlord.antarchy.content.client.renderer;

public final class BroodWombTint {
    private BroodWombTint() {}

    public static boolean isMembrane(float u, float v) {
        return u > 0 && u < 40F / 128F && v > 10F / 128F && v < 41F / 128F;
    }

    public static int membrane(float u, float v, int tint) {
        return isMembrane(u, v) ? tint : -1;
    }
}
