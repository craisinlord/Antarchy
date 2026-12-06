package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.AntennaeBlock;
import com.craisinlord.antarchy.content.block.TallAntennaeBlock;
import com.craisinlord.antarchy.content.block.entity.AntennaeBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class AntennaeRenderer implements BlockEntityRenderer<AntennaeBlockEntity> {
    private static final ResourceLocation SINGLE = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "textures/block/antennae_single.png");
    private static final ResourceLocation BOTTOM = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "textures/block/antennae_bottom.png");
    private static final ResourceLocation TOP = ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "textures/block/antennae_top.png");
    private static final float HALF_WIDTH = 0.45F;
    private static final float MAX_LEAN = 26.0F;
    private static final int STALK_ROWS = 2;
    private static final int FEELER_ROWS = 6;

    public AntennaeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(AntennaeBlockEntity antennae, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        Level level = antennae.getLevel();
        if (level == null) {
            return;
        }
        BlockState state = antennae.getBlockState();
        BlockPos pos = antennae.getBlockPos();
        Direction facing = state.hasProperty(AntennaeBlock.FACING) ? state.getValue(AntennaeBlock.FACING) : Direction.UP;
        boolean tall = state.getBlock() instanceof TallAntennaeBlock;
        Quaternionf rotation = facing.getRotation();
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vector3f local = new Vector3f(
                (float) (camera.x - (pos.getX() + 0.5D)),
                (float) (camera.y - (pos.getY() + 0.5D)),
                (float) (camera.z - (pos.getZ() + 0.5D))
        ).rotate(new Quaternionf(rotation).conjugate());
        float horizontal = Mth.sqrt(local.x * local.x + local.z * local.z);
        Vector3f toward = horizontal > 0.001F ? new Vector3f(local.x / horizontal, 0.0F, local.z / horizontal) : new Vector3f(0.0F, 0.0F, 1.0F);
        Vector3f leanAxis = new Vector3f(toward.z, 0.0F, -toward.x);
        Vector3f sideAxis = new Vector3f(toward.x, 0.0F, toward.z);

        float time = level.getGameTime() + partialTick;
        float lean = antennae.lean(partialTick);
        float retract = antennae.retract(partialTick);
        float flick = antennae.flick(partialTick);
        float seed = antennae.seed();
        float leanAngle = (lean * MAX_LEAN - retract * 30.0F + Mth.sin(time * 0.05F + seed) * 4.0F + flick * 16.0F) * Mth.DEG_TO_RAD;
        float sideAngle = (Mth.cos(time * 0.037F + seed * 1.3F) * 4.0F + flick * 6.0F) * Mth.DEG_TO_RAD;
        Vector3f bendAxis = new Vector3f(leanAxis).mul(leanAngle).add(new Vector3f(sideAxis).mul(sideAngle));
        float bendTotal = bendAxis.length();
        if (bendTotal > 1.0E-4F) {
            bendAxis.div(bendTotal);
        } else {
            bendAxis.set(1.0F, 0.0F, 0.0F);
        }

        float stalkHeight = tall ? 1.0F : 0.5F;
        float feelerHeight = tall ? 1.0F : 0.5F;
        Bend bend = new Bend(stalkHeight, feelerHeight, 1.0F - retract * 0.4F, bendAxis, bendTotal, 1.0F + flick * 0.05F);

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        poseStack.mulPose(rotation);
        poseStack.translate(0.0D, -0.5D, 0.0D);
        PoseStack.Pose pose = poseStack.last();
        if (tall) {
            VertexConsumer bottom = buffer.getBuffer(RenderType.entityCutoutNoCull(BOTTOM));
            strip(bottom, pose, bend, 0.0F, stalkHeight, STALK_ROWS, 1.0F, 0.0F, packedLight);
            VertexConsumer top = buffer.getBuffer(RenderType.entityCutoutNoCull(TOP));
            strip(top, pose, bend, stalkHeight, stalkHeight + 1.0F, FEELER_ROWS, 1.0F, 0.0F, packedLight);
        } else {
            VertexConsumer single = buffer.getBuffer(RenderType.entityCutoutNoCull(SINGLE));
            strip(single, pose, bend, 0.0F, stalkHeight, STALK_ROWS, 1.0F, 0.5F, packedLight);
            strip(single, pose, bend, stalkHeight, stalkHeight + 0.5F, FEELER_ROWS, 0.5F, 0.0F, packedLight);
        }
        poseStack.popPose();
    }

    private static void strip(VertexConsumer consumer, PoseStack.Pose pose, Bend bend, float y0, float y1, int rows, float v0, float v1, int light) {
        for (int diagonal = 0; diagonal < 2; diagonal++) {
            float ax = -HALF_WIDTH;
            float az = diagonal == 0 ? -HALF_WIDTH : HALF_WIDTH;
            float bx = HALF_WIDTH;
            float bz = -az;
            float length = Mth.sqrt((bz - az) * (bz - az) + (ax - bx) * (ax - bx));
            float nx = (bz - az) / length;
            float nz = (ax - bx) / length;
            for (int row = 0; row < rows; row++) {
                float lowT = row / (float) rows;
                float highT = (row + 1) / (float) rows;
                float lowY = Mth.lerp(lowT, y0, y1);
                float highY = Mth.lerp(highT, y0, y1);
                float lowV = Mth.lerp(lowT, v0, v1);
                float highV = Mth.lerp(highT, v0, v1);
                Vector3f a0 = bend.apply(ax, lowY, az);
                Vector3f b0 = bend.apply(bx, lowY, bz);
                Vector3f b1 = bend.apply(bx, highY, bz);
                Vector3f a1 = bend.apply(ax, highY, az);
                vertex(consumer, pose, a0, 0.0F, lowV, nx, nz, light);
                vertex(consumer, pose, b0, 1.0F, lowV, nx, nz, light);
                vertex(consumer, pose, b1, 1.0F, highV, nx, nz, light);
                vertex(consumer, pose, a1, 0.0F, highV, nx, nz, light);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vector3f at, float u, float v, float nx, float nz, int light) {
        consumer.addVertex(pose, at.x, at.y, at.z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, 0.0F, nz);
    }

    private record Bend(float hinge, float natural, float scale, Vector3f axis, float angle, float spread) {
        Vector3f apply(float x, float y, float z) {
            if (y <= this.hinge) {
                float t = y / Math.max(this.hinge, 1.0E-4F);
                return new Vector3f(x, y, z).rotate(new Quaternionf().rotationAxis(this.angle * 0.12F * t * t, this.axis));
            }
            float t = Mth.clamp((y - this.hinge) / this.natural, 0.0F, 1.0F);
            float widen = Mth.lerp(t, 1.0F, this.spread);
            Vector3f hingePoint = new Vector3f(0.0F, this.hinge, 0.0F).rotate(new Quaternionf().rotationAxis(this.angle * 0.12F, this.axis));
            float angleHere = this.angle * (0.12F + 0.88F * t * (0.6F + 0.4F * t));
            Vector3f offset = new Vector3f(x * widen, (y - this.hinge) * this.scale, z * widen).rotate(new Quaternionf().rotationAxis(angleHere, this.axis));
            return hingePoint.add(offset);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(AntennaeBlockEntity antennae) {
        return true;
    }
}
