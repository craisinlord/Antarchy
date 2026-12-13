package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;

public final class ThrowbackClientState {
    private static final float BASELINE_RATE = 0.05F;
    private static final float ZONE_RATE = 0.06F;
    private static final int STALE_SYNC_TICKS = 20 * 15;
    private static final float HUNGER_FADE_RATE = 0.1F;

    private static ResourceKey<Level> lastDimension;
    private static float baseline;
    private static float previousBaseline;
    private static float zone;
    private static float previousZone;
    private static float targetZone;
    private static int ticksSinceSync;
    private static float hungerHidden;
    private static float previousHungerHidden;

    private ThrowbackClientState() {
    }

    public static void update(float strength) {
        targetZone = Math.clamp(strength, 0.0F, 1.0F);
        ticksSinceSync = 0;
    }

    public static void tick() {
        previousBaseline = baseline;
        previousZone = zone;
        previousHungerHidden = hungerHidden;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        boolean playing = minecraft.level != null && player != null && player.isAlive();
        if (!playing) {
            hungerHidden = 0.0F;
            previousHungerHidden = 0.0F;
        }
        ResourceKey<Level> dimension = playing ? minecraft.level.dimension() : null;
        if (!playing || dimension != lastDimension) {
            lastDimension = dimension;
            baseline = 0.0F;
            zone = 0.0F;
            previousBaseline = 0.0F;
            previousZone = 0.0F;
            targetZone = 0.0F;
        }
        if (!playing || minecraft.isPaused()) {
            return;
        }
        MobEffectInstance remembrance = player.getEffect(AntarchyObjects.REMEMBRANCE_EFFECT.get());
        float hungerTarget = remembrance != null ? 1.0F : 0.0F;
        hungerHidden = Math.clamp(hungerHidden + Math.clamp(hungerTarget - hungerHidden, -HUNGER_FADE_RATE, HUNGER_FADE_RATE), 0.0F, 1.0F);
        if (++ticksSinceSync >= STALE_SYNC_TICKS) {
            targetZone = 0.0F;
        }
        float target = targetZone;
        if (remembrance != null && !remembrance.isAmbient()) {
            target = 1.0F;
        }
        baseline += (1.0F - baseline) * BASELINE_RATE;
        zone += (target - zone) * ZONE_RATE;
        if (zone < 0.001F && target == 0.0F) {
            zone = 0.0F;
        }
    }

    public static float baseline(float partialTick) {
        return Mth.lerp(partialTick, previousBaseline, baseline);
    }

    public static float hungerHidden(float partialTick) {
        return Mth.lerp(partialTick, previousHungerHidden, hungerHidden);
    }

    public static boolean foodOverlaysHidden() {
        return AntarchySettings.throwbackClassicFood()
                && hungerHidden(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)) > 0.01F;
    }

    public static float zone(float partialTick) {
        return Mth.lerp(partialTick, previousZone, zone);
    }
}
