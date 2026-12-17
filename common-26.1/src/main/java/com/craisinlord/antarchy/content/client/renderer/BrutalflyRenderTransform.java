package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class BrutalflyRenderTransform {
    private BrutalflyRenderTransform() {
    }

    public static void rotate(PoseStack poseStack, float pitch, float roll) {
        poseStack.mulPose(Axis.XP.rotation(pitch));
        poseStack.mulPose(Axis.ZP.rotation(roll));
    }
}
