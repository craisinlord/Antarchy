package com.craisinlord.antarchy.content.client.model;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;

abstract class PoseBlend<T> {
    protected static final double SETTLE_TICKS = 8.0D;
    private static final double NECK_TURN_PER_TICK = Math.toRadians(8.0D);
    private static final double LONGEST_TICKS = 10.0D;
    private static final double FORGET_TICKS = 10.0D;
    private static final int HELD_FRAMES = 2;
    private static final double MOST_TURN_PER_TICK = Math.toRadians(40.0D);
    private static final double SPARE_TURN = Math.toRadians(6.0D);

    private final Map<String, Joint> joints = new HashMap<>();
    private boolean known;
    private double last;
    private double start;
    private double length;
    private int held;

    final void apply(T boss, Collection<GeoBone> bones, BoneSnapshots snapshots, double time) {
        boolean fresh = !this.known || Math.abs(time - this.last) > FORGET_TICKS;
        double now = fresh ? time : Math.max(time, this.last);
        double most = SPARE_TURN + MOST_TURN_PER_TICK * Math.min(1.5D, now - this.last);
        this.last = now;
        double ticks = this.changed(boss, now);
        if (fresh) {
            this.known = true;
            this.length = 0.0D;
            this.held = 0;
        } else if (ticks > 0.0D) {
            this.length = ticks;
            this.held = HELD_FRAMES;
        }
        if (!fresh && this.held <= 0 && this.jumped(bones, snapshots, most)) {
            this.length = SETTLE_TICKS;
            this.held = 1;
        }
        if (this.held > 0) {
            this.start = now;
        }
        double share = this.length <= 0.0D ? 0.0D : 1.0D - Mth.smoothstep((float) Math.clamp((now - this.start) / this.length, 0.0D, 1.0D));
        for (GeoBone bone : bones) {
            this.joints.computeIfAbsent(bone.name(), ignored -> new Joint()).apply(snapshots.get(bone), this.held > 0, (float) share);
        }
        if (this.held > 0) {
            this.length = Math.max(this.length, Math.min(LONGEST_TICKS, this.furthestNeck() / NECK_TURN_PER_TICK));
        }
        this.held = Math.max(0, this.held - 1);
    }

    private double furthestNeck() {
        double most = 0.0D;
        for (Map.Entry<String, Joint> joint : this.joints.entrySet()) {
            if (joint.getKey().contains("neck")) {
                most = Math.max(most, joint.getValue().furthest());
            }
        }
        return most;
    }

    private boolean jumped(Collection<GeoBone> bones, BoneSnapshots snapshots, double most) {
        for (GeoBone bone : bones) {
            Joint joint = bone.name().contains("neck") ? this.joints.get(bone.name()) : null;
            if (joint != null && joint.jumped(snapshots.get(bone), most)) {
                return true;
            }
        }
        return false;
    }

    protected abstract double changed(T boss, double now);

    private static final class Joint {
        private final float[] shown = new float[6];
        private final float[] offset = new float[6];
        private final float[] before = new float[3];

        private double furthest() {
            return Math.max(Math.abs(this.offset[0]), Math.max(Math.abs(this.offset[1]), Math.abs(this.offset[2])));
        }

        private boolean jumped(BoneSnapshot bone, double most) {
            return turn(bone.getRotX() - this.before[0]) > most || turn(bone.getRotY() - this.before[1]) > most
                    || turn(bone.getRotZ() - this.before[2]) > most;
        }

        private static double turn(float by) {
            return Math.abs(by - Mth.TWO_PI * Math.round(by / Mth.TWO_PI));
        }

        private void apply(BoneSnapshot bone, boolean hold, float share) {
            float[] posed = {bone.getRotX(), bone.getRotY(), bone.getRotZ(), bone.getTranslateX(), bone.getTranslateY(), bone.getTranslateZ()};
            System.arraycopy(posed, 0, this.before, 0, this.before.length);
            for (int i = 0; i < posed.length; i++) {
                if (hold) {
                    float away = this.shown[i] - posed[i];
                    this.offset[i] = i < 3 ? away - Mth.TWO_PI * Math.round(away / Mth.TWO_PI) : away;
                }
                this.shown[i] = posed[i] + this.offset[i] * share;
            }
            if (share <= 0.0F) {
                return;
            }
            bone.setRotX(this.shown[0]);
            bone.setRotY(this.shown[1]);
            bone.setRotZ(this.shown[2]);
            bone.setTranslateX(this.shown[3]);
            bone.setTranslateY(this.shown[4]);
            bone.setTranslateZ(this.shown[5]);
        }
    }
}
