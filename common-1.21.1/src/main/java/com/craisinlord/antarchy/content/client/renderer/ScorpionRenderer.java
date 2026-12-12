package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.ScorpionModel;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.Color;

public class ScorpionRenderer extends GeoEntityRenderer<ScorpionEntity> {
    private static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("scorpion");
    private static final float BODY_MIDDLE = 0.3F;
    private static final float FLIP_TICKS = 6.0F;
    private static final float FLIPPED_LIFT = 0.6F;

    public ScorpionRenderer(EntityRendererProvider.Context context) {
        super(context, new ScorpionModel());
        this.shadowRadius = 0.6F;
        this.addRenderLayer(new ScorpionEmissiveLayer(this));
        this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, GlimmerEchoRendering.emissiveTexture("scorpion")));
    }

    @Override
    public void render(ScorpionEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (!entity.riding()) {
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            ((ScorpionModel) this.getGeoModel()).relax();
        }
    }

    void renderRider(ScorpionEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        super.render(entity, 0.0F, partialTick, poseStack, bufferSource, packedLight);
        ((ScorpionModel) this.getGeoModel()).relax();
    }

    @Override
    protected float getShadowRadius(ScorpionEntity entity) {
        return entity.riding() ? 0.0F : super.getShadowRadius(entity);
    }

    @Override
    protected void applyRotations(ScorpionEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        if (animatable.riding()) {
            return;
        }
        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        if (!animatable.enlisted()) {
            return;
        }
        double age = animatable.stanceAge(partialTick);
        switch (animatable.stance()) {
            case TUMBLE -> {
                poseStack.translate(0.0F, BODY_MIDDLE, 0.0F);
                poseStack.mulPose(Axis.XN.rotation((float) (Mth.clamp(age / Math.max(1, animatable.stanceTicks()), 0.0D, 1.0D) * Mth.TWO_PI)));
                poseStack.translate(0.0F, -BODY_MIDDLE, 0.0F);
            }
            case DAZED -> {
                float flipped = (float) Mth.clamp(age / FLIP_TICKS, 0.0D, 1.0D);
                double seconds = age / 20.0D;
                poseStack.translate(0.0D, flipped * FLIPPED_LIFT + Math.max(0.0D, Math.sin(seconds * 5.0D)) * Math.exp(-seconds) * 1.6D, 0.0D);
                poseStack.mulPose(Axis.YP.rotation((float) seconds * 1.4F));
                poseStack.mulPose(Axis.ZP.rotation(flipped * Mth.PI));
            }
            case AIM -> poseStack.translate(Math.sin(age * 3.0D) * 0.03D, 0.0D, 0.0D);
            default -> {
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(ScorpionEntity animatable) {
        return GlimmerEchoRendering.textureLocation(animatable, GLIMMER_TEXTURE, super.getTextureLocation(animatable));
    }

    @Override
    public RenderType getRenderType(ScorpionEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, RenderType.entityCutoutNoCull(texture));
    }

    @Override
    public Color getRenderColor(ScorpionEntity animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }

    private static final class ScorpionEmissiveLayer extends GeoRenderLayer<ScorpionEntity> {
        private ScorpionEmissiveLayer(GeoEntityRenderer<ScorpionEntity> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, ScorpionEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                           int packedLight, int packedOverlay) {
            if (GlimmerEchoes.isGlimmerEcho(animatable)) {
                return;
            }
            RenderType emissiveType = RenderType.eyes(ScorpionModel.emissiveTextureFor(animatable));
            VertexConsumer emissiveBuffer = bufferSource.getBuffer(emissiveType);
            this.getRenderer().reRender(
                    bakedModel,
                    poseStack,
                    bufferSource,
                    animatable,
                    emissiveType,
                    emissiveBuffer,
                    partialTick,
                    0xF000F0,
                    OverlayTexture.NO_OVERLAY,
                    0xFFFFFFFF
            );
        }
    }
}
