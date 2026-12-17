package com.craisinlord.antarchy.content.client.hive;

import com.craisinlord.antarchy.content.entity.antzilla.HiveKind;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.math.value.Constant;
import software.bernie.geckolib.loading.object.BakedAnimations;

public final class HiveDancer {
    private static final Map<HiveKind, HiveDancer> DANCERS = new EnumMap<>(HiveKind.class);
    private static final Map<ResourceLocation, HiveDancer> OTHERS = new HashMap<>();
    private static final int FRAMES_PER_BEAT = 8;
    private static final double TICKS_PER_BEAT = 20.0D;
    private static final int FLOATS = 15;
    private static final int NORMAL = 12;
    private static final double SMALL = 3.1D;

    private final BakedGeoModel model;
    private final BakedAnimations dances;
    private final List<Face> faces = new ArrayList<>();
    private final Map<String, Clip> clips = new HashMap<>();

    private HiveDancer(BakedGeoModel model, BakedAnimations dances) {
        this.model = model;
        this.dances = dances;
        model.topLevelBones().forEach(this::collect);
    }

    @Nullable
    static HiveDancer of(HiveKind kind) {
        BakedGeoModel model = GeckoLibCache.getBakedModels().get(kind.model());
        BakedAnimations dances = GeckoLibCache.getBakedAnimations().get(kind.dances());
        if (model == null || dances == null) {
            return null;
        }
        HiveDancer dancer = DANCERS.get(kind);
        if (dancer == null || dancer.model != model || dancer.dances != dances) {
            dancer = new HiveDancer(model, dances);
            DANCERS.put(kind, dancer);
        }
        return dancer;
    }

    @Nullable
    public static HiveDancer of(ResourceLocation model, ResourceLocation animations) {
        BakedGeoModel geo = GeckoLibCache.getBakedModels().get(model);
        BakedAnimations moves = GeckoLibCache.getBakedAnimations().get(animations);
        if (geo == null || moves == null) {
            return null;
        }
        HiveDancer dancer = OTHERS.get(model);
        if (dancer == null || dancer.model != geo || dancer.dances != moves) {
            dancer = new HiveDancer(geo, moves);
            OTHERS.put(model, dancer);
        }
        return dancer;
    }

    public Clip loop(String name) {
        return this.clips.computeIfAbsent("loop:" + name, key -> {
            Animation animation = this.dances.animations().get(name);
            return this.bake(animation, 1, animation == null ? TICKS_PER_BEAT : animation.length());
        });
    }

    static void forget() {
        DANCERS.clear();
    }

    static void warm(int step) {
        HiveKind[] kinds = HiveKind.values();
        HiveDancer dancer = of(kinds[step % kinds.length]);
        if (dancer != null) {
            dancer.dances.animations().keySet().stream().sorted().skip(step / kinds.length).findFirst().ifPresent(dancer::clip);
        }
    }

    private void collect(GeoBone bone) {
        for (GeoCube cube : bone.getCubes()) {
            Vec3 size = cube.size();
            boolean flat = Math.min(size.x, Math.min(size.y, size.z)) <= 0.0D;
            boolean small = Math.max(size.x, Math.max(size.y, size.z)) < SMALL;
            Vector3f middle = middle(cube);
            for (GeoQuad quad : cube.quads()) {
                if (quad != null) {
                    boolean inward = !flat && middle(quad).sub(middle).dot(quad.normal()) < 0.0F;
                    this.faces.add(new Face(quad, inward ? -1.0F : 1.0F, !flat, small));
                }
            }
        }
        bone.getChildBones().forEach(this::collect);
    }

    private static Vector3f middle(GeoQuad quad) {
        Vector3f sum = new Vector3f();
        for (GeoVertex vertex : quad.vertices()) {
            sum.add(vertex.position());
        }
        return sum.div(quad.vertices().length);
    }

    private static Vector3f middle(GeoCube cube) {
        Vector3f sum = new Vector3f();
        int count = 0;
        for (GeoQuad quad : cube.quads()) {
            if (quad != null) {
                sum.add(middle(quad));
                count++;
            }
        }
        return count == 0 ? sum : sum.div(count);
    }

    Clip clip(String name) {
        return this.clips.computeIfAbsent(name, this::bake);
    }

    private Clip bake(String name) {
        Animation animation = this.dances.animations().get(name);
        int beats = animation == null ? 1 : Math.max(1, (int) Math.round(animation.length() / TICKS_PER_BEAT));
        return this.bake(animation, beats, TICKS_PER_BEAT);
    }

