package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.EasterBunnyEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class EasterBunnyModel extends GeoModel<EasterBunnyEntity> {
    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("easter_bunny");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Antarchy.id("textures/entity/easter_bunny.png");
    }

    @Override
    public Identifier getAnimationResource(EasterBunnyEntity animatable) {
        return Antarchy.id("easter_bunny");
    }
}
