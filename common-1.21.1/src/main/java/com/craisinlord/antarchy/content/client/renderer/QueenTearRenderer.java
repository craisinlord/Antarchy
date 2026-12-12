package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.entity.queen.QueenTearEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class QueenTearRenderer extends GeoEntityRenderer<QueenTearEntity> {
    private static final ResourceLocation GEOMETRY = Antarchy.id("geo/dimensional_tear.geo.json");
    private static final ResourceLocation TEXTURE = Antarchy.id("textures/vfx/dimensional_tear.png");
    private static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("dimensional_tear");
    private static final ResourceLocation ANIMATIONS = Antarchy.id("animations/dimensional_tear.animation.json");
    private static final double PULSE_SPEED = 0.4D;
    private static final int PULSE_STEPS = 4;
    private static final float GOLD_RIM = 1.08F;
    private static final float GROW_GLOW = 0.7F;
    private static final float GLOW = 0.55F;

    public QueenTearRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
        this.addRenderLayer(new Glow(this));
    }

    @Override
    public boolean shouldRender(QueenTearEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(QueenTearEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (entity.scale(BossClock.renderTime(partialTick)) <= 0.01F) {
            return;
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, 0xF000F0);
    }

    @Override
    public void preRender(PoseStack poseStack, QueenTearEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource,
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        if (!isReRender) {
            float scale = animatable.scale(BossClock.renderTime(partialTick));
            poseStack.scale(scale, scale, scale);
        }
    }

    @Override
    protected void applyRotations(QueenTearEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.mulPose(Axis.YP.rotation((float) animatable.facing()));
        if (animatable.upsideDown()) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    @Override
    public RenderType getRenderType(QueenTearEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    private static float beat(double time) {
        return (float) (Math.floor((0.5D + 0.5D * Math.sin(time * PULSE_SPEED)) * PULSE_STEPS) / PULSE_STEPS);
    }

    private static int channel(float value) {
        return Mth.clamp((int) (value * 255.0F), 0, 255);
    }

    private static final class Glow extends GeoRenderLayer<QueenTearEntity> {
        private Glow(QueenTearRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, QueenTearEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            double time = BossClock.renderTime(partialTick);
            RenderType glow = RenderType.eyes(this.getTextureResource(animatable));
            float strength = animatable.growing(time) ? GROW_GLOW : animatable.glowing(time) ? GLOW : 0.0F;
            if (strength > 0.0F) {
                int grey = channel(strength);
                this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow), partialTick,
                        0xF000F0, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, grey, grey, grey));
            }
            if (animatable.golden(time)) {
                float pulse = 0.45F + 0.4F * beat(time);
                poseStack.pushPose();
                poseStack.scale(GOLD_RIM, GOLD_RIM, GOLD_RIM);
                this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow), partialTick,
                        0xF000F0, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, channel(pulse), channel(pulse * 0.74F), channel(pulse * 0.22F)));
                poseStack.popPose();
            }
        }
    }

    private static final class Model extends GeoModel<QueenTearEntity> {
        @Override
        public ResourceLocation getModelResource(QueenTearEntity animatable) {
            return GEOMETRY;
        }

        @Override
        public ResourceLocation getTextureResource(QueenTearEntity animatable) {
            return GlimmerEchoRendering.textureLocation(animatable, GLIMMER_TEXTURE, TEXTURE);
        }

        @Override
        public ResourceLocation getAnimationResource(QueenTearEntity animatable) {
            return ANIMATIONS;
        }
    }
}
