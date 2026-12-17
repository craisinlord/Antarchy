package com.craisinlord.antarchy.content.client.model;

import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

final class EmperorTailAim {
    private static final float PIXELS = 16.0F;
    private static final float NUDGE = 0.01F;
    private static final float MOST_BEND = 0.6F;
    private static final int STEPS = 4;
    private static final Vector3f STING = new Vector3f(0.0F, 49.0F, 104.0F);

    private EmperorTailAim() {
    }

    static void bend(GeoModel<?> model, Vector2f aim) {
        if (Math.abs(aim.x) + Math.abs(aim.y) < 0.02F) {
            return;
        }
        GeoBone root = model.getBone("tail_base").orElse(null);
        GeoBone middle = model.getBone("tail").orElse(null);
        GeoBone end = model.getBone("tail2").orElse(null);
        if (root == null || middle == null || end == null) {
            return;
        }
        GeoBone[] chain = {root, middle, end};
        Vector3f start = sting(chain);
        float lever = root.getPivotZ() - start.z;
        if (Math.abs(lever) > PIXELS) {
            root.setRotY(root.getRotY() - (float) Math.atan(aim.x * PIXELS / lever));
        }
        float wantedZ = start.z - aim.y * PIXELS;
        float rootBend = 0.0F;
        float endBend = 0.0F;
        for (int i = 0; i < STEPS; i++) {
            Vector3f now = sting(chain);
            float missY = start.y - now.y;
            float missZ = wantedZ - now.z;
            Vector3f byRoot = nudged(chain, root).sub(now).div(NUDGE);
            Vector3f byEnd = nudged(chain, end).sub(now).div(NUDGE);
            float area = byRoot.y * byEnd.z - byRoot.z * byEnd.y;
            if (Math.abs(area) < 1.0F) {
                break;
            }
            rootBend = limited(root, rootBend, (missY * byEnd.z - missZ * byEnd.y) / area);
            endBend = limited(end, endBend, (byRoot.y * missZ - byRoot.z * missY) / area);
        }
        for (GeoBone bone : chain) {
            bone.resetStateChanges();
        }
    }

    private static float limited(GeoBone bone, float bent, float more) {
        float next = Mth.clamp(bent + more, -MOST_BEND, MOST_BEND);
        bone.setRotX(bone.getRotX() + next - bent);
        return next;
    }

    private static Vector3f nudged(GeoBone[] chain, GeoBone bone) {
        float before = bone.getRotX();
        bone.setRotX(before + NUDGE);
        Vector3f at = sting(chain);
        bone.setRotX(before);
        return at;
    }

    private static Vector3f sting(GeoBone[] chain) {
        Matrix4f pose = new Matrix4f();
        for (GeoBone bone : chain) {
            pose.translate(bone.getPivotX() - bone.getPosX(), bone.getPivotY() + bone.getPosY(), bone.getPivotZ() + bone.getPosZ())
                    .rotateZ(bone.getRotZ()).rotateY(bone.getRotY()).rotateX(bone.getRotX())
                    .scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ())
                    .translate(-bone.getPivotX(), -bone.getPivotY(), -bone.getPivotZ());
        }
        return pose.transformPosition(new Vector3f(STING));
    }
}
