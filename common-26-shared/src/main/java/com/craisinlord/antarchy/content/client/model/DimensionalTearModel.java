package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class DimensionalTearModel extends GeoModel<DimensionalTearEntity> {
    public static final Identifier TEXTURE = Antarchy.id("textures/vfx/dimensional_tear.png");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("dimensional_tear");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(DimensionalTearEntity animatable) {
        return Antarchy.id("dimensional_tear");
    }
}
