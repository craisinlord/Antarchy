package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.RollyPollyEntity;
import net.minecraft.resources.ResourceLocation;

public class RollyPollyModel extends RollyShellModel {
    private static final ResourceLocation TEXTURE =
            Antarchy.id("textures/entity/rolly_polly/rolly_polly.png");

    @Override
    public ResourceLocation getModelResource(RollyPollyEntity animatable) {
        return Antarchy.id("geo/rolly_polly.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(RollyPollyEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(RollyPollyEntity animatable) {
        return Antarchy.id("animations/rolly_polly.animation.json");
    }
}
