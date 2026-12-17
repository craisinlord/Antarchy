package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.king.KingSpikeEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public class KingSpikeRenderer extends GeoEntityRenderer<KingSpikeEntity, KingSpikeRenderer.SpikeRenderState> {
    private static final Identifier ID = Antarchy.id("ice_spike");
    private static final Identifier TEXTURE = Antarchy.id("textures/entity/king/ice_spike.png");
    private static final Identifier POST_TEXTURE = Antarchy.id("textures/entity/king/decree_post.png");
    private static final Identifier GLIMMER_TEXTURE = GlimmerEchoRendering.texture("king_ice_spike");
    private static final Set<String> DRAWN = Set.of("bb_main", "group", "ice_spike");
    private static final float HEIGHT = 80.0F / 16.0F;
    private static final int GLIMMER_COLOUR = 0xC7FFFFFF;

    public KingSpikeRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public SpikeRenderState createRenderState(KingSpikeEntity entity, Void relatedObject) {
        return new SpikeRenderState();
    }

    protected AABB getBoundingBoxForCulling(KingSpikeEntity entity) {
        return new AABB(entity.position(), entity.position()).inflate(2.0D * entity.size(), 0.5D, 2.0D * entity.size()).expandTowards(0.0D, 5.5D * entity.size(), 0.0D);
    }

    protected AABB getBoundingBoxForCulling(KingSpikeEntity entity, float partialTick) {
        return this.getBoundingBoxForCulling(entity);
    }

    @Override
    public void addRenderData(KingSpikeEntity entity, Void relatedObject, SpikeRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        state.raised = entity.raised(BossClock.renderTime(partialTick));
        state.size = entity.size();
        state.yaw = entity.getYRot();
        state.glimmer = entity.glimmer();
    }

    @Override
    public RenderType getRenderType(SpikeRenderState state, Identifier texture) {
        return state.glimmer ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture);
    }

    @Override
    public int getRenderColor(KingSpikeEntity animatable, Void relatedObject, float partialTick) {
        return animatable.glimmer() ? GLIMMER_COLOUR : 0xFFFFFFFF;
    }

    @Override
    public void submit(SpikeRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.raised > 0.001F) {
            super.submit(state, poseStack, collector, camera);
        }
    }

    @Override
    public void preRenderPass(RenderPassInfo<SpikeRenderState> pass, SubmitNodeCollector collector) {
        super.preRenderPass(pass, collector);
        SpikeRenderState state = pass.renderState();
        pass.poseStack().translate(0.0F, -HEIGHT * state.size * (1.0F - state.raised), 0.0F);
        pass.poseStack().scale(state.size, state.size, state.size);
    }

    @Override
    protected void applyRotations(RenderPassInfo<SpikeRenderState> pass, PoseStack poseStack, float nativeScale) {
        poseStack.last().rotate(Axis.YP.rotationDegrees(180.0F - pass.renderState().yaw));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<SpikeRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        for (GeoBone bone : pass.model().topLevelBones()) {
            hideExtras(bone, snapshots);
        }
    }

    private static void hideExtras(GeoBone bone, BoneSnapshots snapshots) {
        if (!DRAWN.contains(bone.name())) {
            snapshots.ifPresent(bone.name(), extra -> extra.skipRender(true).skipChildrenRender(true));
            return;
        }
        for (GeoBone child : bone.children()) {
            hideExtras(child, snapshots);
        }
    }

    public static final class SpikeRenderState extends EntityRenderState {
        private Identifier texture = TEXTURE;
        private float raised;
        private float size = 1.0F;
        private float yaw;
        private boolean glimmer;
    }

    private static final class Model extends GeoModel<KingSpikeEntity> {
        @Override
        public void addAdditionalStateData(KingSpikeEntity animatable, Object relatedObject, GeoRenderState state) {
            super.addAdditionalStateData(animatable, relatedObject, state);
            if (state instanceof SpikeRenderState spike) {
                spike.texture = animatable.glimmer() ? GLIMMER_TEXTURE : animatable.post() ? POST_TEXTURE : TEXTURE;
            }
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return ID;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return state instanceof SpikeRenderState spike ? spike.texture : TEXTURE;
        }

        @Override
        public Identifier getAnimationResource(KingSpikeEntity animatable) {
            return ID;
        }
    }
}
