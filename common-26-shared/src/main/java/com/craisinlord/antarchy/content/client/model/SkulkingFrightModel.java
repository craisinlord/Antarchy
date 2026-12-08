package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.SkulkingFrightEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class SkulkingFrightModel extends GeoModel<SkulkingFrightEntity> {
    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("skulking_fright");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Antarchy.id("textures/entity/skulking_fright.png");
    }

    @Override
    public Identifier getAnimationResource(SkulkingFrightEntity animatable) {
        return Antarchy.id("skulking_fright");
    }
}
