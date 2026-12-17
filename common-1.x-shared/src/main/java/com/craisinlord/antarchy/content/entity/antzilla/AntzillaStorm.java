package com.craisinlord.antarchy.content.entity.antzilla;

import java.lang.ref.WeakReference;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class AntzillaStorm {
    public static final double CLOUD_LIFT = 40.0D;
    public static final double CLOUD_RADIUS = 44.0D;
    private static final double FELT = 112.0D;
    private static final double FADES_BY = 160.0D;
    private static final double RISES = 0.4D;
    private static final double FULL = 2.4D;
    private static final double CLEARS = 14.6D;
    private static final double GONE = 16.6D;
    private static final double BREAK_FADE = 2.0D;
    private static final double BLAST_RISES = 0.4D;
    private static final double BLAST_FULL = 5.0D;
    private static final double BLAST_CLEARS = 10.0D;
    private static final double BLAST_GONE = 18.0D;
    private static final float BLAST_TINT = 0.7F;
    private static WeakReference<AntzillaEntity> source = new WeakReference<>(null);
    private static WeakReference<AntzillaCarcassEntity> blast = new WeakReference<>(null);

    private AntzillaStorm() {
    }

    static float amount(AntzillaAction action, double time) {
        return switch (action) {
            case SCREAM -> ramp(time, RISES, FULL) * (1.0F - ramp(time, CLEARS, GONE));
            case SCREAM_BREAK -> 1.0F - ramp(time, 0.0D, BREAK_FADE);
            default -> 0.0F;
        };
    }

    static void seen(AntzillaEntity boss) {
        AntzillaEntity current = source.get();
        if (current == boss) {
            return;
        }
        if (current == null || current.isRemoved() || current.storm(0.0F) <= 0.0F) {
            source = new WeakReference<>(boss);
        }
    }

    @Nullable
    public static AntzillaEntity source(Level level) {
        AntzillaEntity boss = source.get();
        if (boss == null || boss.isRemoved() || boss.level() != level) {
            return null;
        }
        return boss;
    }

    static void blasted(AntzillaCarcassEntity carcass) {
        AntzillaCarcassEntity current = blast.get();
        if (current == null || current.isRemoved() || current.level() != carcass.level() || current.sinceBlast(0.0F) > carcass.sinceBlast(0.0F)) {
            blast = new WeakReference<>(carcass);
        }
    }

    public static float felt(Level level, Vec3 at, float partialTick) {
        return Math.max(stormFelt(level, at, partialTick), blastFelt(level, at, partialTick));
    }

    private static float blastFelt(Level level, Vec3 at, float partialTick) {
        AntzillaCarcassEntity carcass = blast.get();
        if (carcass == null || carcass.isRemoved() || carcass.level() != level) {
            return 0.0F;
        }
        double since = carcass.sinceBlast(partialTick) / 20.0D;
        if (since <= BLAST_RISES || since >= BLAST_GONE) {
            return 0.0F;
        }
        float near = 1.0F - ramp(Math.sqrt(carcass.distanceToSqr(at)), FELT, FADES_BY);
        return BLAST_TINT * ramp(since, BLAST_RISES, BLAST_FULL) * (1.0F - ramp(since, BLAST_CLEARS, BLAST_GONE)) * near;
    }

    private static float stormFelt(Level level, Vec3 at, float partialTick) {
        AntzillaEntity boss = source(level);
        if (boss == null) {
            return 0.0F;
        }
        float near = 1.0F - ramp(Math.sqrt(boss.distanceToSqr(at)), FELT, FADES_BY);
        return boss.storm(partialTick) * near;
    }

    private static float ramp(double time, double from, double to) {
        float t = (float) Mth.clamp((time - from) / (to - from), 0.0D, 1.0D);
        return t * t * (3.0F - 2.0F * t);
    }
}
