package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.queen.QueenShellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class QueenShellRenderer extends EntityRenderer<QueenShellEntity> {
    private static final ResourceLocation BLACK_HOLE = Antarchy.id("textures/entity/queen/black_hole.png");
    private static final ResourceLocation GLIMMER_BLACK_HOLE = GlimmerEchoRendering.texture("queen_black_hole");
    private static final ResourceLocation PLAIN = new ResourceLocation("textures/misc/white.png");
    private static final int BLACK_HOLE_FRAMES = 9;
    private static final float BLACK_HOLE_SIZE = 0.62F;
    private static final float SQUASH_AMOUNT = 0.22F;
    private static final float STOP_EDGE_WIDTH = 0.07F;
    private static final float GRIP_EDGE_WIDTH = 0.08F;
    private static final float EDGE_PER_RADIUS = 0.01F;
    private static final float[] GOLD = {1.0F, 0.79F, 0.24F};
    private static final double PULSE_SPEED = 0.4D;
    private static final int PULSE_STEPS = 4;
    private static final TemporalShellDrawer.Style SLOW = new TemporalShellDrawer.Style(
            new float[]{0.54F, 0.06F, 0.06F},
            new float[]{0.88F, 0.22F, 0.11F},
            new float[]{0.75F, 0.16F, 0.07F},
            0.004F, 0.35F, 0.035F);
    private static final TemporalShellDrawer.Style STOP = new TemporalShellDrawer.Style(
            new float[]{0.62F, 0.77F, 1.0F},
            new float[]{0.9F, 0.95F, 1.0F},
            new float[]{1.0F, 1.0F, 1.0F},
            0.0F, 0.0F, 0.0F);
    private static final TemporalShellDrawer.Style PULL = new TemporalShellDrawer.Style(
            new float[]{0.36F, 0.06F, 0.09F},
            new float[]{0.75F, 0.31F, 0.3F},
            new float[]{0.3F, 0.04F, 0.06F},
            0.025F, 0.6F, 0.05F);
    private static final TemporalShellDrawer.Style GRIP = new TemporalShellDrawer.Style(
            new float[]{0.3F, 0.05F, 0.08F},
            new float[]{0.62F, 0.22F, 0.24F},
            new float[]{0.3F, 0.04F, 0.06F},
            0.04F, 0.6F, 0.05F);
    private static final TemporalShellDrawer.Style GLIMMER_SLOW = glimmer(SLOW);
    private static final TemporalShellDrawer.Style GLIMMER_FAST = glimmer(ThoraxisBubbleRenderer.FAST);
    private static final TemporalShellDrawer.Style GLIMMER_PULL = glimmer(PULL);
    private static final TemporalShellDrawer.Style GLIMMER_GRIP = glimmer(GRIP);

    public QueenShellRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(QueenShellEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(QueenShellEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        double time = BossClock.renderTime(partialTick);
        float radius = entity.radius(time);
        float alpha = entity.alpha(time);
        if (radius <= 0.01F || alpha <= 0.01F) {
            return;
        }
        QueenShellEntity.Kind kind = entity.kind();
        float squash = entity.squash(time) * SQUASH_AMOUNT;
        Vec3 center = entity.centerAt(time, partialTick);
        center = center.add(0.0D, (entity.upsideDown() ? 1.0D : -1.0D) * radius * squash, 0.0D);
        float seed = (entity.getId() * 0.618F) % Mth.TWO_PI;
        boolean gold = entity.coreGlowing(time);
        float edge = switch (kind) {
            case STOP -> STOP_EDGE_WIDTH;
            case GRIP -> GRIP_EDGE_WIDTH;
            default -> TemporalShellDrawer.EDGE_WIDTH + radius * EDGE_PER_RADIUS;
        };
        boolean inner = kind == QueenShellEntity.Kind.SLOW || kind == QueenShellEntity.Kind.FAST;
        float beat = beat(time);
        TemporalShellDrawer.queue(entity.getId(), new TemporalShellDrawer.Shell(style(kind, entity.isGlimmerEcho()), center, radius, alpha, seed, squash, time,
                edge, inner, gold ? GOLD : null, gold ? 1.5F + beat * 0.4F : 1.0F));
        if (kind == QueenShellEntity.Kind.PULL) {
            Vec3 origin = entity.getPosition(partialTick);
            poseStack.pushPose();
            poseStack.translate(center.x - origin.x, center.y - origin.y, center.z - origin.z);
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            float size = radius * BLACK_HOLE_SIZE;
            poseStack.scale(size, size, size);
            int frame = Math.floorMod(Mth.floor(time), BLACK_HOLE_FRAMES);
            drawBillboard(poseStack.last().pose(), bufferSource.getBuffer(RenderType.entityTranslucent(entity.isGlimmerEcho() ? GLIMMER_BLACK_HOLE : BLACK_HOLE)),
                    (float) frame / BLACK_HOLE_FRAMES, (float) (frame + 1) / BLACK_HOLE_FRAMES, alpha);
            poseStack.popPose();
        }
    }

    private static TemporalShellDrawer.Style style(QueenShellEntity.Kind kind, boolean glimmer) {
        return switch (kind) {
            case SLOW -> glimmer ? GLIMMER_SLOW : SLOW;
            case FAST -> glimmer ? GLIMMER_FAST : ThoraxisBubbleRenderer.FAST;
            case STOP -> STOP;
            case PULL -> glimmer ? GLIMMER_PULL : PULL;
            case GRIP -> glimmer ? GLIMMER_GRIP : GRIP;
        };
    }

    private static TemporalShellDrawer.Style glimmer(TemporalShellDrawer.Style style) {
        return new TemporalShellDrawer.Style(new float[]{0.07F, 0.55F, 0.59F}, new float[]{0.34F, 0.82F, 0.86F}, new float[]{0.76F, 0.96F, 0.94F},
                style.spin(), style.tumble(), style.pulse());
    }

    private static float beat(double time) {
        return (float) (Math.floor((0.5D + 0.5D * Math.sin(time * PULSE_SPEED)) * PULSE_STEPS) / PULSE_STEPS);
    }

    private static void drawBillboard(Matrix4f pose, VertexConsumer buffer, float top, float bottom, float alpha) {
        vertex(buffer, pose, -1.0F, -1.0F, 0.0F, bottom, alpha);
        vertex(buffer, pose, 1.0F, -1.0F, 1.0F, bottom, alpha);
        vertex(buffer, pose, 1.0F, 1.0F, 1.0F, top, alpha);
        vertex(buffer, pose, -1.0F, 1.0F, 0.0F, top, alpha);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f pose, float x, float y, float u, float v, float alpha) {
        buffer.vertex(pose, x, y, 0.0F).color(1.0F, 1.0F, 1.0F, alpha).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(QueenShellEntity entity) {
        return PLAIN;
    }
}
