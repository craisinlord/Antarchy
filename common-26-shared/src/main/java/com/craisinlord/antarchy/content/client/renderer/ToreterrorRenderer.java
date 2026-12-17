package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.model.ToreterrorModel;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import com.craisinlord.antarchy.content.entity.toreterror.ToreterrorAction;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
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
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class ToreterrorRenderer extends GeoEntityRenderer<ToreterrorEntity, LivingEntityRenderState> {
    static final DataTicket<Double> ACTION_TICK = DataTicket.create("antarchy_toreterror_action_tick", Double.class);
    static final DataTicket<Boolean> OPENING = DataTicket.create("antarchy_toreterror_opening", Boolean.class);
    private static final DataTicket<Double> SPIN = DataTicket.create("antarchy_toreterror_spin", Double.class);
    private static final DataTicket<Integer> CRACKS = DataTicket.create("antarchy_toreterror_cracks", Integer.class);
    private static final Identifier[] CRACKED_TEXTURES = {
            Antarchy.id("textures/entity/toreterror/toreterror_cracked_1.png"),
            Antarchy.id("textures/entity/toreterror/toreterror_cracked_2.png"),
            Antarchy.id("textures/entity/toreterror/toreterror_cracked_3.png")
    };

    public ToreterrorRenderer(EntityRendererProvider.Context context) {
        super(context, new ToreterrorModel());
        this.shadowRadius = 1.6F;
        this.withRenderLayer(new GlimmerEmissiveLayer(this));
        this.withRenderLayer(new ToreterrorOpeningLayer(this));
    }

    @Override
    public void addRenderData(ToreterrorEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        double tick = animatable.actionTick(partialTick);
        renderState.addGeckolibData(ACTION_TICK, tick);
        renderState.addGeckolibData(SPIN, animatable.action().spinDegrees(tick));
        renderState.addGeckolibData(OPENING, animatable.action().openingAt(tick) != ToreterrorAction.Opening.NONE);
        renderState.addGeckolibData(CRACKS, animatable.isDeadOrDying() ? CRACKED_TEXTURES.length : animatable.stage() - 1);
    }

    @Override
    protected void applyRotations(RenderPassInfo<LivingEntityRenderState> renderPassInfo, PoseStack poseStack, float nativeScale) {
        super.applyRotations(renderPassInfo, poseStack, nativeScale);
        double spin = renderPassInfo.getOrDefaultGeckolibData(SPIN, 0.0D);
        if (spin != 0.0D) {
            poseStack.last().rotate(Axis.YN.rotationDegrees((float) (spin % 360.0D)));
        }
    }

    @Override
    public int getPackedOverlay(ToreterrorEntity animatable, Void relatedObject, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0));
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState renderState) {
        int cracks = renderState.getOrDefaultGeckolibData(CRACKS, 0);
        if (cracks <= 0 || renderState.getOrDefaultGeckolibData(ToreterrorModel.GLIMMER_ECHO, false)) {
            return super.getTextureLocation(renderState);
        }
        return CRACKED_TEXTURES[cracks - 1];
    }

    @Override
    public RenderType getRenderType(LivingEntityRenderState renderState, Identifier texture) {
        if (renderState.getOrDefaultGeckolibData(ToreterrorModel.GLIMMER_ECHO, false)) {
            return RenderTypes.entityTranslucent(texture);
        }
        return super.getRenderType(renderState, texture);
    }

    @Override
    public int getRenderColor(ToreterrorEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0.0F;
    }

    private static final class GlimmerEmissiveLayer extends GeoRenderLayer<ToreterrorEntity, Void, LivingEntityRenderState> {
        private GlimmerEmissiveLayer(GeoRenderer<ToreterrorEntity, Void, LivingEntityRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
            if (!renderPassInfo.willRender() || !renderPassInfo.getOrDefaultGeckolibData(ToreterrorModel.GLIMMER_ECHO, false)) {
                return;
            }
            RenderType emissiveType = RenderTypes.eyes(GlimmerEchoRendering.emissiveTexture("toreterror"));
            PoseStack poseStack = renderPassInfo.poseStack();
            renderTasks.order(1).submitCustomGeometry(poseStack, emissiveType, (pose, buffer) -> {
                poseStack.pushPose();
                poseStack.last().set(pose);
                renderPassInfo.renderPosed(() -> renderPassInfo.model().render(renderPassInfo, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(GlimmerEchoRendering.ALPHA, 1.0F, 1.0F, 1.0F)));
                poseStack.popPose();
            });
        }
    }
}
