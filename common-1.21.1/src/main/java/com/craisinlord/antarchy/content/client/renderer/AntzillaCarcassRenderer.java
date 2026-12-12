package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.model.AntzillaCarcassModel;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaCarcassEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class AntzillaCarcassRenderer extends GeoEntityRenderer<AntzillaCarcassEntity> {
    private static final ResourceLocation SHELL = Antarchy.id("textures/entity/antzilla/blast_shell.png");
    private static final int[][] SHELL_COLOURS = {{0x9A, 0xD1, 0x3A}, {0xE8, 0xF2, 0x7A}, {0xFF, 0xFF, 0xFF}};
    private static final float SWELL_TICKS = 14.0F;
    private static final int SEGMENTS = 28;
    private static final int RINGS = 14;
    private static final float WRAP_U = 10.0F;
    private static final float WRAP_V = 5.0F;

    public AntzillaCarcassRenderer(EntityRendererProvider.Context context) {
        super(context, new AntzillaCarcassModel());
        this.shadowRadius = 3.5F;
        this.addRenderLayer(new GeoRenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, AntzillaCarcassEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                               MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
                RenderType glow = AntzillaRenderTypes.glow(AntzillaCarcassModel.EMISSIVE);
                this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow), partialTick,
                        0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            }
        });
    }

    @Override
    public void render(AntzillaCarcassEntity carcass, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource,
                       int packedLight) {
        super.render(carcass, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        float since = carcass.sinceBlast(partialTick);
        if (since < 0.0F || since >= AntzillaCarcassEntity.BLAST_TICKS) {
            return;
        }
        VertexConsumer buffer = bufferSource.getBuffer(AntzillaRenderTypes.blast(SHELL));
        float swell = smooth(since / SWELL_TICKS);
        float fade = 1.0F - since / AntzillaCarcassEntity.BLAST_TICKS;
        for (int i = 0; i < SHELL_COLOURS.length; i++) {
            float radius = Math.max(0.1F, (AntzillaCarcassEntity.BLAST_REACH - i * 7.0F) * swell);
            float alpha = (0.35F + i * 0.22F) * fade;
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotation(i + (float) Math.floor(since / 2.0F) * 0.1F));
            sphere(poseStack.last(), buffer, radius, SHELL_COLOURS[i], alpha);
            poseStack.popPose();
        }
    }

    private static float smooth(float t) {
        float x = Mth.clamp(t, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static void sphere(PoseStack.Pose pose, VertexConsumer buffer, float radius, int[] colour, float alpha) {
        int a = Mth.clamp((int) (alpha * 255.0F), 0, 255);
        for (int ring = 0; ring < RINGS; ring++) {
            float v0 = ring / (float) RINGS;
            float v1 = (ring + 1) / (float) RINGS;
            for (int seg = 0; seg < SEGMENTS; seg++) {
                float u0 = seg / (float) SEGMENTS;
                float u1 = (seg + 1) / (float) SEGMENTS;
                corner(pose, buffer, radius, u0, v0, colour, a);
                corner(pose, buffer, radius, u0, v1, colour, a);
                corner(pose, buffer, radius, u1, v1, colour, a);
                corner(pose, buffer, radius, u1, v0, colour, a);
            }
        }
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, float radius, float u, float v, int[] colour, int alpha) {
        float around = u * Mth.TWO_PI;
        float down = v * Mth.PI;
        float x = Mth.sin(down) * Mth.cos(around);
        float y = Mth.cos(down);
        float z = Mth.sin(down) * Mth.sin(around);
        buffer.addVertex(pose, x * radius, y * radius, z * radius)
                .setColor(colour[0], colour[1], colour[2], alpha)
                .setUv(u * WRAP_U, v * WRAP_V)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, x, y, z);
    }

    @Override
    public RenderType getRenderType(AntzillaCarcassEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutout(texture);
    }

    @Override
    protected void applyRotations(AntzillaCarcassEntity carcass, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick,
                                  float nativeScale) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, carcass.yRotO, carcass.getYRot())));
    }
}
