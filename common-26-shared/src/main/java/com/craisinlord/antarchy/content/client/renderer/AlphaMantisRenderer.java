package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.AlphaMantisModel;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.mantis.MantisAction;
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
import net.minecraft.world.phys.AABB;

public class AlphaMantisRenderer extends GeoEntityRenderer<AlphaMantisEntity, LivingEntityRenderState> {
    static final DataTicket<Double> ACTION_TICK = DataTicket.create("antarchy_alpha_mantis_action_tick", Double.class);
    static final DataTicket<MantisAction.Opening> OPENING = DataTicket.create("antarchy_alpha_mantis_opening", MantisAction.Opening.class);
    private static final DataTicket<Double> SINK = DataTicket.create("antarchy_alpha_mantis_sink", Double.class);
    private static final DataTicket<Boolean> DEFEATED = DataTicket.create("antarchy_alpha_mantis_defeated", Boolean.class);

    public AlphaMantisRenderer(EntityRendererProvider.Context context) {
        super(context, new AlphaMantisModel());
        this.shadowRadius = 1.5F;
        this.withRenderLayer(new EmissiveLayer(this));
        this.withRenderLayer(new AlphaMantisOpeningLayer(this));
        this.withRenderLayer(BladeStreaks.alphaMantis(this));
    }

    @Override
    public void addRenderData(AlphaMantisEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(SINK, animatable.motion().sink(partialTick));
        double tick = animatable.actionTick(partialTick);
        renderState.addGeckolibData(ACTION_TICK, tick);
        renderState.addGeckolibData(OPENING, animatable.action().openingAt(tick));
        renderState.addGeckolibData(DEFEATED, animatable.action() == MantisAction.DEFEAT);
    }

    @Override
    protected boolean affectedByCulling(AlphaMantisEntity animatable) {
        return !animatable.isActing() && super.affectedByCulling(animatable);
    }

    protected AABB getBoundingBoxForCulling(AlphaMantisEntity animatable) {
        return animatable.drawnBox();
    }

    protected AABB getBoundingBoxForCulling(AlphaMantisEntity animatable, float partialTick) {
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
    public int getPackedOverlay(AlphaMantisEntity animatable, Void relatedObject, float u, float partialTick) {
        if (animatable.action() == MantisAction.DEFEAT) {
            return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0));
        }
        return super.getPackedOverlay(animatable, relatedObject, u, partialTick);
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(DEFEATED, false) ? 0.0F : super.getDeathMaxRotation(renderState);
    }

    @Override
    public int getRenderColor(AlphaMantisEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    @Override
    public RenderType getRenderType(LivingEntityRenderState renderState, Identifier texture) {
        return renderState.getOrDefaultGeckolibData(AlphaMantisModel.GLIMMER_ECHO, false)
                ? RenderTypes.entityTranslucent(texture)
                : super.getRenderType(renderState, texture);
    }

    private static final class EmissiveLayer extends GeoRenderLayer<AlphaMantisEntity, Void, LivingEntityRenderState> {
        private EmissiveLayer(GeoRenderer<AlphaMantisEntity, Void, LivingEntityRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            BoneSubmits.model(pass, collector, RenderTypes.eyes(AlphaMantisModel.emissiveTexture(pass.renderState())), 1, 0xF000F0,
                    OverlayTexture.NO_OVERLAY, pass.getOrDefaultGeckolibData(AlphaMantisModel.GLIMMER_ECHO, false) ? GlimmerEchoRendering.emissiveColor() : 0xFFFFFFFF);
        }
    }
}
