package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.MolevoreModel;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.MolevoreEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.AABB;

public class MolevoreRenderer extends GeoEntityRenderer<MolevoreEntity, LivingEntityRenderState> {
    private static final DataTicket<Boolean> HEAD_TRACKING = DataTicket.create("antarchy_molevore_head_tracking", Boolean.class);
    private static final double CULLING_MARGIN = 2.0D;
    private static final DataTicket<Boolean> NOSE_DOWN = DataTicket.create("antarchy_molevore_nose_down", Boolean.class);
    private static final float BODY_MIDDLE = 0.9F;

    public MolevoreRenderer(EntityRendererProvider.Context context) {
        super(context, new MolevoreModel());
        this.shadowRadius = 2.0F;
        this.withRenderLayer(BladeStreaks.molevore(this));
    }

    protected AABB getBoundingBoxForCulling(MolevoreEntity animatable) {
        return animatable.getBoundingBox().inflate(CULLING_MARGIN);
    }

    protected AABB getBoundingBoxForCulling(MolevoreEntity animatable, float partialTick) {
        return animatable.getBoundingBox().inflate(CULLING_MARGIN);
    }

    @Override
    public void addRenderData(MolevoreEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(HEAD_TRACKING, animatable.isHeadTrackingActive());
        renderState.addGeckolibData(NOSE_DOWN, animatable.isNoseDown());
    }

    @Override
    protected void applyRotations(RenderPassInfo<LivingEntityRenderState> renderPassInfo, PoseStack poseStack, float nativeScale) {
        super.applyRotations(renderPassInfo, poseStack, nativeScale);
        if (renderPassInfo.getOrDefaultGeckolibData(NOSE_DOWN, false)) {
            poseStack.last().rotate(Axis.XP.rotationDegrees(-90.0F));
            poseStack.translate(0.0F, -BODY_MIDDLE, 0.0F);
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        if (renderPassInfo.getOrDefaultGeckolibData(HEAD_TRACKING, false)) {
            MolevoreModel.applyHeadTracking(renderPassInfo.renderState(), snapshots);
        }
    }
}
