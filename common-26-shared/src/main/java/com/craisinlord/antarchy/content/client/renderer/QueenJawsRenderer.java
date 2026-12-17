package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.queen.QueenJawsEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class QueenJawsRenderer extends GeoEntityRenderer<QueenJawsEntity, QueenJawsRenderer.JawsRenderState> {
    private static final DataTicket<Boolean> GLIMMER = DataTicket.create("antarchy_queen_jaws_glimmer", Boolean.class);
    private static final Identifier MODEL = Antarchy.id("nightmare_bite");
    private static final Identifier TEXTURE = Antarchy.id("textures/vfx/nightmare_bite.png");
    private static final Identifier GLIMMER_TEXTURE = GlimmerEchoRendering.texture("nightmare_bite");
    private static final float SCALE = 1.5F;
    private static final float FADE_TICKS = 3.0F;

    public QueenJawsRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public JawsRenderState createRenderState(QueenJawsEntity entity, Void relatedObject) {
        return new JawsRenderState();
    }

    @Override
    protected boolean affectedByCulling(QueenJawsEntity entity) {
        return false;
    }

    @Override
    public void submit(JawsRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.shown) {
            super.submit(state, poseStack, collector, camera);
        }
    }

    @Override
    public void addRenderData(QueenJawsEntity entity, Void relatedObject, JawsRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.lightCoords = 0xF000F0;
        state.shown = entity.shown(BossClock.renderTime(partialTick));
        state.facing = (float) entity.facing();
        state.upsideDown = entity.upsideDown();
    }

    @Override
    public void preRenderPass(RenderPassInfo<JawsRenderState> pass, SubmitNodeCollector collector) {
        super.preRenderPass(pass, collector);
        pass.poseStack().scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected void applyRotations(RenderPassInfo<JawsRenderState> pass, PoseStack poseStack, float nativeScale) {
        poseStack.last().rotate(Axis.YP.rotation(pass.renderState().facing));
        if (pass.renderState().upsideDown) {
            poseStack.last().rotate(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    @Override
    public RenderType getRenderType(JawsRenderState state, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    @Override
    public int getRenderColor(QueenJawsEntity animatable, Void relatedObject, float partialTick) {
        double left = QueenJawsEntity.SHOWN_TICKS - Math.abs(BossClock.renderTime(partialTick) - animatable.snapTick());
        return ARGB.colorFromFloat(Math.clamp((float) left / FADE_TICKS, 0.0F, 1.0F), 1.0F, 1.0F, 1.0F);
    }

    private static final class Model extends GeoModel<QueenJawsEntity> {
        @Override
        public void addAdditionalStateData(QueenJawsEntity animatable, Object relatedObject, GeoRenderState state) {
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
        public Identifier getAnimationResource(QueenJawsEntity animatable) {
            return MODEL;
        }
    }

    public static final class JawsRenderState extends EntityRenderState {
        private float facing;
        private boolean upsideDown;
        private boolean shown;
    }
}
