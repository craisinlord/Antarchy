package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

public final class KrakenMarkSheets {
    private KrakenMarkSheets() {
    }

    public static void render(PoseStack poseStack, MultiBufferSource.BufferSource buffers, Vec3 eye, float partialTick) {
        RenderType type = RenderTypes.debugQuads();
        VertexConsumer buffer = buffers.getBuffer(type);
        PoseStack.Pose pose = poseStack.last();
        KrakenMarkRenderer.render((x0, x1, y, z, depth, colour) -> {
            buffer.addVertex(pose, x0, y, z).setColor(colour);
            buffer.addVertex(pose, x0, y, z + depth).setColor(colour);
            buffer.addVertex(pose, x1, y, z + depth).setColor(colour);
            buffer.addVertex(pose, x1, y, z).setColor(colour);
        }, eye, partialTick);
        buffers.endBatch(type);
    }
}
