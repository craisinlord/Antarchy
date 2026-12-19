package com.craisinlord.antarchy.content.entity.kraken;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class KrakenHitboxes {
    private static final String TABLE = "/data/antarchy/kraken/hitboxes.json";
    private static final String IDLE = "idle";
    private static final double FADE_SECONDS = 0.35D;
    private static final double LONGEST_GLIDE = 32.0D;
    private static final int ROTATION = 0;
    private static final int POSITION = 3;
    private static final int SCALE = 6;
    private static final int VALUES = 9;
    private static final float PIXEL = 1.5F / 16.0F;

    private final float[][] pose;
    private final Matrix4f[] bones;

    KrakenHitboxes() {
        int count = Table.INSTANCE.bones.length;
        this.pose = new float[count][VALUES];
        this.bones = new Matrix4f[count];
        for (int i = 0; i < count; i++) {
            this.bones[i] = new Matrix4f();
        }
    }

    static void remember(Entity[] parts) {
        for (Entity part : parts) {
            rest(part);
        }
    }

    private static void rest(Entity part) {
        part.xo = part.xOld = part.getX();
        part.yo = part.yOld = part.getY();
        part.zo = part.zOld = part.getZ();
    }

    void idle(double ticks) {
        for (float[] bone : this.pose) {
            for (int i = 0; i < VALUES; i++) {
                bone[i] = i < SCALE ? 0.0F : 1.0F;
            }
        }
        Clip clip = Table.INSTANCE.clips.get(IDLE);
        if (clip != null) {
            this.play(clip, Mth.positiveModulo(ticks / KrakenFight.TICKS, clip.length), 1.0F);
        }
    }

    void act(KrakenAction action, double time) {
        KrakenAction.Cut cut = action == KrakenAction.NONE ? null : action.cutAt(time);
        if (cut != null && cut.clip() != null) {
            this.play(cut.clip(), cut.clipTime(time), share(action, cut, time));
        }
    }

    void play(String name, double seconds, double share) {
        Clip clip = Table.INSTANCE.clips.get(name);
        if (clip != null && share > 0.0D) {
            this.play(clip, Math.max(0.0D, Math.min(clip.length, seconds)), (float) share);
        }
    }

    private void play(Clip clip, double seconds, float share) {
        for (Channel channel : clip.channels) {
            float[] bone = this.pose[channel.bone];
            for (int axis = 0; axis < 3; axis++) {
                bone[channel.value + axis] = Mth.lerp(share, bone[channel.value + axis], channel.at(seconds, axis));
            }
        }
    }

    void place(Entity[] parts, Vec3 feet, float yaw) {
        Table table = Table.INSTANCE;
        if (table.bones.length == 0) {
            return;
        }
        for (int i = 0; i < table.bones.length; i++) {
            Bone bone = table.bones[i];
            float[] v = this.pose[i];
            Matrix4f at = bone.parent < 0 ? this.bones[i].identity() : this.bones[i].set(this.bones[bone.parent]);
            at.translate(bone.x - v[POSITION] * PIXEL, bone.y + v[POSITION + 1] * PIXEL, bone.z + v[POSITION + 2] * PIXEL)
                    .rotateZ(v[ROTATION + 2] * Mth.DEG_TO_RAD).rotateY(-v[ROTATION + 1] * Mth.DEG_TO_RAD).rotateX(-v[ROTATION] * Mth.DEG_TO_RAD)
                    .scale(v[SCALE], v[SCALE + 1], v[SCALE + 2]);
        }
        double angle = Math.toRadians(yaw);
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        Vector3f point = new Vector3f();
        int part = 0;
        for (Seat seat : table.body) {
            put(parts, part++, this.bones[seat.bone].transformPosition(point.set(seat.x, seat.y, seat.z)), feet, sin, cos);
        }
        for (int i = 0; i < table.limbs.length; i++) {
            this.placeLimb(parts, KrakenMultipartLayout.firstPart(i), KrakenMultipartLayout.limbParts(i), table.limbs[i], feet, sin, cos);
        }
    }

    private void placeLimb(Entity[] parts, int first, int count, Limb limb, Vec3 feet, double sin, double cos) {
        Vector3f[] joints = new Vector3f[limb.bones.length + 1];
        float length = 0.0F;
        for (int i = 0; i < joints.length; i++) {
            joints[i] = i < limb.bones.length ? this.bones[limb.bones[i]].getTranslation(new Vector3f())
                    : this.bones[limb.bones[i - 1]].transformPosition(new Vector3f(limb.tipX, limb.tipY, limb.tipZ));
            length += i == 0 ? 0.0F : joints[i].distance(joints[i - 1]);
        }
        int joint = 1;
        float passed = 0.0F;
        Vector3f point = new Vector3f();
        for (int i = 0; i < count; i++) {
            float wanted = (i + 0.5F) / count * length;
            float span = joints[joint].distance(joints[joint - 1]);
            while (passed + span < wanted && joint + 1 < joints.length) {
                passed += span;
                joint++;
                span = joints[joint].distance(joints[joint - 1]);
            }
            put(parts, first + i, joints[joint - 1].lerp(joints[joint], span <= 0.0F ? 0.0F : (wanted - passed) / span, point), feet, sin, cos);
        }
    }

    private static void put(Entity[] parts, int index, Vector3f middle, Vec3 feet, double sin, double cos) {
        if (index >= parts.length) {
            return;
        }
        Entity part = parts[index];
        double ahead = -middle.z;
        double side = -middle.x;
        part.setPos(feet.x - sin * ahead + cos * side, feet.y + middle.y - part.getBbHeight() * 0.5D, feet.z + cos * ahead + sin * side);
        if (part.distanceToSqr(part.xOld, part.yOld, part.zOld) > LONGEST_GLIDE * LONGEST_GLIDE) {
            rest(part);
        }
    }

    private static double share(KrakenAction action, KrakenAction.Cut cut, double time) {
        double in = cut.takesOver() ? 1.0D : Math.max(0.0D, Math.min(1.0D, (time - cut.from()) / FADE_SECONDS));
        double out = Math.max(0.0D, Math.min(1.0D, 1.0D - (time - action.fadeFrom(cut, FADE_SECONDS)) / FADE_SECONDS));
        double f = Math.min(in, out);
        return f * f * (3.0D - 2.0D * f);
    }

    private record Bone(int parent, float x, float y, float z) {
    }

    private record Seat(int bone, float x, float y, float z) {
    }

    private record Limb(int[] bones, float tipX, float tipY, float tipZ) {
    }

    private record Clip(double length, Channel[] channels) {
    }

    private record Channel(int bone, int value, float[] times, float[][] keys, boolean[] curved) {
        private float at(double seconds, int axis) {
            int last = this.times.length - 1;
            if (seconds <= this.times[0]) {
                return this.keys[0][axis];
            }
            if (seconds >= this.times[last]) {
                return this.keys[last][axis];
            }
            int next = 1;
            while (seconds >= this.times[next]) {
                next++;
            }
            float f = (float) ((seconds - this.times[next - 1]) / (this.times[next] - this.times[next - 1]));
            float from = this.keys[next - 1][axis];
            float to = this.keys[next][axis];
            if (!this.curved[next]) {
                return Mth.lerp(f, from, to);
            }
            // from twice is on purpose, matches geckolib
            return Mth.catmullrom(f, from, from, to, this.keys[Math.min(last, next + 1)][axis]);
        }
    }

    private static final class Table {
        private static final Table INSTANCE = read();

        private final Bone[] bones;
        private final Seat[] body;
        private final Limb[] limbs;
        private final Map<String, Clip> clips;

        private Table(Bone[] bones, Seat[] body, Limb[] limbs, Map<String, Clip> clips) {
            this.bones = bones;
            this.body = body;
            this.limbs = limbs;
            this.clips = clips;
        }

        private static Table read() {
            try (InputStream stream = KrakenHitboxes.class.getResourceAsStream(TABLE)) {
                if (stream != null) {
                    return parse(JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject());
                }
                Antarchy.LOGGER.error("Kraken hit box table {} is missing; its hit boxes won't follow it", TABLE);
            } catch (Exception exception) {
                Antarchy.LOGGER.error("Could not read the Kraken hit box table; its hit boxes won't follow it", exception);
            }
            return new Table(new Bone[0], new Seat[0], new Limb[0], Map.of());
        }

        private static Table parse(JsonObject root) {
            JsonArray boneList = root.getAsJsonArray("bones");
            Bone[] bones = new Bone[boneList.size()];
            for (int i = 0; i < bones.length; i++) {
                JsonArray bone = boneList.get(i).getAsJsonArray();
                bones[i] = new Bone(bone.get(1).getAsInt(), bone.get(2).getAsFloat(), bone.get(3).getAsFloat(), bone.get(4).getAsFloat());
            }
            JsonArray bodyList = root.getAsJsonArray("body");
            Seat[] body = new Seat[bodyList.size()];
            for (int i = 0; i < body.length; i++) {
                JsonArray seat = bodyList.get(i).getAsJsonArray();
                body[i] = new Seat(seat.get(0).getAsInt(), seat.get(1).getAsFloat(), seat.get(2).getAsFloat(), seat.get(3).getAsFloat());
            }
            JsonArray limbList = root.getAsJsonArray("limbs");
            Limb[] limbs = new Limb[limbList.size()];
            for (int i = 0; i < limbs.length; i++) {
                JsonObject limb = limbList.get(i).getAsJsonObject();
                JsonArray chain = limb.getAsJsonArray("bones");
                int[] joints = new int[chain.size()];
                for (int j = 0; j < joints.length; j++) {
                    joints[j] = chain.get(j).getAsInt();
                }
                JsonArray tip = limb.getAsJsonArray("tip");
                limbs[i] = new Limb(joints, tip.get(0).getAsFloat(), tip.get(1).getAsFloat(), tip.get(2).getAsFloat());
            }
            Map<String, Clip> clips = new HashMap<>();
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("clips").entrySet()) {
                JsonObject clip = entry.getValue().getAsJsonObject();
                clips.put(entry.getKey(), new Clip(clip.get("length").getAsDouble(), clip.getAsJsonObject("bones").entrySet().stream()
                        .flatMap(bone -> bone.getValue().getAsJsonObject().entrySet().stream()
                                .map(channel -> channel(Integer.parseInt(bone.getKey()), channel.getKey(), channel.getValue().getAsJsonArray())))
                        .toArray(Channel[]::new)));
            }
            return new Table(bones, body, limbs, clips);
        }

        private static Channel channel(int bone, String name, JsonArray list) {
            float[] times = new float[list.size()];
            float[][] keys = new float[times.length][3];
            boolean[] curved = new boolean[times.length];
            for (int i = 0; i < times.length; i++) {
                JsonArray key = list.get(i).getAsJsonArray();
                times[i] = key.get(0).getAsFloat();
                for (int axis = 0; axis < 3; axis++) {
                    keys[i][axis] = key.get(axis + 1).getAsFloat();
                }
                curved[i] = key.get(4).getAsInt() != 0;
            }
            return new Channel(bone, name.equals("rotation") ? ROTATION : name.equals("position") ? POSITION : SCALE, times, keys, curved);
        }
    }
}
