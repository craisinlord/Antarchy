package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.antarchy.Antarchy;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

record VfxTimeline(double length, boolean loop, double cut, double fade, double[] times, String[] effects, double[][] tuning) {
    private static final Map<String, Optional<VfxTimeline>> LOADED = new HashMap<>();

    boolean hasCut() {
        return this.cut > 0.0D;
    }

    static void clearCache() {
        LOADED.clear();
    }

    @Nullable
    static VfxTimeline get(String name) {
        return LOADED.computeIfAbsent(name, VfxTimeline::load).orElse(null);
    }

    private static Optional<VfxTimeline> load(String name) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(Antarchy.id("vfx/timelines/" + name + ".json"));
        if (resource.isEmpty()) {
            Antarchy.LOGGER.warn("Missing VFX timeline {}", name);
            return Optional.empty();
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject data = JsonParser.parseReader(reader).getAsJsonObject();
            double length = data.get("length").getAsDouble();
            if (!Double.isFinite(length) || length <= 0.0D) {
                throw new IllegalArgumentException("Timeline length must be positive and finite");
            }
            JsonArray keys = data.getAsJsonArray("keys");
            double[] times = new double[keys.size()];
            String[] effects = new String[keys.size()];
            double[][] tuning = new double[keys.size()][];
            for (int i = 0; i < keys.size(); i++) {
                JsonArray key = keys.get(i).getAsJsonArray();
                if (key.size() < 2 || key.size() > 5) {
                    throw new IllegalArgumentException("Invalid timeline key at index " + i);
                }
                times[i] = key.get(0).getAsDouble();
                if (!Double.isFinite(times[i]) || times[i] < 0.0D || i > 0 && times[i] < times[i - 1]) {
                    throw new IllegalArgumentException("Invalid timeline key time at index " + i);
                }
                effects[i] = key.get(1).getAsString();
                tuning[i] = new double[]{1.0D, 1.0D, 1.0D};
                for (int j = 2; j < key.size(); j++) {
                    tuning[i][j - 2] = key.get(j).getAsDouble();
                }
            }
            return Optional.of(new VfxTimeline(length, data.has("loop") && data.get("loop").getAsBoolean(),
                    data.has("cut") ? data.get("cut").getAsDouble() : 0.0D,
                    data.has("fade") ? data.get("fade").getAsDouble() : 0.0D, times, effects, tuning));
        } catch (Exception e) {
            Antarchy.LOGGER.warn("Unable to read VFX timeline {}", name, e);
            return Optional.empty();
        }
    }
}
