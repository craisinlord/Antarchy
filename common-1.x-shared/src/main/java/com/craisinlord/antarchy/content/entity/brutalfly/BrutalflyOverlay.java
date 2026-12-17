package com.craisinlord.antarchy.content.entity.brutalfly;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum BrutalflyOverlay {
    NONE(null, 0.0D, 0.0D),
    DROP("drop_over", 1.3D, 0.0D),
    ASCEND("ascend", 1.5D, 1.0D),
    DESCEND("descend", 1.6D, 1.0D),
    GUST("wind_gust", 3.3D, 0.0D),
    GRAB("grab", 0.55D, 0.0D),
    CLICK("mandible_quirk", 1.4D, 0.0D),
    HURT("hurt", 0.55D, 0.0D);

    private static final BrutalflyOverlay[] VALUES = values();

    @Nullable
    private final String clip;
    private final double shown;
    private final double loop;

    BrutalflyOverlay(@Nullable String clip, double shown, double loop) {
        this.clip = clip;
        this.shown = shown;
        this.loop = loop;
    }

    public static BrutalflyOverlay byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    @Nullable
    public String clip() {
        return this.clip;
    }

    public boolean showing(double time) {
        return this.clip != null && time >= 0.0D && time < this.shown;
    }

    double left(double time) {
        return this.shown - time;
    }

    public double clipTime(double time) {
        double played = Math.max(0.0D, time);
        return this.loop > 0.0D ? played % this.loop : played;
    }
}
