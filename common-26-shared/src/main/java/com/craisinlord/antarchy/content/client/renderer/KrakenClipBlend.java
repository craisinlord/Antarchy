package com.craisinlord.antarchy.content.client.renderer;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.renderer.base.BoneSnapshots;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

final class KrakenClipBlend {
    private static final int VALUES = 9;

    private KrakenClipBlend() {
    }

    static void apply(ControllerState idle, @Nullable ControllerState left, float handover, ControllerState action, BoneSnapshots snapshots, float share) {
        BoneAnimation[] bones = action.animationPoint().animation().boneAnimations();
        float[] rest = pose(idle, bones, snapshots);
        float[] before = left == null ? null : pose(left, bones, snapshots);
        AnimationProcessor.createBoneSnapshots(action, snapshots);
        if (before != null) {
            mix(before, bones, snapshots, handover);
        }
        mix(rest, bones, snapshots, share);
    }

    static void over(ControllerState clip, BoneSnapshots snapshots, float share) {
        BoneAnimation[] bones = clip.animationPoint().animation().boneAnimations();
        float[] under = kept(bones, snapshots);
        AnimationProcessor.createBoneSnapshots(clip, snapshots);
        mix(under, bones, snapshots, share);
    }

    private static float[] pose(ControllerState state, BoneAnimation[] bones, BoneSnapshots snapshots) {
        AnimationProcessor.createBoneSnapshots(state, snapshots);
        return kept(bones, snapshots);
    }

    private static float[] kept(BoneAnimation[] bones, BoneSnapshots snapshots) {
        float[] pose = new float[bones.length * VALUES];
        for (int i = 0; i < bones.length; i++) {
            BoneSnapshot bone = snapshots.get(bones[i].boneName()).orElse(null);
            if (bone != null) {
                keep(pose, i * VALUES, bone);
            }
        }
        return pose;
    }

    private static void mix(float[] under, BoneAnimation[] bones, BoneSnapshots snapshots, float share) {
        for (int i = 0; i < bones.length; i++) {
            BoneSnapshot bone = snapshots.get(bones[i].boneName()).orElse(null);
            if (bone != null) {
                mix(under, i * VALUES, bones[i], bone, share);
            }
        }
    }

    private static void keep(float[] under, int at, BoneSnapshot bone) {
        under[at] = bone.getRotX();
        under[at + 1] = bone.getRotY();
        under[at + 2] = bone.getRotZ();
        under[at + 3] = bone.getTranslateX();
        under[at + 4] = bone.getTranslateY();
        under[at + 5] = bone.getTranslateZ();
        under[at + 6] = bone.getScaleX();
        under[at + 7] = bone.getScaleY();
        under[at + 8] = bone.getScaleZ();
    }

    private static void mix(float[] under, int at, BoneAnimation clip, BoneSnapshot bone, float share) {
        KeyframeStack turn = clip.rotationKeyFrames();
        bone.setRotation(
                Mth.lerp(share(turn.xKeyframes().length, share), under[at], bone.getRotX()),
                Mth.lerp(share(turn.yKeyframes().length, share), under[at + 1], bone.getRotY()),
                Mth.lerp(share(turn.zKeyframes().length, share), under[at + 2], bone.getRotZ()));
        KeyframeStack move = clip.positionKeyFrames();
        bone.setTranslation(
                Mth.lerp(share(move.xKeyframes().length, share), under[at + 3], bone.getTranslateX()),
                Mth.lerp(share(move.yKeyframes().length, share), under[at + 4], bone.getTranslateY()),
                Mth.lerp(share(move.zKeyframes().length, share), under[at + 5], bone.getTranslateZ()));
        KeyframeStack scale = clip.scaleKeyFrames();
        bone.setScale(
                Mth.lerp(share(scale.xKeyframes().length, share), under[at + 6], bone.getScaleX()),
                Mth.lerp(share(scale.yKeyframes().length, share), under[at + 7], bone.getScaleY()),
                Mth.lerp(share(scale.zKeyframes().length, share), under[at + 8], bone.getScaleZ()));
    }

    private static float share(int keyframes, float share) {
        return keyframes == 0 ? 0.0F : share;
    }
}
