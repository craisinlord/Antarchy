package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.BasiliskModel;
import com.craisinlord.antarchy.content.entity.basilisk.BasiliskEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class BasiliskRenderer extends GeoEntityRenderer<BasiliskEntity, LivingEntityRenderState> {
    private static final DataTicket<Boolean> DEAD_OR_DYING = DataTicket.create("antarchy_basilisk_dead_or_dying", Boolean.class);

    public BasiliskRenderer(EntityRendererProvider.Context context) {
        super(context, new BasiliskModel());
        this.shadowRadius = 1.0F;
        this.withRenderLayer(new EmissiveLayer(this, false, BasiliskModel.EMISSIVE_TEXTURE));
        this.withRenderLayer(new EmissiveLayer(this, true, GlimmerEchoRendering.emissiveTexture("basilisk")));
    }

    @Override
    public void addRenderData(BasiliskEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(DEAD_OR_DYING, animatable.isDeadOrDying());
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

        if (renderPassInfo.getOrDefaultGeckolibData(DEAD_OR_DYING, false)) {
            renderPassInfo.poseStack().translate(0.0D, -0.35D, 0.0D);
        }
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0.0F;
    }

    private static final class EmissiveLayer extends GeoRenderLayer<BasiliskEntity, Void, LivingEntityRenderState> {
        private final boolean glimmer;
        private final Identifier texture;

        private EmissiveLayer(GeoRenderer<BasiliskEntity, Void, LivingEntityRenderState> renderer, boolean glimmer, Identifier texture) {
            super(renderer);
            this.glimmer = glimmer;
            this.texture = texture;
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
            if (!renderPassInfo.willRender() || renderPassInfo.getOrDefaultGeckolibData(BasiliskModel.GLIMMER_ECHO, false) != this.glimmer) {
                return;
            }
            RenderType emissiveType = RenderTypes.eyes(this.texture);
            int color = this.glimmer ? GlimmerEchoRendering.emissiveColor() : -1;
            PoseStack poseStack = renderPassInfo.poseStack();
            renderTasks.order(1).submitCustomGeometry(poseStack, emissiveType, (pose, buffer) -> {
                poseStack.pushPose();
                poseStack.last().set(pose);
                renderPassInfo.renderPosed(() -> renderPassInfo.model().render(renderPassInfo, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY, color));
                poseStack.popPose();
            });
        }
    }
}
