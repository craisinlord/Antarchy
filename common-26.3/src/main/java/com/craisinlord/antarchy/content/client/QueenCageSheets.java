package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.client.renderer.AntarchySkyDraw;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

public final class QueenCageSheets {
    private QueenCageSheets() {
    }

    public static void render(PoseStack poseStack, SubmitNodeCollector collector, Vec3 eye, float partialTick) {
        QueenCageRenderer.render((texture, quads) -> collector.submitCustomGeometry(poseStack, AntarchySkyDraw.additiveTexture(texture),
                (pose, buffer) -> quads.accept(pose.pose(), buffer)), Minecraft.getInstance().gameRenderer.mainCamera().getCullFrustum(), eye, partialTick);
    }
}
