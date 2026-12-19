package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.king.KingGaze;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.google.common.collect.Collections2;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.model.GeoModel;

public final class KingPose {
    private static final int NECK_BONES = 4;
    private static final float PIXELS = 16.0F;

    private final KingBlend blend = new KingBlend();
    private final NeckDroop droop = new NeckDroop();
    private final Map<KingHead, KingGaze.Sight> sights = new EnumMap<>(KingHead.class);

    public void apply(KingEntity king, GeoModel<KingEntity> model, float partialTick) {
        for (KingHead head : KingHead.values()) {
            model.getBone(head.stumpBone()).ifPresent(bone -> bone.setTrackingMatrices(true));
        }
        Collection<CoreGeoBone> registered = model.getAnimationProcessor().getRegisteredBones();
        Collection<GeoBone> bones = Collections2.transform(registered, GeoBone.class::cast);
        this.blend.apply(king, bones, BossClock.renderTime(partialTick));
        this.look(king, model, partialTick);
        this.droop(king, model, BossClock.renderTime(partialTick));
        bones.forEach(GeoBone::resetStateChanges);
    }

    private void droop(KingEntity king, GeoModel<KingEntity> model, double time) {
        for (KingHead head : KingHead.values()) {
            float sag = this.droop.sag(head, king.broken(head), time);
            model.getBone(head.stumpBone()).ifPresent(bone -> {
                bone.setRotX(bone.getRotX() - NeckDroop.PITCH * sag);
                bone.setRotY(bone.getRotY() + NeckDroop.SPLAY * sag * (float) head.sign());
            });
        }
    }

    private void look(KingEntity king, GeoModel<KingEntity> model, float partialTick) {
        KingGaze gaze = king.gaze();
        for (KingGaze.Head head : gaze.heads()) {
            model.getBone(head.bone(NECK_BONES - 1)).ifPresent(bone -> this.sights.put(head.head(), sight(bone)));
        }
        gaze.update(king, partialTick, this.sights);
        double now = gaze.now();
        for (KingGaze.Head head : gaze.heads()) {
            for (int part = 0; part < NECK_BONES; part++) {
                float aim = (float) Math.toRadians(head.aimDegrees(part));
                if (Math.abs(aim) > 1.0E-3F) {
                    model.getBone(head.bone(part)).ifPresent(bone -> turn(bone, new Quaternionf().rotateY(-aim)));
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
                model.getBone(head.bone(part)).ifPresent(bone -> turn(bone, new Quaternionf().rotateAxis(-pitch, sideways).rotateY(-yaw)));
            }
            double jaw = Math.toRadians(head.jawDegrees(now)) * weight;
            model.getBone(head.bone(NECK_BONES)).ifPresent(bone -> bone.setRotX(bone.getRotX() - (float) jaw));
        }
    }

    private static KingGaze.Sight sight(GeoBone head) {
        Matrix4f pose = pose(head);
        Vector3f mouth = pose.transformPosition(new Vector3f(head.getPivotX() / PIXELS, head.getPivotY() / PIXELS, head.getPivotZ() / PIXELS))
                .mul(KingModel.RENDER_SCALE);
        Vector3f facing = pose.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
        return KingGaze.Sight.of(new Vec3(mouth.x, mouth.y, -mouth.z), new Vec3(facing.x, facing.y, -facing.z));
    }

    private static void turn(GeoBone bone, Quaternionf turn) {
        Quaternionf parent = turned(bone.getParent());
        Quaternionf own = new Quaternionf(parent).conjugate().mul(turn).mul(parent).mul(rotation(bone));
        Vector3f angles = own.get(new Matrix3f()).getEulerAnglesZYX(new Vector3f());
        bone.setRotX(angles.x);
        bone.setRotY(angles.y);
        bone.setRotZ(angles.z);
    }

    private static Quaternionf turned(GeoBone bone) {
        return bone == null ? new Quaternionf() : turned(bone.getParent()).mul(rotation(bone));
    }

    private static Quaternionf rotation(GeoBone bone) {
        return new Quaternionf().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
    }

    private static Matrix4f pose(GeoBone bone) {
        Matrix4f pose = bone.getParent() == null ? new Matrix4f() : pose(bone.getParent());
        float x = bone.getPivotX() / PIXELS;
        float y = bone.getPivotY() / PIXELS;
        float z = bone.getPivotZ() / PIXELS;
        return pose.translate(x - bone.getPosX() / PIXELS, y + bone.getPosY() / PIXELS, z + bone.getPosZ() / PIXELS)
                .rotate(rotation(bone)).scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ()).translate(-x, -y, -z);
    }
}
