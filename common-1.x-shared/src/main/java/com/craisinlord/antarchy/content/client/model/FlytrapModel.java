package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.FlytrapEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FlytrapModel extends GeoModel<FlytrapEntity> {
    private static final ResourceLocation MODEL = Antarchy.id("geo/flytrap.geo.json");
    private static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/flytrap.png");
    private static final ResourceLocation ANIMATION = Antarchy.id("animations/flytrap.animation.json");

    @Override
    public ResourceLocation getModelResource(FlytrapEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(FlytrapEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(FlytrapEntity animatable) {
        return ANIMATION;
    }
}
