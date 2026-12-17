package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.king.KingPropEntity;
import com.craisinlord.anthology.beam.client.BeamRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class KingPropRenderer extends EntityRenderer<KingPropEntity> {
    private static final ResourceLocation INNER = Antarchy.id("textures/entity/king/bolt_inner.png");
    private static final ResourceLocation OUTER = Antarchy.id("textures/entity/king/bolt_outer.png");
    private static final ResourceLocation END_FIRST = Antarchy.id("textures/entity/king/bolt_end_1.png");
    private static final ResourceLocation END_SECOND = Antarchy.id("textures/entity/king/bolt_end_2.png");
    private static final RenderType INNER_TYPE = RenderType.energySwirl(INNER, 0.0F, 0.0F);
    private static final RenderType OUTER_TYPE = RenderType.energySwirl(OUTER, 0.0F, 0.0F);
    private static final float[] CORE = {1.0F, 1.0F, 1.0F};
    private static final float[] GLOW = {1.0F, 0.95F, 0.85F};
    private static final int SIDES = 10;
    private static final float CORE_RADIUS = 0.22F;
    private static final float GLOW_RADIUS = 0.55F;
    private static final float END_SIZE = 1.0F;
    private static final float CROWN_SCALE = 0.62F;
    private static final float CROWN_ABOVE = 0.35F;
    private static final int CRACK_STAGE = 6;

    public KingPropRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(KingPropEntity entity, Frustum frustum, double x, double y, double z) {
        return entity.kind() == KingPropEntity.CROWN || frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    @Override
    public void render(KingPropEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        double time = BossClock.renderTime(partialTick);
        if (entity.kind() == KingPropEntity.CROWN) {
            this.crown(entity, partialTick, time, poseStack, bufferSource, packedLight);
        } else {
            bolt(entity, partialTick, time, poseStack, bufferSource);
        }
    }

    private void crown(KingPropEntity entity, float partialTick, double time, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        Entity owner = entity.owner();
        if (owner == null) {
            return;
        }
        Vec3 head = owner.getPosition(partialTick).add(0.0D, owner.getBbHeight() + CROWN_ABOVE, 0.0D).subtract(entity.getPosition(partialTick));
        double age = entity.age(time);
        float leaving = (float) Mth.clamp(age / KingPropEntity.CROWN_LEAVES_TICKS, 0.0D, 1.0D);
        float scale = CROWN_SCALE;
        float lift = 0.0F;
        float tilt = 0.0F;
        switch (entity.state()) {
            case KingPropEntity.OBEYED -> {
                lift = 1.5F * leaving * leaving;
                scale *= 1.0F - leaving;
            }
            case KingPropEntity.JUDGED -> {
                lift = -owner.getBbHeight() * leaving * leaving;
                tilt = 70.0F * leaving;
                scale *= 1.0F - 0.6F * leaving;
            }
            case KingPropEntity.BOUND -> scale *= (float) Mth.clamp(age / 4.0D, 0.0D, 1.0D);
            default -> {
            }
        }
        if (scale <= 0.01F) {
            return;
        }
        BlockState state = AntarchyObjects.FALLEN_KING_CROWN_BLOCK.get().defaultBlockState();
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        poseStack.pushPose();
        poseStack.translate(head.x, head.y + lift, head.z);
        float spin = (float) (time * 2.0D % 360.0D);
        if (entity.state() == KingPropEntity.CRACKED) {
            spin += (float) Math.sin(time * 1.3D) * 8.0F;
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(tilt));
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        blocks.renderSingleBlock(state, poseStack, bufferSource, 0xF000F0, OverlayTexture.NO_OVERLAY);
        if (entity.state() == KingPropEntity.CRACKED || entity.state() == KingPropEntity.JUDGED) {
            VertexConsumer cracks = new SheetedDecalTextureGenerator(bufferSource.getBuffer(ModelBakery.DESTROY_TYPES.get(CRACK_STAGE)),
                    poseStack.last().pose(), poseStack.last().normal(), 1.0F);
            blocks.renderBreakingTexture(state, BlockPos.containing(entity.position()), entity.level(), poseStack, cracks);
        }
        poseStack.popPose();
    }

    private static void bolt(KingPropEntity entity, float partialTick, double time, PoseStack poseStack, MultiBufferSource bufferSource) {
        float width = entity.width(time);
        if (width <= 0.01F) {
            return;
        }
        Vec3 origin = entity.getPosition(partialTick);
        Vec3 start = entity.from().subtract(origin);
        Vec3 axis = entity.to().subtract(origin).subtract(start);
        double length = axis.length();
        if (length < 0.05D) {
            return;
        }
        Vec3 direction = axis.scale(1.0D / length);
        float yaw = (float) Math.atan2(direction.z, direction.x);
        float pitch = (float) Math.acos(Mth.clamp(direction.y, -1.0D, 1.0D));
        poseStack.pushPose();
        poseStack.translate(start.x, start.y, start.z);
        poseStack.mulPose(Axis.YP.rotation(Mth.HALF_PI - yaw));
        poseStack.mulPose(Axis.XP.rotation(-Mth.HALF_PI + pitch));
        Matrix4f pose = poseStack.last().pose();
        float scroll = (float) time;
        tube(bufferSource.getBuffer(INNER_TYPE), pose, (float) length, CORE_RADIUS * width, 3.0F, -scroll * 0.35F, CORE, width);
        tube(bufferSource.getBuffer(OUTER_TYPE), pose, (float) length, GLOW_RADIUS * width, 5.0F, -scroll * 0.25F, GLOW, width);
        ResourceLocation end = (Mth.floor(time) / 2) % 2 == 0 ? END_FIRST : END_SECOND;
        QueenBeamRenderer.drawBeamImpact(bufferSource.getBuffer(BeamRenderTypes.beam(end)), pose, (float) length - 0.5F, END_SIZE * width);
        poseStack.popPose();
    }

    private static void tube(VertexConsumer buffer, Matrix4f pose, float length, float radius, float repeat, float scroll, float[] color, float strength) {
        float endV = scroll + length / repeat;
        for (int i = 0; i < SIDES; i++) {
            float a = Mth.TWO_PI * i / SIDES;
            float b = Mth.TWO_PI * (i + 1) / SIDES;
            float ax = Mth.cos(a) * radius;
            float ay = Mth.sin(a) * radius;
            float bx = Mth.cos(b) * radius;
            float by = Mth.sin(b) * radius;
            float u0 = (float) i / SIDES;
            float u1 = (float) (i + 1) / SIDES;
            vertex(buffer, pose, ax, ay, 0.0F, u0, scroll, color, strength);
            vertex(buffer, pose, ax, ay, length, u0, endV, color, strength);
            vertex(buffer, pose, bx, by, length, u1, endV, color, strength);
            vertex(buffer, pose, bx, by, 0.0F, u1, scroll, color, strength);
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f pose, float x, float y, float z, float u, float v, float[] color, float strength) {
        buffer.vertex(pose, x, y, z).color(color[0] * strength, color[1] * strength, color[2] * strength, 1.0F).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(KingPropEntity entity) {
        return INNER;
    }
}
