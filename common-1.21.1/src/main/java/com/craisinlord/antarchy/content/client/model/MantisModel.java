package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MantisModel extends GeoModel<MantisEntity> {
    @Override
    public ResourceLocation getModelResource(MantisEntity animatable) {
        return Antarchy.id("geo/mantis.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(MantisEntity animatable) {
        return Antarchy.id("textures/entity/mantis.png");
    }

    @Override
    public ResourceLocation getAnimationResource(MantisEntity animatable) {
        return Antarchy.id("animations/alpha_mantis.animation.json");
    }
}
