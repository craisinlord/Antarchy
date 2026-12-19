package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.KrakenModel;
import com.craisinlord.antarchy.content.entity.kraken.KrakenAction;
import com.craisinlord.antarchy.content.entity.kraken.KrakenAnimationController;
import com.craisinlord.antarchy.content.entity.kraken.KrakenEntity;
import com.craisinlord.antarchy.content.entity.kraken.KrakenVolley;
import com.craisinlord.antarchy.content.entity.kraken.KrakenVolleyController;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public class KrakenRenderer extends GeoEntityRenderer<KrakenEntity, KrakenRenderer.KrakenRenderState> {
    private static final double ARM_REACH = 36.0D;
    private static final ControllerState[] NO_STATES = new ControllerState[0];

    private final Map<GeoBone, Integer> glowMasks = new IdentityHashMap<>();

    public KrakenRenderer(EntityRendererProvider.Context context) {
        super(context, new KrakenModel());
        this.shadowRadius = 2.0F;
        this.withScale(1.5F);
        this.withRenderLayer(new KrakenEmissiveLayer(this));
        this.withRenderLayer(new DangerLayer(this));
        this.withRenderLayer(new ShieldLayer(this));
    }

    @Override
    public KrakenRenderState createRenderState(KrakenEntity entity, Void relatedObject) {
        return new KrakenRenderState();
    }

    @Override
    public void addRenderData(KrakenEntity entity, Void relatedObject, KrakenRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.water = KrakenWaterRenderer.extract(entity, partialTick);
        state.hidden = entity.isInvisible();
        state.reach = entity.getBoundingBox().inflate(ARM_REACH);
        state.glimmer = entity.isGlimmerEcho();
        double time = BossClock.renderTime(partialTick);
        state.glow = entity.glowAt(time);
        if (state.glow != KrakenAction.Glow.NONE) {
            state.glowColour = KrakenGlows.pink(time);
        } else {
            state.glow = entity.openAt(time);
            state.glowColour = KrakenGlows.gold(time);
        }
        state.armsGlow = entity.volleyGlows(KrakenVolley.ARMS, time);
        state.tentaclesGlow = entity.volleyGlows(KrakenVolley.TENTACLES, time);
        state.volleyColour = KrakenGlows.pink(time);
        state.shield = entity.shield(time);
        state.time = time;
    }

    @Override
    protected boolean affectedByCulling(KrakenEntity entity) {
        return false;
    }

    @Override
    public void submit(KrakenRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.water != null && inView(camera, state.water.bounds())) {
            KrakenWaterRenderer.submit(state.water, poseStack, collector, camera);
        }
        if (!state.hidden && inView(camera, state.reach)) {
            super.submit(state, poseStack, collector, camera);
        }
    }

    private static boolean inView(CameraRenderState camera, AABB box) {
        return !camera.initialized || camera.cullFrustum.isVisible(box);
    }

    @Override
    public void applyAnimationControllers(RenderPassInfo<KrakenRenderState> pass, BoneSnapshots snapshots) {
        ControllerState[] states = pass.getOrDefaultGeckolibData(DataTickets.ANIMATION_CONTROLLER_STATES, NO_STATES);
        if (states.length < 2) {
            super.applyAnimationControllers(pass, snapshots);
        } else {
            blendAction(pass, states, snapshots);
        }
        for (KrakenVolleyController.Tickets volley : KrakenVolleyController.Tickets.values()) {
            float share = pass.getOrDefaultGeckolibData(volley.share, 0.0F);
            ControllerState pose = share > 0.0F ? pass.getOrDefaultGeckolibData(volley.pose, null) : null;
            if (pose != null) {
                KrakenClipBlend.over(pose, snapshots, share);
            }
        }
    }

    private static void blendAction(RenderPassInfo<KrakenRenderState> pass, ControllerState[] states, BoneSnapshots snapshots) {
        float handover = pass.getOrDefaultGeckolibData(KrakenAnimationController.HANDOVER, 1.0F);
        ControllerState left = handover < 1.0F ? pass.getOrDefaultGeckolibData(KrakenAnimationController.LEFT, null) : null;
        KrakenClipBlend.apply(states[0], left, handover, states[1], snapshots, pass.getOrDefaultGeckolibData(KrakenAnimationController.SHARE, 1.0F));
    }

    @Override
    public int getPackedOverlay(KrakenEntity animatable, Void relatedObject, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(animatable.hurtTime > 0 && !animatable.isDeadOrDying()));
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState state) {
        return 0.0F;
    }

    @Override
    public int getRenderColor(KrakenEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    @Override
    public RenderType getRenderType(KrakenRenderState state, Identifier texture) {
        return state.glimmer ? RenderTypes.entityTranslucent(texture) : super.getRenderType(state, texture);
    }

    private boolean lit(GeoBone bone, KrakenAction.Glow glow) {
        int mask = this.glowMasks.computeIfAbsent(bone, KrakenRenderer::glowMask);
        return (mask & (1 << glow.ordinal())) != 0;
    }

    private static boolean raised(GeoBone bone, KrakenRenderState state) {
        return state.armsGlow && KrakenVolley.ARMS.owns(bone.name()) || state.tentaclesGlow && KrakenVolley.TENTACLES.owns(bone.name());
    }

    private static int glowMask(GeoBone bone) {
        int mask = 0;
        for (KrakenAction.Glow glow : KrakenAction.Glow.values()) {
            if (glow.lights(bone.name())) {
                mask |= 1 << glow.ordinal();
            }
        }
        return mask;
    }

    private static final class DangerLayer extends GeoRenderLayer<KrakenEntity, Void, KrakenRenderState> {
        private static final RenderType GLOW = RenderTypes.energySwirl(KrakenGlows.PLAIN, 0.0F, 0.0F);

        private final KrakenRenderer kraken;

        private DangerLayer(KrakenRenderer renderer) {
            super(renderer);
            this.kraken = renderer;
        }

        @Override
        public void submitRenderTask(RenderPassInfo<KrakenRenderState> pass, SubmitNodeCollector collector) {
            KrakenRenderState state = pass.renderState();
            KrakenAction.Glow glow = state.glow;
            if (pass.willRender() && glow != KrakenAction.Glow.NONE) {
                BoneSubmits.bones(pass, collector, GLOW, 1, bone -> this.kraken.lit(bone, glow), state.glowColour);
            }
            if (pass.willRender() && (state.armsGlow || state.tentaclesGlow)) {
                BoneSubmits.bones(pass, collector, GLOW, 1, bone -> raised(bone, state), state.volleyColour);
            }
        }
    }

    private static final class ShieldLayer extends GeoRenderLayer<KrakenEntity, Void, KrakenRenderState> {
        private static final Identifier PATTERN = Identifier.withDefaultNamespace("textures/entity/wither/wither_armor.png");
        private static final float DRIFT = 0.005F;

        private ShieldLayer(KrakenRenderer renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<KrakenRenderState> pass, SubmitNodeCollector collector) {
            KrakenRenderState state = pass.renderState();
            if (!pass.willRender() || state.shield <= 0.0F) {
                return;
            }
            float drift = (float) (state.time * DRIFT % 1.0D);
            int colour = ARGB.color(255, Math.round(0x4F * state.shield), Math.round(0xD0 * state.shield), Math.round(0xE8 * state.shield));
            BoneSubmits.model(pass, collector, RenderTypes.energySwirl(PATTERN, drift, drift), 2, 0xF000F0, OverlayTexture.NO_OVERLAY, colour);
        }
    }

    private static final class KrakenEmissiveLayer extends GeoRenderLayer<KrakenEntity, Void, KrakenRenderState> {
        private KrakenEmissiveLayer(GeoRenderer<KrakenEntity, Void, KrakenRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<KrakenRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            boolean glimmer = pass.renderState().glimmer;
            BoneSubmits.model(pass, collector, RenderTypes.eyes(glimmer ? KrakenModel.GLIMMER_EMISSIVE_TEXTURE : KrakenModel.EMISSIVE_TEXTURE), 1,
                    0xF000F0, OverlayTexture.NO_OVERLAY, glimmer ? GlimmerEchoRendering.emissiveColor() : 0xFFFFFFFF);
        }
    }

    public static final class KrakenRenderState extends LivingEntityRenderState {
        @Nullable
        private KrakenWaterRenderer.Frame water;
        private AABB reach;
        private KrakenAction.Glow glow = KrakenAction.Glow.NONE;
        private int glowColour;
        private boolean armsGlow;
        private boolean tentaclesGlow;
        private int volleyColour;
        private float shield;
        private double time;
        private boolean hidden;
        private boolean glimmer;
    }
}
