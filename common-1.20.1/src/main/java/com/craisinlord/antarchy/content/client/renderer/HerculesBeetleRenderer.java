package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.HerculesBeetleModel;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.entity.hercules.HerculesAction;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class HerculesBeetleRenderer extends GeoEntityRenderer<HerculesBeetleEntity> {
    private static final double BODY_MIDDLE = 1.6D;

    private final Matrix4f feet = new Matrix4f();

    public HerculesBeetleRenderer(EntityRendererProvider.Context context) {
        super(context, new HerculesBeetleModel());
        this.addRenderLayer(new HerculesBeetleEmissiveLayer(this));
        this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, GlimmerEchoRendering.emissiveTexture("hercules_beetle")));
        this.addRenderLayer(new HerculesHeldRockLayer(this));
        this.addRenderLayer(new HerculesOpeningLayer(this));
    }

    @Override
    public void render(HerculesBeetleEntity animatable, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.feet.set(poseStack.last().pose());
        super.render(animatable, yaw, partialTick, poseStack, bufferSource, packedLight);
    }

    Matrix4f feet() {
        return this.feet;
    }

    @Override
    public boolean shouldRender(HerculesBeetleEntity animatable, Frustum frustum, double x, double y, double z) {
        return !animatable.isUnderground() && super.shouldRender(animatable, frustum, x, y, z);
    }

    @Override
    protected void applyRotations(HerculesBeetleEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        double sink = animatable.motion().sink(partialTick);
        if (sink != 0.0D) {
            poseStack.translate(0.0D, sink, 0.0D);
        }
        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick);
        float lean = animatable.motion().lean(partialTick);
        float nose = animatable.motion().nose(partialTick);
        if (Math.abs(lean) > 0.01F || Math.abs(nose) > 0.01F) {
            poseStack.translate(0.0D, BODY_MIDDLE, 0.0D);
            poseStack.mulPose(Axis.ZP.rotationDegrees(lean));
            poseStack.mulPose(Axis.XP.rotationDegrees(nose));
            poseStack.translate(0.0D, -BODY_MIDDLE, 0.0D);
        }
    }

    @Override
    public int getPackedOverlay(HerculesBeetleEntity animatable, float u, float partialTick) {
        if (animatable.action() == HerculesAction.DEFEAT) {
            return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0));
        }
        return super.getPackedOverlay(animatable, u, partialTick);
    }

    @Override
    protected float getDeathMaxRotation(HerculesBeetleEntity animatable) {
        return animatable.action() == HerculesAction.DEFEAT ? 0.0F : super.getDeathMaxRotation(animatable);
    }

    @Override
    public RenderType getRenderType(HerculesBeetleEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, super.getRenderType(animatable, texture, bufferSource, partialTick));
    }

    @Override
    public Color getRenderColor(HerculesBeetleEntity animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }

    private static final class HerculesBeetleEmissiveLayer extends GeoRenderLayer<HerculesBeetleEntity> {
        private HerculesBeetleEmissiveLayer(GeoEntityRenderer<HerculesBeetleEntity> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, HerculesBeetleEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                           int packedLight, int packedOverlay) {
            if (GlimmerEchoes.isGlimmerEcho(animatable)) {
                return;
            }
            RenderType emissiveType = RenderType.eyes(HerculesBeetleModel.EMISSIVE_TEXTURE);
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
                    1.0F,
                    1.0F,
                    1.0F,
                    1.0F
            );
        }
    }
}