    private Clip bake(@Nullable Animation animation, int beats, double ticksPerBeat) {
        Map<String, BoneAnimation> bones = new HashMap<>();
        if (animation != null) {
            for (BoneAnimation bone : animation.boneAnimations()) {
                bones.put(bone.boneName(), bone);
            }
        }
        float[][] frames = new float[beats * FRAMES_PER_BEAT][];
        for (int i = 0; i < frames.length; i++) {
            float[] frame = new float[this.faces.size() * FLOATS];
            Baker baker = new Baker(bones, i * ticksPerBeat / FRAMES_PER_BEAT, frame);
            this.model.topLevelBones().forEach(bone -> baker.bone(bone, new Matrix4f()));
            frames[i] = frame;
        }
        return new Clip(frames, beats);
    }

    public void draw(VertexConsumer out, Matrix4f at, Pose pose, boolean far, int light) {
        Clip clip = pose.clip;
        Clip before = pose.blend >= 1.0F ? null : pose.before;
        double time = clip.frame(pose.beat);
        float[] from = clip.frames[Mth.floor(time) % clip.frames.length];
        float[] to = clip.frames[(Mth.floor(time) + 1) % clip.frames.length];
        float share = (float) Mth.frac(time);
        double oldTime = before == null ? 0.0D : before.frame(pose.beatBefore);
        float[] old = before == null ? null : before.frames[Mth.floor(oldTime) % before.frames.length];
        float[] oldTo = before == null ? null : before.frames[(Mth.floor(oldTime) + 1) % before.frames.length];
        float oldShare = (float) Mth.frac(oldTime);
        float m00 = at.m00();
        float m01 = at.m01();
        float m02 = at.m02();
        float m10 = at.m10();
        float m11 = at.m11();
        float m12 = at.m12();
        float m20 = at.m20();
        float m21 = at.m21();
        float m22 = at.m22();
        float m30 = at.m30();
        float m31 = at.m31();
        float m32 = at.m32();
        float shrink = 1.0F / Mth.sqrt(m00 * m00 + m01 * m01 + m02 * m02);
        for (int i = 0; i < this.faces.size(); i++) {
            Face face = this.faces.get(i);
            if (far && face.small) {
                continue;
            }
            int start = i * FLOATS;
            float nx = from[start + NORMAL];
            float ny = from[start + NORMAL + 1];
            float nz = from[start + NORMAL + 2];
            float wx = (m00 * nx + m10 * ny + m20 * nz) * shrink;
            float wy = (m01 * nx + m11 * ny + m21 * nz) * shrink;
            float wz = (m02 * nx + m12 * ny + m22 * nz) * shrink;
            for (int corner = 0; corner < 4; corner++) {
                int k = start + corner * 3;
                float x = from[k] + (to[k] - from[k]) * share;
                float y = from[k + 1] + (to[k + 1] - from[k + 1]) * share;
                float z = from[k + 2] + (to[k + 2] - from[k + 2]) * share;
                if (old != null) {
                    float ox = old[k] + (oldTo[k] - old[k]) * oldShare;
                    float oy = old[k + 1] + (oldTo[k + 1] - old[k + 1]) * oldShare;
                    float oz = old[k + 2] + (oldTo[k + 2] - old[k + 2]) * oldShare;
                    x = ox + (x - ox) * pose.blend;
                    y = oy + (y - oy) * pose.blend;
                    z = oz + (z - oz) * pose.blend;
                }
                float px = m00 * x + m10 * y + m20 * z + m30;
                float py = m01 * x + m11 * y + m21 * z + m31;
                float pz = m02 * x + m12 * y + m22 * z + m32;
                if (corner == 0 && face.solid && old == null && px * wx + py * wy + pz * wz > 0.1F) {
                    break;
                }
                out.addVertex(px, py, pz, -1, face.u[corner], face.v[corner], OverlayTexture.NO_OVERLAY, light, wx, wy, wz);
            }
        }
    }

    public record Pose(Clip clip, @Nullable Clip before, float blend, double beat, double beatBefore) {
        public Pose(Clip clip, @Nullable Clip before, float blend, double beat) {
            this(clip, before, blend, beat, beat);
        }
    }

    public static final class Clip {
        private final float[][] frames;
        private final int beats;

        private Clip(float[][] frames, int beats) {
            this.frames = frames;
            this.beats = beats;
        }

        private double frame(double beat) {
            return Mth.positiveModulo(beat, this.beats) * FRAMES_PER_BEAT;
        }
    }

    private static final class Face {
        private final GeoQuad quad;
        private final float outward;
        private final boolean solid;
        private final boolean small;
        private final float[] u = new float[4];
        private final float[] v = new float[4];

