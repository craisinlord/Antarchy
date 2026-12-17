package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.king.KingCloudEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class KingCloudRenderer extends EntityRenderer<KingCloudEntity> {
    private static final CloudBlocks SHAPE = CloudBlocks.heap(1.0D, 1.5D);

    private static final float CLEAR = 0.8F;

    public KingCloudRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(KingCloudEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        float size = entity.gathered(BossClock.renderTime(partialTick));
        if (size <= 0.01F) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0D, KingCloudEntity.TALL, 0.0D);
        poseStack.scale(size, size, size);
        poseStack.translate(-0.5D, -2.0D, -0.5D);
        SHAPE.draw(buffers.getBuffer(RenderType.entityTranslucent(CloudBlocks.TEXTURE)), poseStack.last(), 1.0F, 1.0F, 1.0F, CLEAR, packedLight);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(KingCloudEntity entity) {
        return CloudBlocks.TEXTURE;
    }
}
