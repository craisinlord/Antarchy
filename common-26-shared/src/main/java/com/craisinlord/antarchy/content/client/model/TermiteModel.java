package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.ant.TermiteEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public class TermiteModel extends GeoModel<TermiteEntity> {
    private static final Identifier MODEL = Antarchy.id("termite");
    private static final Identifier TEXTURE = Antarchy.id("textures/entity/termite.png");
    private static final Identifier ANIMATIONS = Antarchy.id("termite");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(TermiteEntity animatable) {
        return ANIMATIONS;
    }
}
