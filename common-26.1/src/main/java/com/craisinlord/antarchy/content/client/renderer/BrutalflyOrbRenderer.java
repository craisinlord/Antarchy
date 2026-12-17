package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyOrbEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class BrutalflyOrbRenderer extends EntityRenderer<BrutalflyOrbEntity, BrutalflyOrbRenderer.BrutalflyOrbRenderState> {
    private static final RenderType POISON = RenderTypes.entityTranslucent(Antarchy.id("textures/entity/brutalfly/poison_glob.png"));
    private static final RenderType STICKY = RenderTypes.entityTranslucent(Antarchy.id("textures/entity/brutalfly/sticky_glob.png"));
    private static final float SIZE = 1.6F;
    private static final double SPIN_PER_SECOND = 55.0D;
    private static final float WOBBLE = 0.08F;
    private static final double WOBBLES_PER_SECOND = 2.4D;

    public BrutalflyOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected int getBlockLightLevel(BrutalflyOrbEntity entity, BlockPos pos) {
        return 15;
    }

    @Override
    public BrutalflyOrbRenderState createRenderState() {
        return new BrutalflyOrbRenderState();
    }

    @Override
    public void extractRenderState(BrutalflyOrbEntity entity, BrutalflyOrbRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        double time = BossClock.renderTime(partialTick);
        double seconds = time / 20.0D;
        state.shown = entity.at(time).subtract(entity.getPosition(partialTick));
        state.spin = (float) (seconds * SPIN_PER_SECOND % 360.0D);
        state.wobble = 1.0F + WOBBLE * Mth.sin((float) (seconds * WOBBLES_PER_SECOND % 1.0D) * Mth.TWO_PI);
        state.glimmer = GlimmerEchoes.isGlimmerEcho(entity);
        state.sticky = entity.variant() == BrutalflyOrbEntity.Variant.STICKY;
    }

    @Override
    public void submit(BrutalflyOrbRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(state.shown.x, state.shown.y, state.shown.z);
        poseStack.mulPose(camera.orientation);
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.spin));
        poseStack.scale(SIZE * state.wobble, SIZE / state.wobble, SIZE);
        float red = state.glimmer ? GlimmerEchoRendering.GLIMMER_RED : 1.0F;
        float green = state.glimmer ? GlimmerEchoRendering.GLIMMER_GREEN : 1.0F;
        float blue = state.glimmer ? GlimmerEchoRendering.GLIMMER_BLUE : 1.0F;
        int packedLight = state.lightCoords;
        collector.submitCustomGeometry(poseStack, state.sticky ? STICKY : POISON, (pose, consumer) -> {
            vertex(consumer, pose, -0.5F, -0.5F, 0.0F, 1.0F, red, green, blue, packedLight);
            vertex(consumer, pose, 0.5F, -0.5F, 1.0F, 1.0F, red, green, blue, packedLight);
            vertex(consumer, pose, 0.5F, 0.5F, 1.0F, 0.0F, red, green, blue, packedLight);
            vertex(consumer, pose, -0.5F, 0.5F, 0.0F, 0.0F, red, green, blue, packedLight);
        });
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v,
                               float red, float green, float blue, int packedLight) {
        consumer.addVertex(pose.pose(), x, y, 0.0F)
                .setColor(red, green, blue, 1.0F)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    public static class BrutalflyOrbRenderState extends EntityRenderState {
        private Vec3 shown = Vec3.ZERO;
        private float spin;
        private float wobble = 1.0F;
        private boolean glimmer;
        private boolean sticky;
    }
}
