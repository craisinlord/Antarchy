package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.CheepEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CheepModel extends GeoModel<CheepEntity> {
    @Override
    public ResourceLocation getModelResource(CheepEntity animatable) {
        return Antarchy.id("geo/cheep.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(CheepEntity animatable) {
        return Antarchy.id("textures/entity/cheep/cheep_magenta.png");
    }

    @Override
    public ResourceLocation getAnimationResource(CheepEntity animatable) {
        return Antarchy.id("animations/cheep.animation.json");
    }
}
