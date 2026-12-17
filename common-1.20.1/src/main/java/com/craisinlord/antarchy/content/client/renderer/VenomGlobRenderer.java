package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.emperor.VenomGlobEntity;
import com.craisinlord.antarchy.content.entity.emperor.VenomLook;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class VenomGlobRenderer extends EntityRenderer<VenomGlobEntity> {
    private static final ResourceLocation GLOB = texture("venom_glob");
    private static final ResourceLocation GLIMMER_GLOB = texture("venom_glob_glimmer");
    private static final ResourceLocation LOBE = texture("venom_lobe");
    private static final ResourceLocation GLIMMER_LOBE = texture("venom_lobe_glimmer");
    private static final float SIZE = 0.5F;
    private static final float WOBBLE = 0.08F;
    private static final double WOBBLE_SPEED = 0.9D;
    private static final int LOBES = 4;
    private static final float LOBE_SIZE = 0.17F;
    private static final double LOBE_REACH = 0.42D;
    private static final double LOBE_SPEED = 0.35D;

    public VenomGlobRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(VenomGlobEntity glob, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        double time = BossClock.renderTime(partialTick);
        Vec3 at = glob.placeAt(time);
        if (at == null) {
            return;
        }
        Vec3 drawn = at.subtract(glob.getPosition(partialTick));
        float squash = WOBBLE * (float) Math.sin(time * WOBBLE_SPEED);
        boolean glimmer = isGlimmer(glob);
        this.sprite(poseStack, buffers, glimmer ? GLIMMER_GLOB : GLOB, drawn, SIZE + squash, SIZE - squash);
        for (int i = 0; i < LOBES; i++) {
            double turn = time * LOBE_SPEED + i * Math.PI * 2.0D / LOBES;
            double lift = Math.sin(turn * 2.0D + i) * LOBE_REACH * 0.6D;
            this.sprite(poseStack, buffers, glimmer ? GLIMMER_LOBE : LOBE, drawn.add(Math.cos(turn) * LOBE_REACH, lift, Math.sin(turn) * LOBE_REACH),
                    LOBE_SIZE, LOBE_SIZE);
        }
    }

    private void sprite(PoseStack poseStack, MultiBufferSource buffers, ResourceLocation texture, Vec3 at, float halfWidth, float halfHeight) {
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        corner(buffer, poseStack.last(), -halfWidth, -halfHeight, 0.0F, 1.0F);
        corner(buffer, poseStack.last(), halfWidth, -halfHeight, 1.0F, 1.0F);
        corner(buffer, poseStack.last(), halfWidth, halfHeight, 1.0F, 0.0F);
        corner(buffer, poseStack.last(), -halfWidth, halfHeight, 0.0F, 0.0F);
        poseStack.popPose();
    }

    private static boolean isGlimmer(VenomGlobEntity glob) {
        return glob.color() == VenomLook.GLIMMER_COLOR;
    }

    private static ResourceLocation texture(String name) {
        return Antarchy.id("textures/particle/vfx/emperor/" + name + ".png");
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v) {
        buffer.vertex(pose.pose(), x, y, 0.0F).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(pose.normal(), 0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(VenomGlobEntity glob) {
        return isGlimmer(glob) ? GLIMMER_GLOB : GLOB;
    }
}
