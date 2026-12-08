package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.kraken.TentacleEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class TentacleModel extends GeoModel<TentacleEntity> {
    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("tentacle");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Antarchy.id("textures/entity/tentacle.png");
    }

    @Override
    public Identifier getAnimationResource(TentacleEntity animatable) {
        return Antarchy.id("tenctacle");
    }
}