        private Face(GeoQuad quad, float outward, boolean solid, boolean small) {
            this.quad = quad;
            this.outward = outward;
            this.solid = solid;
            this.small = small;
            for (int i = 0; i < 4; i++) {
                this.u[i] = quad.vertices()[i].texU();
                this.v[i] = quad.vertices()[i].texV();
            }
        }
    }

    private final class Baker {
        private final Map<String, BoneAnimation> bones;
        private final double tick;
        private final float[] frame;
        private int face;

        private Baker(Map<String, BoneAnimation> bones, double tick, float[] frame) {
            this.bones = bones;
            this.tick = tick;
            this.frame = frame;
        }

        private void bone(GeoBone bone, Matrix4f parent) {
            BoneAnimation moves = this.bones.get(bone.getName());
            BoneSnapshot rest = bone.getInitialSnapshot();
            Matrix4f at = new Matrix4f(parent);
            if (moves != null) {
                KeyframeStack<Keyframe<MathValue>> position = moves.positionKeyFrames();
                at.translate(-this.value(position.xKeyframes()) / 16.0F, this.value(position.yKeyframes()) / 16.0F, this.value(position.zKeyframes()) / 16.0F);
            }
            at.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
            KeyframeStack<Keyframe<MathValue>> turn = moves == null ? new KeyframeStack<>() : moves.rotationKeyFrames();
            at.rotateZ((rest == null ? bone.getRotZ() : rest.getRotZ()) + this.value(turn.zKeyframes(), 1.0F * Mth.DEG_TO_RAD));
            at.rotateY((rest == null ? bone.getRotY() : rest.getRotY()) + this.value(turn.yKeyframes(), -1.0F * Mth.DEG_TO_RAD));
            at.rotateX((rest == null ? bone.getRotX() : rest.getRotX()) + this.value(turn.xKeyframes(), -1.0F * Mth.DEG_TO_RAD));
            if (moves != null) {
                KeyframeStack<Keyframe<MathValue>> size = moves.scaleKeyFrames();
                at.scale(this.size(size.xKeyframes()), this.size(size.yKeyframes()), this.size(size.zKeyframes()));
            }
            at.translate(-bone.getPivotX() / 16.0F, -bone.getPivotY() / 16.0F, -bone.getPivotZ() / 16.0F);
            for (GeoCube cube : bone.getCubes()) {
                this.cube(cube, at);
            }
            for (GeoBone child : bone.getChildBones()) {
                this.bone(child, at);
            }
        }

        private void cube(GeoCube cube, Matrix4f bone) {
            Vec3 pivot = cube.pivot();
            Vec3 turn = cube.rotation();
            Matrix4f at = new Matrix4f(bone)
                    .translate((float) pivot.x / 16.0F, (float) pivot.y / 16.0F, (float) pivot.z / 16.0F)
                    .rotateZ((float) turn.z).rotateY((float) turn.y).rotateX((float) turn.x)
                    .translate((float) -pivot.x / 16.0F, (float) -pivot.y / 16.0F, (float) -pivot.z / 16.0F);
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) {
                    continue;
                }
                Face face = HiveDancer.this.faces.get(this.face);
                int k = this.face++ * FLOATS;
                for (GeoVertex vertex : face.quad.vertices()) {
                    Vector3f position = at.transformPosition(new Vector3f(vertex.position()));
                    this.frame[k++] = position.x;
                    this.frame[k++] = position.y;
                    this.frame[k++] = position.z;
                }
                Vector3f normal = at.transformDirection(new Vector3f(quad.normal())).mul(face.outward);
                if (normal.lengthSquared() > 1.0E-6F) {
                    normal.normalize();
                }
                this.frame[k++] = normal.x;
                this.frame[k++] = normal.y;
                this.frame[k] = normal.z;
            }
        }

        private float size(List<Keyframe<MathValue>> keys) {
            return keys.isEmpty() ? 1.0F : this.value(keys);
        }

        private float value(List<Keyframe<MathValue>> keys) {
            return this.value(keys, 1.0F);
        }

        private static double read(MathValue value, float formula) {
            return value instanceof Constant ? value.get() : value.get() * formula;
        }

        private float value(List<Keyframe<MathValue>> keys, float formula) {
            double left = this.tick;
            for (Keyframe<MathValue> key : keys) {
                if (left <= key.length()) {
                    double share = key.length() <= 0.0D ? 1.0D : left / key.length();
                    return (float) Mth.lerp(share, read(key.startValue(), formula), read(key.endValue(), formula));
                }
                left -= key.length();
            }
            return keys.isEmpty() ? 0.0F : (float) read(keys.getLast().endValue(), formula);
        }
    }
}
