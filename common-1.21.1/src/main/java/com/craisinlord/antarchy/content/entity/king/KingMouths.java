package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.Antarchy;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Where his mouths are in every frame of his moves. x is how far ahead of his feet, y how high and z how far to his right. */
public final class KingMouths {
    private static final String TABLE = "/data/antarchy/king/mouths.json";
    private static final double FRAMES = 20.0D;
    private static final int PER_FRAME = KingHead.values().length * 3;
    private static final double[] SEGMENTS = {6.5D, 3.6D, 3.2D};
    private static final double[] TURNED = {0.35D, 0.65D, 1.05D};
    @Nullable
    private static Map<String, float[]> clips;

    private KingMouths() {
    }

    @Nullable
    public static Vec3 at(@Nullable String clip, KingHead head, double seconds) {
        float[] frames = clip == null ? null : clips().get(clip);
        if (frames == null) {
            return null;
        }
        int last = frames.length / PER_FRAME - 1;
        double frame = Mth.clamp(seconds * FRAMES, 0.0D, last);
        int before = Math.min((int) frame, Math.max(0, last - 1));
        return point(frames, before, head).lerp(point(frames, Math.min(last, before + 1), head), frame - before);
    }

    public static Vec3 resting(KingHead head) {
        return new Vec3(head.mouthAhead(), head.mouthUp(), head.mouthOut());
    }

    /** A neck turns a little in each of its joints, so the mouth swings round with it. The angle is to his left. */
    static Vec3 turned(Vec3 mouth, double angle) {
        double ahead = mouth.x;
        double out = mouth.z;
        for (int i = 0; i < SEGMENTS.length; i++) {
            double by = angle * TURNED[i];
            ahead += SEGMENTS[i] * (Math.cos(by) - 1.0D);
            out -= SEGMENTS[i] * Math.sin(by);
        }
        return new Vec3(ahead, mouth.y, out);
    }

    private static Vec3 point(float[] frames, int frame, KingHead head) {
        int from = frame * PER_FRAME + head.ordinal() * 3;
        return new Vec3(frames[from], frames[from + 1], frames[from + 2]);
    }

    private static synchronized Map<String, float[]> clips() {
        if (clips == null) {
            clips = read();
        }
        return clips;
    }

    private static Map<String, float[]> read() {
        Map<String, float[]> read = new HashMap<>();
        try (InputStream stream = KingMouths.class.getResourceAsStream(TABLE)) {
            if (stream == null) {
                Antarchy.LOGGER.error("The King's mouths {} are missing", TABLE);
                return Map.of();
            }
            for (Map.Entry<String, JsonElement> clip : JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()) {
                JsonArray rows = clip.getValue().getAsJsonArray();
                float[] frames = new float[rows.size() * PER_FRAME];
                for (int i = 0; i < frames.length; i++) {
                    frames[i] = rows.get(i / PER_FRAME).getAsJsonArray().get(i % PER_FRAME).getAsFloat();
                }
                read.put(clip.getKey(), frames);
            }
        } catch (Exception exception) {
            Antarchy.LOGGER.error("Could not read the King's mouths", exception);
            return Map.of();
        }
        return Map.copyOf(read);
    }
}
