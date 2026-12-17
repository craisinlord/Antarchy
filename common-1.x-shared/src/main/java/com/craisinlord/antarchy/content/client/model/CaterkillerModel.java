package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.brutalfly.CaterkillerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CaterkillerModel extends GeoModel<CaterkillerEntity> {
    private static final ResourceLocation MODEL = Antarchy.id("geo/caterkiller.geo.json");
    private static final ResourceLocation ANIMATION = Antarchy.id("animations/caterkiller.animation.json");
    private static final ResourceLocation[] SKINS = {
            Antarchy.id("textures/entity/caterkiller/caterkiller.png"),
            Antarchy.id("textures/entity/caterkiller/caterkiller_green.png"),
            Antarchy.id("textures/entity/caterkiller/caterkiller_purple.png")
    };

    @Override
    public ResourceLocation getModelResource(CaterkillerEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CaterkillerEntity animatable) {
        return SKINS[animatable.skin()];
    }

    @Override
    public ResourceLocation getAnimationResource(CaterkillerEntity animatable) {
        return ANIMATION;
    }
}
