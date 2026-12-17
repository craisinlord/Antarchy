package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

public final class ThoraxisBubbleSheets {
    private ThoraxisBubbleSheets() {
    }

    public static void render(PoseStack poseStack, SubmitNodeCollector collector, Vec3 cameraPos, float partialTick) {
        ThoraxisBubbleRenderer.render((texture, quads) -> collector.submitCustomGeometry(poseStack, AntarchySkyDraw.additiveTexture(texture),
                (pose, buffer) -> quads.accept(pose.pose(), buffer)), cameraPos, Minecraft.getInstance().gameRenderer.mainCamera().getCullFrustum(), partialTick);
    }
}
