package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.model.BasiliskModel;
import com.craisinlord.antarchy.content.client.vfx.BladeStreaks;
import com.craisinlord.antarchy.content.entity.basilisk.BasiliskEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class BasiliskRenderer extends GeoEntityRenderer<BasiliskEntity, LivingEntityRenderState> {
    private static final DataTicket<Boolean> DEAD_OR_DYING = DataTicket.create("antarchy_basilisk_dead_or_dying", Boolean.class);
    private static final DataTicket<Boolean> STONE = DataTicket.create("antarchy_basilisk_stone", Boolean.class);
    private static final DataTicket<Boolean> DEAD_STATUE = DataTicket.create("antarchy_basilisk_dead_statue", Boolean.class);
    private static final DataTicket<Boolean> EYES_BURNING = DataTicket.create("antarchy_basilisk_eyes_burning", Boolean.class);
    private static final Identifier STARE_EYES = Antarchy.id("textures/entity/basilisk_emissive_stare.png");

    public BasiliskRenderer(EntityRendererProvider.Context context) {
        super(context, new BasiliskModel());
        this.shadowRadius = 1.0F;
        this.withRenderLayer(new EmissiveLayer(this));
        this.withRenderLayer(BladeStreaks.basilisk(this));
    }

    private static boolean stone(BasiliskEntity basilisk) {
        return basilisk.isDeadOrDying() && basilisk.deathTime >= BasiliskEntity.STONE_TICK && !basilisk.isGlimmerEcho();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState renderState) {
        Identifier base = super.getTextureLocation(renderState);
        return renderState.getOrDefaultGeckolibData(STONE, false) ? StatueStoneTextures.petrified(base).orElse(base) : base;
    }

    @Override
    public void addRenderData(BasiliskEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(DEAD_OR_DYING, animatable.isDeadOrDying());
        renderState.addGeckolibData(STONE, stone(animatable));
        renderState.addGeckolibData(DEAD_STATUE, animatable.isDeadStatue());
        renderState.addGeckolibData(EYES_BURNING, animatable.eyesBurning());
    }

    @Override
    public RenderType getRenderType(LivingEntityRenderState renderState, Identifier texture) {
        if (renderState.getOrDefaultGeckolibData(BasiliskModel.GLIMMER_ECHO, false)) {
            return RenderTypes.entityTranslucent(texture);
        }
        return super.getRenderType(renderState, texture);
    }

    @Override
    public int getRenderColor(BasiliskEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(), super.getRenderColor(animatable, relatedObject, partialTick));
    }

    @Override
    public void preRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.preRenderPass(renderPassInfo, renderTasks);
        if (renderPassInfo.getOrDefaultGeckolibData(DEAD_OR_DYING, false) || renderPassInfo.getOrDefaultGeckolibData(DEAD_STATUE, false)) {
            renderPassInfo.poseStack().translate(0.0D, -0.35D, 0.0D);
        }
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0.0F;
    }

    private static final class EmissiveLayer extends GeoRenderLayer<BasiliskEntity, Void, LivingEntityRenderState> {
        private EmissiveLayer(GeoRenderer<BasiliskEntity, Void, LivingEntityRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
            if (!renderPassInfo.willRender()) {
                return;
            }
            boolean glimmer = renderPassInfo.getOrDefaultGeckolibData(BasiliskModel.GLIMMER_ECHO, false);
            if (!glimmer && (renderPassInfo.getOrDefaultGeckolibData(STONE, false) || renderPassInfo.getOrDefaultGeckolibData(DEAD_STATUE, false))) {
                return;
            }
            Identifier eyes = renderPassInfo.getOrDefaultGeckolibData(EYES_BURNING, false) ? STARE_EYES : BasiliskModel.EMISSIVE_TEXTURE;
            RenderType emissiveType = RenderTypes.eyes(glimmer ? GlimmerEchoRendering.emissiveTexture("basilisk") : eyes);
            int color = glimmer ? GlimmerEchoRendering.emissiveColor() : -1;
            BoneSubmits.model(renderPassInfo, renderTasks, emissiveType, 1, 0xF000F0, OverlayTexture.NO_OVERLAY, color);
        }
    }
}
