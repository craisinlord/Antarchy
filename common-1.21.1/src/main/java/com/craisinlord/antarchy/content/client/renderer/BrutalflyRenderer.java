package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.BrutalflyModel;
import com.craisinlord.antarchy.content.client.vfx.BladeStreakLayer;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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

public class BrutalflyRenderer extends GeoEntityRenderer<BrutalflyEntity> {
    private static final float SHADOW = 3.5F;
    private static final float COCOON_SHADOW = 0.8F;
    private static final float COCOON_ALPHA = 0.85F;
    private static final float TILT_PIVOT = 2.3F;

    private final BladeStreakLayer<BrutalflyEntity> streaks = BladeStreaks.brutalfly(this);

    public BrutalflyRenderer(EntityRendererProvider.Context context) {
        super(context, new BrutalflyModel());
        this.shadowRadius = SHADOW;
        this.addRenderLayer(new MoltenLayer(this));
        this.addRenderLayer(new GlimmerLayer(this));
        this.addRenderLayer(this.streaks);
    }

    @Override
    public boolean shouldRender(BrutalflyEntity animatable, Frustum frustum, double x, double y, double z) {
        return this.streaks.isShowing(animatable) || super.shouldRender(animatable, frustum, x, y, z);
    }

    @Override
    public Color getRenderColor(BrutalflyEntity animatable, float partialTick, int packedLight) {
        Color color = GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
        return animatable.inCocoon() ? Color.ofRGBA(color.getRed(), color.getGreen(), color.getBlue(), Math.round(color.getAlpha() * COCOON_ALPHA)) : color;
    }

    @Override
    public RenderType getRenderType(BrutalflyEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        if (animatable.inCocoon()) {
            this.shadowRadius = COCOON_SHADOW;
            return RenderType.entityTranslucent(texture);
        }
        this.shadowRadius = SHADOW;
        return GlimmerEchoRendering.renderType(animatable, texture, RenderType.entityCutoutNoCull(texture));
    }

    @Override
    protected void applyRotations(BrutalflyEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        float pitch = animatable.flightPitch(partialTick);
        float roll = animatable.flightRoll(partialTick);
        if (pitch == 0.0F && roll == 0.0F) {
            return;
        }
        poseStack.translate(0.0F, TILT_PIVOT, 0.0F);
        poseStack.mulPose(Axis.XP.rotation(-pitch));
        poseStack.mulPose(Axis.ZP.rotation(roll));
        poseStack.translate(0.0F, -TILT_PIVOT, 0.0F);
    }

    @Override
    protected float getDeathMaxRotation(BrutalflyEntity animatable) {
        return 0.0F;
    }

    private static final class MoltenLayer extends GeoRenderLayer<BrutalflyEntity> {
        private MoltenLayer(GeoEntityRenderer<BrutalflyEntity> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, BrutalflyEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                           int packedLight, int packedOverlay) {
            if (!animatable.molted() || animatable.inCocoon() || animatable.isInvisible() || animatable.isGlimmerEcho()) {
                return;
            }
            RenderType glow = RenderType.eyes(BrutalflyModel.MOLTED_GLOW);
            this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow),
                    partialTick, 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        }
    }

    private static final class GlimmerLayer extends GeoRenderLayer<BrutalflyEntity> {
        private GlimmerLayer(GeoEntityRenderer<BrutalflyEntity> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, BrutalflyEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                           int packedLight, int packedOverlay) {
            if (!animatable.isGlimmerEcho() || animatable.isInvisible()) {
                return;
            }
            RenderType glow = RenderType.eyes(BrutalflyModel.glimmerEmissive(animatable));
            this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow),
                    partialTick, 0xF000F0, OverlayTexture.NO_OVERLAY, GlimmerEchoRendering.GLIMMER_EMISSIVE_COLOR);
        }
    }
}
