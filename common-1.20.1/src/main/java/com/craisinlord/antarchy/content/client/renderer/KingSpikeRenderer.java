package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.king.KingSpikeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.core.object.Color;

public class KingSpikeRenderer extends GeoEntityRenderer<KingSpikeEntity> {
    private static final ResourceLocation GEOMETRY = Antarchy.id("geo/ice_spike.geo.json");
    private static final ResourceLocation ANIMATIONS = Antarchy.id("animations/ice_spike.animation.json");
    private static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/king/ice_spike.png");
    private static final ResourceLocation POST_TEXTURE = Antarchy.id("textures/entity/king/decree_post.png");
    private static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("king_ice_spike");
    private static final Set<String> DRAWN = Set.of("bb_main", "group", "ice_spike");
    private static final float HEIGHT = 80.0F / 16.0F;
    private static final int GLIMMER_COLOUR = 0xC7FFFFFF;

    public KingSpikeRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RenderType getRenderType(KingSpikeEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return animatable.glimmer() ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public Color getRenderColor(KingSpikeEntity animatable, float partialTick, int packedLight) {
        if (animatable.glimmer()) {
            return new Color(GLIMMER_COLOUR);
        }
        return Color.WHITE;
    }

    @Override
    public void render(KingSpikeEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (entity.raised(BossClock.renderTime(partialTick)) <= 0.001F) {
            return;
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public void preRender(PoseStack poseStack, KingSpikeEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource,
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (isReRender) {
            return;
        }
        float size = animatable.size();
        float raised = animatable.raised(BossClock.renderTime(partialTick));
        poseStack.translate(0.0F, -HEIGHT * size * (1.0F - raised), 0.0F);
        poseStack.scale(size, size, size);
    }

    @Override
    protected void applyRotations(KingSpikeEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - animatable.getYRot()));
    }

    @Override
    public void renderRecursively(PoseStack poseStack, KingSpikeEntity animatable, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        if (!DRAWN.contains(bone.getName())) {
            return;
        }
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    private static final class Model extends GeoModel<KingSpikeEntity> {
        @Override
        public ResourceLocation getModelResource(KingSpikeEntity animatable) {
            return GEOMETRY;
        }

        @Override
        public ResourceLocation getTextureResource(KingSpikeEntity animatable) {
            return animatable.glimmer() ? GLIMMER_TEXTURE : animatable.post() ? POST_TEXTURE : TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(KingSpikeEntity animatable) {
            return ANIMATIONS;
        }
    }
}
