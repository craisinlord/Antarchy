package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.king.KingCloudEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;

public class KingCloudRenderer extends EntityRenderer<KingCloudEntity, KingCloudRenderer.CloudRenderState> {
    private static final CloudBlocks SHAPE = CloudBlocks.heap(1.0D, 1.5D);
    private static final float CLEAR = 0.8F;

    public KingCloudRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public CloudRenderState createRenderState() {
        return new CloudRenderState();
    }

    @Override
    protected boolean affectedByCulling(KingCloudEntity entity) {
        return false;
    }

    @Override
    public void extractRenderState(KingCloudEntity entity, CloudRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.size = entity.gathered(BossClock.renderTime(partialTick));
    }

    @Override
    public void submit(CloudRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.size <= 0.01F) {
            return;
        }
        int light = state.lightCoords;
        poseStack.pushPose();
        poseStack.translate(0.0D, KingCloudEntity.TALL, 0.0D);
        poseStack.scale(state.size, state.size, state.size);
        poseStack.translate(-0.5D, -2.0D, -0.5D);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(CloudBlocks.TEXTURE),
                (pose, buffer) -> SHAPE.draw(buffer, pose, 1.0F, 1.0F, 1.0F, CLEAR, light));
        poseStack.popPose();
    }

    public static final class CloudRenderState extends EntityRenderState {
        private float size;
    }
}
