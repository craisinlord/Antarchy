package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.CaterkillerModel;
import com.craisinlord.antarchy.content.entity.brutalfly.CaterkillerEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class CaterkillerRenderer extends GeoEntityRenderer<CaterkillerEntity, LivingEntityRenderState> {
    private static final float SCALE = 0.8F;

    public CaterkillerRenderer(EntityRendererProvider.Context context) {
        super(context, new CaterkillerModel());
        this.shadowRadius = 0.6F;
        this.withScale(SCALE);
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0.0F;
    }
}
