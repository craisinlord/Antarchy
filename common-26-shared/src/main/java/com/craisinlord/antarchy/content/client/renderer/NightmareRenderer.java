package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.NightmareModel;
import com.craisinlord.antarchy.content.entity.nightmare.NightmareEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;

public class NightmareRenderer extends GeoEntityRenderer<NightmareEntity, LivingEntityRenderState> {
    private static final DataTicket<Float> BODY_PITCH = DataTicket.create("antarchy_nightmare_body_pitch", Float.class);
    private static final DataTicket<Float> BODY_HEIGHT = DataTicket.create("antarchy_nightmare_body_height", Float.class);
    private static final DataTicket<Boolean> HEAD_TRACKING = DataTicket.create("antarchy_nightmare_head_tracking", Boolean.class);
    private static final DataTicket<Float> GLOW_FADE = DataTicket.create("antarchy_nightmare_glow_fade", Float.class);
    private static final DataTicket<Boolean> FACE_GLOW = DataTicket.create("antarchy_nightmare_face_glow", Boolean.class);

    public NightmareRenderer(EntityRendererProvider.Context context) {
        super(context, new NightmareModel());
        this.shadowRadius = 1.8F;
        this.withScale(1.15F);
        this.withRenderLayer(new NightmareEmissiveLayer(this));
    }

    @Override
    public void addRenderData(NightmareEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(BODY_PITCH, animatable.getBodyPitch(partialTick));
        renderState.addGeckolibData(BODY_HEIGHT, animatable.getBbHeight());
        renderState.addGeckolibData(HEAD_TRACKING, animatable.getActiveSpecialAnimation() == 0 && !animatable.isDeadOrDying());
        renderState.addGeckolibData(GLOW_FADE, animatable.glowFade(partialTick));
        renderState.addGeckolibData(FACE_GLOW, animatable.isFaceGlowing());
    }

    @Override
    protected void applyRotations(RenderPassInfo<LivingEntityRenderState> renderPassInfo, PoseStack poseStack, float nativeScale) {
        super.applyRotations(renderPassInfo, poseStack, nativeScale);
        float bodyPitch = renderPassInfo.getOrDefaultGeckolibData(BODY_PITCH, 0.0F);
        if (bodyPitch != 0.0F) {
            float pivotY = renderPassInfo.getOrDefaultGeckolibData(BODY_HEIGHT, 0.0F) * 0.5F;
            poseStack.translate(0.0F, pivotY, 0.0F);
            poseStack.last().rotate(Axis.XP.rotationDegrees(-bodyPitch));
            poseStack.translate(0.0F, -pivotY, 0.0F);
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        if (renderPassInfo.getOrDefaultGeckolibData(HEAD_TRACKING, false)) {
            NightmareModel.applyHeadTracking(renderPassInfo.renderState(), snapshots);
        }
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0.0F;
    }

    private static final class NightmareEmissiveLayer extends GeoRenderLayer<NightmareEntity, Void, LivingEntityRenderState> {
        private NightmareEmissiveLayer(GeoRenderer<NightmareEntity, Void, LivingEntityRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
            float lit = 1.0F - renderPassInfo.getOrDefaultGeckolibData(GLOW_FADE, 0.0F);
            if (!renderPassInfo.willRender() || lit <= 0.01F) {
                return;
            }
            int channel = Math.round(255 * lit);
            int colour = ARGB.color(255, channel, channel, channel);
            RenderType emissiveType = RenderTypes.eyes(NightmareModel.emissiveTextureFor(renderPassInfo.renderState()));
            int passes = renderPassInfo.getOrDefaultGeckolibData(FACE_GLOW, false) ? 2 : 1;
            for (int i = 0; i < passes; i++) {
                BoneSubmits.model(renderPassInfo, renderTasks, emissiveType, 1, 0xF000F0, OverlayTexture.NO_OVERLAY, colour);
            }
        }
    }
}
