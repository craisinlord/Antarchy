package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.king.KingHead;
import java.util.Arrays;

public final class NeckDroop {
    public static final float PITCH = (float) Math.toRadians(34.0D);
    public static final float SPLAY = (float) Math.toRadians(10.0D);
    private static final double TICKS = 14.0D;

    private final double[] since = new double[KingHead.values().length];

    public NeckDroop() {
        Arrays.fill(this.since, Double.NaN);
    }

    public float sag(KingHead head, boolean broken, double time) {
        int slot = head.ordinal();
        if (!broken) {
            this.since[slot] = Double.NaN;
            return 0.0F;
        }
        if (Double.isNaN(this.since[slot])) {
            this.since[slot] = time;
        }
        double share = Math.max(0.0D, Math.min(1.0D, (time - this.since[slot]) / TICKS));
        return (float) (share * share * (3.0D - 2.0D * share));
    }
}
