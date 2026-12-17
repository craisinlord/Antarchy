package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.ScorpionModel;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.craisinlord.antarchy.content.entity.emperor.SmallStance;
import com.geckolib.renderer.GeoEntityRenderer;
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
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class ScorpionRenderer extends GeoEntityRenderer<ScorpionEntity, ScorpionRenderer.ScorpionRenderState> {
    private static final float BODY_MIDDLE = 0.3F;
    private static final float FLIP_TICKS = 6.0F;
    private static final float FLIPPED_LIFT = 0.6F;

    public ScorpionRenderer(EntityRendererProvider.Context context) {
        super(context, new ScorpionModel());
        this.shadowRadius = 0.6F;
        this.withRenderLayer(new EmissiveLayer(this));
    }

    @Override
    public ScorpionRenderState createRenderState(ScorpionEntity entity, Void relatedObject) {
        return new ScorpionRenderState();
    }

    @Override
    public void addRenderData(ScorpionEntity entity, Void relatedObject, ScorpionRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.riding = entity.riding();
        state.enlisted = entity.enlisted();
        state.stance = entity.stance();
        state.stanceAge = entity.stanceAge(partialTick);
        state.stanceTicks = entity.stanceTicks();
    }

    @Override
    public void submit(ScorpionRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.riding) {
            super.submit(state, poseStack, collector, camera);
        }
    }

    void submitRider(ScorpionRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    protected float getShadowRadius(ScorpionRenderState state) {
        return state.riding ? 0.0F : super.getShadowRadius(state);
    }

    @Override
    protected void applyRotations(RenderPassInfo<ScorpionRenderState> pass, PoseStack poseStack, float nativeScale) {
        ScorpionRenderState state = pass.renderState();
        if (state.riding) {
            return;
        }
        super.applyRotations(pass, poseStack, nativeScale);
        if (!state.enlisted) {
            return;
        }
        double age = state.stanceAge;
        switch (state.stance) {
            case TUMBLE -> {
                poseStack.translate(0.0F, BODY_MIDDLE, 0.0F);
                poseStack.last().rotate(Axis.XN.rotation((float) (Math.clamp(age / Math.max(1, state.stanceTicks), 0.0D, 1.0D) * Mth.TWO_PI)));
                poseStack.translate(0.0F, -BODY_MIDDLE, 0.0F);
            }
            case DAZED -> {
                float flipped = (float) Math.clamp(age / FLIP_TICKS, 0.0D, 1.0D);
                double seconds = age / 20.0D;
                poseStack.translate(0.0D, flipped * FLIPPED_LIFT + Math.max(0.0D, Math.sin(seconds * 5.0D)) * Math.exp(-seconds) * 1.6D, 0.0D);
                poseStack.last().rotate(Axis.YP.rotation((float) seconds * 1.4F));
                poseStack.last().rotate(Axis.ZP.rotation(flipped * Mth.PI));
            }
            case AIM -> poseStack.translate(Math.sin(age * 3.0D) * 0.03D, 0.0D, 0.0D);
            default -> {
            }
        }
    }

    @Override
    public RenderType getRenderType(ScorpionRenderState state, Identifier texture) {
        if (state.getOrDefaultGeckolibData(ScorpionModel.GLIMMER_ECHO, false)) {
            return RenderTypes.entityTranslucent(texture);
        }
        return RenderTypes.entityCutout(texture);
    }

    @Override
    public int getRenderColor(ScorpionEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    private static final class EmissiveLayer extends GeoRenderLayer<ScorpionEntity, Void, ScorpionRenderState> {
        private EmissiveLayer(GeoRenderer<ScorpionEntity, Void, ScorpionRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<ScorpionRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            boolean glimmer = pass.getOrDefaultGeckolibData(ScorpionModel.GLIMMER_ECHO, false);
            BoneSubmits.model(pass, collector, RenderTypes.eyes(ScorpionModel.emissiveTextureFor(pass.renderState())), 1, 0xF000F0,
                    OverlayTexture.NO_OVERLAY, glimmer ? GlimmerEchoRendering.emissiveColor() : 0xFFFFFFFF);
        }
    }

    public static final class ScorpionRenderState extends LivingEntityRenderState {
        private SmallStance stance;
        private double stanceAge;
        private int stanceTicks;
        private boolean enlisted;
        private boolean riding;
    }
}
