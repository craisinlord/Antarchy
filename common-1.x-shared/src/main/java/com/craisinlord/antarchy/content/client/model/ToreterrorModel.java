package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ToreterrorModel extends GeoModel<ToreterrorEntity> {

    @Override
    public ResourceLocation getModelResource(ToreterrorEntity animatable) {
        return Antarchy.id("geo/toreterror.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(ToreterrorEntity animatable) {
        return Antarchy.id("textures/entity/toreterror.png");
    }

    @Override
    public ResourceLocation getAnimationResource(ToreterrorEntity animatable) {
        return Antarchy.id("animations/toreterror_fight.animation.json");
    }
}
