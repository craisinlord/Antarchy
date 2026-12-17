package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.queen.QueenJawsEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class QueenJawsRenderer extends GeoEntityRenderer<QueenJawsEntity> {
    private static final ResourceLocation GEOMETRY = Antarchy.id("geo/nightmare_bite.geo.json");
    private static final ResourceLocation TEXTURE = Antarchy.id("textures/vfx/nightmare_bite.png");
    private static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("nightmare_bite");
    private static final ResourceLocation ANIMATIONS = Antarchy.id("animations/nightmare_bite.animation.json");
    private static final float SCALE = 1.5F;
    private static final float FADE_TICKS = 3.0F;

    public QueenJawsRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(QueenJawsEntity entity, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(entity, frustum, x, y, z) && entity.shown(BossClock.renderTime(1.0F));
    }

    @Override
    public void render(QueenJawsEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (!entity.shown(BossClock.renderTime(partialTick))) {
            return;
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, 0xF000F0);
    }

    @Override
    public void preRender(PoseStack poseStack, QueenJawsEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource,
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (!isReRender) {
            poseStack.scale(SCALE, SCALE, SCALE);
        }
    }

    @Override
    protected void applyRotations(QueenJawsEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        poseStack.mulPose(Axis.YP.rotation((float) animatable.facing()));
        if (animatable.upsideDown()) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    @Override
    public Color getRenderColor(QueenJawsEntity animatable, float partialTick, int packedLight) {
        double time = BossClock.renderTime(partialTick);
        double left = QueenJawsEntity.SHOWN_TICKS - Math.abs(time - animatable.snapTick());
        return Color.ofRGBA(1.0F, 1.0F, 1.0F, Mth.clamp((float) left / FADE_TICKS, 0.0F, 1.0F));
    }

    @Override
    public RenderType getRenderType(QueenJawsEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    private static final class Model extends GeoModel<QueenJawsEntity> {
        @Override
        public ResourceLocation getModelResource(QueenJawsEntity animatable) {
            return GEOMETRY;
        }

        @Override
        public ResourceLocation getTextureResource(QueenJawsEntity animatable) {
            return GlimmerEchoRendering.textureLocation(animatable, GLIMMER_TEXTURE, TEXTURE);
        }

        @Override
        public ResourceLocation getAnimationResource(QueenJawsEntity animatable) {
            return ANIMATIONS;
        }
    }
}
