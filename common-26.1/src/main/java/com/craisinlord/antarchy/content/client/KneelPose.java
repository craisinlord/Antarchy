package com.craisinlord.antarchy.content.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class KneelPose {
    private static final float LEAN = 20.0F;
    private static final float SINK = 0.18F;
    private static final float MOST_SINK = 1.0F;

    private KneelPose() {
    }

    public static void apply(PoseStack poseStack, float amount, float bodyYaw, float height) {
        float eased = amount * amount * (3.0F - 2.0F * amount);
        poseStack.translate(0.0F, -Math.min(MOST_SINK, height * SINK) * eased, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(LEAN * eased));
        poseStack.mulPose(Axis.YP.rotationDegrees(bodyYaw));
    }
}
