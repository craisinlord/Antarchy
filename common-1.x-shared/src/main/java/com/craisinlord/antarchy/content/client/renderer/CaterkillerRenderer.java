package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.CaterkillerModel;
import com.craisinlord.antarchy.content.entity.brutalfly.CaterkillerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CaterkillerRenderer extends GeoEntityRenderer<CaterkillerEntity> {
    private static final float SCALE = 0.8F;

    public CaterkillerRenderer(EntityRendererProvider.Context context) {
        super(context, new CaterkillerModel());
        this.shadowRadius = 0.6F;
        this.withScale(SCALE);
    }

    @Override
    protected float getDeathMaxRotation(CaterkillerEntity animatable) {
        return 0.0F;
    }
}
