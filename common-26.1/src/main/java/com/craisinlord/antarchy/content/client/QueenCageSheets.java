package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.client.renderer.AntarchySkyDraw;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.Vec3;

public final class QueenCageSheets {
    private QueenCageSheets() {
    }

    public static void render(PoseStack poseStack, MultiBufferSource.BufferSource buffers, Vec3 eye, float partialTick) {
        QueenCageRenderer.render((texture, quads) -> {
            RenderType type = AntarchySkyDraw.additiveTexture(texture);
            quads.accept(poseStack.last().pose(), buffers.getBuffer(type));
            buffers.endBatch(type);
        }, Minecraft.getInstance().gameRenderer.getMainCamera().getCullFrustum(), eye, partialTick);
    }
}
