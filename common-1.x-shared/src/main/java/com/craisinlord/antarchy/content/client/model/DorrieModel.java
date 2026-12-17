package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.DorrieEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DorrieModel extends GeoModel<DorrieEntity> {
    private static final ResourceLocation TEXTURE =
            Antarchy.id("textures/entity/dorrie.png");
    private static final ResourceLocation TEXTURE_SADDLED =
            Antarchy.id("textures/entity/dorrie_saddle.png");

    @Override
    public ResourceLocation getModelResource(DorrieEntity animatable) {
        return Antarchy.id("geo/dorrie.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(DorrieEntity animatable) {
        return animatable.hasSaddle() ? TEXTURE_SADDLED : TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(DorrieEntity animatable) {
        return Antarchy.id("animations/dorrie.animation.json");
    }
}
