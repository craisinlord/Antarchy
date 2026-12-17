package com.craisinlord.antarchy.content.client.model;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

public final class EmperorTailAim {
    private static final float PIXELS = 16.0F;
    private static final float NUDGE = 0.01F;
    private static final float MOST_BEND = 0.6F;
    private static final int STEPS = 4;
    private static final Vector3f STING = new Vector3f(0.0F, 49.0F, 104.0F);

    private EmperorTailAim() {
    }

    public static void bend(BoneSnapshots bones, Vector2f aim) {
        if (Math.abs(aim.x) + Math.abs(aim.y) < 0.02F) {
            return;
        }
        BoneSnapshot root = bones.get("tail_base").orElse(null);
        BoneSnapshot middle = bones.get("tail").orElse(null);
        BoneSnapshot end = bones.get("tail2").orElse(null);
        if (root == null || middle == null || end == null) {
            return;
        }
        BoneSnapshot[] chain = {root, middle, end};
        Vector3f start = sting(chain);
        float lever = root.getBone().pivotZ() - start.z;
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
    }

    private static float limited(BoneSnapshot bone, float bent, float more) {
        float next = Math.clamp(bent + more, -MOST_BEND, MOST_BEND);
        bone.setRotX(bone.getRotX() + next - bent);
        return next;
    }

    private static Vector3f nudged(BoneSnapshot[] chain, BoneSnapshot bone) {
        float before = bone.getRotX();
        bone.setRotX(before + NUDGE);
        Vector3f at = sting(chain);
        bone.setRotX(before);
        return at;
    }

    private static Vector3f sting(BoneSnapshot[] chain) {
        Matrix4f pose = new Matrix4f();
        for (BoneSnapshot moved : chain) {
            GeoBone bone = moved.getBone();
            pose.translate(bone.pivotX() - moved.getTranslateX(), bone.pivotY() + moved.getTranslateY(), bone.pivotZ() + moved.getTranslateZ())
                    .rotateZ(bone.baseRotZ() + moved.getRotZ()).rotateY(bone.baseRotY() + moved.getRotY()).rotateX(bone.baseRotX() + moved.getRotX())
                    .scale(moved.getScaleX(), moved.getScaleY(), moved.getScaleZ())
                    .translate(-bone.pivotX(), -bone.pivotY(), -bone.pivotZ());
        }
        return pose.transformPosition(new Vector3f(STING));
    }
}
