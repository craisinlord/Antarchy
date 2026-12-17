package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.model.AntzillaMissileModel;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaMissileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class AntzillaMissileRenderer extends GeoEntityRenderer<AntzillaMissileEntity> {
    private static final float GLOW_LOW = -1.8F;
    private static final float GLOW_SMALL = 3.0F;
    private static final float GLOW_GROWS = 6.0F;
    private static final int GLOW_CORE = 0xC8F06A;
    private static final int GLOW_OUTER = 0x7ED23A;

    private static final ResourceLocation[] ROCKS = {rock(1), rock(2), rock(3)};
    private static final float ROCK_SIZE = 1.9F;
    private static final float ROCK_SPIN = 9.0F;

    private static ResourceLocation rock(int which) {
        return Antarchy.id("textures/particle/vfx/antzilla_death/rock_" + which + ".png");
    }

    public AntzillaMissileRenderer(EntityRendererProvider.Context context) {
        super(context, new AntzillaMissileModel());
        this.addRenderLayer(new GeoRenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, AntzillaMissileEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                               MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
                RenderType glow = AntzillaRenderTypes.glow(AntzillaMissileModel.texture(animatable.kind(), "_emissive"));
                this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow), partialTick,
                        0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            }
        });
    }

    @Override
    public void render(AntzillaMissileEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (entity.kind().rock()) {
            this.drawRock(entity, partialTick, poseStack, bufferSource);
        } else {
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        }
        float held = entity.hanging(partialTick);
        if (held >= 0.0F && entity.kind().rock()) {
            float flicker = 0.85F + 0.15F * Mth.sin((entity.tickCount + partialTick) * 1.7F);
            glow(bufferSource, poseStack, GLOW_LOW, (GLOW_SMALL + held * GLOW_GROWS) * 1.6F, held * 0.55F * flicker, GLOW_OUTER);
            glow(bufferSource, poseStack, GLOW_LOW, GLOW_SMALL + held * GLOW_GROWS, (0.35F + held * 0.65F) * flicker, GLOW_CORE);
        }
    }

    private void drawRock(AntzillaMissileEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
        Matrix3f normal = new Matrix3f(poseStack.last().normal());
        poseStack.pushPose();
        poseStack.translate(0.0D, AntzillaMissileEntity.ROCK_UP, 0.0D);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        float turn = entity.getId() * 47.0F;
        if (!entity.waiting()) {
            turn += (entity.tickCount + partialTick) * ROCK_SPIN;
        }
        poseStack.mulPose(Axis.ZP.rotationDegrees(turn % 360.0F));
        Matrix4f pose = poseStack.last().pose();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(ROCKS[Math.floorMod(entity.getId(), ROCKS.length)]));
        corner(consumer, pose, normal, -ROCK_SIZE, -ROCK_SIZE, 0.0F, 1.0F);
        corner(consumer, pose, normal, ROCK_SIZE, -ROCK_SIZE, 1.0F, 1.0F);
        corner(consumer, pose, normal, ROCK_SIZE, ROCK_SIZE, 1.0F, 0.0F);
        corner(consumer, pose, normal, -ROCK_SIZE, ROCK_SIZE, 0.0F, 0.0F);
        poseStack.popPose();
    }

    private static void corner(VertexConsumer consumer, Matrix4f pose, Matrix3f normal, float x, float y, float u, float v) {
        consumer.vertex(pose, x, y, 0.0F).color(0xFFFFFFFF).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                .normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
    }

    private static void glow(MultiBufferSource buffers, PoseStack poseStack, float y, float size, float strength, int rgb) {
        VertexConsumer consumer = buffers.getBuffer(AntzillaRenderTypes.blast(AntzillaStormCloud.GLOW));
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        int color = Mth.clamp((int) (strength * 255.0F), 0, 255) << 24 | rgb;
        float h = size * 0.5F;
        consumer.vertex(pose, -h, y, -h).color(color).uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(normal, 0.0F, -1.0F, 0.0F).endVertex();
        consumer.vertex(pose, h, y, -h).color(color).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(normal, 0.0F, -1.0F, 0.0F).endVertex();
        consumer.vertex(pose, h, y, h).color(color).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(normal, 0.0F, -1.0F, 0.0F).endVertex();
        consumer.vertex(pose, -h, y, h).color(color).uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(normal, 0.0F, -1.0F, 0.0F).endVertex();
    }

    @Override
    public void preRender(PoseStack poseStack, AntzillaMissileEntity animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource,
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        float size = animatable.kind().size();
        this.scaleWidth = size;
        this.scaleHeight = size;
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    public RenderType getRenderType(AntzillaMissileEntity animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }
}
