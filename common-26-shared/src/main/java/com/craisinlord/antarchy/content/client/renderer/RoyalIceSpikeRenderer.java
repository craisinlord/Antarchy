package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.RoyalIceSpikeModel;
import com.craisinlord.antarchy.content.entity.royal.RoyalIceSpikeEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public class RoyalIceSpikeRenderer extends GeoEntityRenderer<RoyalIceSpikeEntity, EntityRenderState> {
    private static final DataTicket<Boolean> UPSIDE_DOWN = DataTicket.create("antarchy_royal_ice_spike_upside_down", Boolean.class);

    public RoyalIceSpikeRenderer(EntityRendererProvider.Context context) {
        super(context, new RoyalIceSpikeModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public void addRenderData(RoyalIceSpikeEntity animatable, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(UPSIDE_DOWN, animatable.isUpsideDown());
    }

    @Override
    public void preRenderPass(RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector collector) {
        if (pass.getOrDefaultGeckolibData(UPSIDE_DOWN, false)) {
            pass.poseStack().last().rotate(Axis.XP.rotationDegrees(180.0F));
        }
        super.preRenderPass(pass, collector);
    }

    @Override
    public RenderType getRenderType(EntityRenderState renderState, Identifier texture) {
        return renderState.getOrDefaultGeckolibData(RoyalIceSpikeModel.GLIMMER_ECHO, false)
                ? RenderTypes.entityTranslucent(texture)
                : super.getRenderType(renderState, texture);
    }

    @Override
    public int getRenderColor(RoyalIceSpikeEntity animatable, Void relatedObject, float partialTick) {
        return GlimmerEchoRendering.renderColor(animatable.isGlimmerEcho(),
                super.getRenderColor(animatable, relatedObject, partialTick));
    }

    @Override
    protected boolean affectedByCulling(RoyalIceSpikeEntity entity) {
        return false;
    }
}
