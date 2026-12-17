package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.EmperorScorpionModel;
import com.craisinlord.antarchy.content.client.vfx.BladeStreakLayer;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.emperor.EmperorSkin;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.Color;

public class EmperorScorpionRenderer extends GeoEntityRenderer<EmperorScorpionEntity> {
    private static final float HARDEN_TICKS = 11.0F;
    private static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("emperor_scorpion");
    private static final ResourceLocation GLIMMER_HARDEN_TEXTURE = GlimmerEchoRendering.texture("emperor_scorpion_harden");

    private final BladeStreakLayer<EmperorScorpionEntity> streaks = BladeStreaks.emperor(this);

    public EmperorScorpionRenderer(EntityRendererProvider.Context context) {
        super(context, new EmperorScorpionModel());
        this.shadowRadius = 3.0F;
        this.addRenderLayer(new OldSkinLayer(this));
        this.addRenderLayer(new EmissiveLayer(this));
        this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, GlimmerEchoRendering.emissiveTexture("emperor_scorpion")));
        this.addRenderLayer(new EmperorOpeningLayer(this));
        this.addRenderLayer(new EmperorRidersLayer(this));
        this.addRenderLayer(this.streaks);
    }

    @Override
    public boolean shouldRender(EmperorScorpionEntity animatable, Frustum frustum, double x, double y, double z) {
        return this.streaks.isShowing(animatable) || super.shouldRender(animatable, frustum, x, y, z);
    }

    private static ResourceLocation texture(EmperorScorpionEntity animatable, EmperorSkin skin) {
        return GlimmerEchoRendering.textureLocation(animatable, skin.stone() ? GLIMMER_HARDEN_TEXTURE : GLIMMER_TEXTURE, EmperorScorpionModel.texture(skin));
    }

    @Override
    public ResourceLocation getTextureLocation(EmperorScorpionEntity animatable) {
        return texture(animatable, animatable.skin());
    }

    @Override
    public Color getRenderColor(EmperorScorpionEntity animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }

    @Override
    public int getPackedOverlay(EmperorScorpionEntity animatable, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0));
    }

    @Override
    public RenderType getRenderType(EmperorScorpionEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, RenderType.entityCutoutNoCull(texture));
    }

    @Override
    protected float getDeathMaxRotation(EmperorScorpionEntity animatable) {
        return 0.0F;
    }

    private static final class OldSkinLayer extends GeoRenderLayer<EmperorScorpionEntity> {
        private OldSkinLayer(EmperorScorpionRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, EmperorScorpionEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            float left = 1.0F - animatable.skinAge(partialTick) / HARDEN_TICKS;
            if (left <= 0.0F || animatable.skin() != EmperorSkin.STONE || animatable.skinBefore().stone()) {
                return;
            }
            float alpha = Mth.clamp(left, 0.0F, 1.0F) * GlimmerEchoRendering.renderColor(animatable, Color.WHITE).getAlphaFloat();
            RenderType fading = RenderType.entityTranslucent(texture(animatable, animatable.skinBefore()));
            this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, fading, bufferSource.getBuffer(fading), partialTick,
                    packedLight, packedOverlay, FastColor.ARGB32.color(Mth.floor(alpha * 255.0F), 0xFFFFFF));
        }
    }

    private static final class EmissiveLayer extends GeoRenderLayer<EmperorScorpionEntity> {
        private EmissiveLayer(EmperorScorpionRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, EmperorScorpionEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (GlimmerEchoes.isGlimmerEcho(animatable) || animatable.skin().stone()) {
                return;
            }
            RenderType glow = RenderType.eyes(EmperorScorpionModel.EMISSIVE_TEXTURE);
            this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow), partialTick,
                    0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        }
    }
}
