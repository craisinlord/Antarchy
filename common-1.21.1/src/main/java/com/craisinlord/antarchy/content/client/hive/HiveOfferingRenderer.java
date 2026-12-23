package com.craisinlord.antarchy.content.client.hive;

import com.craisinlord.antarchy.content.entity.antzilla.HiveKind;
import com.craisinlord.antarchy.content.entity.antzilla.HiveOfferingEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class HiveOfferingRenderer extends EntityRenderer<HiveOfferingEntity> {
    private static final HiveKind CARRIER = HiveKind.CRAWLING_BLIGHT;
    private static final double STEPS_PER_TICK = 0.16D;
    private static final float APART = 1.05F;
    private static final float RUNS = 0.28F;
    private static final float CARRIED_AT = 1.15F;
    private static final float BLOCK = 1.5F;
    private static final float SINKS_FROM = 22.0F;
    private static final float LUMP = 3.0F;
    private static final double GRAVITY = 0.04D;
    private static final float TUMBLE = 14.0F;
    private static final float DEEP = 2.8F;

    private final BlockRenderDispatcher blocks;

    public HiveOfferingRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
        this.shadowRadius = 1.6F;
    }

    @Override
    public void render(HiveOfferingEntity offering, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        HiveDancer dancer = HiveDancer.of(CARRIER);
        double time = BossClock.renderTime(partialTick);
        float fled = offering.sinceHit(partialTick);
        float facing = 180.0F - Mth.rotLerp(partialTick, offering.yRotO, offering.getYRot());
        if (dancer != null && offering.team()) {
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(CARRIER.texture()));
            for (int i = 0; i < 4; i++) {
                float side = i % 2 == 0 ? 1.0F : -1.0F;
                float ahead = i < 2 ? 1.0F : -1.0F;
                float spread = APART + fled * RUNS;
                float turn = offering.carrying() ? 0.0F : (float) Math.atan2(-side, -ahead);
                float sunk = Math.max(0.0F, fled - SINKS_FROM) * 0.16F + offering.buried(partialTick) * DEEP;
                Matrix4f at = new Matrix4f(pose.last().pose()).rotateY(facing * Mth.DEG_TO_RAD)
                        .translate(side * spread, -sunk, ahead * spread).rotateY(turn).scale(CARRIER.scale());
                dancer.draw(out, at, new HiveDancer.Pose(dancer.clip("scuttle"), null, 1.0F, time * STEPS_PER_TICK + i * 0.5D), false, light);
            }
        }
        if (offering.carrying() || !offering.team()) {
            float size = offering.lump() ? LUMP : BLOCK;
            pose.pushPose();
            pose.translate(0.0D, lift(offering, time, partialTick), 0.0D);
            pose.mulPose(Axis.YP.rotationDegrees(facing));
            pose.scale(size, size, size);
            if (offering.form() == HiveOfferingEntity.Form.FLYING) {
                pose.translate(0.0D, 0.5D, 0.0D);
                pose.mulPose(Axis.XP.rotationDegrees((float) (time * TUMBLE % 360.0D)));
                pose.translate(0.0D, -0.5D, 0.0D);
            }
            pose.translate(-0.5D, 0.0D, -0.5D);
            this.blocks.renderSingleBlock(HiveOfferingEntity.uranium(), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(offering, yaw, partialTick, pose, buffers, light);
    }

    private static double lift(HiveOfferingEntity offering, double time, float partialTick) {
        if (offering.carrying()) {
            return CARRIED_AT + Math.abs(Math.sin(time * STEPS_PER_TICK * Math.PI * 2.0D)) * 0.08D - offering.buried(partialTick) * DEEP;
        }
        float fallen = offering.sinceHit(partialTick);
        return offering.lump() || offering.form() == HiveOfferingEntity.Form.FLYING ? 0.0D : Math.max(0.0D, CARRIED_AT - GRAVITY * fallen * fallen);
    }

    @Override
    public ResourceLocation getTextureLocation(HiveOfferingEntity offering) {
        return CARRIER.texture();
    }
}
