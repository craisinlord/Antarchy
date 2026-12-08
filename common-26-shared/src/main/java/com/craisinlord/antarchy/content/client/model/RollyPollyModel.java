package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.RollyPollyEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class RollyPollyModel extends GeoModel<RollyPollyEntity> {
    private static final Identifier TEXTURE =
            Antarchy.id("textures/entity/rolly_polly/rolly_polly.png");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Antarchy.id("rolly_polly");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(RollyPollyEntity animatable) {
        return Antarchy.id("rolly_polly");
    }
}
