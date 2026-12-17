package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.Antarchy;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class MantisGrip {
    private static final String TABLE = "/data/antarchy/mantis/claw_path.json";
    private static final Vec3 FALLBACK = new Vec3(0.0D, 4.0D, 4.0D);

    private static final Map<String, Vec3[]> PATHS = new HashMap<>();
    private static double ticksPerSample = 2.0D;
    private static boolean loaded;

    private MantisGrip() {
    }

    public static Vec3 at(MantisAction action, double tick) {
        MantisAction.Cut cut = action.cut();
        Vec3[] path = cut == null ? null : paths().get(cut.clip());
        if (path == null) {
            return FALLBACK;
        }
        double place = Math.clamp(tick / ticksPerSample, 0.0D, path.length - 1.0D);
        int first = Mth.floor(place);
        return path[first].lerp(path[Math.min(path.length - 1, first + 1)], place - first);
    }

    static synchronized Map<String, Vec3[]> paths() {
        if (!loaded) {
            loaded = true;
            load();
        }
        return PATHS;
    }

    private static void load() {
        try (InputStream stream = MantisGrip.class.getResourceAsStream(TABLE)) {
            if (stream == null) {
                Antarchy.LOGGER.error("Mantis claw table {} is missing", TABLE);
                return;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            ticksPerSample = root.get("ticks_per_sample").getAsDouble();
            for (Map.Entry<String, JsonElement> clip : root.getAsJsonObject("clips").entrySet()) {
                JsonArray samples = clip.getValue().getAsJsonArray();
                Vec3[] path = new Vec3[samples.size()];
                for (int i = 0; i < path.length; i++) {
                    JsonArray at = samples.get(i).getAsJsonArray();
                    path[i] = new Vec3(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
                }
                PATHS.put(clip.getKey(), path);
            }
        } catch (Exception exception) {
            PATHS.clear();
            Antarchy.LOGGER.error("Could not read the mantis claw table", exception);
        }
    }
}
