package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.Antarchy;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.DoubleFunction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class KrakenArms {
    public static final int POINTS = 8;
    public static final int HAND = 6;
    private static final int SEGMENT_PARTS = 4;
    private static final String TABLE = "/data/antarchy/kraken/arms.json";
    private static final Map<Clip, float[][]> FRAMES = new EnumMap<>(Clip.class);
    private static double framesPerSecond = 20.0D;
    private static boolean loaded;

    private KrakenArms() {
    }

    public static synchronized boolean ready() {
        if (!loaded) {
            load();
        }
        return FRAMES.size() == Clip.values().length;
    }

    private static void load() {
        loaded = true;
        try (InputStream stream = KrakenArms.class.getResourceAsStream(TABLE)) {
            if (stream == null) {
                Antarchy.LOGGER.error("Kraken arm table {} is missing; its arm attacks are turned off", TABLE);
                return;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            framesPerSecond = root.get("frames_per_second").getAsDouble();
            for (Clip clip : Clip.values()) {
                JsonArray frames = root.getAsJsonArray(clip.key);
                float[][] table = new float[frames.size()][];
                for (int i = 0; i < frames.size(); i++) {
                    JsonArray values = frames.get(i).getAsJsonArray();
                    table[i] = new float[values.size()];
                    int j = 0;
                    for (JsonElement value : values) {
                        table[i][j++] = value.getAsFloat();
                    }
                }
                FRAMES.put(clip, table);
            }
        } catch (Exception exception) {
            FRAMES.clear();
            Antarchy.LOGGER.error("Could not read the Kraken arm table; its arm attacks are turned off", exception);
        }
    }

    public static Vec3[] local(Clip clip, double seconds) {
        Vec3[] points = new Vec3[POINTS];
        if (!ready()) {
            for (int i = 0; i < POINTS; i++) {
                points[i] = Vec3.ZERO;
            }
            return points;
        }
        float[][] table = FRAMES.get(clip);
        double frame = clip.loops ? Mth.positiveModulo(seconds * framesPerSecond, table.length - 1) : Math.clamp(seconds * framesPerSecond, 0.0D, table.length - 1);
        int first = Mth.floor(frame);
        int second = Math.min(table.length - 1, first + 1);
        double f = frame - first;
        for (int i = 0; i < POINTS; i++) {
            float[] a = table[first];
            float[] b = table[second];
            points[i] = new Vec3(Mth.lerp(f, a[i * 3], b[i * 3]), Mth.lerp(f, a[i * 3 + 1], b[i * 3 + 1]), Mth.lerp(f, a[i * 3 + 2], b[i * 3 + 2]));
        }
        return points;
    }

    public static Vec3[] world(Clip clip, double seconds, Vec3 feet, float yaw) {
        Vec3[] points = local(clip, seconds);
        for (int i = 0; i < points.length; i++) {
            points[i] = place(points[i], feet, yaw);
        }
        return points;
    }

    public static Vec3 place(Vec3 local, Vec3 feet, float yaw) {
        double angle = Math.toRadians(180.0F - yaw);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vec3(feet.x + local.x * cos + local.z * sin, feet.y + local.y, feet.z - local.x * sin + local.z * cos);
    }

    public static float yawToPass(Clip clip, double seconds, Vec3 feet, Vec3 target) {
        Vec3[] points = local(clip, seconds);
        double distance = Math.hypot(target.x - feet.x, target.z - feet.z);
        Vec3 best = points[HAND];
        double closest = Double.MAX_VALUE;
        for (int i = 1; i < POINTS; i++) {
            double gap = Math.abs(Math.hypot(points[i].x, points[i].z) - distance);
            if (gap < closest) {
                closest = gap;
                best = points[i];
            }
        }
        return yawFor(best, target.subtract(feet));
    }

    public static Pass pass(Clip clip, double from, double to, DoubleFunction<Vec3> target) {
        double step = 1.0D / framesPerSecond;
        Pass best = new Pass(from, 0.0F, Double.MAX_VALUE);
        for (double seconds = from; seconds <= to + 1.0E-6D; seconds += step) {
            Vec3 aim = target.apply(seconds);
            double distance = Math.hypot(aim.x, aim.z);
            Vec3[] points = local(clip, seconds);
            for (int i = 1; i < POINTS; i++) {
                int parts = i + 1 < POINTS ? SEGMENT_PARTS : 1;
                for (int part = 0; part < parts; part++) {
                    Vec3 point = parts == 1 ? points[i] : points[i].lerp(points[i + 1], part / (double) parts);
                    double gap = Math.hypot(Math.hypot(point.x, point.z) - distance, point.y - aim.y);
                    if (gap < best.gap()) {
                        best = new Pass(seconds, yawFor(point, aim), gap);
                    }
                }
            }
        }
        return best;
    }

    private static float yawFor(Vec3 point, Vec3 aim) {
        double toTarget = Math.atan2(aim.x, aim.z);
        double toPoint = Math.atan2(-point.x, -point.z);
        return Mth.wrapDegrees((float) -Math.toDegrees(toTarget - toPoint));
    }

    public static double distance(Vec3[] line, Vec3 at, int from) {
        double best = Double.MAX_VALUE;
        for (int i = Math.max(0, from); i + 1 < line.length; i++) {
            best = Math.min(best, KrakenWater.distanceToSegment(at.x, at.y, at.z, line[i], line[i + 1]));
        }
        return best;
    }

    public record Pass(double seconds, float yaw, double gap) {
    }

    public enum Clip {
        SWING_LEFT("swing_left", false),
        SWING_RIGHT("swing_right", false),
        GRAB("grab", false),
        IDLE_LEFT("idle_l", true),
        IDLE_RIGHT("idle_r", true);

        private final String key;
        private final boolean loops;

        Clip(String key, boolean loops) {
            this.key = key;
            this.loops = loops;
        }
    }
}
