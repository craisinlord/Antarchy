package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.effect.RoyalEffectHooks;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.LivingEntity;

public final class RoyalIndicatorRenderer {
    public static final DataTicket<Boolean> COMMANDED =
            DataTicket.create("antarchy_royal_indicator_commanded", Boolean.class);
    private static final Identifier COMMANDED_CROWN_TEXTURE = Antarchy.id("textures/vfx/commanded_vfx_side.png");
    private static final RenderType CROWN_RENDER_TYPE = RenderTypes.entityTranslucentEmissive(COMMANDED_CROWN_TEXTURE);

    private RoyalIndicatorRenderer() {
    }

    public static void extractIndicatorState(LivingEntity entity, GeoRenderState state) {
        state.addGeckolibData(COMMANDED,
                RoyalEffectHooks.commandedHolder() != null && entity.hasEffect(RoyalEffectHooks.commandedHolder()));
    }

    public static void clearIndicatorState(GeoRenderState state) {
        state.addGeckolibData(COMMANDED, false);
    }

    public static void submit(PoseStack poseStack, SubmitNodeCollector collector, EntityRenderState state) {
        submit(poseStack, collector, state.boundingBoxWidth, state.boundingBoxHeight, state.isInvisible,
                state.getOrDefaultGeckolibData(COMMANDED, false), state.ageInTicks);
    }

    public static void submit(PoseStack poseStack, SubmitNodeCollector collector, float bbWidth, float bbHeight,
            boolean invisible, boolean commanded, float ageInTicks) {
        if (!commanded || invisible) {
            return;
        }
        float radius = Math.max(0.28F, Math.min(1.15F, bbWidth * 0.58F));
        float baseY = bbHeight + 0.18F;
        poseStack.pushPose();
        poseStack.translate(0.0D, baseY, 0.0D);
        crownTexture(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, radius, ageInTicks * 0.025F);
        poseStack.popPose();
    }

    private static void crownTexture(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
            float radius, float rotation) {
        float halfWidth = radius * 0.78F;
        float bottom = 0.02F;
        float top = 0.40F;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(rotation));
        for (int side = 0; side < 4; side++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(side * 90.0F));
            collector.submitCustomGeometry(poseStack, CROWN_RENDER_TYPE, (pose, crown) ->
                    quad(crown, pose, -halfWidth, bottom, halfWidth, top, halfWidth, packedLight));
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, float left, float bottom,
            float right, float top, float depth, int packedLight) {
        out.addVertex(pose, left, bottom, depth).setColor(255, 255, 255, 255).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0.0F, 0.0F, 1.0F);
        out.addVertex(pose, right, bottom, depth).setColor(255, 255, 255, 255).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0.0F, 0.0F, 1.0F);
        out.addVertex(pose, right, top, depth).setColor(255, 255, 255, 255).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0.0F, 0.0F, 1.0F);
        out.addVertex(pose, left, top, depth).setColor(255, 255, 255, 255).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0.0F, 0.0F, 1.0F);

        out.addVertex(pose, left, top, depth).setColor(255, 255, 255, 255).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0.0F, 0.0F, -1.0F);
        out.addVertex(pose, right, top, depth).setColor(255, 255, 255, 255).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0.0F, 0.0F, -1.0F);
        out.addVertex(pose, right, bottom, depth).setColor(255, 255, 255, 255).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0.0F, 0.0F, -1.0F);
        out.addVertex(pose, left, bottom, depth).setColor(255, 255, 255, 255).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0.0F, 0.0F, -1.0F);
    }
}
