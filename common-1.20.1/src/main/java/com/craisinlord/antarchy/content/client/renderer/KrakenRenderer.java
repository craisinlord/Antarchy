package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.KrakenModel;
import com.craisinlord.antarchy.content.entity.kraken.KrakenAction;
import com.craisinlord.antarchy.content.entity.kraken.KrakenEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class KrakenRenderer extends GeoEntityRenderer<KrakenEntity> {
    private static final double ARM_REACH = 36.0D;
    private static final ResourceLocation GLIMMER_TEXTURE = GlimmerEchoRendering.texture("kraken");

    private final KrakenGlowBatch danger = new KrakenGlowBatch();
    private final Map<GeoBone, Integer> glowMasks = new IdentityHashMap<>();
    private KrakenAction.Glow glow = KrakenAction.Glow.NONE;

    public KrakenRenderer(EntityRendererProvider.Context context) {
        super(context, new KrakenModel());
        this.shadowRadius = 2.0F;
        this.withScale(1.5F);
        this.addRenderLayer(new KrakenEmissiveLayer(this));
        this.addRenderLayer(new GlimmerEchoRendering.EmissiveLayer<>(this, GlimmerEchoRendering.emissiveTexture("kraken")));
        this.addRenderLayer(new DangerLayer(this));
    }

    @Override
    public boolean shouldRender(KrakenEntity animatable, Frustum frustum, double x, double y, double z) {
        if (!animatable.water().isEmpty() && frustum.isVisible(animatable.water().bounds().inflate(1.0D))) {
            return true;
        }
        return super.shouldRender(animatable, frustum, x, y, z) && frustum.isVisible(animatable.getBoundingBox().inflate(ARM_REACH));
    }

    @Override
    public void render(KrakenEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        KrakenWaterRenderer.render(entity, partialTick, poseStack, bufferSource);
        if (entity.isInvisible()) {
            return;
        }
        double time = BossClock.renderTime(partialTick);
        this.glow = entity.glowAt(time);
        if (this.glow != KrakenAction.Glow.NONE) {
            this.danger.begin(KrakenGlows.pink(time));
        } else {
            this.glow = entity.openAt(time);
            if (this.glow == KrakenAction.Glow.NONE) {
                this.danger.skip();
            } else {
                this.danger.begin(KrakenGlows.gold(time));
            }
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        this.danger.skip();
    }

    @Override
    public int getPackedOverlay(KrakenEntity animatable, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0 && !animatable.isDeadOrDying()));
    }

    @Override
    protected float getDeathMaxRotation(KrakenEntity animatable) {
        return 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(KrakenEntity animatable) {
        return GlimmerEchoRendering.textureLocation(animatable, GLIMMER_TEXTURE, super.getTextureLocation(animatable));
    }

    @Override
    public RenderType getRenderType(KrakenEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return GlimmerEchoRendering.renderType(animatable, texture, super.getRenderType(animatable, texture, bufferSource, partialTick));
    }

    @Override
    public Color getRenderColor(KrakenEntity animatable, float partialTick, int packedLight) {
        return GlimmerEchoRendering.renderColor(animatable, super.getRenderColor(animatable, partialTick, packedLight));
    }

    private boolean lit(GeoBone bone) {
        int mask = this.glowMasks.computeIfAbsent(bone, KrakenRenderer::glowMask);
        return (mask & (1 << this.glow.ordinal())) != 0;
    }

    private static int glowMask(GeoBone bone) {
        int mask = 0;
        for (KrakenAction.Glow glow : KrakenAction.Glow.values()) {
            if (glow.lights(bone.getName())) {
                mask |= 1 << glow.ordinal();
            }
        }
        return mask;
    }

    private static final class DangerLayer extends GeoRenderLayer<KrakenEntity> {
        private final KrakenRenderer kraken;

        private DangerLayer(KrakenRenderer renderer) {
            super(renderer);
            this.kraken = renderer;
        }

        @Override
        public void renderForBone(PoseStack poseStack, KrakenEntity animatable, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (this.kraken.danger.open() && this.kraken.lit(bone)) {
                this.kraken.danger.note(poseStack, bone);
            }
        }

        @Override
        public void render(PoseStack poseStack, KrakenEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                           int packedLight, int packedOverlay) {
            this.kraken.danger.draw(this.kraken, poseStack, bufferSource);
        }
    }

    private static final class KrakenEmissiveLayer extends GeoRenderLayer<KrakenEntity> {
        private KrakenEmissiveLayer(GeoEntityRenderer<KrakenEntity> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, KrakenEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                           int packedLight, int packedOverlay) {
            if (animatable.isGlimmerEcho()) {
                return;
            }
            RenderType emissiveType = RenderType.eyes(KrakenModel.EMISSIVE_TEXTURE);
            this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, emissiveType, bufferSource.getBuffer(emissiveType),
                    partialTick, 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
