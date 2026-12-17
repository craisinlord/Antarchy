package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.queen.QueenFireballEntity;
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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class QueenFireballRenderer extends GeoEntityRenderer<QueenFireballEntity, QueenFireballRenderer.FireballRenderState> {
    private static final DataTicket<Boolean> GLIMMER = DataTicket.create("antarchy_queen_fireball_glimmer", Boolean.class);
    private static final Identifier MODEL = Antarchy.id("fire_ball");
    private static final Identifier TEXTURE = Antarchy.id("textures/entity/queen/dream_fire_ball.png");
    private static final Identifier GLIMMER_TEXTURE = GlimmerEchoRendering.texture("queen_dream_fire_ball");
    private static final float MODEL_SCALE = 0.72F;
    private static final double FLICKER_SPEED = 2.0D;
    private static final double FLICKER_GAP = 0.2D;

    public QueenFireballRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public FireballRenderState createRenderState(QueenFireballEntity entity, Void relatedObject) {
        return new FireballRenderState();
    }

    @Override
    protected boolean affectedByCulling(QueenFireballEntity entity) {
        return false;
    }

    @Override
    public void submit(FireballRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.shown) {
            super.submit(state, poseStack, collector, camera);
        }
    }

    @Override
    public void addRenderData(QueenFireballEntity entity, Void relatedObject, FireballRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        double time = BossClock.renderTime(partialTick);
        state.lightCoords = 0xF000F0;
        state.shown = !entity.flickering(time) || Math.sin(time * FLICKER_SPEED) <= FLICKER_GAP;
        Vec3 place = entity.placeAt(time);
        state.offset = place != null ? place.subtract(entity.getPosition(partialTick)) : new Vec3(0.0D, QueenFireballEntity.HALF_HEIGHT, 0.0D);
        state.travel = travel(entity, partialTick);
        state.size = MODEL_SCALE * entity.size();
    }

    @Override
    public void preRenderPass(RenderPassInfo<FireballRenderState> pass, SubmitNodeCollector collector) {
        super.preRenderPass(pass, collector);
        FireballRenderState state = pass.renderState();
        pass.poseStack().translate(state.offset.x, state.offset.y, state.offset.z);
        pass.poseStack().scale(state.size, state.size, state.size);
    }

    @Override
    protected void applyRotations(RenderPassInfo<FireballRenderState> pass, PoseStack poseStack, float nativeScale) {
        Vec3 travel = pass.renderState().travel;
        if (travel.lengthSqr() > 1.0E-6D) {
            float yaw = (float) (Mth.atan2(travel.z, travel.x) * Mth.RAD_TO_DEG) - 90.0F;
            float pitch = (float) (Mth.atan2(travel.horizontalDistance(), travel.y) * Mth.RAD_TO_DEG) - 90.0F;
            poseStack.last().rotate(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.last().rotate(Axis.XP.rotationDegrees(-pitch));
        }
        poseStack.last().rotate(Axis.ZP.rotationDegrees(180.0F));
    }

    private static Vec3 travel(QueenFireballEntity fireball, float partialTick) {
        double time = BossClock.renderTime(partialTick);
        Vec3 now = fireball.placeAt(time);
        Vec3 before = fireball.placeAt(time - 1.0D);
        if (now != null && before != null) {
            return now.subtract(before);
        }
        return new Vec3(fireball.getX() - fireball.xo, fireball.getY() - fireball.yo, fireball.getZ() - fireball.zo);
    }

    @Override
    public RenderType getRenderType(FireballRenderState state, Identifier texture) {
        return RenderTypes.entityTranslucentEmissive(texture);
    }

    private static final class Model extends GeoModel<QueenFireballEntity> {
        @Override
        public void addAdditionalStateData(QueenFireballEntity animatable, Object relatedObject, GeoRenderState state) {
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
        public Identifier getAnimationResource(QueenFireballEntity animatable) {
            return MODEL;
        }
    }

    public static final class FireballRenderState extends EntityRenderState {
        private Vec3 offset = Vec3.ZERO;
        private Vec3 travel = Vec3.ZERO;
        private float size;
        private boolean shown;
    }
}
