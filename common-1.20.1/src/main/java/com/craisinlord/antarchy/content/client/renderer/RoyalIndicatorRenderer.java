package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public final class RoyalIndicatorRenderer {
    private static final ResourceLocation COMMANDED_CROWN_TEXTURE = Antarchy.id("textures/vfx/commanded_vfx_side.png");

    private RoyalIndicatorRenderer() {
    }

    public static void render(PoseStack poseStack, MultiBufferSource buffers, LivingEntity entity,
            boolean commanded, float ageInTicks) {
        if (!commanded || entity.isInvisible() || entity.getType().is(AntarchyTags.Entities.SPELL_RESISTANT_BOSS)) {
            return;
        }
        float radius = Math.max(0.28F, Math.min(1.15F, entity.getBbWidth() * 0.58F));
        float baseY = entity.getBbHeight() + 0.18F;
        poseStack.pushPose();
        poseStack.translate(0.0D, baseY, 0.0D);
        crownTexture(poseStack, buffers, LightTexture.FULL_BRIGHT, radius, ageInTicks * 0.025F);
        poseStack.popPose();
    }

    private static void crownTexture(PoseStack poseStack, MultiBufferSource buffers, int packedLight,
            float radius, float rotation) {
        VertexConsumer crown = buffers.getBuffer(RenderType.entityTranslucentEmissive(COMMANDED_CROWN_TEXTURE));
        float halfWidth = radius * 0.78F;
        float bottom = 0.02F;
        float top = 0.40F;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(rotation));
        for (int side = 0; side < 4; side++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(side * 90.0F));
            PoseStack.Pose pose = poseStack.last();
            quad(crown, pose, -halfWidth, bottom, halfWidth, top, halfWidth, packedLight);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, float left, float bottom,
            float right, float top, float depth, int packedLight) {
        out.vertex(pose.pose(), left, bottom, depth).color(1.0F, 1.0F, 1.0F, 1.0F).uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0F, 0.0F, 1.0F).endVertex();
        out.vertex(pose.pose(), right, bottom, depth).color(1.0F, 1.0F, 1.0F, 1.0F).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0F, 0.0F, 1.0F).endVertex();
        out.vertex(pose.pose(), right, top, depth).color(1.0F, 1.0F, 1.0F, 1.0F).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0F, 0.0F, 1.0F).endVertex();
        out.vertex(pose.pose(), left, top, depth).color(1.0F, 1.0F, 1.0F, 1.0F).uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0F, 0.0F, 1.0F).endVertex();

        out.vertex(pose.pose(), left, top, depth).color(1.0F, 1.0F, 1.0F, 1.0F).uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0F, 0.0F, -1.0F).endVertex();
        out.vertex(pose.pose(), right, top, depth).color(1.0F, 1.0F, 1.0F, 1.0F).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0F, 0.0F, -1.0F).endVertex();
        out.vertex(pose.pose(), right, bottom, depth).color(1.0F, 1.0F, 1.0F, 1.0F).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0F, 0.0F, -1.0F).endVertex();
        out.vertex(pose.pose(), left, bottom, depth).color(1.0F, 1.0F, 1.0F, 1.0F).uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0F, 0.0F, -1.0F).endVertex();
    }
}
