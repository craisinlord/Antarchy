package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.king.KingShotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.core.object.Color;

public class KingShotRenderer extends GeoEntityRenderer<KingShotEntity> {
    private static final ResourceLocation GLIMMER_FIRE = GlimmerEchoRendering.texture("king_fire_ball");
    private static final ResourceLocation GLIMMER_ICE = GlimmerEchoRendering.texture("king_ice_ball");
    private static final ResourceLocation FIRE_GEOMETRY = Antarchy.id("geo/fire_ball.geo.json");
    private static final ResourceLocation ICE_GEOMETRY = Antarchy.id("geo/ice_ball.geo.json");
    private static final ResourceLocation FIRE_TEXTURE = Antarchy.id("textures/entity/king/fire_ball.png");
    private static final ResourceLocation ICE_TEXTURE = Antarchy.id("textures/entity/king/ice_ball.png");
    private static final ResourceLocation FIRE_ANIMATIONS = Antarchy.id("animations/fire_ball.animation.json");
    private static final ResourceLocation ICE_ANIMATIONS = Antarchy.id("animations/ice_ball.animation.json");
    private static final float SCALE = 1.6F;
    private static final int GLIMMER_COLOUR = 0xC7FFFFFF;

    public KingShotRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(KingShotEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    @Override
    public RenderType getRenderType(KingShotEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return animatable.glimmer() ? RenderType.entityTranslucent(texture) : RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    public Color getRenderColor(KingShotEntity animatable, float partialTick, int packedLight) {
        return animatable.glimmer() ? new Color(GLIMMER_COLOUR) : Color.WHITE;
    }

    @Override
    protected int getBlockLightLevel(KingShotEntity entity, BlockPos pos) {
        return 15;
    }

    @Override
    public void preRender(PoseStack poseStack, KingShotEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource,
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (isReRender) {
            return;
        }
        Vec3 offset = animatable.at(BossClock.renderTime(partialTick)).subtract(animatable.getPosition(partialTick));
        poseStack.translate(offset.x, offset.y, offset.z);
        poseStack.scale(SCALE, SCALE, SCALE);
        poseStack.translate(0.0F, -0.5F, 0.0F);
    }

    private static final class Model extends GeoModel<KingShotEntity> {
        @Override
        public ResourceLocation getModelResource(KingShotEntity animatable) {
            return animatable.ice() ? ICE_GEOMETRY : FIRE_GEOMETRY;
        }

        @Override
        public ResourceLocation getTextureResource(KingShotEntity animatable) {
            if (animatable.glimmer()) {
                return animatable.ice() ? GLIMMER_ICE : GLIMMER_FIRE;
            }
            return animatable.ice() ? ICE_TEXTURE : FIRE_TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(KingShotEntity animatable) {
            return animatable.ice() ? ICE_ANIMATIONS : FIRE_ANIMATIONS;
        }
    }
}
