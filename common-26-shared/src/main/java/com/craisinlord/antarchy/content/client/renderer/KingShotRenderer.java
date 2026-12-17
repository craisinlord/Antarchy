package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.king.KingShotEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class KingShotRenderer extends GeoEntityRenderer<KingShotEntity, EntityRenderState> {
    private static final DataTicket<Boolean> ICE = DataTicket.create("antarchy_king_shot_ice", Boolean.class);
    private static final DataTicket<Boolean> GLIMMER = DataTicket.create("antarchy_king_shot_glimmer", Boolean.class);
    private static final DataTicket<Vec3> OFFSET = DataTicket.create("antarchy_king_shot_offset", Vec3.class);
    private static final Identifier GLIMMER_FIRE = GlimmerEchoRendering.texture("king_fire_ball");
    private static final Identifier GLIMMER_ICE = GlimmerEchoRendering.texture("king_ice_ball");
    private static final Identifier FIRE_ID = Antarchy.id("fire_ball");
    private static final Identifier ICE_ID = Antarchy.id("ice_ball");
    private static final Identifier FIRE_TEXTURE = Antarchy.id("textures/entity/king/fire_ball.png");
    private static final Identifier ICE_TEXTURE = Antarchy.id("textures/entity/king/ice_ball.png");
    private static final float SCALE = 1.6F;
    private static final int GLIMMER_COLOUR = 0xC7FFFFFF;

    public KingShotRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    protected boolean affectedByCulling(KingShotEntity entity) {
        return false;
    }

    @Override
    public void addRenderData(KingShotEntity entity, Void relatedObject, EntityRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.addGeckolibData(OFFSET, entity.at(BossClock.renderTime(partialTick)).subtract(entity.getPosition(partialTick)));
    }

    @Override
    public RenderType getRenderType(EntityRenderState state, Identifier texture) {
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
    public void preRenderPass(RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector collector) {
        super.preRenderPass(pass, collector);
        Vec3 offset = pass.getOrDefaultGeckolibData(OFFSET, Vec3.ZERO);
        pass.poseStack().translate(offset.x, offset.y, offset.z);
        pass.poseStack().scale(SCALE, SCALE, SCALE);
        pass.poseStack().translate(0.0F, -0.5F, 0.0F);
    }

    private static final class Model extends GeoModel<KingShotEntity> {
        @Override
        public void addAdditionalStateData(KingShotEntity animatable, Object relatedObject, GeoRenderState state) {
            super.addAdditionalStateData(animatable, relatedObject, state);
            state.addGeckolibData(ICE, animatable.ice());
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
            return animatable.ice() ? ICE_ID : FIRE_ID;
        }
    }
}
