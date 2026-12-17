package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.AlphaMantisModel;
import com.craisinlord.antarchy.content.client.vfx.BladeStreakLayer;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.mantis.MantisAction;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.Color;

public class AlphaMantisRenderer extends GeoEntityRenderer<AlphaMantisEntity> {
    private static final int GLOW_LIGHT = 0xF000F0;

    private final BladeStreakLayer<AlphaMantisEntity> streaks = BladeStreaks.alphaMantis(this);

    public AlphaMantisRenderer(EntityRendererProvider.Context context) {
        super(context, new AlphaMantisModel());
        this.shadowRadius = 1.5F;
        this.addRenderLayer(new GlimmerLayer(this));
        this.addRenderLayer(new AlphaMantisOpeningLayer(this));
        this.addRenderLayer(this.streaks);
    }

    @Override
    public boolean shouldRender(AlphaMantisEntity animatable, Frustum frustum, double x, double y, double z) {
        return animatable.isActing() || this.streaks.isShowing(animatable) || super.shouldRender(animatable, frustum, x, y, z);
    }

    @Override
    protected void applyRotations(AlphaMantisEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        double sink = animatable.motion().sink(partialTick);
        if (sink != 0.0D) {
            poseStack.translate(0.0D, sink, 0.0D);
        }
        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
    }

    @Override
    public int getPackedOverlay(AlphaMantisEntity animatable, float u, float partialTick) {
        if (animatable.action() == MantisAction.DEFEAT) {
            return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0));
        }
        return super.getPackedOverlay(animatable, u, partialTick);
    }

    @Override
    protected float getDeathMaxRotation(AlphaMantisEntity animatable) {
        return animatable.action() == MantisAction.DEFEAT ? 0.0F : super.getDeathMaxRotation(animatable);
    }

    @Override
    public RenderType getRenderType(AlphaMantisEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, super.getRenderType(animatable, texture, bufferSource, partialTick));
    }

    @Override
    public Color getRenderColor(AlphaMantisEntity animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }

    private static final class GlimmerLayer extends GeoRenderLayer<AlphaMantisEntity> {
        private GlimmerLayer(GeoEntityRenderer<AlphaMantisEntity> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, AlphaMantisEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (!animatable.isGlimmerEcho()) {
                return;
            }
            RenderType glow = RenderType.eyes(AlphaMantisModel.emissiveTexture(animatable));
            this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow), partialTick,
                    GLOW_LIGHT, OverlayTexture.NO_OVERLAY, GlimmerEchoRendering.GLIMMER_EMISSIVE_COLOR);
        }
    }
}
