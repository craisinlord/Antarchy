package com.craisinlord.antarchy.content.client.renderer;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Predicate;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class BoneSubmits {
    private BoneSubmits() {
    }

    static <R extends GeoRenderState> void model(RenderPassInfo<R> pass, SubmitNodeCollector collector, RenderType type, int order,
                                                 int light, int overlay, int color) {
        PoseStack poseStack = pass.poseStack();
        collector.order(order).submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            poseStack.pushPose();
            poseStack.last().set(pose);
            pass.renderPosed(() -> pass.model().render(pass, buffer, light, overlay, color));
            poseStack.popPose();
        });
    }

    static <R extends GeoRenderState> void bones(RenderPassInfo<R> pass, SubmitNodeCollector collector, RenderType type, int order,
                                                 Predicate<GeoBone> drawn, int color) {
        bones(pass, collector.order(order), type, drawn, 0xF000F0, OverlayTexture.NO_OVERLAY, color);
    }

    static <R extends GeoRenderState> void bones(RenderPassInfo<R> pass, OrderedSubmitNodeCollector collector, RenderType type,
                                                 Predicate<GeoBone> drawn, int light, int overlay, int color) {
        PoseStack poseStack = pass.poseStack();
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            poseStack.pushPose();
            poseStack.last().set(pose);
            pass.renderPosed(() -> {
                for (GeoBone bone : pass.model().topLevelBones()) {
                    walk(pass, bone, poseStack, buffer, drawn, light, overlay, color);
                }
            });
            poseStack.popPose();
        });
    }

    private static <R extends GeoRenderState> void walk(RenderPassInfo<R> pass, GeoBone bone, PoseStack poseStack, VertexConsumer buffer,
                                                        Predicate<GeoBone> drawn, int light, int overlay, int color) {
        poseStack.pushPose();
        RenderUtil.prepMatrixForBone(poseStack, bone);
        if (drawn.test(bone)) {
            bone.render(pass, poseStack, buffer, light, overlay, color);
        }
        if (bone.frameSnapshot == null || !bone.frameSnapshot.areChildrenHidden()) {
            for (GeoBone child : bone.children()) {
                walk(pass, child, poseStack, buffer, drawn, light, overlay, color);
            }
        }
        poseStack.popPose();
    }
}
