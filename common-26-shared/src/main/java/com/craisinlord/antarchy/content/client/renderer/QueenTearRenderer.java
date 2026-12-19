package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.queen.QueenTearEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class QueenTearRenderer extends GeoEntityRenderer<QueenTearEntity, QueenTearRenderer.TearRenderState> {
    private static final DataTicket<Boolean> GLIMMER = DataTicket.create("antarchy_queen_tear_glimmer", Boolean.class);
    private static final Identifier MODEL = Antarchy.id("dimensional_tear");
    private static final Identifier TEXTURE = Antarchy.id("textures/vfx/dimensional_tear.png");
    private static final Identifier GLIMMER_TEXTURE = GlimmerEchoRendering.texture("dimensional_tear");
    private static final double PULSE_SPEED = 0.4D;
    private static final int PULSE_STEPS = 4;
    private static final float GOLD_RIM = 1.08F;
    private static final float GROW_GLOW = 0.7F;
    private static final float GLOW = 0.55F;

    public QueenTearRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
        this.withRenderLayer(new Glow(this));
    }

    @Override
    public TearRenderState createRenderState(QueenTearEntity entity, Void relatedObject) {
        return new TearRenderState();
    }

    @Override
    protected boolean affectedByCulling(QueenTearEntity entity) {
        return false;
    }

    @Override
    public void submit(TearRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.shown) {
            super.submit(state, poseStack, collector, camera);
        }
    }

    @Override
    public void addRenderData(QueenTearEntity entity, Void relatedObject, TearRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.time = BossClock.renderTime(partialTick);
        state.lightCoords = 0xF000F0;
        state.scale = entity.scale(state.time);
        state.shown = state.scale > 0.01F;
        state.facing = (float) entity.facing();
        state.upsideDown = entity.upsideDown();
        state.golden = entity.golden(state.time);
        state.strength = entity.growing(state.time) ? GROW_GLOW : entity.glowing(state.time) ? GLOW : 0.0F;
    }

    @Override
    public void preRenderPass(RenderPassInfo<TearRenderState> pass, SubmitNodeCollector collector) {
        super.preRenderPass(pass, collector);
        float scale = pass.renderState().scale;
        pass.poseStack().scale(scale, scale, scale);
    }

    @Override
    protected void applyRotations(RenderPassInfo<TearRenderState> pass, PoseStack poseStack, float nativeScale) {
        poseStack.last().rotate(Axis.YP.rotation(pass.renderState().facing));
        if (pass.renderState().upsideDown) {
            poseStack.last().rotate(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    @Override
    public RenderType getRenderType(TearRenderState state, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    private static float beat(double time) {
        return (float) (Math.floor((0.5D + 0.5D * Math.sin(time * PULSE_SPEED)) * PULSE_STEPS) / PULSE_STEPS);
    }

    private static int channel(float value) {
        return Math.clamp((int) (value * 255.0F), 0, 255);
    }

    private static final class Glow extends GeoRenderLayer<QueenTearEntity, Void, TearRenderState> {
        private Glow(GeoRenderer<QueenTearEntity, Void, TearRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<TearRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            TearRenderState state = pass.renderState();
            RenderType glow = QueenBeamRenderer.swirl(this.getRenderer().getTextureLocation(state));
            if (state.strength > 0.0F) {
                int grey = channel(state.strength);
                BoneSubmits.model(pass, collector, glow, 1, 0xF000F0, OverlayTexture.NO_OVERLAY, ARGB.color(255, grey, grey, grey));
            }
            if (state.golden) {
                float pulse = 0.45F + 0.4F * beat(state.time);
                PoseStack poseStack = pass.poseStack();
                poseStack.pushPose();
                poseStack.scale(GOLD_RIM, GOLD_RIM, GOLD_RIM);
                BoneSubmits.model(pass, collector, glow, 1, 0xF000F0, OverlayTexture.NO_OVERLAY,
                        ARGB.color(255, channel(pulse), channel(pulse * 0.74F), channel(pulse * 0.22F)));
                poseStack.popPose();
            }
        }
    }

    private static final class Model extends GeoModel<QueenTearEntity> {
        @Override
        public void addAdditionalStateData(QueenTearEntity animatable, Object relatedObject, GeoRenderState state) {
            super.addAdditionalStateData(animatable, relatedObject, state);
            state.addGeckolibData(GLIMMER, animatable.isGlimmerEcho());
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return MODEL;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return state.getOrDefaultGeckolibData(GLIMMER, false) ? GLIMMER_TEXTURE : TEXTURE;
        }

        @Override
        public Identifier getAnimationResource(QueenTearEntity animatable) {
            return MODEL;
        }
    }

    public static final class TearRenderState extends EntityRenderState {
        private double time;
        private float scale;
        private float facing;
        private float strength;
        private boolean upsideDown;
        private boolean golden;
        private boolean shown;
    }
}
