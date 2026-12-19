package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.RoyalBlackHoleModel;
import com.craisinlord.antarchy.content.entity.royal.RoyalAssailantBlackHoleEntity;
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

public final class RoyalAssailantBlackHoleRenderer extends GeoEntityRenderer<RoyalAssailantBlackHoleEntity, EntityRenderState> {
    private static final float SCALE = 1.5F;
    private static final DataTicket<Float> GROWTH = DataTicket.create("antarchy_royal_assailant_black_hole_growth", Float.class);
    private static final DataTicket<Boolean> UPSIDE_DOWN = DataTicket.create("antarchy_royal_assailant_black_hole_upside_down", Boolean.class);

    public RoyalAssailantBlackHoleRenderer(EntityRendererProvider.Context context) {
        super(context, new RoyalBlackHoleModel<>());
        this.shadowRadius = 0.0F;
    }

    @Override
    public void extractRenderState(RoyalAssailantBlackHoleEntity entity, EntityRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.lightCoords = 0xF000F0;
    }

    @Override
    public void addRenderData(RoyalAssailantBlackHoleEntity animatable, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(GROWTH, animatable.visualGrowth());
        renderState.addGeckolibData(UPSIDE_DOWN, animatable.isGravityInverted());
    }

    @Override
    public void preRenderPass(RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector collector) {
        float scale = SCALE * pass.getOrDefaultGeckolibData(GROWTH, 1.0F);
        if (pass.getOrDefaultGeckolibData(UPSIDE_DOWN, false)) {
            pass.poseStack().last().rotate(Axis.XP.rotationDegrees(180.0F));
        }
        pass.poseStack().scale(scale, scale, scale);
        super.preRenderPass(pass, collector);
    }

    @Override
    public RenderType getRenderType(EntityRenderState renderState, Identifier texture) {
        return RenderTypes.entityTranslucent(this.getTextureLocation(renderState));
    }

    @Override
    protected boolean affectedByCulling(RoyalAssailantBlackHoleEntity entity) {
        return false;
    }
}
