package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyOrbEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class BrutalflyOrbRenderer extends EntityRenderer<BrutalflyOrbEntity> {
    private static final ResourceLocation POISON = Antarchy.id("textures/entity/brutalfly/poison_glob.png");
    private static final ResourceLocation STICKY = Antarchy.id("textures/entity/brutalfly/sticky_glob.png");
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
    public void render(BrutalflyOrbEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        double time = BossClock.renderTime(partialTick);
        Vec3 shown = entity.at(time).subtract(entity.getPosition(partialTick));
        double seconds = time / 20.0D;
        float wobble = 1.0F + WOBBLE * Mth.sin((float) (seconds * WOBBLES_PER_SECOND % 1.0D) * Mth.TWO_PI);
        poseStack.pushPose();
        poseStack.translate(shown.x, shown.y, shown.z);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.ZP.rotationDegrees((float) (seconds * SPIN_PER_SECOND % 360.0D)));
        poseStack.scale(SIZE * wobble, SIZE / wobble, SIZE);
        float red = 1.0F;
        float green = 1.0F;
        float blue = 1.0F;
        if (GlimmerEchoes.isGlimmerEcho(entity)) {
            red = GlimmerEchoRendering.GLIMMER_RED;
            green = GlimmerEchoRendering.GLIMMER_GREEN;
            blue = GlimmerEchoRendering.GLIMMER_BLUE;
        }
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(this.getTextureLocation(entity)));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        vertex(consumer, pose, matrix, -0.5F, -0.5F, 0.0F, 1.0F, red, green, blue, packedLight);
        vertex(consumer, pose, matrix, 0.5F, -0.5F, 1.0F, 1.0F, red, green, blue, packedLight);
        vertex(consumer, pose, matrix, 0.5F, 0.5F, 1.0F, 0.0F, red, green, blue, packedLight);
        vertex(consumer, pose, matrix, -0.5F, 0.5F, 0.0F, 0.0F, red, green, blue, packedLight);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Matrix4f matrix, float x, float y, float u, float v,
                               float red, float green, float blue, int packedLight) {
        consumer.vertex(matrix, x, y, 0.0F)
                .color(red, green, blue, 1.0F)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(packedLight)
                .normal(pose.normal(), 0.0F, 0.0F, 1.0F)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(BrutalflyOrbEntity entity) {
        return entity.variant() == BrutalflyOrbEntity.Variant.STICKY ? STICKY : POISON;
    }
}
