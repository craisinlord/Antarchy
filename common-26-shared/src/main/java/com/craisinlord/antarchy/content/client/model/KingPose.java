package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.content.entity.king.KingGaze;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class KingPose {
    private static final int NECK_BONES = 4;
    private static final float PIXELS = 16.0F;

    private final KingBlend blend = new KingBlend();
    private final NeckDroop droop = new NeckDroop();
    private final Map<KingHead, KingGaze.Sight> sights = new EnumMap<>(KingHead.class);

    void apply(KingEntity king, Collection<GeoBone> bones, BoneSnapshots snapshots, float partialTick) {
        double time = BossClock.renderTime(partialTick);
        this.blend.apply(king, bones, snapshots, time);
        this.look(king, snapshots, partialTick);
        this.droop(king, snapshots, time);
    }

    private void droop(KingEntity king, BoneSnapshots snapshots, double time) {
        for (KingHead head : KingHead.values()) {
            float sag = this.droop.sag(head, king.broken(head), time);
            snapshots.ifPresent(head.stumpBone(), bone -> {
                bone.setRotX(bone.getRotX() - NeckDroop.PITCH * sag);
                bone.setRotY(bone.getRotY() + NeckDroop.SPLAY * sag * (float) head.sign());
            });
        }
    }

    private void look(KingEntity king, BoneSnapshots snapshots, float partialTick) {
        KingGaze gaze = king.gaze();
        for (KingGaze.Head head : gaze.heads()) {
            snapshots.ifPresent(head.bone(NECK_BONES - 1), bone -> this.sights.put(head.head(), sight(bone.getBone(), snapshots)));
        }
        gaze.update(king, partialTick, this.sights);
        double now = gaze.now();
        for (KingGaze.Head head : gaze.heads()) {
            for (int part = 0; part < NECK_BONES; part++) {
                float aim = (float) Math.toRadians(head.aimDegrees(part));
                if (Math.abs(aim) > 1.0E-3F) {
                    snapshots.ifPresent(head.bone(part), bone -> turn(bone, snapshots, new Quaternionf().rotateY(-aim)));
                }
            }
            double weight = head.weight();
            if (weight <= 0.0D) {
                continue;
            }
            float heading = (float) Math.toRadians(head.heading());
            Vector3f sideways = new Vector3f((float) Math.cos(heading), 0.0F, (float) Math.sin(heading));
            for (int part = 0; part < NECK_BONES; part++) {
                double fidget = part == NECK_BONES - 1 ? head.fidgetDegrees(now) : 0.0D;
                float yaw = (float) (Math.toRadians(head.yawDegrees(part) + fidget) * weight);
                float pitch = (float) (Math.toRadians(head.pitchDegrees(part)) * weight);
                snapshots.ifPresent(head.bone(part), bone -> turn(bone, snapshots, new Quaternionf().rotateAxis(-pitch, sideways).rotateY(-yaw)));
            }
            double jaw = Math.toRadians(head.jawDegrees(now)) * weight;
            snapshots.ifPresent(head.bone(NECK_BONES), bone -> bone.setRotX(bone.getRotX() - (float) jaw));
        }
    }

    private static KingGaze.Sight sight(GeoBone head, BoneSnapshots snapshots) {
        Matrix4f pose = pose(head, snapshots);
        Vector3f mouth = pose.transformPosition(new Vector3f(head.pivotX() / PIXELS, head.pivotY() / PIXELS, head.pivotZ() / PIXELS))
                .mul(KingModel.RENDER_SCALE);
        Vector3f facing = pose.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
        return KingGaze.Sight.of(new Vec3(mouth.x, mouth.y, -mouth.z), new Vec3(facing.x, facing.y, -facing.z));
    }

    private static void turn(BoneSnapshot posed, BoneSnapshots snapshots, Quaternionf turn) {
        GeoBone bone = posed.getBone();
        Quaternionf parent = turned(bone.parent(), snapshots);
        Quaternionf own = new Quaternionf(parent).conjugate().mul(turn).mul(parent).mul(rotation(bone, posed));
        Vector3f angles = own.get(new Matrix3f()).getEulerAnglesZYX(new Vector3f());
        posed.setRotX(angles.x - bone.baseRotX());
        posed.setRotY(angles.y - bone.baseRotY());
        posed.setRotZ(angles.z - bone.baseRotZ());
    }

    private static Quaternionf turned(GeoBone bone, BoneSnapshots snapshots) {
        return bone == null ? new Quaternionf() : turned(bone.parent(), snapshots).mul(rotation(bone, snapshots.get(bone)));
    }

    private static Quaternionf rotation(GeoBone bone, BoneSnapshot posed) {
        return new Quaternionf().rotationZYX(bone.baseRotZ() + posed.getRotZ(), bone.baseRotY() + posed.getRotY(), bone.baseRotX() + posed.getRotX());
    }

    private static Matrix4f pose(GeoBone bone, BoneSnapshots snapshots) {
        Matrix4f pose = bone.parent() == null ? new Matrix4f() : pose(bone.parent(), snapshots);
        BoneSnapshot posed = snapshots.get(bone);
        float x = bone.pivotX() / PIXELS;
        float y = bone.pivotY() / PIXELS;
        float z = bone.pivotZ() / PIXELS;
        return pose.translate(x - posed.getTranslateX() / PIXELS, y + posed.getTranslateY() / PIXELS, z + posed.getTranslateZ() / PIXELS)
                .rotate(rotation(bone, posed)).scale(posed.getScaleX(), posed.getScaleY(), posed.getScaleZ()).translate(-x, -y, -z);
    }
}
