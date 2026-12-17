package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MantisModel extends GeoModel<MantisEntity> {
    private static final ResourceLocation MODEL = Antarchy.id("geo/mantis.geo.json");
    private static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/mantis.png");
    private static final ResourceLocation ANIMATIONS = Antarchy.id("animations/mantis.animation.json");

    @Override
    public ResourceLocation getModelResource(MantisEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(MantisEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(MantisEntity animatable) {
        return ANIMATIONS;
    }
}
