package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.NightmarePortalModel;
import com.craisinlord.antarchy.content.entity.nightmare.NightmarePortalEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

public class NightmarePortalRenderer extends GeoEntityRenderer<NightmarePortalEntity, EntityRenderState> {
    private static final DataTicket<Float> SCALE = DataTicket.create("antarchy_nightmare_portal_scale", Float.class);

    public NightmarePortalRenderer(EntityRendererProvider.Context context) {
        super(context, new NightmarePortalModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public void addRenderData(NightmarePortalEntity animatable, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(SCALE, animatable.renderScale());
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<EntityRenderState> renderPassInfo, float widthScale, float heightScale) {
        float scale = renderPassInfo.getOrDefaultGeckolibData(SCALE, 1.0F);
        super.scaleModelForRender(renderPassInfo, widthScale * scale, heightScale * scale);
    }

    @Override
    protected int getBlockLightLevel(NightmarePortalEntity entity, BlockPos pos) {
        return 15;
    }

    @Override
    protected int getSkyLightLevel(NightmarePortalEntity entity, BlockPos pos) {
        return 15;
    }

    @Override
    public RenderType getRenderType(EntityRenderState renderState, Identifier texture) {
        return RenderTypes.entityCutout(texture);
    }

    @Override
    protected boolean affectedByCulling(NightmarePortalEntity entity) {
        return false;
    }
}
