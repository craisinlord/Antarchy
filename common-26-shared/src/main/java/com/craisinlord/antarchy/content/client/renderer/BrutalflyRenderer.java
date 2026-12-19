package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.client.model.BrutalflyModel;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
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
import net.minecraft.util.ARGB;

public class BrutalflyRenderer extends GeoEntityRenderer<BrutalflyEntity, LivingEntityRenderState> {
    private static final float SHADOW = 3.5F;
    private static final float COCOON_SHADOW = 0.8F;
    private static final float COCOON_ALPHA = 0.85F;
    private static final float TILT_PIVOT = 2.3F;
    private static final String[] COCOON_POKING_BONES = {
            "abdomen", "left_leg_front", "left_leg", "left_leg_back", "right_leg_front", "right_leg", "right_leg_back"};

    public BrutalflyRenderer(EntityRendererProvider.Context context) {
        super(context, new BrutalflyModel());
        this.shadowRadius = SHADOW;
        this.withRenderLayer(new MoltenLayer(this));
        this.withRenderLayer(new GlimmerLayer(this));
        this.withRenderLayer(BladeStreaks.brutalfly(this));
    }

    @Override
    public void extractRenderState(BrutalflyEntity entity, LivingEntityRenderState state, float partialTick) {
        this.shadowRadius = entity.inCocoon() ? COCOON_SHADOW : SHADOW;
        super.extractRenderState(entity, state, partialTick);
    }

    @Override
    public void addRenderData(BrutalflyEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(BrutalflyModel.FLIGHT_PITCH, animatable.flightPitch(partialTick));
        renderState.addGeckolibData(BrutalflyModel.FLIGHT_ROLL, animatable.flightRoll(partialTick));
    }

    @Override
    public int getRenderColor(BrutalflyEntity animatable, Void relatedObject, float partialTick) {
        int color = GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
        return animatable.inCocoon() ? ARGB.multiplyAlpha(color, COCOON_ALPHA) : color;
    }

    @Override
    public RenderType getRenderType(LivingEntityRenderState renderState, Identifier texture) {
        if (renderState.getOrDefaultGeckolibData(BrutalflyModel.COCOONED, false)
                || renderState.getOrDefaultGeckolibData(BrutalflyModel.GLIMMER_ECHO, false)) {
            return RenderTypes.entityTranslucent(texture);
        }
        return super.getRenderType(renderState, texture);
    }

    @Override
    public void preRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.preRenderPass(renderPassInfo, renderTasks);
        if (renderPassInfo.getOrDefaultGeckolibData(BrutalflyModel.COCOONED, false)) {
            return;
        }
        float pitch = renderPassInfo.getOrDefaultGeckolibData(BrutalflyModel.FLIGHT_PITCH, 0.0F);
        float roll = renderPassInfo.getOrDefaultGeckolibData(BrutalflyModel.FLIGHT_ROLL, 0.0F);
        if (pitch != 0.0F || roll != 0.0F) {
            renderPassInfo.poseStack().translate(0.0F, TILT_PIVOT, 0.0F);
            BrutalflyRenderTransform.rotate(renderPassInfo.poseStack(), -pitch, roll);
            renderPassInfo.poseStack().translate(0.0F, -TILT_PIVOT, 0.0F);
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        if (renderPassInfo.getOrDefaultGeckolibData(BrutalflyModel.COCOONED, false)) {
            boolean hidden = renderPassInfo.getOrDefaultGeckolibData(BrutalflyModel.SHUT, false);
            for (String name : COCOON_POKING_BONES) {
                snapshots.ifPresent(name, bone -> bone.skipRender(hidden));
            }
        }
    }

    @Override
    protected boolean affectedByCulling(BrutalflyEntity entity) {
        return false;
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0.0F;
    }

    private static final class MoltenLayer extends GeoRenderLayer<BrutalflyEntity, Void, LivingEntityRenderState> {
        private MoltenLayer(GeoRenderer<BrutalflyEntity, Void, LivingEntityRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
            if (!renderPassInfo.willRender()
                    || !renderPassInfo.getOrDefaultGeckolibData(BrutalflyModel.MOLTED, false)
                    || renderPassInfo.getOrDefaultGeckolibData(BrutalflyModel.COCOONED, false)
                    || renderPassInfo.getOrDefaultGeckolibData(BrutalflyModel.GLIMMER_ECHO, false)) {
                return;
            }
            PoseStack poseStack = renderPassInfo.poseStack();
            RenderType glow = QueenBeamRenderer.swirl(BrutalflyModel.MOLTED_GLOW_TEXTURE);
            renderTasks.order(1).submitCustomGeometry(poseStack, glow, (pose, buffer) -> {
                poseStack.pushPose();
                poseStack.last().set(pose);
                renderPassInfo.renderPosed(() -> renderPassInfo.model().render(renderPassInfo, buffer, 0xF000F0,
                        OverlayTexture.NO_OVERLAY, 0xFFFFFFFF));
                poseStack.popPose();
            });
        }
    }

    private static final class GlimmerLayer extends GeoRenderLayer<BrutalflyEntity, Void, LivingEntityRenderState> {
        private GlimmerLayer(GeoRenderer<BrutalflyEntity, Void, LivingEntityRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
            if (!renderPassInfo.willRender() || !renderPassInfo.getOrDefaultGeckolibData(BrutalflyModel.GLIMMER_ECHO, false)) {
                return;
            }
            PoseStack poseStack = renderPassInfo.poseStack();
            RenderType glow = RenderTypes.eyes(BrutalflyModel.glimmerEmissive(renderPassInfo.renderState()));
            renderTasks.order(1).submitCustomGeometry(poseStack, glow, (pose, buffer) -> {
                poseStack.pushPose();
                poseStack.last().set(pose);
                renderPassInfo.renderPosed(() -> renderPassInfo.model().render(renderPassInfo, buffer, 0xF000F0,
                        OverlayTexture.NO_OVERLAY, GlimmerEchoRendering.emissiveColor()));
                poseStack.popPose();
            });
        }
    }
}
