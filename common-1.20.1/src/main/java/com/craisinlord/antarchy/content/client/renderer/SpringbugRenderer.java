package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.SpringbugModel;
import com.craisinlord.antarchy.content.entity.SpringbugEntity;
import com.craisinlord.antarchy.content.entity.bug.BugTurn;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class SpringbugRenderer extends GeoEntityRenderer<SpringbugEntity> {
    public SpringbugRenderer(EntityRendererProvider.Context context) {
        super(context, new SpringbugModel());
        this.shadowRadius = 6.0F;
        this.addRenderLayer(new SpringbugEmissiveLayer(this));
    }

    @Override
    public RenderType getRenderType(SpringbugEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return animatable.isCamouflaged() ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public Color getRenderColor(SpringbugEntity animatable, float partialTick, int packedLight) {
        int alpha = Math.max(10, Math.min(255, Math.round(animatable.getVisualAlpha(partialTick) * 255.0F)));
        return Color.ofRGBA(255, 255, 255, alpha);
    }

    @Override
    public void preRender(PoseStack poseStack, SpringbugEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        this.shadowRadius = animatable.isCamouflaged() ? 1.0F : 6.0F;

        if (isReRender) {
            return;
        }
        BugTurn turn = animatable.turn();
        Vector3f shift = turn.shift(partialTick);
        poseStack.translate(shift.x, BugTurn.MIDDLE, shift.z);
        poseStack.mulPose(turn.at(partialTick, Mth.rotLerp(partialTick, animatable.yBodyRotO, animatable.yBodyRot)));
        poseStack.translate(0.0F, -BugTurn.MIDDLE, 0.0F);
    }

    private static final class SpringbugEmissiveLayer extends GeoRenderLayer<SpringbugEntity> {
        private SpringbugEmissiveLayer(GeoEntityRenderer<SpringbugEntity> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, SpringbugEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                           int packedLight, int packedOverlay) {
            RenderType emissiveType = animatable.isCamouflaged()
                    ? RenderType.entityTranslucent(SpringbugModel.EMISSIVE_TEXTURE)
                    : RenderType.eyes(SpringbugModel.EMISSIVE_TEXTURE);
            int alpha = Math.max(10, Math.min(255, Math.round(animatable.getVisualAlpha(partialTick) * 255.0F)));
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
                    alpha / 255.0F
            );
        }
    }
}
