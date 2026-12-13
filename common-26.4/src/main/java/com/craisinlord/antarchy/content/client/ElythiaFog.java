package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.config.AntarchySettings;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

public final class ElythiaFog {
    private ElythiaFog() {
    }

    public static float start(ClientLevel level, float renderDistance, float partialTick) {
        if (!AntarchySettings.elythiaFogEnabled()) {
            return renderDistance - Math.clamp(renderDistance / 10.0F, 4.0F, 64.0F);
        }
        float night = night(level, partialTick);
        float baseEnd = baseEnd(level, renderDistance, partialTick);
        float baseStart = Math.min(Mth.lerp(night, 32.0F, 0.0F), baseEnd * 0.5F);
        return FungalReserveAtmosphere.fogStart(baseStart, baseEnd, partialTick);
    }

    public static float end(ClientLevel level, float renderDistance, float partialTick) {
        if (!AntarchySettings.elythiaFogEnabled()) {
            return renderDistance;
        }
        return FungalReserveAtmosphere.fogEnd(baseEnd(level, renderDistance, partialTick), partialTick);
    }

    private static float baseEnd(ClientLevel level, float renderDistance, float partialTick) {
        return renderDistance * Mth.lerp(night(level, partialTick), 0.9F, 0.6F);
    }

    private static float night(ClientLevel level, float partialTick) {
        return Math.clamp(starBrightness(level) * 2.0F, 0.0F, 1.0F);
    }
    private static float starBrightness(ClientLevel level) {
        double fraction = Mth.frac(level.getOverworldClockTime() / 24000.0D - 0.25D);
        double eased = 0.5D - Math.cos(fraction * Math.PI) / 2.0D;
        float timeOfDay = (float) (fraction * 2.0D + eased) / 3.0F;
        float brightness = Math.clamp(1.0F - (Mth.cos(timeOfDay * Mth.TWO_PI) * 2.0F + 0.25F), 0.0F, 1.0F);
        return brightness * brightness * 0.5F;
    }

}
