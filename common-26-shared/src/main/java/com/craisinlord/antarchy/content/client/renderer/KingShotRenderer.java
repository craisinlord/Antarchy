package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingShotEntity;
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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class KingShotRenderer extends GeoEntityRenderer<KingShotEntity, KingShotRenderer.ShotRenderState> {
    private static final DataTicket<Boolean> ICE = DataTicket.create("antarchy_king_shot_ice", Boolean.class);
    private static final DataTicket<Boolean> GLIMMER = DataTicket.create("antarchy_king_shot_glimmer", Boolean.class);
    private static final Identifier GLIMMER_FIRE = GlimmerEchoRendering.texture("king_fire_ball");
    private static final Identifier GLIMMER_ICE = GlimmerEchoRendering.texture("king_ice_ball");
    private static final Identifier FIRE_ID = Antarchy.id("fire_ball");
    private static final Identifier ICE_ID = Antarchy.id("ice_ball");
    private static final Identifier FIRE_TEXTURE = Antarchy.id("textures/entity/king/fire_ball.png");
    private static final Identifier ICE_TEXTURE = Antarchy.id("textures/entity/king/ice_ball.png");
    private static final float SCALE = 1.6F;
    private static final double TAIL = 7.0D;
    private static final int SPARKS = 5;
    private static final int GLIMMER_COLOUR = 0xC7FFFFFF;

    public KingShotRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public ShotRenderState createRenderState(KingShotEntity entity, Void relatedObject) {
        return new ShotRenderState();
    }

    protected AABB getBoundingBoxForCulling(KingShotEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

    protected AABB getBoundingBoxForCulling(KingShotEntity entity, float partialTick) {
        return entity.getBoundingBoxForCulling();
    }

    @Override
    public void addRenderData(KingShotEntity entity, Void relatedObject, ShotRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        double time = BossClock.renderTime(partialTick);
        state.offset = entity.at(time).subtract(entity.getPosition(partialTick));
        state.way = entity.way();
        state.bolt = null;
        if (entity.head() == KingHead.CROWN) {
            state.bolt = bolt(entity, state.offset, time);
            state.glow = KingLightning.glow(KingHead.CROWN, entity.glimmer());
        }
    }

    private static KingLightning bolt(KingShotEntity entity, Vec3 at, double time) {
        double flown = entity.at(time).distanceTo(entity.at(0.0D));
        Vec3 tail = at.subtract(entity.way().scale(Math.min(TAIL, flown)));
        KingLightning bolt = new KingLightning(time, -100.0D);
        bolt.zap(tail, at, 0.3D, 0.9D, 0.5D, 0);
        for (int i = 0; i < SPARKS; i++) {
            double turn = KingLightning.random(i + Math.floor(time)) * Math.PI * 2.0D;
            bolt.zap(at, at.add(Math.sin(turn) * 1.5D, KingLightning.random(i * 3.0D + Math.floor(time)) * 3.0D - 1.5D, Math.cos(turn) * 1.5D), 0.22D, 0.4D, 0.0D, i + 1);
        }
        return bolt;
    }

    @Override
    public void submit(ShotRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.bolt == null) {
            super.submit(state, poseStack, collector, camera);
            return;
        }
        state.bolt.submit(poseStack, collector, state.glow, 1.0F);
    }

    @Override
    public RenderType getRenderType(ShotRenderState state, Identifier texture) {
        return state.getOrDefaultGeckolibData(GLIMMER, false) ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityTranslucentEmissive(texture);
    }

    @Override
    public int getRenderColor(KingShotEntity animatable, Void relatedObject, float partialTick) {
        return animatable.glimmer() ? GLIMMER_COLOUR : 0xFFFFFFFF;
    }

    @Override
    protected int getBlockLightLevel(KingShotEntity entity, BlockPos pos) {
        return 15;
    }

    @Override
    public void preRenderPass(RenderPassInfo<ShotRenderState> pass, SubmitNodeCollector collector) {
        super.preRenderPass(pass, collector);
        PoseStack poseStack = pass.poseStack();
        Vec3 offset = pass.renderState().offset;
        Vec3 way = pass.renderState().way;
        poseStack.translate(offset.x, offset.y, offset.z);
        poseStack.last().rotate(Axis.YP.rotation((float) Math.atan2(-way.x, -way.z)));
        poseStack.last().rotate(Axis.XP.rotation((float) Math.asin(way.y)));
        poseStack.scale(SCALE, SCALE, SCALE);
        poseStack.translate(0.0F, -0.5F, 0.0F);
    }

    @Override
    protected void applyRotations(RenderPassInfo<ShotRenderState> pass, PoseStack poseStack, float nativeScale) {
    }

    public static final class ShotRenderState extends EntityRenderState {
        private Vec3 offset = Vec3.ZERO;
        private Vec3 way = Vec3.ZERO;
        @Nullable
        private KingLightning bolt;
        private float[] glow = {};
    }

    private static final class Model extends GeoModel<KingShotEntity> {
        @Override
        public void addAdditionalStateData(KingShotEntity animatable, Object relatedObject, GeoRenderState state) {
            super.addAdditionalStateData(animatable, relatedObject, state);
            state.addGeckolibData(ICE, animatable.head() == KingHead.ICE);
            state.addGeckolibData(GLIMMER, animatable.glimmer());
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return state.getOrDefaultGeckolibData(ICE, false) ? ICE_ID : FIRE_ID;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            boolean ice = state.getOrDefaultGeckolibData(ICE, false);
            if (state.getOrDefaultGeckolibData(GLIMMER, false)) {
                return ice ? GLIMMER_ICE : GLIMMER_FIRE;
            }
            return ice ? ICE_TEXTURE : FIRE_TEXTURE;
        }

        @Override
        public Identifier getAnimationResource(KingShotEntity animatable) {
            return animatable.head() == KingHead.ICE ? ICE_ID : FIRE_ID;
        }
    }
}
