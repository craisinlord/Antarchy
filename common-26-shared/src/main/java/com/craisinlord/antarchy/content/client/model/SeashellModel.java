package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.SeashellBlockEntity;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class SeashellModel extends GeoModel<SeashellBlockEntity> {
    private static final Identifier MODEL = Antarchy.id("seashell");
    private static final Identifier TEXTURE = Antarchy.id("textures/block/seashell.png");
    private static final Identifier ANIMATION = Antarchy.id("seashell");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(SeashellBlockEntity animatable) {
        return ANIMATION;
    }
}
