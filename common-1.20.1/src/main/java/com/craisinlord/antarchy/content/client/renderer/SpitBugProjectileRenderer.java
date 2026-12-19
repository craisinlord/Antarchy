package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.SpitBugProjectileEntity;
import com.craisinlord.antarchy.content.entity.bug.Goo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

public class SpitBugProjectileRenderer extends EntityRenderer<SpitBugProjectileEntity> {
    private static final ResourceLocation GLOB = Antarchy.id("textures/entity/spit_bug_goo/glob.png");
    private static final ResourceLocation[] PUDDLES = {
            Antarchy.id("textures/entity/spit_bug_goo/puddle_1.png"),
            Antarchy.id("textures/entity/spit_bug_goo/puddle_2.png"),
            Antarchy.id("textures/entity/spit_bug_goo/puddle_3.png")
    };
    private static final float GLOB_SIZE = 0.6F;
    private static final float LIFT = 0.02F;

    public SpitBugProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SpitBugProjectileEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        VertexConsumer out = buffer.getBuffer(RenderType.entityCutoutNoCull(this.getTextureLocation(entity)));
        poseStack.pushPose();
        if (entity.isLingering()) {
            puddle(poseStack.last(), out, entity.lie(), entity.spread(partialTick), LIFT + (entity.getId() & 7) * 0.002F, packedLight);
        } else {
            float spin = (entity.tickCount + partialTick) * 12.0F;
            poseStack.translate(0.0F, 0.25F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(spin));
            poseStack.mulPose(Axis.XP.rotationDegrees(spin * 0.7F));
            glob(poseStack.last(), out, GLOB_SIZE * 0.5F, packedLight);
        }
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void puddle(PoseStack.Pose pose, VertexConsumer out, float[] lie, float spread, float lift, int light) {
        if (lie == null) {
            return;
        }
        float half = Goo.CELLS * 0.5F;
        for (int i = 0; i < lie.length; i++) {
            float x = i % Goo.CELLS - half;
            float z = i / Goo.CELLS - half;
            if (Float.isNaN(lie[i]) || Math.max(Math.abs(x + 0.5F), Math.abs(z + 0.5F)) > half * spread) {
                continue;
            }
            float y = lie[i] + lift;
            float u = (x + half) / Goo.CELLS;
            float v = (z + half) / Goo.CELLS;
            float size = 1.0F / Goo.CELLS;
            vertex(out, pose, x, y, z, u, v, light, Direction.UP);
            vertex(out, pose, x, y, z + 1.0F, u, v + size, light, Direction.UP);
            vertex(out, pose, x + 1.0F, y, z + 1.0F, u + size, v + size, light, Direction.UP);
            vertex(out, pose, x + 1.0F, y, z, u + size, v, light, Direction.UP);
        }
    }

    private static void glob(PoseStack.Pose pose, VertexConsumer out, float r, int light) {
        for (Direction side : Direction.values()) {
            float nx = side.getStepX();
            float ny = side.getStepY();
            float nz = side.getStepZ();
            float ax = ny != 0.0F ? 1.0F : nz;
            float az = ny != 0.0F ? 0.0F : -nx;
            float by = ny != 0.0F ? 0.0F : 1.0F;
            float bz = ny;
            for (int corner = 0; corner < 4; corner++) {
                float a = corner == 0 || corner == 3 ? -1.0F : 1.0F;
                float b = corner < 2 ? -1.0F : 1.0F;
                vertex(out, pose, (nx + ax * a) * r, (ny + by * b) * r, (nz + az * a + bz * b) * r, (a + 1.0F) * 0.5F, (b + 1.0F) * 0.5F, light, side);
            }
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light, Direction normal) {
        out.vertex(pose.pose(), x, y, z)
                .color(1.0F, 1.0F, 1.0F, 1.0F)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(pose.normal(), normal.getStepX(), normal.getStepY(), normal.getStepZ())
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(SpitBugProjectileEntity entity) {
        return entity.isLingering() ? PUDDLES[Math.floorMod(entity.getId(), PUDDLES.length)] : GLOB;
    }
}
