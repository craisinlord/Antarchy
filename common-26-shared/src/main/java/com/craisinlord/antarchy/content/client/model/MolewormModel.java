package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.MolewormEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class MolewormModel extends GeoModel<MolewormEntity> {
    private static final Identifier MODEL = Antarchy.id("moleworm");
    private static final Identifier TEXTURE = Antarchy.id("textures/entity/moleworm.png");
    private static final Identifier ANIMATION = Antarchy.id("moleworm");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(MolewormEntity animatable) {
        return ANIMATION;
    }
}
