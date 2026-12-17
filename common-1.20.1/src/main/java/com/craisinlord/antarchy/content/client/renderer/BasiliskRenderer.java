package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.model.BasiliskModel;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.basilisk.BasiliskEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.core.object.Color;

public class BasiliskRenderer extends GeoEntityRenderer<BasiliskEntity> {
    private static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("basilisk");
    private static final ResourceLocation STARE_EYES = Antarchy.id("textures/entity/basilisk_emissive_stare.png");

    public BasiliskRenderer(EntityRendererProvider.Context context) {
        super(context, new BasiliskModel());
        this.shadowRadius = 1.0F;
        this.addRenderLayer(new BasiliskEmissiveLayer(this));
        this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, GlimmerEchoRendering.emissiveTexture("basilisk")));
        this.addRenderLayer(BladeStreaks.basilisk(this));
    }

    private static boolean stone(BasiliskEntity basilisk) {
        return basilisk.isDeadOrDying() && basilisk.deathTime >= BasiliskEntity.STONE_TICK && !basilisk.isGlimmerEcho();
    }

    @Override
    public ResourceLocation getTextureLocation(BasiliskEntity animatable) {
        ResourceLocation base = GlimmerEchoRendering.textureLocation(animatable, GLIMMER_TEXTURE, super.getTextureLocation(animatable));
        return stone(animatable) ? StatueStoneTextures.petrified(base).orElse(base) : base;
    }

    @Override
    public RenderType getRenderType(BasiliskEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, super.getRenderType(animatable, texture, bufferSource, partialTick));
    }

    @Override
    public Color getRenderColor(BasiliskEntity animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }

    @Override
    public void preRender(PoseStack poseStack, BasiliskEntity animatable, BakedGeoModel model,
                          @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
                          boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (animatable.isDeadOrDying() || animatable.isDeadStatue()) {
            poseStack.translate(0.0D, -0.35D, 0.0D);
        }
    }

    @Override
    protected float getDeathMaxRotation(BasiliskEntity animatable) {
        return 0.0F;
    }

    private static final class BasiliskEmissiveLayer extends GeoRenderLayer<BasiliskEntity> {
        private BasiliskEmissiveLayer(GeoEntityRenderer<BasiliskEntity> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, BasiliskEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                           int packedLight, int packedOverlay) {
            if (GlimmerEchoes.isGlimmerEcho(animatable) || stone(animatable) || animatable.isDeadStatue()) {
                return;
            }
            RenderType emissiveType = RenderType.eyes(animatable.eyesBurning() ? STARE_EYES : BasiliskModel.EMISSIVE_TEXTURE);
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
