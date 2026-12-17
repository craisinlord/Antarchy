package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.MantisModel;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public class MantisRenderer extends GeoEntityRenderer<MantisEntity, LivingEntityRenderState> {
    private static final DataTicket<Double> SINK = DataTicket.create("antarchy_mantis_sink", Double.class);

    public MantisRenderer(EntityRendererProvider.Context context) {
        super(context, new MantisModel());
        this.shadowRadius = 1.0F;
        this.withRenderLayer(new GlimmerLayer(this));
        this.withRenderLayer(BladeStreaks.mantis(this));
    }

    @Override
    public void addRenderData(MantisEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(SINK, animatable.motion().sink(partialTick));
        if (animatable.isPassenger()) {
            renderState.addGeckolibData(DataTickets.ENTITY_BODY_YAW, Mth.rotLerp(partialTick, animatable.yBodyRotO, animatable.yBodyRot));
        }
    }

    @Override
    protected boolean affectedByCulling(MantisEntity animatable) {
        return !animatable.isActing() && super.affectedByCulling(animatable);
    }

    protected AABB getBoundingBoxForCulling(MantisEntity animatable) {
        return animatable.drawnBox();
    }

    protected AABB getBoundingBoxForCulling(MantisEntity animatable, float partialTick) {
        return animatable.drawnBox();
    }

    @Override
    protected void applyRotations(RenderPassInfo<LivingEntityRenderState> renderPassInfo, PoseStack poseStack, float nativeScale) {
        double sink = renderPassInfo.getOrDefaultGeckolibData(SINK, 0.0D);
        if (sink != 0.0D) {
            poseStack.translate(0.0D, sink, 0.0D);
        }
        super.applyRotations(renderPassInfo, poseStack, nativeScale);
    }

    @Override
    public int getPackedOverlay(MantisEntity animatable, Void relatedObject, float u, float partialTick) {
        if (animatable.isDeadOrDying()) {
            return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0));
        }
        return super.getPackedOverlay(animatable, relatedObject, u, partialTick);
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0.0F;
    }

    @Override
    public int getRenderColor(MantisEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    @Override
    public RenderType getRenderType(LivingEntityRenderState renderState, Identifier texture) {
        return renderState.getOrDefaultGeckolibData(MantisModel.GLIMMER_ECHO, false)
                ? RenderTypes.entityTranslucent(texture)
                : super.getRenderType(renderState, texture);
    }

    private static final class GlimmerLayer extends GeoRenderLayer<MantisEntity, Void, LivingEntityRenderState> {
        private GlimmerLayer(GeoRenderer<MantisEntity, Void, LivingEntityRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender() || !pass.getOrDefaultGeckolibData(MantisModel.GLIMMER_ECHO, false)) {
                return;
            }
            BoneSubmits.model(pass, collector, RenderTypes.eyes(GlimmerEchoRendering.emissiveTexture("mantis")), 1, 0xF000F0,
                    OverlayTexture.NO_OVERLAY, GlimmerEchoRendering.emissiveColor());
        }
    }
}
