package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.HerculesBeetleModel;
import com.craisinlord.antarchy.content.client.renderer.GlimmerEchoRendering;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.entity.hercules.HerculesAction;
import com.craisinlord.anthology.legs.LegPose;
import com.craisinlord.anthology.legs.geckolib.GeoLegRig;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class HerculesBeetleRenderer extends GeoEntityRenderer<HerculesBeetleEntity, LivingEntityRenderState> {
    static final DataTicket<Double> ACTION_TICK = DataTicket.create("antarchy_hercules_action_tick", Double.class);
    static final DataTicket<HerculesAction.Opening> OPENING = DataTicket.create("antarchy_hercules_opening", HerculesAction.Opening.class);
    private static final DataTicket<Double> SINK = DataTicket.create("antarchy_hercules_sink", Double.class);
    private static final DataTicket<Float> LEAN = DataTicket.create("antarchy_hercules_lean", Float.class);
    private static final DataTicket<Float> NOSE = DataTicket.create("antarchy_hercules_nose", Float.class);
    private static final DataTicket<Boolean> UNDERGROUND = DataTicket.create("antarchy_hercules_underground", Boolean.class);
    private static final DataTicket<LegPose> LEG_POSE = DataTicket.create("antarchy_hercules_leg_pose", LegPose.class);
    private static final DataTicket<Float> LEG_WEIGHT = DataTicket.create("antarchy_hercules_leg_weight", Float.class);
    private static final double BODY_MIDDLE = 1.6D;
    private static final GeoLegRig LEGS = new GeoLegRig("body", List.of(
            new GeoLegRig.Chain("right_front_leg", "right_front_leg2", "front_right_IK"),
            new GeoLegRig.Chain("right_leg", "right_leg2", "right_IK"),
            new GeoLegRig.Chain("right_back_leg", "right_back_leg2", "back_right_IK"),
            new GeoLegRig.Chain("left_front_leg", "left_front_leg2", "front_left_IK"),
            new GeoLegRig.Chain("left_leg", "left_leg2", "left_IK"),
            new GeoLegRig.Chain("left_back_leg", "left_back_leg2", "back_left_IK")));

    private final HerculesHeldRockLayer heldRock;

    public HerculesBeetleRenderer(EntityRendererProvider.Context context) {
        super(context, new HerculesBeetleModel());
        this.withRenderLayer(new HerculesBeetleEmissiveLayer(this));
        this.heldRock = new HerculesHeldRockLayer(this, context.getBlockModelResolver());
        this.withRenderLayer(this.heldRock);
        this.withRenderLayer(new HerculesOpeningLayer(this));
    }

    @Override
    public void addRenderData(HerculesBeetleEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        double tick = animatable.actionTick(partialTick);
        renderState.addGeckolibData(ACTION_TICK, tick);
        renderState.addGeckolibData(OPENING, animatable.action().openingAt(tick));
        renderState.addGeckolibData(SINK, animatable.motion().sink(partialTick));
        renderState.addGeckolibData(LEAN, animatable.motion().lean(partialTick));
        renderState.addGeckolibData(NOSE, animatable.motion().nose(partialTick));
        renderState.addGeckolibData(UNDERGROUND, animatable.isUnderground());
        float legWeight = animatable.legWeight(partialTick);
        renderState.addGeckolibData(LEG_WEIGHT, legWeight);
        renderState.addGeckolibData(LEG_POSE, legWeight <= 0.0F ? null
                : animatable.legs().pose(animatable, Mth.rotLerp(partialTick, animatable.yBodyRotO, animatable.yBodyRot), partialTick));
        this.heldRock.extract(animatable, renderState, partialTick);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        LegPose pose = pass.getGeckolibData(LEG_POSE);
        if (pose != null) {
            LEGS.apply(snapshots, pose, pass.getOrDefaultGeckolibData(LEG_WEIGHT, 0.0F));
        }
    }

    @Override
    protected boolean affectedByCulling(HerculesBeetleEntity animatable) {
        return false;
    }

    @Override
    public void submit(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.getOrDefaultGeckolibData(UNDERGROUND, false)) {
            super.submit(state, poseStack, collector, camera);
        }
    }

    @Override
    protected void applyRotations(RenderPassInfo<LivingEntityRenderState> renderPassInfo, PoseStack poseStack, float nativeScale) {
        double sink = renderPassInfo.getOrDefaultGeckolibData(SINK, 0.0D);
        if (sink != 0.0D) {
            poseStack.translate(0.0D, sink, 0.0D);
        }
        super.applyRotations(renderPassInfo, poseStack, nativeScale);
        float lean = renderPassInfo.getOrDefaultGeckolibData(LEAN, 0.0F);
        float nose = renderPassInfo.getOrDefaultGeckolibData(NOSE, 0.0F);
        if (Math.abs(lean) > 0.01F || Math.abs(nose) > 0.01F) {
            poseStack.translate(0.0D, BODY_MIDDLE, 0.0D);
            poseStack.last().rotate(Axis.ZP.rotationDegrees(lean));
            poseStack.last().rotate(Axis.XP.rotationDegrees(nose));
            poseStack.translate(0.0D, -BODY_MIDDLE, 0.0D);
        }
    }

    @Override
    public int getPackedOverlay(HerculesBeetleEntity animatable, Void relatedObject, float u, float partialTick) {
        if (animatable.action() == HerculesAction.DEFEAT) {
            return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0));
        }
        return super.getPackedOverlay(animatable, relatedObject, u, partialTick);
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0.0F;
    }

    @Override
    public int getRenderColor(HerculesBeetleEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    @Override
    public RenderType getRenderType(LivingEntityRenderState renderState, Identifier texture) {
        return renderState.getOrDefaultGeckolibData(HerculesBeetleModel.GLIMMER_ECHO, false)
                ? RenderTypes.entityTranslucent(texture)
                : super.getRenderType(renderState, texture);
    }

    private static final class HerculesBeetleEmissiveLayer extends GeoRenderLayer<HerculesBeetleEntity, Void, LivingEntityRenderState> {
        private HerculesBeetleEmissiveLayer(GeoRenderer<HerculesBeetleEntity, Void, LivingEntityRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
            if (!renderPassInfo.willRender()) {
                return;
            }
            boolean glimmerEcho = renderPassInfo.getOrDefaultGeckolibData(HerculesBeetleModel.GLIMMER_ECHO, false);
            RenderType emissiveType = RenderTypes.eyes(glimmerEcho ? HerculesBeetleModel.GLIMMER_EMISSIVE_TEXTURE : HerculesBeetleModel.EMISSIVE_TEXTURE);
            PoseStack poseStack = renderPassInfo.poseStack();
            renderTasks.order(1).submitCustomGeometry(poseStack, emissiveType, (pose, buffer) -> {
                poseStack.pushPose();
                poseStack.last().set(pose);
                renderPassInfo.renderPosed(() -> renderPassInfo.model().render(renderPassInfo, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY,
                        glimmerEcho ? GlimmerEchoRendering.emissiveColor() : 0xFFFFFFFF));
                poseStack.popPose();
            });
        }
    }
}
