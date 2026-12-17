package com.craisinlord.antarchy.content.client.hive;

import com.craisinlord.antarchy.content.entity.antzilla.HiveKind;
import com.craisinlord.antarchy.content.entity.antzilla.HiveOfferingEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class HiveOfferingRenderer extends EntityRenderer<HiveOfferingEntity, HiveOfferingRenderer.OfferingRenderState> {
    private static final HiveKind CARRIER = HiveKind.CRAWLING_BLIGHT;
    private static final double STEPS_PER_TICK = 0.16D;
    private static final float APART = 1.05F;
    private static final float RUNS = 0.28F;
    private static final float CARRIED_AT = 1.15F;
    private static final float BLOCK = 1.5F;
    private static final float SINKS_FROM = 22.0F;

    private final BlockModelResolver blocks;

    public HiveOfferingRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockModelResolver();
        this.shadowRadius = 1.6F;
    }

    @Override
    public OfferingRenderState createRenderState() {
        return new OfferingRenderState();
    }

    @Override
    protected boolean affectedByCulling(HiveOfferingEntity offering) {
        return false;
    }

    @Override
    public void extractRenderState(HiveOfferingEntity offering, OfferingRenderState state, float partialTick) {
        super.extractRenderState(offering, state, partialTick);
        state.time = BossClock.renderTime(partialTick);
        state.fled = offering.sinceHit(partialTick);
        state.facing = 180.0F - Mth.rotLerp(partialTick, offering.yRotO, offering.getYRot());
        state.carrying = offering.carrying();
        if (state.carrying) {
            this.blocks.update(state.uranium, HiveOfferingEntity.uranium(), BlockDisplayContext.create());
        }
    }

    @Override
    public void submit(OfferingRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        HiveDancer dancer = HiveDancer.of(CARRIER);
        if (dancer != null) {
            HiveDancer.Clip scuttle = dancer.clip("scuttle");
            for (int i = 0; i < 4; i++) {
                float side = i % 2 == 0 ? 1.0F : -1.0F;
                float ahead = i < 2 ? 1.0F : -1.0F;
                float spread = APART + state.fled * RUNS;
                float turn = state.carrying ? 0.0F : (float) Math.atan2(-side, -ahead);
                float sunk = Math.max(0.0F, state.fled - SINKS_FROM) * 0.16F;
                Matrix4f carrier = new Matrix4f().rotateY(state.facing * Mth.DEG_TO_RAD)
                        .translate(side * spread, -sunk, ahead * spread).rotateY(turn).scale(CARRIER.scale());
                HiveDancer.Pose step = new HiveDancer.Pose(scuttle, null, 1.0F, state.time * STEPS_PER_TICK + i * 0.5D);
                int light = state.lightCoords;
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(CARRIER.texture()),
                        (at, out) -> dancer.draw(out, new Matrix4f(at.pose()).mul(carrier), step, false, light));
            }
        }
        if (state.carrying) {
            pose.pushPose();
            pose.translate(0.0D, CARRIED_AT + Math.abs(Math.sin(state.time * STEPS_PER_TICK * Math.PI * 2.0D)) * 0.08D, 0.0D);
            pose.mulPose(new Matrix4f().rotateY(state.facing * Mth.DEG_TO_RAD));
            pose.scale(BLOCK, BLOCK, BLOCK);
            pose.translate(-0.5D, 0.0D, -0.5D);
            state.uranium.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
        }
        super.submit(state, pose, collector, camera);
    }

    public static final class OfferingRenderState extends EntityRenderState {
        private final BlockModelRenderState uranium = new BlockModelRenderState();
        private double time;
        private float fled;
        private float facing;
        private boolean carrying;
    }
}
