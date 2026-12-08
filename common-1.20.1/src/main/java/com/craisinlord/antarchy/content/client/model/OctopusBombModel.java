package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.OctopusBombEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class OctopusBombModel extends GeoModel<OctopusBombEntity> {
    @Override
    public ResourceLocation getModelResource(OctopusBombEntity animatable) {
        return Antarchy.id("geo/octopus_bomb.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(OctopusBombEntity animatable) {
        return Antarchy.id("textures/entity/octopus_bomb.png");
    }

    @Override
    public ResourceLocation getAnimationResource(OctopusBombEntity animatable) {
        return Antarchy.id("animations/octopus_bomb.animation.json");
    }
}
